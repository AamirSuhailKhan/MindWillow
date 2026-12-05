package com.stillfocus.app

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import com.stillfocus.core.KeystoreMutationGuard
import com.stillfocus.core.PinLockoutPolicy
import com.stillfocus.core.PinLockoutState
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
    data object VaultError : PinVerifyResult
}

enum class VaultHealthState {
    HEALTHY,
    KEYSTORE_UNAVAILABLE
}

/**
 * Protects sensitive local credentials at rest using Android Keystore AES-256-GCM:
 * - Installation bearer token (64-hex)
 * - Parent caregiver PIN hash + salt (PBKDF2WithHmacSHA256) with rate-limited lockout
 * - Offline Parent PIN recovery code hash
 * - Cached subscription entitlement timestamp (encrypted)
 *
 * Refuses to downgrade newly saved secrets to plaintext storage if Keystore is unavailable.
 */
class SecureVault(context: Context, private val legacyPrefs: SharedPreferences) {
    private val appContext = context.applicationContext
    private val vaultPrefs: SharedPreferences =
        appContext.getSharedPreferences("stillfocus_vault", Context.MODE_PRIVATE)

    @Volatile
    var healthState: VaultHealthState = VaultHealthState.HEALTHY
        private set

    @Synchronized
    fun isHealthy(): Boolean = getOrCreateKey() != null && healthState == VaultHealthState.HEALTHY

    @Synchronized
    fun getOrCreateToken(): String {
        val existing = readEncryptedOrMigrateLegacy(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN)
        if (existing != null && HEX_64.matches(existing)) {
            return existing
        }
        // Preserve ciphertext instead of destroying a recoverable key when Keystore is temporarily locked/unavailable.
        if (vaultPrefs.contains(KEY_ENC_TOKEN) && healthState == VaultHealthState.KEYSTORE_UNAVAILABLE) {
            return ""
        }
        val legacy = legacyPrefs.getString("install_token", null)
        if (legacy != null && HEX_64.matches(legacy)) {
            if (saveEncryptedString(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN, legacy)) {
                legacyPrefs.edit { remove("install_token") }
                return legacy
            }
            return ""
        }
        val fresh = ByteArray(32).also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        return if (saveEncryptedString(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN, fresh)) fresh else ""
    }

    @Synchronized
    fun replaceToken(hex64: String): Boolean {
        val normalized = hex64.trim().lowercase().replace("-", "").replace(" ", "")
        if (!HEX_64.matches(normalized)) return false
        if (!saveEncryptedString(KEY_ENC_TOKEN, KEY_FALLBACK_TOKEN, normalized)) return false
        legacyPrefs.edit { remove("install_token") }
        return true
    }

    @Synchronized
    fun saveCachedSubscriptionUntil(untilMs: Long) {
        if (untilMs <= 0L) {
            vaultPrefs.edit { remove(KEY_ENC_SUB_UNTIL) }
        } else {
            saveEncryptedString(KEY_ENC_SUB_UNTIL, "", untilMs.toString())
        }
    }

    @Synchronized
    fun readCachedSubscriptionUntil(): Long =
        readEncryptedOrMigrateLegacy(KEY_ENC_SUB_UNTIL, "")?.toLongOrNull() ?: 0L

    @Synchronized
    fun hasParentPin(): Boolean =
        !readEncryptedOrMigrateLegacy(KEY_ENC_PIN_HASH, KEY_FALLBACK_PIN_HASH).isNullOrBlank()

