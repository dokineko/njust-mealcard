package com.njust.warmcard.feature.login

import android.annotation.SuppressLint
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.njust.warmcard.core.auth.CasAuthClient

/**
 * 图形验证码降级兜底页：
 * - 加载统一身份认证登录页，允许用户手动输入图形验证码完成一次认证；
 * - 拦截 https://ecard.njust.edu.cn 重定向并强制降级为 http://；
 * - 截获 synjones-auth JWT 并把 CookieManager 中的 CASTGC 同步回 OkHttp CookieJar。
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CaptchaWebViewScreen(
    initialUrl: String,
    tipMessage: String,
    onBack: () -> Unit,
    onTokenCaptured: (token: String, idsCookies: String?, ecardCookies: String?) -> Unit
) {
    var isLoading by remember { mutableStateOf(true) }
    var captured by remember { mutableStateOf(false) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("安全验证登录", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    text = "$tipMessage · 请在下方完成一次网页登录，成功后将自动返回。",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            if (isLoading) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            AndroidView(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f),
                factory = { context ->
                    WebView(context).apply {
                        @SuppressLint("SetJavaScriptEnabled")
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.userAgentString = CasAuthClient.USER_AGENT

                        val cookieManager = CookieManager.getInstance()
                        cookieManager.setAcceptCookie(true)
                        cookieManager.setAcceptThirdPartyCookies(this, true)

                        webViewClient = object : WebViewClient() {
                            override fun onPageFinished(view: WebView?, url: String?) {
                                isLoading = false
                                url?.let { checkAndCaptureToken(it) }
                            }

                            override fun shouldOverrideUrlLoading(
                                view: WebView?,
                                request: WebResourceRequest?
                            ): Boolean {
                                val rawUrl = request?.url?.toString() ?: return false
                                if (checkAndCaptureToken(rawUrl)) {
                                    return true
                                }
                                // 关键避坑：强制将 https://ecard.njust.edu.cn 降级为 http://
                                if (rawUrl.startsWith("https://ecard.njust.edu.cn", ignoreCase = true)) {
                                    val downgraded = "http://" + rawUrl.removePrefix("https://")
                                    view?.loadUrl(downgraded)
                                    return true
                                }
                                return false
                            }

                            private fun checkAndCaptureToken(urlStr: String): Boolean {
                                if (captured) return true
                                val uri = runCatching { Uri.parse(urlStr) }.getOrNull() ?: return false
                                val token = uri.getQueryParameter("synjones-auth")
                                if (!token.isNullOrBlank()) {
                                    captured = true
                                    val cm = CookieManager.getInstance()
                                    cm.flush()
                                    val idsCookies = cm.getCookie("https://ids.njust.edu.cn")
                                    val ecardCookies = cm.getCookie("http://ecard.njust.edu.cn")
                                    onTokenCaptured(token, idsCookies, ecardCookies)
                                    return true
                                }
                                return false
                            }
                        }

                        loadUrl(initialUrl.ifBlank { CasAuthClient.CAS_ENTRY_URL })
                    }
                }
            )
        }
    }
}
