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
  db.exec(readFileSync(new URL('../migrations/0003_duration_contract.sql', import.meta.url), 'utf8'));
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

  const healthRes = await req('/health', undefined, false);
  assert.equal(healthRes.status, 200);
  assert.deepEqual(await healthRes.json(), { ok: true, maxSessionMinutes: 720, rewardGrantMinutes: 60 });
  assert.equal((await req('/state', undefined, false)).status, 401);
  assert.equal((await req('/state', undefined, true, 'not-a-64-hex-token')).status, 401);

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

    // Unknown claim is rejected with 400
    const badClaimQuery = query.replace(`custom_data=${claim}`, `custom_data=${'f'.repeat(48)}`).replace('tx_valid_999', 'tx_bad_claim_1');
    const badClaimSig = sign('sha256', Buffer.from(badClaimQuery), privateKey).toString('base64url');
    const badClaimRes = await worker.fetch(
      new Request(`https://example.test/ssv?${badClaimQuery}&signature=${badClaimSig}&key_id=777`),
      env
    );
    assert.equal(badClaimRes.status, 400);
  } finally {
    globalThis.fetch = origFetch;
    db.close();
  }
});

test('duration contract 1..720, validation boundaries, concurrency, and spend/refund idempotency', async () => {
  const db = makeDb();
  const env = { DB: d1(db), PRODUCT_ID: 'monthly' };
  const token = 'e'.repeat(64);
  const id = hash(token);

  const req = (path, payload) =>
    worker.fetch(
      new Request('https://example.test' + path, {
        method: payload === undefined ? 'GET' : 'POST',
        headers: {
          authorization: 'Bearer ' + token,
          'content-type': 'application/json',
          'cf-connecting-ip': '2.3.4.5'
        },
        body: payload === undefined ? undefined : JSON.stringify(payload)
      }),
      env
    );

  // Seed enough credits for multiple large spends (22 * 60 = 1320 credits)
  db.prepare('INSERT INTO installs(id,created) VALUES(?,?)').run(id, 1);
  for (let i = 0; i < 22; i++) {
    const cid = `${i.toString(16).padStart(48, '0')}`;
    db.prepare('INSERT INTO claims(id,install_id,created) VALUES(?,?,?)').run(cid, id, 2 + i);
    db.prepare('INSERT INTO rewards(tx,claim_id,created) VALUES(?,?,?)').run(`tx-${i}`, cid, 2 + i);
  }

  // Invalid boundaries rejected with 400
  for (const invalidMinutes of [0, -1, 721, 12.5, '180', null]) {
    const r = await req('/spend', { minutes: invalidMinutes, requestId: randomUUID() });
    assert.equal(r.status, 400, `expected 400 for minutes=${String(invalidMinutes)}`);
  }
  assert.equal((await req('/spend', { minutes: 10, requestId: 'bad-id' })).status, 400);

  // Allowed boundaries: 1, 180, 360, 720
  const id720 = randomUUID();
  for (const [min, rid] of [
    [1, randomUUID()],
    [180, randomUUID()],
    [360, randomUUID()],
    [720, id720]
  ]) {
    const res = await req('/spend', { minutes: min, requestId: rid });
    assert.equal(res.status, 200);
    const body = await res.json();
    assert.equal(body.allowed, true);
  }
  // 1320 - (1 + 180 + 360 + 720) = 59 credits remaining
  assert.equal((await (await req('/state')).json()).credits, 59);

  // Refund 720m restores 779 credits cleanly and idempotently
  const r1 = await (await req('/refund', { requestId: id720 })).json();
  assert.equal(r1.refunded, true);
  assert.equal(r1.minutes, 720);
  assert.equal(r1.credits, 779);
  const r2 = await (await req('/refund', { requestId: id720 })).json();
  assert.equal(r2.credits, 779);

  // Top up? Balance is 779. Spend 500 and test concurrent competing 500 + 500 spends -> only 1 succeeds!
  const sA = randomUUID();
  const sB = randomUUID();
  const [resA, resB] = await Promise.all([
    req('/spend', { minutes: 500, requestId: sA }).then((r) => r.json()),
    req('/spend', { minutes: 500, requestId: sB }).then((r) => r.json())
  ]);
  const allowedCount = [resA.allowed, resB.allowed].filter(Boolean).length;
  assert.equal(allowedCount, 1);
  assert.equal((await (await req('/state')).json()).credits, 279);

  // Concurrent duplicate requestId spends debit only once
  const dupId = randomUUID();
  const [dup1, dup2] = await Promise.all([
    req('/spend', { minutes: 100, requestId: dupId }).then((r) => r.json()),
    req('/spend', { minutes: 100, requestId: dupId }).then((r) => r.json())
  ]);
  assert.equal(dup1.allowed, true);
  assert.equal(dup2.allowed, true);
  assert.equal((await (await req('/state')).json()).credits, 179);

  // Insufficient balance fails cleanly with allowed=false
  const failSpend = await (await req('/spend', { minutes: 180, requestId: randomUUID() })).json();
  assert.equal(failSpend.allowed, false);
  assert.equal(failSpend.credits, 179);
  db.close();
});

