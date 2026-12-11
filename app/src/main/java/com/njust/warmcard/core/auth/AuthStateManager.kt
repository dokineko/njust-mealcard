package com.njust.warmcard.core.auth

import com.njust.warmcard.core.network.PersistentCookieJar
import com.njust.warmcard.core.security.CryptoVault
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import okhttp3.HttpUrl.Companion.toHttpUrl

sealed interface AuthSessionState {
    data object Loading : AuthSessionState
    data object LoggedOut : AuthSessionState
    data class Authenticated(val username: String) : AuthSessionState
    data class CaptchaBlocked(val loginUrl: String, val message: String) : AuthSessionState
}

/**
 * 认证状态机与单飞刷新锁（Single-Flight）：
 * 保证并发 401 时仅触发一次 CAS 续期，失败即熔断以防触发学校锁号风控。
 */
class AuthStateManager(
    private val vault: CryptoVault,
    private val cookieJar: PersistentCookieJar,
    private val casAuthClient: CasAuthClient
) {
    private val refreshMutex = Mutex()
    @Volatile
    private var cachedToken: String? = null
    @Volatile
    private var circuitBroken: Boolean = false

    private val _sessionState = MutableStateFlow<AuthSessionState>(AuthSessionState.Loading)
    val sessionState: StateFlow<AuthSessionState> = _sessionState.asStateFlow()

    suspend fun initialize() {
        cookieJar.loadFromVault()
        cachedToken = vault.getToken()
        val creds = vault.getCredentials()
        _sessionState.value = if (cachedToken != null || creds != null) {
            AuthSessionState.Authenticated(creds?.first.orEmpty())
        } else {
            AuthSessionState.LoggedOut
        }
    }

    fun getCachedToken(): String? = cachedToken

    suspend fun login(username: String, password: String): CasAuthResult {
        return refreshMutex.withLock {
            circuitBroken = false
            val result = casAuthClient.loginWithCredentials(username, password)
            when (result) {
                is CasAuthResult.Success -> {
                    cachedToken = result.token
                    vault.saveCredentials(username.trim(), password)
                    vault.saveToken(result.token)
                    _sessionState.value = AuthSessionState.Authenticated(username.trim())
                }
                is CasAuthResult.CaptchaRequired -> {
                    circuitBroken = true
                    _sessionState.value = AuthSessionState.CaptchaBlocked(result.loginUrl, result.message)
                }
                is CasAuthResult.Failure -> {
                    circuitBroken = true
                }
            }
            result
        }
    }

    /** 确保返回有效 Token；若本地即将过期或强制刷新，则在单飞锁内执行续期 */
    suspend fun ensureValidToken(forceRefreshFromToken: String? = null): String? {
        val current = cachedToken
        if (forceRefreshFromToken == null && current != null && !JwtTokenInspector.isExpiredOrExpiringSoon(current)) {
            return current
        }
        return refreshMutex.withLock {
            val latest = cachedToken
            if (forceRefreshFromToken != null && latest != null && latest != forceRefreshFromToken) {
                return@withLock latest
            }
            if (forceRefreshFromToken == null && latest != null && !JwtTokenInspector.isExpiredOrExpiringSoon(latest)) {
                return@withLock latest
            }
            if (circuitBroken) return@withLock null

            // Level 1: 先尝试 30 天免登 Cookie 无感续期
            val silent = casAuthClient.trySilentRefresh()
            if (silent is CasAuthResult.Success) {
                cachedToken = silent.token
                vault.saveToken(silent.token)
                return@withLock silent.token
            }

            // Level 2: Cookie 失效，仅尝试 1 次凭据登录
            val creds = vault.getCredentials() ?: run {
                _sessionState.value = AuthSessionState.LoggedOut
                return@withLock null
            }
            val loginRes = casAuthClient.loginWithCredentials(creds.first, creds.second)
            when (loginRes) {
                is CasAuthResult.Success -> {
                    cachedToken = loginRes.token
                    vault.saveToken(loginRes.token)
                    loginRes.token
                }
                is CasAuthResult.CaptchaRequired -> {
                    circuitBroken = true
                    _sessionState.value = AuthSessionState.CaptchaBlocked(loginRes.loginUrl, loginRes.message)
                    null
                }
                is CasAuthResult.Failure -> {
                    circuitBroken = true
                    _sessionState.value = AuthSessionState.LoggedOut
                    null
                }
            }
        }
    }

    suspend fun logout() {
        refreshMutex.withLock {
            cachedToken = null
            circuitBroken = false
            cookieJar.clear()
            vault.clearAll()
            _sessionState.value = AuthSessionState.LoggedOut
        }
    }

    /** 手动唤起内嵌 WebView 验证码登录页 */
    fun openWebViewLogin(message: String = "请完成网页统一身份认证验证") {
        _sessionState.value = AuthSessionState.CaptchaBlocked(
            loginUrl = CasAuthClient.CAS_ENTRY_URL,
            message = message
        )
    }

    /** 取消 WebView 验证返回普通登录页 */
    fun cancelWebViewLogin() {
        _sessionState.value = AuthSessionState.LoggedOut
    }

    /** WebView 验证通过并截获 synjones-auth 后回写 Token 与 Cookie */
    suspend fun completeWebViewLogin(token: String, idsCookieHeader: String?, ecardCookieHeader: String?) {
        refreshMutex.withLock {
            cachedToken = token
            circuitBroken = false
            vault.saveToken(token)
            idsCookieHeader?.let {
                cookieJar.importFromWebViewCookieHeader("https://ids.njust.edu.cn/authserver/login".toHttpUrl(), it)
            }
            ecardCookieHeader?.let {
                cookieJar.importFromWebViewCookieHeader("http://ecard.njust.edu.cn/".toHttpUrl(), it)
            }
            val existingUser = vault.getCredentials()?.first.orEmpty()
            _sessionState.value = AuthSessionState.Authenticated(existingUser)
        }
    }
}
