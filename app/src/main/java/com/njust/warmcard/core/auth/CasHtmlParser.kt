package com.njust.warmcard.core.auth

import org.jsoup.Jsoup

data class CasLoginFormParams(
    val pwdEncryptSalt: String,
    val execution: String,
    val lt: String
)

object CasHtmlParser {
    fun parseLoginForm(html: String): CasLoginFormParams? {
        val doc = Jsoup.parse(html)
        val form = doc.getElementById("pwdFromId") ?: doc.body()
        val salt = form.getElementById("pwdEncryptSalt")?.attr("value")?.trim()
            ?: doc.getElementById("pwdEncryptSalt")?.attr("value")?.trim()
            ?: return null
        val execution = form.selectFirst("input[name=execution]")?.attr("value")?.trim()
            ?: doc.selectFirst("input[name=execution]")?.attr("value")?.trim()
            ?: return null
        val lt = form.selectFirst("input[name=lt]")?.attr("value")?.trim() ?: ""
        if (salt.isEmpty() || execution.isEmpty()) return null
        return CasLoginFormParams(pwdEncryptSalt = salt, execution = execution, lt = lt)
    }

    fun parseErrorTip(html: String): String? {
        val doc = Jsoup.parse(html)
        val tip = doc.getElementById("showErrorTip")?.text()?.trim()
        return tip?.takeIf { it.isNotEmpty() }
    }
}
