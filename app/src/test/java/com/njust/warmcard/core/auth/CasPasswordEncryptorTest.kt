package com.njust.warmcard.core.auth

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Base64
import javax.crypto.Cipher
import javax.crypto.spec.IvParameterSpec
import javax.crypto.spec.SecretKeySpec

class CasPasswordEncryptorTest {

    @Test
    fun `encrypt matches AES-128-CBC PKCS5Padding and decrypts back to 64-char prefix plus password`() {
        val salt = "0123456789abcdef"
        val prefix = "A".repeat(64)
        val iv = "1234567890abcdef"
        val rawPassword = "Njust@Password2026"

        val base64Cipher = CasPasswordEncryptor.encrypt(
            rawPassword = rawPassword,
            pwdEncryptSalt = salt,
            randomPrefix64 = prefix,
            ivString16 = iv
        )

        val cipherBytes = Base64.getDecoder().decode(base64Cipher)
        val decryptCipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        decryptCipher.init(
            Cipher.DECRYPT_MODE,
            SecretKeySpec(salt.toByteArray(Charsets.UTF_8), "AES"),
            IvParameterSpec(iv.toByteArray(Charsets.UTF_8))
        )
        val decrypted = String(decryptCipher.doFinal(cipherBytes), Charsets.UTF_8)

        assertEquals(prefix + rawPassword, decrypted)
        assertTrue(!base64Cipher.contains("\n"))
    }

    @Test
    fun `html parser extracts salt execution lt and error tip`() {
        val html = """
            <html><body>
              <form id="pwdFromId">
                <input id="pwdEncryptSalt" value="AbCdEfGh12345678" />
                <input name="execution" value="e1s1" />
                <input name="lt" value="" />
              </form>
              <span id="showErrorTip">图形动态码错误</span>
            </body></html>
        """.trimIndent()

        val form = CasHtmlParser.parseLoginForm(html)
        assertNotNull(form)
        assertEquals("AbCdEfGh12345678", form!!.pwdEncryptSalt)
        assertEquals("e1s1", form.execution)
        assertEquals("", form.lt)
        assertEquals("图形动态码错误", CasHtmlParser.parseErrorTip(html))
    }
}