    /**
     * Configures or updates the 4–8 digit local caregiver PIN and returns a fresh one-time
     * backup recovery code for safe offline PIN reset. Returns null on invalid PIN or Keystore failure.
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

        val encPin = encryptWithRecovery("$saltB64:$hashB64", KEY_ENC_PIN_HASH)
        val encRec = encryptWithRecovery("$recSaltB64:$recHashB64", KEY_ENC_PIN_REC)
        if (encPin == null || encRec == null) {
            healthState = VaultHealthState.KEYSTORE_UNAVAILABLE
            return null
        }
        healthState = VaultHealthState.HEALTHY
        val committed = vaultPrefs.edit()
            .putString(KEY_ENC_PIN_HASH, encPin)
            .remove(KEY_FALLBACK_PIN_HASH)
            .putString(KEY_ENC_PIN_REC, encRec)
            .remove(KEY_FALLBACK_PIN_REC)
            .commit()
        if (!committed) return null
        clearPinLockoutPrefs()
        return recoveryCode
    }

    @Synchronized
    fun currentPinLockoutRemainingSeconds(nowWallMs: Long = System.currentTimeMillis()): Long {
        val state = PinLockoutState(
            fails = vaultPrefs.getInt(KEY_PIN_FAILS, 0),
            issuedWallMs = vaultPrefs.getLong(KEY_PIN_LOCK_ISSUED_WALL, 0L),
            lockUntilWallMs = vaultPrefs.getLong(KEY_PIN_LOCK_UNTIL, 0L),
            lockUntilElapsedMs = vaultPrefs.getLong(KEY_PIN_LOCK_UNTIL_ELAPSED, 0L),
            lockBootCount = vaultPrefs.getInt(KEY_PIN_LOCK_BOOT, -1),
            lockDurationMs = vaultPrefs.getLong(KEY_PIN_LOCK_DUR, 0L)
        )
        val eval = PinLockoutPolicy.evaluateRemaining(
            state = state,
            nowWallMs = nowWallMs,
            nowElapsedMs = SystemClock.elapsedRealtime(),
            currentBootCount = bootCount(appContext)
        )
        eval.updatedState?.let { saveLockoutState(it) }
        return eval.remainingSeconds
    }

    @Synchronized
    fun canAttemptBiometric(nowWallMs: Long = System.currentTimeMillis()): Boolean =
        currentPinLockoutRemainingSeconds(nowWallMs) == 0L

    @Synchronized
    fun verifyParentPin(pin: String, nowWallMs: Long = System.currentTimeMillis()): PinVerifyResult {
        val lockedSecs = currentPinLockoutRemainingSeconds(nowWallMs)
        if (lockedSecs > 0L) {
            return PinVerifyResult.LockedOut(lockedSecs)
        }
        val stored = readEncryptedOrMigrateLegacy(KEY_ENC_PIN_HASH, KEY_FALLBACK_PIN_HASH)
            ?: return if (healthState == VaultHealthState.KEYSTORE_UNAVAILABLE) {
                PinVerifyResult.VaultError
            } else {
                PinVerifyResult.NotConfigured
            }
        val clean = pin.trim()
        if (verifySaltedHash(clean, stored)) {
            clearPinLockoutPrefs()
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
        val lockedSecs = currentPinLockoutRemainingSeconds(nowWallMs)
        if (lockedSecs > 0L) {
            return PinVerifyResult.LockedOut(lockedSecs) to null
        }
        val storedRec = readEncryptedOrMigrateLegacy(KEY_ENC_PIN_REC, KEY_FALLBACK_PIN_REC)
            ?: return (if (healthState == VaultHealthState.KEYSTORE_UNAVAILABLE) {
                PinVerifyResult.VaultError
            } else {
                PinVerifyResult.NotConfigured
            }) to null
        val normalizedInput = normalizeRecovery(recoveryInput)
        if (!verifySaltedHash(normalizedInput, storedRec)) {
            return recordPinFailure(nowWallMs) to null
        }
        val newRec = setParentPin(newPin)
            ?: return (if (healthState == VaultHealthState.KEYSTORE_UNAVAILABLE) PinVerifyResult.VaultError else PinVerifyResult.Wrong(1)) to null
        return PinVerifyResult.Success to newRec
    }

    @Synchronized
    fun clearParentPin() {
        vaultPrefs.edit {
            remove(KEY_ENC_PIN_HASH)
            remove(KEY_FALLBACK_PIN_HASH)
            remove(KEY_ENC_PIN_REC)
            remove(KEY_FALLBACK_PIN_REC)
        }
        clearPinLockoutPrefs()
    }

    @Synchronized
    fun savePendingRemoteDeleteToken(hex64: String): Boolean {
        val normalized = hex64.trim().lowercase().replace("-", "").replace(" ", "")
        if (!HEX_64.matches(normalized)) return false
        return saveEncryptedString(KEY_ENC_PENDING_DELETE, "", normalized)
    }

    @Synchronized
    fun readPendingRemoteDeleteToken(): String? =
        readEncryptedOrMigrateLegacy(KEY_ENC_PENDING_DELETE, "")?.takeIf { HEX_64.matches(it) }

    @Synchronized
    fun clearPendingRemoteDeleteToken() {
        vaultPrefs.edit { remove(KEY_ENC_PENDING_DELETE) }
    }

    @Synchronized
    fun clear() {
        vaultPrefs.edit { clear() }
        legacyPrefs.edit { remove("install_token") }
    }

    private fun clearPinLockoutPrefs() {
        vaultPrefs.edit {
            putInt(KEY_PIN_FAILS, 0)
            putLong(KEY_PIN_LOCK_ISSUED_WALL, 0L)
            putLong(KEY_PIN_LOCK_UNTIL, 0L)
            putLong(KEY_PIN_LOCK_UNTIL_ELAPSED, 0L)
            putInt(KEY_PIN_LOCK_BOOT, -1)
            putLong(KEY_PIN_LOCK_DUR, 0L)
        }
    }

    private fun saveLockoutState(state: PinLockoutState) {
        vaultPrefs.edit {
            putInt(KEY_PIN_FAILS, state.fails)
            putLong(KEY_PIN_LOCK_ISSUED_WALL, state.issuedWallMs)
            putLong(KEY_PIN_LOCK_UNTIL, state.lockUntilWallMs)
            putLong(KEY_PIN_LOCK_UNTIL_ELAPSED, state.lockUntilElapsedMs)
            putInt(KEY_PIN_LOCK_BOOT, state.lockBootCount)
            putLong(KEY_PIN_LOCK_DUR, state.lockDurationMs)
        }
    }

    private fun recordPinFailure(nowWallMs: Long): PinVerifyResult {
        val next = PinLockoutPolicy.onFailure(
            currentFails = vaultPrefs.getInt(KEY_PIN_FAILS, 0),
            nowWallMs = nowWallMs,
            nowElapsedMs = SystemClock.elapsedRealtime(),
            currentBootCount = bootCount(appContext)
        )
        saveLockoutState(next)
        return if (next.lockDurationMs > 0L) {
            PinVerifyResult.LockedOut(next.lockDurationMs / 1000L)
        } else {
            PinVerifyResult.Wrong((5 - next.fails).coerceAtLeast(1))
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
        return try {
            SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).encoded
        } finally {
            spec.clearPassword()
            chars.fill('\u0000')
        }
    }

    private fun generateParentRecoveryCode(): String {
        val alphabet = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
        val rnd = SecureRandom()
        val raw = (1..16).map { alphabet[rnd.nextInt(alphabet.length)] }.joinToString("")
        return raw.chunked(4).joinToString("-")
    }

    private fun normalizeRecovery(raw: String): String =
        raw.trim().uppercase().replace("-", "").replace(" ", "")

    private fun storedEncryptedKeys(): Set<String> = buildSet {
        listOf(KEY_ENC_TOKEN, KEY_ENC_PIN_HASH, KEY_ENC_PIN_REC, KEY_ENC_SUB_UNTIL, KEY_ENC_PENDING_DELETE)
            .forEach { k -> if (vaultPrefs.contains(k)) add(k) }
    }

    /**
     * Encrypts and persists with Android Keystore AES-256-GCM. Never falls back to plaintext
     * storage for newly saved credentials and never deletes a shared Keystore alias if other
     * encrypted secrets are still stored.
     */
    private fun encryptWithRecovery(value: String, encKeyForGuard: String): String? {
        var encrypted = encrypt(value.toByteArray(Charsets.UTF_8))
        if (encrypted == null && KeystoreMutationGuard.canDeleteAndRegenerateAlias(storedEncryptedKeys(), encKeyForGuard)) {
            deleteCorruptKey()
            encrypted = encrypt(value.toByteArray(Charsets.UTF_8))
        }
        return encrypted
    }

