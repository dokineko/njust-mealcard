package com.njust.warmcard.core.auth

import com.njust.warmcard.core.network.PersistentCookieJar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.FormBody
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import java.io.IOException
import java.util.concurrent.TimeUnit

sealed interface CasAuthResult {
    data class Success(val token: String) : CasAuthResult
    data class CaptchaRequired(val loginUrl: String, val message: String) : CasAuthResult
    data class Failure(val message: String) : CasAuthResult
}

/**
 * 南理工 CAS 认证客户端：
 * - 关闭自动重定向，手动跟踪最多 10 跳；
 * - 强制将 https://ecard.njust.edu.cn 降级为 http://ecard.njust.edu.cn；
 * - 一旦在 Location 中发现 synjones-auth 立即截获返回。
 */
class CasAuthClient(
    cookieJar: PersistentCookieJar
) {
    companion object {
        const val CAS_ENTRY_URL =
            "http://ecard.njust.edu.cn/berserker-auth/cas/login/wisedu?targetUrl=http://ecard.njust.edu.cn/plat-pc?name=loginTransit"
        const val USER_AGENT =
            "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/131.0.0.0 Mobile Safari/537.36"
        private const val MAX_REDIRECTS = 10
    }

    private val client: OkHttpClient = OkHttpClient.Builder()
        .cookieJar(cookieJar)
        .followRedirects(false)
        .followSslRedirects(false)
        .connectTimeout(15, TimeUnit.SECONDS)
        .readTimeout(20, TimeUnit.SECONDS)
        .build()

    /** Level 1：仅凭持久化 Cookie 尝试无感获取新 Token（不提交密码） */
    suspend fun trySilentRefresh(): CasAuthResult = withContext(Dispatchers.IO) {
        try {
            val step = followRedirectsManually(CAS_ENTRY_URL.toHttpUrl())
            if (step.token != null) {
                CasAuthResult.Success(step.token)
            } else {
                CasAuthResult.Failure("免登会话已失效，需要重新登录")
            }
        } catch (e: IOException) {
            CasAuthResult.Failure("网络连接失败：${e.message ?: "请检查网络"}")
        }
    }

    /** Level 2：执行完整 CAS 学号 + AES 加密密码登录 */
    suspend fun loginWithCredentials(username: String, password: String): CasAuthResult =
        withContext(Dispatchers.IO) {
            try {
                // Step 1: 访问入口并跟随重定向至 ids.njust.edu.cn 登录页
                val entryStep = followRedirectsManually(CAS_ENTRY_URL.toHttpUrl())
                if (entryStep.token != null) {
                    return@withContext CasAuthResult.Success(entryStep.token)
                }

                val loginUrl = upgradeIdsToHttps(entryStep.finalUrl)
                val loginHtml = if (loginUrl == entryStep.finalUrl && entryStep.body != null) {
                    entryStep.body
                } else {
                    fetchHtml(loginUrl)
                }

                val formParams = CasHtmlParser.parseLoginForm(loginHtml)
                    ?: return@withContext CasAuthResult.Failure("无法解析统一身份认证登录页，请稍后重试")

                // Step 2: 本地 AES-128-CBC 加密密码
                val encryptedPassword = CasPasswordEncryptor.encrypt(
                    rawPassword = password,
                    pwdEncryptSalt = formParams.pwdEncryptSalt
                )

                // Step 3: 提交登录表单
                val formBody = FormBody.Builder()
                    .add("username", username.trim())
                    .add("password", encryptedPassword)
                    .add("captcha", "")
                    .add("rememberMe", "true")
                    .add("_eventId", "submit")
                    .add("cllt", "userNameLogin")
                    .add("dllt", "generalLogin")
                    .add("lt", formParams.lt)
                    .add("execution", formParams.execution)
                    .build()

                val postRequest = Request.Builder()
                    .url(loginUrl)
                    .header("User-Agent", USER_AGENT)
                    .header("Origin", "https://ids.njust.edu.cn")
                    .header("Referer", loginUrl.toString())
                    .post(formBody)
                    .build()

                val postResult = executeAndFollow(postRequest)
                if (postResult.token != null) {
                    return@withContext CasAuthResult.Success(postResult.token)
                }

                val errorTip = postResult.body?.let { CasHtmlParser.parseErrorTip(it) }
                    ?: if (postResult.statusCode == 401) "账号或密码有误" else "登录失败（HTTP ${postResult.statusCode}）"

                if (errorTip.contains("图形") || errorTip.contains("验证码") || errorTip.contains("动态码")) {
                    CasAuthResult.CaptchaRequired(loginUrl.toString(), errorTip)
                } else {
                    CasAuthResult.Failure(errorTip)
                }
            } catch (e: IOException) {
                CasAuthResult.Failure("网络异常：${e.message ?: "请检查校园网或互联网连接"}")
            } catch (e: Exception) {
                CasAuthResult.Failure("认证过程异常：${e.message ?: "未知错误"}")
            }
        }

    private data class RedirectOutcome(
        val finalUrl: HttpUrl,
        val statusCode: Int,
        val body: String?,
        val token: String?
    )

    private fun fetchHtml(url: HttpUrl): String {
        val req = Request.Builder()
            .url(url)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        client.newCall(req).execute().use { resp ->
            return resp.body?.string().orEmpty()
        }
    }

    private fun followRedirectsManually(startUrl: HttpUrl): RedirectOutcome {
        val req = Request.Builder()
            .url(startUrl)
            .header("User-Agent", USER_AGENT)
            .get()
            .build()
        return executeAndFollow(req)
    }

    private fun executeAndFollow(initialRequest: Request): RedirectOutcome {
        var currentReq = initialRequest
        repeat(MAX_REDIRECTS) {
            client.newCall(currentReq).execute().use { resp ->
                val location = resp.header("Location")
                if (resp.isRedirectCode() && !location.isNullOrBlank()) {
                    val resolved = currentReq.url.resolve(location)
                        ?: throw IOException("无法解析重定向地址：$location")
                    val normalized = normalizeUrlProtocol(resolved)

                    // 提前截获 synjones-auth，省去最后加载前端 SPA 的开销
                    val token = normalized.queryParameter("synjones-auth")
                    if (!token.isNullOrBlank()) {
                        return RedirectOutcome(
                            finalUrl = normalized,
                            statusCode = resp.code,
                            body = null,
                            token = token
                        )
                    }

                    currentReq = Request.Builder()
                        .url(normalized)
                        .header("User-Agent", USER_AGENT)
                        .get()
                        .build()
                } else {
                    val bodyText = resp.body?.string()
                    val token = resp.request.url.queryParameter("synjones-auth")
                    return RedirectOutcome(
                        finalUrl = resp.request.url,
                        statusCode = resp.code,
                        body = bodyText,
                        token = token
                    )
                }
            }
        }
        throw IOException("重定向次数超过上限（$MAX_REDIRECTS 次）")
    }

    private fun Response.isRedirectCode(): Boolean = code in setOf(301, 302, 303, 307, 308)

    private fun normalizeUrlProtocol(url: HttpUrl): HttpUrl {
        return when {
            url.host.equals("ecard.njust.edu.cn", ignoreCase = true) && url.scheme == "https" ->
                url.newBuilder().scheme("http").port(80).build()
            url.host.equals("ids.njust.edu.cn", ignoreCase = true) && url.scheme == "http" ->
                url.newBuilder().scheme("https").port(443).build()
            else -> url
        }
    }

    private fun upgradeIdsToHttps(url: HttpUrl): HttpUrl {
        return if (url.host.equals("ids.njust.edu.cn", ignoreCase = true) && url.scheme == "http") {
            url.newBuilder().scheme("https").port(443).build()
        } else {
            url
        }
    }
}
