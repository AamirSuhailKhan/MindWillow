package com.stillfocus.app

import android.content.Context
import android.content.SharedPreferences
import android.os.Build
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import java.security.MessageDigest
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec

sealed interface PinVerifyResult {
    data object Success : PinVerifyResult
    data class Wrong(val attemptsRemaining: Int) : PinVerifyResult
    data class LockedOut(val remainingSeconds: Long) : PinVerifyResult
    data object NotConfigured : PinVerifyResult
}

/**
 * Protects sensitive local credentials at rest using Android Keystore AES-256-GCM:
 * - Installation bearer token (64-hex)
 * - Parent caregiver PIN hash + salt (PBKDF2WithHmacSHA256) with rate-limited lockout
 * - Offline Parent PIN recovery code hash
 */
class SecureVault(context: Context, private val legacyPrefs: SharedPreferences) {
    private val appContext = context.applicationContext
    private val vaultPrefs: SharedPreferences =
        appContext.getSharedPreferences("stillfocus_vault", Context.MODE_PRIVATE)

    @Synchronized
    fun getOrCreateToken(): String {
        val existing = readEncryptedString(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN)
        if (existing != null && HEX_64.matches(existing)) {
            return existing
        }
        val legacy = legacyPrefs.getString("install_token", null)
        if (legacy != null && HEX_64.matches(legacy)) {
            saveEncryptedString(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN, legacy)
            legacyPrefs.edit { remove("install_token") }
            return legacy
        }
        val fresh = ByteArray(32).also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        saveEncryptedString(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN, fresh)
        return fresh
    }

    @Synchronized
    fun replaceToken(hex64: String): Boolean {
        val normalized = hex64.trim().lowercase().replace("-", "").replace(" ", "")
        if (!HEX_64.matches(normalized)) return false
        saveEncryptedString(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN, normalized)
        legacyPrefs.edit { remove("install_token") }
        return true
    }

    @Synchronized
    fun hasParentPin(): Boolean =
        !readEncryptedString(KEY_ENC_PIN_HASH, KEY_FALLBACK_PIN_HASH).isNullOrBlank()

    /**
     * Configures or updates the 4–8 digit local caregiver PIN and returns a fresh one-time
     * backup recovery code for safe offline PIN reset.
     */
    @Synchronized
    fun setParentPin(pin: String): String? {
        val clean = pin.trim()
        if (!PIN_REGEX.matches(clean)) return null
        val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val hash = pbkdf2(clean.toCharArray(), salt)
        val saltB64 = Base64.encodeToString(salt, Base64.NO_WRAP)
        val hashB64 = Base64.encodeToString(hash, Base64.NO_WRAP)

        val recoveryCode = generateParentRecoveryCode()
        val recoverySalt = ByteArray(16).also { SecureRandom().nextBytes(it) }
        val recoveryHash = pbkdf2(normalizeRecovery(recoveryCode).toCharArray(), recoverySalt)
        val recSaltB64 = Base64.encodeToString(recoverySalt, Base64.NO_WRAP)
        val recHashB64 = Base64.encodeToString(recoveryHash, Base64.NO_WRAP)

        saveEncryptedString(KEY_ENC_PIN_HASH, KEY_FALLBACK_PIN_HASH, "$saltB64:$hashB64")
        saveEncryptedString(KEY_ENC_PIN_REC, KEY_FALLBACK_PIN_REC, "$recSaltB64:$recHashB64")
        vaultPrefs.edit {
            putInt(KEY_PIN_FAILS, 0)
            putLong(KEY_PIN_LOCK_UNTIL, 0L)
        }
        return recoveryCode
    }

    @Synchronized
    fun currentPinLockoutRemainingSeconds(nowWallMs: Long = System.currentTimeMillis()): Long {
        val until = vaultPrefs.getLong(KEY_PIN_LOCK_UNTIL, 0L)
        if (until <= nowWallMs) return 0L
        // Clamp against far-future clock jumps (> 35 minutes)
        val diff = (until - nowWallMs).coerceAtMost(35 * 60_000L)
        return (diff + 999L) / 1000L
    }

    @Synchronized
    fun verifyParentPin(pin: String, nowWallMs: Long = System.currentTimeMillis()): PinVerifyResult {
        val stored = readEncryptedString(KEY_ENC_PIN_HASH, KEY_FALLBACK_PIN_HASH)
            ?: return PinVerifyResult.NotConfigured
        val lockedSecs = currentPinLockoutRemainingSeconds(nowWallMs)
        if (lockedSecs > 0L) {
            return PinVerifyResult.LockedOut(lockedSecs)
        }
        val clean = pin.trim()
        if (verifySaltedHash(clean, stored)) {
            vaultPrefs.edit {
                putInt(KEY_PIN_FAILS, 0)
                putLong(KEY_PIN_LOCK_UNTIL, 0L)
            }
            return PinVerifyResult.Success
        }
        return recordPinFailure(nowWallMs)
    }

    @Synchronized
    fun resetPinWithRecovery(
        recoveryInput: String,
        newPin: String,
        nowWallMs: Long = System.currentTimeMillis()
    ): Pair<PinVerifyResult, String?> {
        val storedRec = readEncryptedString(KEY_ENC_PIN_REC, KEY_FALLBACK_PIN_REC)
            ?: return PinVerifyResult.NotConfigured to null
        val lockedSecs = currentPinLockoutRemainingSeconds(nowWallMs)
        if (lockedSecs > 0L) {
            return PinVerifyResult.LockedOut(lockedSecs) to null
        }
        val normalizedInput = normalizeRecovery(recoveryInput)
        if (!verifySaltedHash(normalizedInput, storedRec)) {
            return recordPinFailure(nowWallMs) to null
        }
        val newRec = setParentPin(newPin) ?: return PinVerifyResult.Wrong(1) to null
        return PinVerifyResult.Success to newRec
    }