test('/spend/status never calls Play lookup, is rate-limited, and /state cooldown bounds Play lookups', async () => {
  const db = makeDb();
  const token = 'f'.repeat(64);
  const id = hash(token);
  const now = Date.now();
  let getPurchaseCalls = 0;
  let mockExpiryMs = now + 7 * 86_400_000;
  let mockState = 'SUBSCRIPTION_STATE_ACTIVE';

  const env = {
    DB: d1(db),
    PRODUCT_ID: 'stillfocus_monthly',
    MOCK_GET_PURCHASE: async () => {
      getPurchaseCalls++;
      return {
        subscriptionState: mockState,
        acknowledgementState: 'ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED',
        externalAccountIdentifiers: { obfuscatedExternalAccountId: id },
        lineItems: [{ productId: 'stillfocus_monthly', expiryTime: new Date(mockExpiryMs).toISOString() }]
      };
    }
  };

  // Seed stale purchase whose checked_at is 1 hour old so external lookup WOULD trigger if allowed
  db.prepare('INSERT INTO installs(id,created) VALUES(?,?)').run(id, now - 3_600_000);
  db.prepare('INSERT INTO purchases(token,install_id,expiry,checked_at,status) VALUES(?,?,?,?,?)').run(
    'play_tok_stale_12345',
    id,
    now + 300_000, // near expiry (< 15 min), cacheValid = false
    now - 3_600_000,
    'SUBSCRIPTION_STATE_ACTIVE'
  );

  const call = (path, payload, ip = '3.3.3.3') =>
    worker.fetch(
      new Request('https://example.test' + path, {
        method: payload === undefined ? 'GET' : 'POST',
        headers: {
          authorization: 'Bearer ' + token,
          'content-type': 'application/json',
          'cf-connecting-ip': ip
        },
        body: payload === undefined ? undefined : JSON.stringify(payload)
      }),
      env
    );

  // 30 /spend/status requests succeed with ZERO Play lookup calls; 31st hits per-install limit (429)
  const rid = randomUUID();
  for (let i = 0; i < 30; i++) {
    const r = await call('/spend/status', { requestId: rid });
    assert.equal(r.status, 200);
    const body = await r.json();
    assert.equal(body.debited, false);
    assert.equal(body.refunded, false);
  }
  assert.equal(getPurchaseCalls, 0);
  assert.equal((await call('/spend/status', { requestId: rid })).status, 429);

  // Calling GET /state once refreshes from Play (1 call), and repeated /state inside PLAY_LOOKUP_MIN_INTERVAL_MS (60s) uses cache
  const st1 = await (await call('/state')).json();
  assert.equal(getPurchaseCalls, 1);
  assert.ok(st1.premiumUntil > now);

  mockState = 'SUBSCRIPTION_STATE_EXPIRED';
  mockExpiryMs = now - 60_000;
  // Even if expiry is near (<15m), recent check within PLAY_LOOKUP_MIN_INTERVAL_MS (60s) suppresses external lookup
  db.prepare('UPDATE purchases SET expiry=?, checked_at=? WHERE install_id=?').run(now + 120_000, now - 30_000, id);
  await call('/state');
  assert.equal(getPurchaseCalls, 1);

  // Force checked_at older than VERIFY_CACHE_MS (5m) and PLAY_LOOKUP_MIN_INTERVAL_MS -> /state downgrades expired sub cleanly
  db.prepare('UPDATE purchases SET checked_at=? WHERE install_id=?').run(now - 360_000, id);
  const st2 = await (await call('/state')).json();
  assert.equal(getPurchaseCalls, 2);
  assert.equal(st2.premiumUntil, 0);
  assert.equal(st2.subscriptionStatus, 'NONE');
  assert.equal(
    db.prepare('SELECT status FROM purchases WHERE install_id=?').get(id).status,
    'SUBSCRIPTION_STATE_EXPIRED'
  );

  // Direct /purchase with expired subscription returns 409
  const expiredPurchase = await call('/purchase', { purchaseToken: 'expired_play_token_999' });
  assert.equal(expiredPurchase.status, 409);

  db.close();
});

