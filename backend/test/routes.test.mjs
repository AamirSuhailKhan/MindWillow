import test from 'node:test';
import assert from 'node:assert/strict';
import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';
import { randomUUID, generateKeyPairSync, sign } from 'node:crypto';
import worker from '../src/index.mjs';
import { hash } from '../src/security.mjs';

function d1(sqlite) {
  return {
    prepare(sql) {
      return {
        bind(...args) {
          return {
            async first() {
              return sqlite.prepare(sql).get(...args);
            },
            async all() {
              return { results: sqlite.prepare(sql).all(...args) };
            },
            async run() {
              return { meta: { changes: Number(sqlite.prepare(sql).run(...args).changes) } };
            }
          };
        }
      };
    }
  };
}

function makeDb() {
  const db = new DatabaseSync(':memory:');
  db.exec(readFileSync(new URL('../migrations/0001_init.sql', import.meta.url), 'utf8'));
  db.exec(readFileSync(new URL('../migrations/0002_hardening.sql', import.meta.url), 'utf8'));
  return db;
}

test('API health, ghost-state avoidance, spend status, idempotent refund, and delete', async () => {
  const db = makeDb();
  const env = { DB: d1(db), PRODUCT_ID: 'monthly' };
  const token = 'b'.repeat(64);
  const id = hash(token);

  const req = (path, payload, auth = true, tok = token) =>
    worker.fetch(
      new Request('https://example.test' + path, {
        method: payload === undefined ? 'GET' : 'POST',
        headers: auth
          ? { authorization: 'Bearer ' + tok, 'content-type': 'application/json', 'cf-connecting-ip': '1.2.3.4' }
          : {},
        body: payload === undefined ? undefined : JSON.stringify(payload)
      }),
      env
    );

  assert.equal((await req('/health', undefined, false)).status, 200);
  assert.equal((await req('/state', undefined, false)).status, 401);

  // GET /state must not create ghost rows in installs
  assert.deepEqual(await (await req('/state')).json(), {
    credits: 0,
    premiumUntil: 0,
    subscriptionStatus: 'NONE'
  });
  assert.equal(db.prepare('SELECT count(*) n FROM installs WHERE id=?').get(id).n, 0);

  const claim = (await (await req('/claim', {})).json()).claim;
  assert.equal(claim.length, 48);
  db.prepare('INSERT INTO rewards VALUES(?,?,?)').run('test-tx', claim, Date.now());

  const spendId = randomUUID();
  const body = { minutes: 40, requestId: spendId };
  assert.deepEqual(await (await req('/spend', body)).json(), {
    allowed: true,
    credits: 20,
    premiumUntil: 0,
    subscriptionStatus: 'NONE'
  });
  assert.deepEqual(await (await req('/spend', body)).json(), {
    allowed: true,
    credits: 20,
    premiumUntil: 0,
    subscriptionStatus: 'NONE'
  });

  // Spend status & idempotent crash-recovery refund
  const statusRes = await (await req('/spend/status', { requestId: spendId })).json();
  assert.equal(statusRes.debited, true);
  assert.equal(statusRes.refunded, false);

  const refund1 = await (await req('/refund', { requestId: spendId })).json();
  assert.equal(refund1.refunded, true);
  assert.equal(refund1.credits, 60);

  const refund2 = await (await req('/refund', { requestId: spendId })).json();
  assert.equal(refund2.credits, 60);

  assert.equal((await (await req('/spend', { minutes: 61, requestId: randomUUID() })).json()).allowed, false);
  assert.equal((await req('/spend', { minutes: -1 })).status, 400);

  await req('/delete', {});
  assert.equal(db.prepare('SELECT count(*) n FROM installs WHERE id=?').get(id).n, 0);
  db.close();
});