    private fun saveEncryptedString(encKey: String, legacyFallbackKey: String, value: String): Boolean {
        val encrypted = encryptWithRecovery(value, encKey)
        return if (encrypted != null) {
            healthState = VaultHealthState.HEALTHY
            vaultPrefs.edit {
                putString(encKey, encrypted)
                if (legacyFallbackKey.isNotEmpty()) remove(legacyFallbackKey)
            }
            true
        } else {
            healthState = VaultHealthState.KEYSTORE_UNAVAILABLE
            false
        }
    }

    /**
     * Reads Keystore-encrypted secret, or performs a one-time migration of a legacy pre-V2.1
     * fallback value into Keystore and deletes the legacy entry.
     */
    private fun readEncryptedOrMigrateLegacy(encKey: String, legacyFallbackKey: String): String? {
        val encoded = vaultPrefs.getString(encKey, null)
        if (encoded != null) {
            val plain = decrypt(encoded)
            if (plain != null) {
                healthState = VaultHealthState.HEALTHY
                return String(plain, Charsets.UTF_8)
            }
            healthState = VaultHealthState.KEYSTORE_UNAVAILABLE
        }
        if (legacyFallbackKey.isNotEmpty()) {
            val legacy = vaultPrefs.getString(legacyFallbackKey, null)
            if (!legacy.isNullOrBlank()) {
                saveEncryptedString(encKey, legacyFallbackKey, legacy)
                return legacy
            }
        }
        return null
    }

    private fun deleteCorruptKey() {
        runCatching {
            val ks = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
            if (ks.containsAlias(KEY_ALIAS)) ks.deleteEntry(KEY_ALIAS)
        }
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
        private const val KEY_ENC_SUB_UNTIL = "enc_sub_until_v1"
        private const val KEY_ENC_PENDING_DELETE = "enc_pending_delete_v1"
        private const val KEY_PIN_FAILS = "parent_pin_fails"
        private const val KEY_PIN_LOCK_ISSUED_WALL = "parent_pin_lock_issued_wall"
        private const val KEY_PIN_LOCK_UNTIL = "parent_pin_lock_until"
        private const val KEY_PIN_LOCK_UNTIL_ELAPSED = "parent_pin_lock_until_elapsed"
        private const val KEY_PIN_LOCK_BOOT = "parent_pin_lock_boot"
        private const val KEY_PIN_LOCK_DUR = "parent_pin_lock_dur"
        private val HEX_64 = Regex("^[a-f0-9]{64}$")
        private val PIN_REGEX = Regex("^[0-9]{4,8}$")
    }
}