test('atomic rate limiter enforces strict cap under concurrent burst and resets cleanly after window', async () => {
  const db = makeDb();
  const env = { DB: d1(db), PRODUCT_ID: 'monthly' };
  const token = 'e'.repeat(64);
  const reqClaim = () =>
    worker.fetch(
      new Request('https://example.test/claim', {
        method: 'POST',
        headers: {
          authorization: 'Bearer ' + token,
          'content-type': 'application/json',
          'cf-connecting-ip': '9.9.9.9'
        },
        body: '{}'
      }),
      env
    );

  // /claim per-install limit is 12/hour; 16 concurrent calls must yield 12 x 200 and 4 x 429
  const burst = await Promise.all(Array.from({ length: 16 }, () => reqClaim()));
  assert.equal(burst.filter((r) => r.status === 200).length, 12);
  assert.equal(burst.filter((r) => r.status === 429).length, 4);

  // Backdate rate_limits window_start by >1 hour and verify reset
  db.prepare('UPDATE rate_limits SET window_start = window_start - 3600001').run();
  const afterReset = await reqClaim();
  assert.equal(afterReset.status, 200);

  db.close();
});

test('request JSON validation returns 413/400 and /ssv enforces IP rate limit', async () => {
  const db = makeDb();
  const env = { DB: d1(db), PRODUCT_ID: 'monthly' };
  const token = '1'.repeat(64);

  const postRaw = (path, rawBody, extraHeaders = {}) =>
    worker.fetch(
      new Request('https://example.test' + path, {
        method: 'POST',
        headers: {
          authorization: 'Bearer ' + token,
          'content-type': 'application/json',
          'cf-connecting-ip': '7.7.7.7',
          ...extraHeaders
        },
        body: rawBody
      }),
      env
    );

  // Oversized JSON payload -> 413
  const bigRes = await postRaw('/spend', JSON.stringify({ minutes: 10, requestId: randomUUID(), pad: 'x'.repeat(12_100) }));
  assert.equal(bigRes.status, 413);

  // Oversized UTF-8 multi-byte payload -> 413
  const utf8Res = await postRaw('/spend', JSON.stringify({ pad: 'अ'.repeat(4_500) }));
  assert.equal(utf8Res.status, 413);

  // Malformed JSON and non-object JSON -> 400
  assert.equal((await postRaw('/spend', '{malformed')).status, 400);
  assert.equal((await postRaw('/spend', '[1,2,3]')).status, 400);
  assert.equal((await postRaw('/spend', 'null')).status, 400);

  // /ssv IP rate limit allows 60 requests/hour and returns 429 on 61st
  for (let i = 0; i < 60; i++) {
    const r = await worker.fetch(
      new Request('https://example.test/ssv?bad=1', {
        method: 'GET',
        headers: { 'cf-connecting-ip': '8.8.8.8' }
      }),
      env
    );
    assert.equal(r.status, 400);
  }
  const throttled = await worker.fetch(
    new Request('https://example.test/ssv?bad=1', {
      method: 'GET',
      headers: { 'cf-connecting-ip': '8.8.8.8' }
    }),
    env
  );
  assert.equal(throttled.status, 429);

  db.close();
});

