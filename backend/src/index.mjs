import {
  hash,
  authId,
  randomId,
  parseSignedQuery,
  checkSignature,
  validateReward,
  entitlement,
  googleAssertion
} from './security.mjs';

const json = (body, status = 200) =>
  new Response(JSON.stringify(body), {
    status,
    headers: {
      'content-type': 'application/json',
      'cache-control': 'no-store',
      'x-content-type-options': 'nosniff'
    }
  });

const HOUR = 3_600_000;
const DAY = 86_400_000;
const VERIFY_CACHE_MS = 5 * 60_000;
const NEAR_EXPIRY_MS = 15 * 60_000;
const PLAY_LOOKUP_MIN_INTERVAL_MS = 60_000;
const KEY_FETCH_COOLDOWN_MS = 60_000;
const MAX_REBINDS_PER_WINDOW = 3;
const REBIND_WINDOW_MS = 30 * DAY;
const MAX_SESSION_MINUTES = 720;
const REWARD_GRANT_MINUTES = 60;

class HttpError extends Error {
  constructor(status, message) {
    super(message);
    this.status = status;
  }
}

let keysCache = null;
let lastKeyFetchAttempt = 0;
let oauth = null;

async function playAccess(env) {
  if (oauth && oauth.exp > Date.now() + 60_000) return oauth.token;
  const sa = JSON.parse(env.GOOGLE_SERVICE_ACCOUNT_JSON);
  const r = await fetch('https://oauth2.googleapis.com/token', {
    method: 'POST',
    body: new URLSearchParams({
      grant_type: 'urn:ietf:params:oauth:grant-type:jwt-bearer',
      assertion: googleAssertion(sa)
    })
  });
  if (!r.ok) throw Error('Google OAuth failed');
  const j = await r.json();
  oauth = { token: j.access_token, exp: Date.now() + j.expires_in * 1000 };
  return oauth.token;
}

async function getPurchase(env, token) {
  if (typeof env.MOCK_GET_PURCHASE === 'function') {
    return env.MOCK_GET_PURCHASE(token);
  }
  const access = await playAccess(env);
  const base = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(env.PACKAGE_NAME)}/purchases/subscriptionsv2/tokens/${encodeURIComponent(token)}`;
  const r = await fetch(base, { headers: { Authorization: `Bearer ${access}` } });
  if (r.status === 404 || r.status === 410) return null;
  if (!r.ok) throw Error('Play lookup unavailable');
  return r.json();
}

async function acknowledge(env, token) {
  if (typeof env.MOCK_ACKNOWLEDGE === 'function') {
    return env.MOCK_ACKNOWLEDGE(token);
  }
  const access = await playAccess(env);
  const url = `https://androidpublisher.googleapis.com/androidpublisher/v3/applications/${encodeURIComponent(env.PACKAGE_NAME)}/purchases/subscriptions/${encodeURIComponent(env.PRODUCT_ID)}/tokens/${encodeURIComponent(token)}:acknowledge`;
  const r = await fetch(url, {
    method: 'POST',
    headers: { Authorization: `Bearer ${access}`, 'content-type': 'application/json' },
    body: '{}'
  });
  if (!r.ok) throw Error('Play acknowledgement unavailable');
}

async function checkRateLimit(env, key, maxHits, windowMs, now = Date.now()) {
  const row = await env.DB.prepare(
    `INSERT INTO rate_limits(k,count,window_start) VALUES(?,1,?)
     ON CONFLICT(k) DO UPDATE SET
       count = CASE WHEN ? - window_start >= ? THEN 1 ELSE count + 1 END,
       window_start = CASE WHEN ? - window_start >= ? THEN ? ELSE window_start END
     RETURNING count`
  )
    .bind(key, now, now, windowMs, now, windowMs, now)
    .first();
  return Boolean(row && row.count <= maxHits);
}

function ipKey(req, route) {
  const ip = req.headers.get('cf-connecting-ip') || req.headers.get('x-forwarded-for') || 'unknown';
  return `ip:${route}:${hash(ip)}`;
}

