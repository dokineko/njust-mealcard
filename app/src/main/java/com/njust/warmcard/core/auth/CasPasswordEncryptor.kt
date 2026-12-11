package com.njust.warmcard.core.auth

import java.security.SecureRandom
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

/**
 * 金智教育（Wisedu）CAS 前端密码加密算法复刻（AES-128-CBC / PKCS5Padding）。
 * 与 ids.njust.edu.cn/authserver/njustSubjecta/static/common/encrypt.js 保持字节级一致。
 */
object CasPasswordEncryptor {
    private const val AES_CHARS = "ABCDEFGHJKMNPQRSTWXYZabcdefhijkmnprstwxyz2345678"
    private val secureRandom = SecureRandom()

    fun randomString(length: Int): String {
        val sb = StringBuilder(length)
        repeat(length) {
            sb.append(AES_CHARS[secureRandom.nextInt(AES_CHARS.length)])
        }
        return sb.toString()
    }

    fun encrypt(
        rawPassword: String,
        pwdEncryptSalt: String,
        randomPrefix64: String = randomString(64),
        ivString16: String = randomString(16)
    ): String {
        val keyBytes = pwdEncryptSalt.trim().toByteArray(Charsets.UTF_8)
        val ivBytes = ivString16.toByteArray(Charsets.UTF_8)
        val plainBytes = (randomPrefix64 + rawPassword).toByteArray(Charsets.UTF_8)

        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(
            Cipher.ENCRYPT_MODE,
            SecretKeySpec(keyBytes, "AES"),
            IvParameterSpec(ivBytes)
        )
        val encrypted = cipher.doFinal(plainBytes)
        return Base64.getEncoder().encodeToString(encrypted)
    }
}