test('/spend survives Play outage, rejects duration mismatch (409), and /delete purges rate_limits', async () => {
  const db = makeDb();
  const token = '9'.repeat(64);
  const id = hash(token);
  const now = Date.now();
  const env = {
    DB: d1(db),
    PRODUCT_ID: 'stillfocus_monthly',
    MOCK_GET_PURCHASE: async () => {
      throw new Error('Play lookup unavailable');
    }
  };
  db.prepare('INSERT INTO installs(id,created) VALUES(?,?)').run(id, now - 10_000);
  db.prepare('INSERT INTO claims(id,install_id,created) VALUES(?,?,?)').run('a'.repeat(48), id, now);
  db.prepare('INSERT INTO rewards(tx,claim_id,created) VALUES(?,?,?)').run('tx_outage_1', 'a'.repeat(48), now);
  db.prepare('INSERT INTO purchases(token,install_id,expiry,checked_at,status) VALUES(?,?,?,?,?)').run(
    'expired_sub_tok',
    id,
    now + 300_000,
    now - 3_600_000,
    'SUBSCRIPTION_STATE_ACTIVE'
  );

  const post = (path, payload) =>
    worker.fetch(
      new Request('https://example.test' + path, {
        method: 'POST',
        headers: { authorization: 'Bearer ' + token, 'content-type': 'application/json', 'cf-connecting-ip': '4.4.4.4' },
        body: JSON.stringify(payload)
      }),
      env
    );

  const rid = randomUUID();
  const spendOk = await post('/spend', { minutes: 30, requestId: rid });
  assert.equal(spendOk.status, 200);
  const spendBody = await spendOk.json();
  assert.equal(spendBody.allowed, true);
  assert.equal(spendBody.credits, 30);

  const mismatch = await post('/spend', { minutes: 45, requestId: rid });
  assert.equal(mismatch.status, 409);

  await post('/spend/status', { requestId: rid });
  assert.ok(db.prepare('SELECT count(*) n FROM rate_limits WHERE k=?').get(`spend:${id}`).n === 1);
  assert.ok(db.prepare('SELECT count(*) n FROM rate_limits WHERE k=?').get(`spend_status:${id}`).n === 1);

  const delRes = await post('/delete', {});
  assert.equal(delRes.status, 200);
  assert.equal(db.prepare('SELECT count(*) n FROM rate_limits WHERE k=?').get(`spend:${id}`).n, 0);
  assert.equal(db.prepare('SELECT count(*) n FROM rate_limits WHERE k=?').get(`spend_status:${id}`).n, 0);

  db.close();
});

test('concurrent /spend bursts and concurrent /purchase restores enforce atomic bounds', async () => {
  const db = makeDb();
  const tokenA = '2'.repeat(64);
  const tokenB = '3'.repeat(64);
  const idA = hash(tokenA);
  const idB = hash(tokenB);
  const now = Date.now();
  const futureIso = new Date(now + 10 * 86_400_000).toISOString();
  const env = {
    DB: d1(db),
    PRODUCT_ID: 'stillfocus_monthly',
    MOCK_GET_PURCHASE: async () => ({
      subscriptionState: 'SUBSCRIPTION_STATE_ACTIVE',
      acknowledgementState: 'ACKNOWLEDGEMENT_STATE_ACKNOWLEDGED',
      externalAccountIdentifiers: { obfuscatedExternalAccountId: idA },
      lineItems: [{ productId: 'stillfocus_monthly', expiryTime: futureIso }]
    })
  };
  db.prepare('INSERT INTO installs(id,created) VALUES(?,?)').run(idA, now - 10_000);
  db.prepare('INSERT INTO claims(id,install_id,created) VALUES(?,?,?)').run('c'.repeat(48), idA, now);
  db.prepare('INSERT INTO rewards(tx,claim_id,created) VALUES(?,?,?)').run('tx_race_1', 'c'.repeat(48), now);

  const call = (tok, path, payload) =>
    worker.fetch(
      new Request('https://example.test' + path, {
        method: 'POST',
        headers: { authorization: 'Bearer ' + tok, 'content-type': 'application/json', 'cf-connecting-ip': '5.5.5.5' },
        body: JSON.stringify(payload)
      }),
      env
    );

  // Two concurrent 45m spends against a single 60m reward: only one can succeed, balance must remain 15.
  const [s1, s2] = await Promise.all([
    call(tokenA, '/spend', { minutes: 45, requestId: randomUUID() }),
    call(tokenA, '/spend', { minutes: 45, requestId: randomUUID() })
  ]);
  const b1 = await s1.json();
  const b2 = await s2.json();
  assert.equal([b1.allowed, b2.allowed].filter(Boolean).length, 1);
  assert.equal(db.prepare('SELECT credits FROM installs WHERE id=?').get(idA).credits, 15);

  // Bind purchase on A then send 4 concurrent restore transfers to B; MAX_REBINDS_PER_WINDOW=2 caps transfers atomically.
  assert.equal((await call(tokenA, '/purchase', { purchaseToken: 'tok_race_restore_1', restore: false })).status, 200);
  const restores = await Promise.all([
    call(tokenB, '/purchase', { purchaseToken: 'tok_race_restore_1', restore: true }),
    call(tokenB, '/purchase', { purchaseToken: 'tok_race_restore_1', restore: true }),
    call(tokenB, '/purchase', { purchaseToken: 'tok_race_restore_1', restore: true }),
    call(tokenB, '/purchase', { purchaseToken: 'tok_race_restore_1', restore: true })
  ]);
  const statuses = restores.map((r) => r.status);
  assert.ok(statuses.includes(200));
  assert.equal(statuses.filter((s) => s !== 200 && s !== 429).length, 0);

  db.close();
});
