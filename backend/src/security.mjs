import {
  createHash,
  createPrivateKey,
  createSign,
  createPublicKey,
  verify,
  randomBytes
} from 'node:crypto';

export const hash = (s) => createHash('sha256').update(s).digest('hex');
export const randomId = () => randomBytes(24).toString('hex');

export function authId(header) {
  const m = /^Bearer ([a-f0-9]{64})$/.exec(header || '');
  return m ? hash(m[1]) : null;
}

export function parseSignedQuery(url) {
  const raw = new URL(url).search.slice(1);
  const match = /^(.+)&signature=([^&]+)&key_id=(\d+)$/.exec(raw);
  if (!match) throw Error('Invalid signature fields');
  const pairs = new URLSearchParams(match[1]);
  const seen = new Set();
  for (const [key] of pairs) {
    if (seen.has(key) || key === 'signature' || key === 'key_id') {
      throw Error('Duplicate field');
    }
    seen.add(key);
  }
  let decodedData = match[1];
  try {
    decodedData = decodeURIComponent(match[1]);
  } catch {
    decodedData = match[1];
  }
  let sig = match[2];
  try {
    sig = decodeURIComponent(match[2]);
  } catch {
    sig = match[2];
  }
  return {
    rawData: match[1],
    data: decodedData,
    signature: sig,
    keyId: match[3],
    pairs
  };
}

export function checkSignature(s, keyBase64) {
  const pubKey = createPublicKey({
    key: Buffer.from(keyBase64, 'base64'),
    format: 'der',
    type: 'spki'
  });
  const sigBytes = Buffer.from(s.signature, 'base64url');
  if (verify('sha256', Buffer.from(s.rawData), pubKey, sigBytes)) {
    return true;
  }
  if (s.data !== s.rawData) {
    return verify('sha256', Buffer.from(s.data), pubKey, sigBytes);
  }
  return false;
}

export function validateReward(s, unit) {
  const p = s.pairs;
  const tx = p.get('transaction_id');
  const claim = p.get('custom_data');
  const ad = p.get('ad_unit');
  if (
    !unit ||
    unit.startsWith('REPLACE') ||
    !ad ||
    !(ad === unit || ad === unit.split('/').at(-1)) ||
    !tx ||
    !/^[a-zA-Z0-9_-]{8,200}$/.test(tx) ||
    !claim ||
    !/^[a-f0-9]{48}$/.test(claim) ||
    p.get('reward_amount') !== '60' ||
    p.get('reward_item') !== 'focus_minutes'
  ) {
    throw Error('Invalid reward');
  }
  return { tx, claim };
}

export function entitlement(p, product, now = Date.now()) {
  const allowed = new Set([
    'SUBSCRIPTION_STATE_ACTIVE',
    'SUBSCRIPTION_STATE_IN_GRACE_PERIOD',
    'SUBSCRIPTION_STATE_CANCELED'
  ]);
  if (!allowed.has(p.subscriptionState)) return 0;
  return Math.max(
    0,
    ...(p.lineItems || [])
      .filter((i) => i.productId === product)
      .map((i) => Date.parse(i.expiryTime) || 0)
      .filter((t) => t > now)
  );
}

export function googleAssertion(sa, now = Math.floor(Date.now() / 1000)) {
  const b = (o) => Buffer.from(JSON.stringify(o)).toString('base64url');
  const unsigned =
    b({ alg: 'RS256', typ: 'JWT' }) +
    '.' +
    b({
      iss: sa.client_email,
      scope: 'https://www.googleapis.com/auth/androidpublisher',
      aud: 'https://oauth2.googleapis.com/token',
      iat: now,
      exp: now + 3600
    });
  return (
    unsigned +
    '.' +
    createSign('RSA-SHA256').update(unsigned).sign(createPrivateKey(sa.private_key)).toString('base64url')
  );
}
