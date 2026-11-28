import test from 'node:test';
import assert from 'node:assert/strict';
import { generateKeyPairSync, sign } from 'node:crypto';
import {
  authId,
  hash,
  parseSignedQuery,
  checkSignature,
  validateReward,
  entitlement,
  randomId
} from '../src/security.mjs';

test('auth token exact format', () => {
  assert.equal(authId('Bearer ' + 'a'.repeat(64)), hash('a'.repeat(64)));
  assert.equal(authId('Bearer short'), null);
});

test('signed reward verified for raw and encoded query strings, tampering rejected', () => {
  const { privateKey, publicKey } = generateKeyPairSync('ec', { namedCurve: 'prime256v1' });
  const key = publicKey.export({ type: 'spki', format: 'der' }).toString('base64');

  const q =
    'ad_unit=123&reward_amount=60&reward_item=focus_minutes&transaction_id=abcdef123456&custom_data=' +
    randomId();
  const sig = sign('sha256', Buffer.from(q), privateKey).toString('base64url');
  const u = 'https://example.test/ssv?' + q + '&signature=' + sig + '&key_id=1';

  assert.equal(checkSignature(parseSignedQuery(u), key), true);
  assert.equal(checkSignature(parseSignedQuery(u.replace('amount=60', 'amount=90')), key), false);
  assert.equal(validateReward(parseSignedQuery(u), 'ca-app-pub-abc/123').tx, 'abcdef123456');
  assert.throws(() => validateReward(parseSignedQuery(u), 'other'));
  assert.throws(() => parseSignedQuery(u.replace('ad_unit=123', 'ad_unit=123&ad_unit=123')));

  // Verify raw percent-encoded SSV payload per Google AdMob spec
  const encodedQ =
    'ad_unit=ca-app-pub-1%2F123&reward_amount=60&reward_item=focus_minutes&transaction_id=tx_98765432&custom_data=' +
    randomId();
  const encodedSig = sign('sha256', Buffer.from(encodedQ), privateKey).toString('base64url');
  const encodedUrl = 'https://example.test/ssv?' + encodedQ + '&signature=' + encodedSig + '&key_id=1';
  assert.equal(checkSignature(parseSignedQuery(encodedUrl), key), true);
  assert.equal(validateReward(parseSignedQuery(encodedUrl), 'ca-app-pub-1/123').tx, 'tx_98765432');
});

test('subscription status and expiry', () => {
  const p = {
    subscriptionState: 'SUBSCRIPTION_STATE_ACTIVE',
    lineItems: [{ productId: 'monthly', expiryTime: '2030-01-01T00:00:00Z' }]
  };
  assert.ok(entitlement(p, 'monthly', 0) > 0);
  assert.equal(entitlement(p, 'wrong', 0), 0);
  assert.equal(entitlement({ ...p, subscriptionState: 'SUBSCRIPTION_STATE_ON_HOLD' }, 'monthly', 0), 0);
  assert.equal(entitlement(p, 'monthly', Date.parse('2031-01-01')), 0);
  assert.ok(entitlement({ ...p, subscriptionState: 'SUBSCRIPTION_STATE_CANCELED' }, 'monthly', 0) > 0);
});

