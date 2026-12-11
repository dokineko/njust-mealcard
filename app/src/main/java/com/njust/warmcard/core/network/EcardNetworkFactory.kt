package com.njust.warmcard.core.network

import com.njust.warmcard.core.auth.AuthStateManager
import com.njust.warmcard.core.auth.CasAuthClient
import kotlinx.coroutines.runBlocking
import kotlinx.serialization.json.Json
import okhttp3.Authenticator
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.Route
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit

object EcardNetworkFactory {
    private const val BASE_URL = "http://ecard.njust.edu.cn/"

    fun createApiService(authStateManager: AuthStateManager): EcardApiService {
        val json = Json {
            ignoreUnknownKeys = true
            isLenient = true
            coerceInputValues = true
        }

        val headerInterceptor = Interceptor { chain ->
            val token = runBlocking { authStateManager.ensureValidToken() }
            val original = chain.request()
            val builder = original.newBuilder()
                .header("Accept", "application/json, text/plain, */*")
                .header("User-Agent", CasAuthClient.USER_AGENT)
            if (!token.isNullOrBlank()) {
                builder.header("Synjones-Auth", "bearer $token")
            }
            chain.proceed(builder.build())
        }

        val tokenAuthenticator = object : Authenticator {
            override fun authenticate(route: Route?, response: Response): Request? {
                // 防止无限重试：单个请求最多自动刷新重放 1 次
                if (responseCount(response) >= 2) return null
                val failedHeader = response.request.header("Synjones-Auth")
                val failedToken = failedHeader?.removePrefix("bearer ")?.trim()
                val freshToken = runBlocking { authStateManager.ensureValidToken(forceRefreshFromToken = failedToken) }
                    ?: return null
                return response.request.newBuilder()
                    .header("Synjones-Auth", "bearer $freshToken")
                    .build()
            }

            private fun responseCount(response: Response): Int {
                var count = 1
                var prior = response.priorResponse
                while (prior != null) {
                    count++
                    prior = prior.priorResponse
                }
                return count
            }
        }

        val okHttp = OkHttpClient.Builder()
            .addInterceptor(headerInterceptor)
            .authenticator(tokenAuthenticator)
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .build()

        return Retrofit.Builder()
            .baseUrl(BASE_URL)
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(EcardApiService::class.java)
    }
}
