package com.njust.warmcard.core.security

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.first
import java.security.KeyStore
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

private val Context.vaultDataStore by preferencesDataStore(name = "warmcard_secure_vault")

/**
 * 基于 Android Keystore (AES/GCM/NoPadding) + DataStore 的本地加密存储，
 * 用于安全保存学号、密码、synjones-auth Token 与持久化 Cookie，不依赖已废弃的 EncryptedSharedPreferences。
 */
class CryptoVault(private val context: Context) {

    companion object {
        private const val KEY_ALIAS = "njust_warmcard_aes_gcm_key"
        private const val ANDROID_KEYSTORE = "AndroidKeyStore"
        private const val TRANSFORMATION = "AES/GCM/NoPadding"
        private const val GCM_TAG_BITS = 128

        private val KEY_USERNAME = stringPreferencesKey("enc_username")
        private val KEY_PASSWORD = stringPreferencesKey("enc_password")
        private val KEY_TOKEN = stringPreferencesKey("enc_synjones_token")
        private val KEY_COOKIES = stringPreferencesKey("enc_cookies_json")
    }

    private fun getOrCreateSecretKey(): SecretKey {
        val keyStore = KeyStore.getInstance(ANDROID_KEYSTORE).apply { load(null) }
        keyStore.getKey(KEY_ALIAS, null)?.let { return it as SecretKey }

        val keyGenerator = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, ANDROID_KEYSTORE)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGenerator.init(spec)
        return keyGenerator.generateKey()
    }

    private fun encrypt(plainText: String): String {
        val cipher = Cipher.getInstance(TRANSFORMATION)
        cipher.init(Cipher.ENCRYPT_MODE, getOrCreateSecretKey())
        val iv = cipher.iv
        val encrypted = cipher.doFinal(plainText.toByteArray(Charsets.UTF_8))
        val combined = ByteArray(1 + iv.size + encrypted.size)
        combined[0] = iv.size.toByte()
        System.arraycopy(iv, 0, combined, 1, iv.size)
        System.arraycopy(encrypted, 0, combined, 1 + iv.size, encrypted.size)
        return Base64.getEncoder().encodeToString(combined)
    }

    private fun decrypt(cipherBase64: String): String? {
        return runCatching {
            val combined = Base64.getDecoder().decode(cipherBase64)
            val ivLen = combined[0].toInt() and 0xFF
            val iv = combined.copyOfRange(1, 1 + ivLen)
            val cipherBytes = combined.copyOfRange(1 + ivLen, combined.size)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateSecretKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8)
        }.getOrNull()
    }

    suspend fun saveCredentials(username: String, password: String) {
        context.vaultDataStore.edit { prefs ->
            prefs[KEY_USERNAME] = encrypt(username)
            prefs[KEY_PASSWORD] = encrypt(password)
        }
    }

    suspend fun getCredentials(): Pair<String, String>? {
        val prefs = context.vaultDataStore.data.first()
        val u = prefs[KEY_USERNAME]?.let(::decrypt) ?: return null
        val p = prefs[KEY_PASSWORD]?.let(::decrypt) ?: return null
        return u to p
    }

    suspend fun saveToken(token: String) {
        context.vaultDataStore.edit { prefs ->
            prefs[KEY_TOKEN] = encrypt(token)
        }
    }

    suspend fun getToken(): String? {
        val prefs = context.vaultDataStore.data.first()
        return prefs[KEY_TOKEN]?.let(::decrypt)
    }

    suspend fun saveCookiesJson(json: String) {
        context.vaultDataStore.edit { prefs ->
            prefs[KEY_COOKIES] = encrypt(json)
        }
    }

    suspend fun getCookiesJson(): String? {
        val prefs = context.vaultDataStore.data.first()
        return prefs[KEY_COOKIES]?.let(::decrypt)
    }

    suspend fun clearAll() {
        context.vaultDataStore.edit { it.clear() }
    }
}
