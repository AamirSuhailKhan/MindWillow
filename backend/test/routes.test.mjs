import test from 'node:test';
import assert from 'node:assert/strict';
import { DatabaseSync } from 'node:sqlite';
import { readFileSync } from 'node:fs';
import { randomUUID } from 'node:crypto';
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