async function currentExpiry(env, id, now = Date.now(), allowExternalPlayRefresh = true) {
  const rows = await env.DB.prepare(
    'SELECT token, expiry, checked_at, status FROM purchases WHERE install_id=?'
  )
    .bind(id)
    .all();

  let maxExpiry = 0;
  let activeStatus = 'NONE';

  for (const row of rows.results) {
    const recentlyChecked = row.checked_at > 0 && now - row.checked_at < PLAY_LOOKUP_MIN_INTERVAL_MS;
    const cacheValid =
      row.checked_at > 0 &&
      ((row.expiry === 0 && now - row.checked_at < HOUR) ||
        (row.expiry - now > NEAR_EXPIRY_MS && now - row.checked_at < VERIFY_CACHE_MS));

    let exp = row.expiry || 0;
    let status = row.status || 'UNKNOWN';

    if (allowExternalPlayRefresh && !cacheValid && !recentlyChecked) {
      const p = await getPurchase(env, row.token);
      exp = p ? entitlement(p, env.PRODUCT_ID, now) : 0;
      status = p?.subscriptionState || (exp > now ? 'SUBSCRIPTION_STATE_ACTIVE' : 'EXPIRED');
      await env.DB.prepare(
        'UPDATE purchases SET expiry=?, checked_at=?, status=? WHERE token=? AND install_id=?'
      )
        .bind(exp, now, status, row.token, id)
        .run();
    }

    if (exp > maxExpiry) {
      maxExpiry = exp;
      activeStatus = status;
    }
  }
  return { expiry: maxExpiry, status: activeStatus };
}

async function state(env, id, cachedExpiry = null, cachedStatus = null, allowExternalPlayRefresh = true) {
  const row = await env.DB.prepare('SELECT credits FROM installs WHERE id=?').bind(id).first();
  const sub =
    cachedExpiry !== null
      ? { expiry: cachedExpiry, status: cachedStatus || 'NONE' }
      : await currentExpiry(env, id, Date.now(), allowExternalPlayRefresh);
  return {
    credits: row?.credits || 0,
    premiumUntil: sub.expiry,
    subscriptionStatus: sub.status
  };
}

async function body(req) {
  const declaredLen = Number(req.headers.get('content-length') || 0);
  if (Number.isFinite(declaredLen) && declaredLen > 12_000) {
    throw new HttpError(413, 'Payload too large');
  }
  const s = await req.text();
  if (new TextEncoder().encode(s).length > 12_000) {
    throw new HttpError(413, 'Payload too large');
  }
  let parsed;
  try {
    parsed = JSON.parse(s || '{}');
  } catch {
    throw new HttpError(400, 'Invalid JSON body');
  }
  if (!parsed || typeof parsed !== 'object' || Array.isArray(parsed)) {
    throw new HttpError(400, 'Invalid JSON body');
  }
  return parsed;
}

async function ssv(req, env) {
  const reqNow = Date.now();
  if (!(await checkRateLimit(env, ipKey(req, 'ssv'), 60, HOUR, reqNow))) {
    return json({ error: 'Too many requests' }, 429);
  }
  let signed, fields;
  try {
    signed = parseSignedQuery(req.url);
    fields = validateReward(signed, env.ADMOB_REWARDED_ID);
  } catch {
    return json({ error: 'Invalid reward' }, 400);
  }

  const now = Date.now();
  const missingKey = !keysCache || !keysCache.keys.some((k) => String(k.keyId) === signed.keyId);
  if (!keysCache || keysCache.until < now || (missingKey && now - lastKeyFetchAttempt > KEY_FETCH_COOLDOWN_MS)) {
    lastKeyFetchAttempt = now;
    const r = await fetch('https://www.gstatic.com/admob/reward/verifier-keys.json');
    if (!r.ok) return json({ error: 'Key service unavailable' }, 503);
    keysCache = { keys: (await r.json()).keys, until: now + 6 * HOUR };
  }

  const key = keysCache.keys.find((k) => String(k.keyId) === signed.keyId);
  if (!key || !checkSignature(signed, key.base64)) {
    return json({ error: 'Invalid signature' }, 403);
  }

  const claim = await env.DB.prepare('SELECT created FROM claims WHERE id=?').bind(fields.claim).first();
  if (!claim || now - claim.created > DAY) {
    return json({ error: 'Unknown or expired claim' }, 400);
  }

  await env.DB.prepare('INSERT OR IGNORE INTO rewards(tx,claim_id,created) VALUES(?,?,?)')
    .bind(fields.tx, fields.claim, now)
    .run();
  return json({ ok: true });
}