test('subscription restore transfers ownership across reinstalls with rebind limit', async () => {
  const db = makeDb();
  const tokenA = 'a'.repeat(64);
  const tokenB = 'c'.repeat(64);
  const idA = hash(tokenA);
  const idB = hash(tokenB);
  const futureIso = new Date(Date.now() + 7 * 86_400_000).toISOString();
  let ackCount = 0;

  const env = {
    DB: d1(db),
    PRODUCT_ID: 'stillfocus_monthly',
    MOCK_GET_PURCHASE: async () => ({
      subscriptionState: 'SUBSCRIPTION_STATE_ACTIVE',
      acknowledgementState: 'ACKNOWLEDGEMENT_STATE_PENDING',
      externalAccountIdentifiers: { obfuscatedExternalAccountId: idA },
      lineItems: [{ productId: 'stillfocus_monthly', expiryTime: futureIso }]
    }),
    MOCK_ACKNOWLEDGE: async () => {
      ackCount++;
    }
  };

  const call = (tok, path, payload) =>
    worker.fetch(
      new Request('https://example.test' + path, {
        method: payload === undefined ? 'GET' : 'POST',
        headers: {
          authorization: 'Bearer ' + tok,
          'content-type': 'application/json',
          'cf-connecting-ip': '9.9.9.9'
        },
        body: payload === undefined ? undefined : JSON.stringify(payload)
      }),
      env
    );

  // Initial verify from Phone A
  const pA = await call(tokenA, '/purchase', { purchaseToken: 'play_token_1234567890' });
  assert.equal(pA.status, 200);
  assert.equal(ackCount, 1);
  assert.ok((await pA.json()).premiumUntil > Date.now());

  // Unprompted attach from Phone B without restore=true is rejected
  const rejectB = await call(tokenB, '/purchase', { purchaseToken: 'play_token_1234567890', restore: false });
  assert.equal(rejectB.status, 403);

  // Explicit restore from Phone B transfers ownership cleanly and revokes Phone A
  const restoreB = await call(tokenB, '/purchase', { purchaseToken: 'play_token_1234567890', restore: true });
  assert.equal(restoreB.status, 200);
  assert.ok((await restoreB.json()).premiumUntil > Date.now());

  const stateA = await (await call(tokenA, '/state')).json();
  assert.equal(stateA.premiumUntil, 0);

  // Exceeding 3 rebinds within 30 days is rate-limited
  await call(tokenA, '/purchase', { purchaseToken: 'play_token_1234567890', restore: true });
  await call(tokenB, '/purchase', { purchaseToken: 'play_token_1234567890', restore: true });
  const blocked = await call(tokenA, '/purchase', { purchaseToken: 'play_token_1234567890', restore: true });
  assert.equal(blocked.status, 429);

  db.close();
});

test('SSV route grants 60 credits once with valid ECDSA signature and rejects tampering', async () => {
  const db = makeDb();
  const { privateKey, publicKey } = generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const keyBase64 = publicKey.export({ type: 'spki', format: 'der' }).toString('base64');

  const origFetch = globalThis.fetch;
  globalThis.fetch = async (url) => {
    if (String(url).startsWith('https://www.gstatic.com/admob/reward/verifier-keys.json')) {
      return new Response(JSON.stringify({ keys: [{ keyId: 777, base64: keyBase64 }] }), {
        status: 200,
        headers: { 'content-type': 'application/json' }
      });
    }
    return origFetch(url);
  };

  try {
    const token = 'd'.repeat(64);
    const env = {
      DB: d1(db),
      PRODUCT_ID: 'stillfocus_monthly',
      ADMOB_REWARDED_ID: 'ca-app-pub-1111111111111111/2222222222'
    };

    const claimResp = await worker.fetch(
      new Request('https://example.test/claim', {
        method: 'POST',
        headers: { authorization: 'Bearer ' + token, 'cf-connecting-ip': '5.6.7.8' },
        body: '{}'
      }),
      env
    );
    const { claim } = await claimResp.json();

    const query =
      `ad_unit=2222222222&reward_amount=60&reward_item=focus_minutes&transaction_id=tx_valid_999&custom_data=${claim}`;
    const sig = sign('sha256', Buffer.from(query), privateKey).toString('base64url');

    // Tampered callback is rejected with 403
    const bad = await worker.fetch(
      new Request(`https://example.test/ssv?${query.replace('amount=60', 'amount=120')}&signature=${sig}&key_id=777`),
      env
    );
    assert.equal(bad.status, 400);

    const badSig = await worker.fetch(
      new Request(`https://example.test/ssv?${query.replace('tx_valid_999', 'tx_evil_999')}&signature=${sig}&key_id=777`),
      env
    );
    assert.equal(badSig.status, 403);

    // Valid callback credits 60 minutes once; replay is idempotent
    const ok1 = await worker.fetch(
      new Request(`https://example.test/ssv?${query}&signature=${sig}&key_id=777`),
      env
    );
    assert.equal(ok1.status, 200);

    const ok2 = await worker.fetch(
      new Request(`https://example.test/ssv?${query}&signature=${sig}&key_id=777`),
      env
    );
    assert.equal(ok2.status, 200);

    const stateRes = await (
      await worker.fetch(
        new Request('https://example.test/state', { headers: { authorization: 'Bearer ' + token } }),
        env
      )
    ).json();
    assert.equal(stateRes.credits, 60);
  } finally {
    globalThis.fetch = origFetch;
    db.close();
  }
});