    @Synchronized
    fun clearParentPin() {
        vaultPrefs.edit {
            remove(KEY_ENC_PIN_HASH)
            remove(KEY_FALLBACK_PIN_HASH)
            remove(KEY_ENC_PIN_REC)
            remove(KEY_FALLBACK_PIN_REC)
            putInt(KEY_PIN_FAILS, 0)
            putLong(KEY_PIN_LOCK_UNTIL, 0L)
        }
    }

    @Synchronized
    fun clear() {
        vaultPrefs.edit { clear() }
        legacyPrefs.edit { remove("install_token") }
    }

    private fun recordPinFailure(nowWallMs: Long): PinVerifyResult {
        val fails = vaultPrefs.getInt(KEY_PIN_FAILS, 0) + 1
        val lockMs = when {
            fails >= 9 -> 10 * 60_000L
            fails >= 7 -> 2 * 60_000L
            fails >= 5 -> 30_000L
            else -> 0L
        }
        vaultPrefs.edit {
            putInt(KEY_PIN_FAILS, fails)
            putLong(KEY_PIN_LOCK_UNTIL, if (lockMs > 0L) nowWallMs + lockMs else 0L)
        }
        return if (lockMs > 0L) {
            PinVerifyResult.LockedOut(lockMs / 1000L)
        } else {
            PinVerifyResult.Wrong((5 - fails).coerceAtLeast(1))
        }
    }

    private fun verifySaltedHash(secret: String, stored: String): Boolean {
        val parts = stored.split(':')
        if (parts.size != 2) return false
        val salt = runCatching { Base64.decode(parts[0], Base64.NO_WRAP) }.getOrNull() ?: return false
        val expected = runCatching { Base64.decode(parts[1], Base64.NO_WRAP) }.getOrNull() ?: return false
        val actual = pbkdf2(secret.toCharArray(), salt)
        return MessageDigest.isEqual(expected, actual)
    }

    private fun pbkdf2(chars: CharArray, salt: ByteArray): ByteArray {
        val spec = PBEKeySpec(chars, salt, 65_536, 256)
        return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
    }

    private fun generateParentRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        val raw = (1..16).map { alphabet[rnd.nextInt(alphabet.length)] }.joinToString("")
        return raw.chunked(4).joinToString("-")
    }

    private fun normalizeRecovery(raw: String): String =
        raw.trim().uppercase().replace("-", "").replace(" ", "")

    private fun saveEncryptedString(encKey: String, fallbackKey: String, value: String) {
        val encrypted = encrypt(value.toByteArray(Charsets.UTF_8))
        if (encrypted != null) {
            vaultPrefs.edit {
                putString(encKey, encrypted)
                remove(fallbackKey)
            }
        } else {
            vaultPrefs.edit { putString(fallbackKey, value) }
        }
    }

    private fun readEncryptedString(encKey: String, fallbackKey: String): String? {
        val encoded = vaultPrefs.getString(encKey, null)
        if (encoded != null) {
            val plain = decrypt(encoded)
            if (plain != null) return String(plain, Charsets.UTF_8)
        }
        return vaultPrefs.getString(fallbackKey, null)
    }

    private fun getOrCreateKey(): SecretKey? = runCatching {
        val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (ks.getKey(KEY_ALIAS, null) as? SecretKey) ?: run {
            val generator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
            val spec = KeyGenParameterSpec.Builder(
                KEY_ALIAS,
                KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
            )
                .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
                .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
                .setKeySize(256)
                .build()
            generator.init(spec)
            generator.generateKey()
        }
    }.getOrNull()

    private fun encrypt(plain: ByteArray): String? = runCatching {
        val key = getOrCreateKey() ?: return null
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, key)
        val iv = cipher.iv
        val ciphertext = cipher.doFinal(plain)
        val combined = ByteArray(1 + iv.size + ciphertext.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(ciphertext, 0, combined, 1 + iv.size, ciphertext.size)
        Base64.encodeToString(combined, Base64.NO_WRAP)
    }.getOrNull()

    private fun decrypt(encoded: String): ByteArray? = runCatching {
        val key = getOrCreateKey() ?: return null
        val combined = Base64.decode(encoded, Base64.NO_WRAP)
        val ivLen = combined[0].toInt() and 0xFF
        if (ivLen < 12 || combined.size <= 1 + ivLen) return null
        val iv = combined.copyOfRange(1, 1 + ivLen)
        val ciphertext = combined.copyOfRange(1 + ivLen, combined.size)
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.DECRYPT_MODE, key, GCMParameterSpec(128, iv))
        cipher.doFinal(ciphertext)
    }.getOrNull()

    companion object {
        private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
        private const val KEY_ALIAS = "stillfocus_vault_aes"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val KEY_ENC_TOKEN = "enc_token_v1"
        private const val KEY_FALLBACK_TOKEN = "fallback_token_v1"
        private const val KEY_ENC_PIN_HASH = "enc_parent_pin_hash_v1"
        private const val KEY_FALLBACK_PIN_HASH = "fallback_parent_pin_hash_v1"
        private const val KEY_ENC_PIN_REC = "enc_parent_pin_rec_v1"
        private const val KEY_FALLBACK_PIN_REC = "fallback_parent_pin_rec_v1"
        private const val KEY_PIN_FAILS = "parent_pin_fails"
        private const val KEY_PIN_LOCK_UNTIL = "parent_pin_lock_until"
        private val HEX_64 = Regex("^[a-f0-9]{64}$")
        private val PIN_REGEX = Regex("^[0-9]{4,8}$")
    }
}