export default {
  async fetch(req, env) {
    try {
      const path = new URL(req.url).pathname;
      if (path === '/health' && req.method === 'GET') {
        return json({ ok: true, maxSessionMinutes: MAX_SESSION_MINUTES, rewardGrantMinutes: REWARD_GRANT_MINUTES });
      }
      if (path === '/ssv' && req.method === 'GET') return await ssv(req, env);

      const id = authId(req.headers.get('authorization'));
      if (!id) return json({ error: 'Unauthorized' }, 401);

      const routes = {
        '/state': 'GET',
        '/claim': 'POST',
        '/spend': 'POST',
        '/spend/status': 'POST',
        '/refund': 'POST',
        '/purchase': 'POST',
        '/delete': 'POST'
      };
      if (routes[path] !== req.method) return json({ error: 'Not found' }, 404);

      const now = Date.now();

      if (path === '/delete') {
        if (!(await checkRateLimit(env, ipKey(req, 'delete'), 10, HOUR, now))) {
          return json({ error: 'Too many requests' }, 429);
        }
        await env.DB.prepare('DELETE FROM installs WHERE id=?').bind(id).run();
        await env.DB.prepare(
          'DELETE FROM rate_limits WHERE k IN (?,?,?,?,?)'
        )
          .bind(`state:${id}`, `claim:${id}`, `spend:${id}`, `spend_status:${id}`, `refund:${id}`)
          .run();
        return json({ ok: true });
      }

      if (path === '/state') {
        if (!(await checkRateLimit(env, `state:${id}`, 120, HOUR, now))) {
          return json({ error: 'Too many requests' }, 429);
        }
        return json(await state(env, id));
      }

      if (path === '/claim') {
        if (
          !(await checkRateLimit(env, ipKey(req, 'claim'), 20, HOUR, now)) ||
          !(await checkRateLimit(env, `claim:${id}`, 12, HOUR, now))
        ) {
          return json({ error: 'Try later' }, 429);
        }
        await env.DB.prepare('INSERT OR IGNORE INTO installs(id,created) VALUES(?,?)').bind(id, now).run();
        const claim = randomId();
        await env.DB.prepare('INSERT INTO claims(id,install_id,created) VALUES(?,?,?)').bind(claim, id, now).run();
        return json({ claim });
      }

      if (path === '/spend') {
        if (!(await checkRateLimit(env, `spend:${id}`, 40, HOUR, now))) {
          return json({ error: 'Try later' }, 429);
        }
        const { minutes, requestId } = await body(req);
        if (
          !Number.isInteger(minutes) ||
          minutes < 1 ||
          minutes > MAX_SESSION_MINUTES ||
          typeof requestId !== 'string' ||
          !/^[-a-f0-9]{36}$/.test(requestId)
        ) {
          return json({ error: 'Invalid duration or request ID' }, 400);
        }
        await env.DB.prepare('INSERT OR IGNORE INTO installs(id,created) VALUES(?,?)').bind(id, now).run();
        let sub = { expiry: 0, status: 'NONE' };
        try {
          sub = await currentExpiry(env, id, now);
        } catch {
          // Do not let transient Google Play lookup outages block spending rewarded credits.
        }
        if (sub.expiry > now) {
          return json({ allowed: true, ...(await state(env, id, sub.expiry, sub.status)) });
        }
        await env.DB.prepare(
          'INSERT OR IGNORE INTO spends(id,install_id,minutes,created) SELECT ?,?,?,? WHERE (SELECT credits FROM installs WHERE id=?)>=?'
        )
          .bind(requestId, id, minutes, now, id, minutes)
          .run();
        const receipt = await env.DB.prepare('SELECT minutes FROM spends WHERE id=? AND install_id=?')
          .bind(requestId, id)
          .first();
        if (receipt && receipt.minutes !== minutes) {
          return json({ error: 'Request ID already used with different duration' }, 409);
        }
        return json({
          allowed: receipt?.minutes === minutes,
          ...(await state(env, id, 0, sub.status))
        });
      }

      if (path === '/spend/status') {
        if (
          !(await checkRateLimit(env, ipKey(req, 'spend_status'), 60, HOUR, now)) ||
          !(await checkRateLimit(env, `spend_status:${id}`, 30, HOUR, now))
        ) {
          return json({ error: 'Too many status requests' }, 429);
        }
        const { requestId } = await body(req);
        if (typeof requestId !== 'string' || !/^[-a-f0-9]{36}$/.test(requestId)) {
          return json({ error: 'Invalid request ID' }, 400);
        }
        const spend = await env.DB.prepare('SELECT minutes, created FROM spends WHERE id=? AND install_id=?')
          .bind(requestId, id)
          .first();
        const refund = await env.DB.prepare('SELECT minutes FROM refunds WHERE spend_id=? AND install_id=?')
          .bind(requestId, id)
          .first();
        return json({
          debited: Boolean(spend),
          minutes: spend?.minutes || 0,
          refunded: Boolean(refund),
          ...(await state(env, id, null, null, false))
        });
      }

      if (path === '/refund') {
        if (!(await checkRateLimit(env, `refund:${id}`, 6, DAY, now))) {
          return json({ error: 'Refund limit reached; contact support' }, 429);
        }
        const { requestId } = await body(req);
        if (typeof requestId !== 'string' || !/^[-a-f0-9]{36}$/.test(requestId)) {
          return json({ error: 'Invalid request ID' }, 400);
        }
        const spend = await env.DB.prepare('SELECT minutes, created FROM spends WHERE id=? AND install_id=?')
          .bind(requestId, id)
          .first();
        if (!spend) return json({ error: 'Spend record not found' }, 404);
        if (now - spend.created > DAY) return json({ error: 'Refund window expired' }, 409);
        await env.DB.prepare('INSERT OR IGNORE INTO refunds(install_id,spend_id,minutes,created) VALUES(?,?,?,?)')
          .bind(id, requestId, spend.minutes, now)
          .run();
        return json({ refunded: true, minutes: spend.minutes, ...(await state(env, id)) });
      }

      if (path === '/purchase') {
        if (!(await checkRateLimit(env, ipKey(req, 'purchase'), 20, HOUR, now))) {
          return json({ error: 'Too many requests' }, 429);
        }
        const { purchaseToken, restore } = await body(req);
        if (typeof purchaseToken !== 'string' || purchaseToken.length < 10 || purchaseToken.length > 4096) {
          return json({ error: 'Invalid token' }, 400);
        }
        await env.DB.prepare('INSERT OR IGNORE INTO installs(id,created) VALUES(?,?)').bind(id, now).run();

        const p = await getPurchase(env, purchaseToken);
        if (!p || !p.lineItems?.some((i) => i.productId === env.PRODUCT_ID)) {
          return json({ error: 'Purchase product mismatch' }, 403);
        }
        const exp = entitlement(p, env.PRODUCT_ID, now);
        const status = p.subscriptionState || 'UNKNOWN';
        if (exp <= now) {
          return json({ error: 'No active entitlement' }, 409);
        }

        const linkedAccount = p.externalAccountIdentifiers?.obfuscatedExternalAccountId;
        const existing = await env.DB.prepare(
          'SELECT install_id, rebind_count, last_rebind_at FROM purchases WHERE token=?'
        )
          .bind(purchaseToken)
          .first();

        if ((!existing && (linkedAccount === id || !linkedAccount)) || existing?.install_id === id) {
          await env.DB.prepare(
            'INSERT INTO purchases(token,install_id,expiry,checked_at,status) VALUES(?,?,?,?,?) ON CONFLICT(token) DO UPDATE SET expiry=excluded.expiry, checked_at=excluded.checked_at, status=excluded.status WHERE purchases.install_id=excluded.install_id'
          )
            .bind(purchaseToken, id, exp, now, status)
            .run();
        } else if (restore === true) {
          // Atomic ownership transfer for reinstall/new-device recovery enforcing REBIND_WINDOW_MS in SQL.
          const upRes = await env.DB.prepare(
            `INSERT INTO purchases(token,install_id,expiry,checked_at,status,rebind_count,last_rebind_at) VALUES(?,?,?,?,?,1,?)
             ON CONFLICT(token) DO UPDATE SET
               install_id = excluded.install_id,
               expiry = excluded.expiry,
               checked_at = excluded.checked_at,
               status = excluded.status,
               rebind_count = CASE WHEN ? - purchases.last_rebind_at >= ? THEN 1 ELSE purchases.rebind_count + 1 END,
               last_rebind_at = ?
             WHERE purchases.install_id = excluded.install_id
                OR ? - purchases.last_rebind_at >= ?
                OR purchases.rebind_count < ?`
          )
            .bind(
              purchaseToken,
              id,
              exp,
              now,
              status,
              now,
              now,
              REBIND_WINDOW_MS,
              now,
              now,
              REBIND_WINDOW_MS,
              MAX_REBINDS_PER_WINDOW
            )
            .run();
          if ((upRes?.meta?.changes || 0) === 0) {
            return json({ error: 'Restore transfer limit reached; contact support' }, 429);
          }
        } else {
          return json({ error: 'Purchase not linked to this installation; use Restore purchases' }, 403);
        }

        const owner = await env.DB.prepare('SELECT install_id FROM purchases WHERE token=?')
          .bind(purchaseToken)
          .first();
        if (owner?.install_id !== id) {
          return json({ error: 'Purchase ownership conflict' }, 409);
        }

        if (p.acknowledgementState === 'ACKNOWLEDGEMENT_STATE_PENDING') {
          await acknowledge(env, purchaseToken);
        }
        return json(await state(env, id, exp, status));
      }

      return json({ error: 'Not found' }, 404);
    } catch (err) {
      if (err instanceof HttpError) {
        return json({ error: err.message }, err.status);
      }
      return json({ error: 'Request failed; retry or contact support' }, 503);
    }
  }
};
