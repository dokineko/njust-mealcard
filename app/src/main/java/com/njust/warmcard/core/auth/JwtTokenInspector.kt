package com.njust.warmcard.core.auth

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import kotlinx.serialization.json.longOrNull
import java.util.Base64

object JwtTokenInspector {
    private val json = Json { ignoreUnknownKeys = true }

    /** 解析 JWT 的 exp（秒级 Unix 时间戳），用于提前判断 24h Token 是否即将过期 */
    fun extractExpEpochSeconds(jwt: String): Long? {
        return runCatching {
            val parts = jwt.split(".")
            if (parts.size < 2) return null
            val payloadBytes = Base64.getUrlDecoder().decode(parts[1])
            val payloadJson = String(payloadBytes, Charsets.UTF_8)
            json.parseToJsonElement(payloadJson)
                .jsonObject["exp"]
                ?.jsonPrimitive
                ?.longOrNull
        }.getOrNull()
    }

    fun isExpiredOrExpiringSoon(
        jwt: String,
        nowEpochSeconds: Long = System.currentTimeMillis() / 1000L,
        leewaySeconds: Long = 300L
    ): Boolean {
        val exp = extractExpEpochSeconds(jwt) ?: return true
        return nowEpochSeconds + leewaySeconds >= exp
    }
}
