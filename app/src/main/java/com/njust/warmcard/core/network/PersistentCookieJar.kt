package com.njust.warmcard.core.network

import com.njust.warmcard.core.security.CryptoVault
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import okhttp3.Cookie
import okhttp3.CookieJar
import okhttp3.HttpUrl
import java.util.concurrent.ConcurrentHashMap

@Serializable
private data class StoredCookie(
    val name: String,
    val value: String,
    val expiresAt: Long,
    val domain: String,
    val path: String,
    val secure: Boolean,
    val httpOnly: Boolean,
    val hostOnly: Boolean
)

/**
 * 持久化 CookieJar：内存缓存 + CryptoVault 加密持久化，重点保留 30 天免登 CASTGC。
 */
class PersistentCookieJar(
    private val vault: CryptoVault
) : CookieJar {

    private val json = Json { ignoreUnknownKeys = true }
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val store = ConcurrentHashMap<String, Cookie>()

    suspend fun loadFromVault() {
        val raw = vault.getCookiesJson() ?: return
        val list = runCatching { json.decodeFromString<List<StoredCookie>>(raw) }.getOrDefault(emptyList())
        val now = System.currentTimeMillis()
        list.filter { it.expiresAt > now }.forEach { sc ->
            val builder = Cookie.Builder()
                .name(sc.name)
                .value(sc.value)
                .expiresAt(sc.expiresAt)
                .path(sc.path)
            if (sc.hostOnly) builder.hostOnlyDomain(sc.domain) else builder.domain(sc.domain)
            if (sc.secure) builder.secure()
            if (sc.httpOnly) builder.httpOnly()
            val cookie = builder.build()
            store[cookieKey(cookie)] = cookie
        }
    }

    override fun saveFromResponse(url: HttpUrl, cookies: List<Cookie>) {
        if (cookies.isEmpty()) return
        val now = System.currentTimeMillis()
        cookies.forEach { cookie ->
            val key = cookieKey(cookie)
            if (cookie.expiresAt <= now) {
                store.remove(key)
            } else {
                store[key] = cookie
            }
        }
        persistAsync()
    }

    override fun loadForRequest(url: HttpUrl): List<Cookie> {
        val now = System.currentTimeMillis()
        val matched = mutableListOf<Cookie>()
        val expiredKeys = mutableListOf<String>()

        store.forEach { (key, cookie) ->
            if (cookie.expiresAt <= now) {
                expiredKeys.add(key)
            } else if (cookie.matches(url)) {
                matched.add(cookie)
            }
        }
        expiredKeys.forEach { store.remove(it) }
        return matched
    }

    fun clear() {
        store.clear()
        scope.launch { vault.saveCookiesJson("[]") }
    }

    /** 从 Android WebView CookieManager 同步 Cookie（如 30 天免登 CASTGC）至 OkHttp CookieJar */
    fun importFromWebViewCookieHeader(url: HttpUrl, cookieHeader: String?) {
        if (cookieHeader.isNullOrBlank()) return
        val thirtyDaysMs = System.currentTimeMillis() + 30L * 24 * 60 * 60 * 1000
        cookieHeader.split(";").forEach { rawPair ->
            val idx = rawPair.indexOf('=')
            if (idx <= 0) return@forEach
            val name = rawPair.substring(0, idx).trim()
            val value = rawPair.substring(idx + 1).trim()
            if (name.isEmpty()) return@forEach
            val cookie = Cookie.Builder()
                .name(name)
                .value(value)
                .domain(url.host)
                .path("/")
                .expiresAt(thirtyDaysMs)
                .apply { if (url.isHttps) secure() }
                .build()
            store[cookieKey(cookie)] = cookie
        }
        persistAsync()
    }

    private fun persistAsync() {
        val snapshot = store.values.filter { it.persistent }.map { c ->
            StoredCookie(
                name = c.name,
                value = c.value,
                expiresAt = c.expiresAt,
                domain = c.domain,
                path = c.path,
                secure = c.secure,
                httpOnly = c.httpOnly,
                hostOnly = c.hostOnly
            )
        }
        scope.launch {
            vault.saveCookiesJson(json.encodeToString(snapshot))
        }
    }

    private fun cookieKey(cookie: Cookie): String = "${cookie.domain}|${cookie.path}|${cookie.name}"
}
