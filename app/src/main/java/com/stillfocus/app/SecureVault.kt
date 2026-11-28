package com.stillfocus.app

import android.content.Context
import android.content.SharedPreferences
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import androidx.core.content.edit
import java.security.KeyStore
import java.security.SecureRandom
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

/**
 * Protects the bearer installation secret at rest using an Android Keystore AES-256-GCM key.
 */
class SecureVault(context: Context, private val legacyPrefs: SharedPreferences) {
    private val appContext = context.applicationContext
    private val vaultPrefs: SharedPreferences =
        appContext.getSharedPreferences("stillfocus_vault", Context.MODE_PRIVATE)

    @Synchronized
    fun getOrCreateToken(): String {
        val existing = readEncryptedToken()
        if (existing != null && HEX_64.matches(existing)) {
            return existing
        }
        val legacy = legacyPrefs.getString("install_token", null)
        if (legacy != null && HEX_64.matches(legacy)) {
            saveToken(legacy)
            legacyPrefs.edit { remove("install_token") }
            return legacy
        }
        val fresh = ByteArray(32).also { SecureRandom().nextBytes(it) }
            .joinToString("") { "%02x".format(it.toInt() and 255) }
        saveToken(fresh)
        return fresh
    }

    @Synchronized
    fun replaceToken(hex64: String): Boolean {
        val normalized = hex64.trim().lowercase().replace("-", "").replace(" ", "")
        if (!HEX_64.matches(normalized)) return false
        saveToken(normalized)
        legacyPrefs.edit { remove("install_token") }
        return true
    }

    @Synchronized
    fun clear() {
        vaultPrefs.edit { clear() }
        legacyPrefs.edit { remove("install_token") }
    }

    private fun saveToken(token: String) {
        val encrypted = encrypt(token.toByteArray(Charsets.UTF_8))
        if (encrypted != null) {
            vaultPrefs.edit {
                putString(KEY_ENC_TOKEN, encrypted)
                remove(KEY_FALLBACK_TOKEN)
            }
        } else {
            // Fallback only if device Keystore provider is unavailable
            vaultPrefs.edit { putString(KEY_FALLBACK_TOKEN, token) }
        }
    }

    private fun readEncryptedToken(): String? {
        val encoded = vaultPrefs.getString(KEY_ENC_TOKEN, null)
        if (encoded != null) {
            val plain = decrypt(encoded)
            if (plain != null) return String(plain, Charsets.UTF_8)
        }
        return vaultPrefs.getString(KEY_FALLBACK_TOKEN, null)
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
        private val HEX_64 = Regex("^[a-f0-9]{64}$")
    }
}
