package com.njust.warmcard

import android.app.Application
import com.njust.warmcard.core.auth.AuthStateManager
import com.njust.warmcard.core.auth.CasAuthClient
import com.njust.warmcard.core.database.WarmCardDatabase
import com.njust.warmcard.core.network.EcardNetworkFactory
import com.njust.warmcard.core.network.PersistentCookieJar
import com.njust.warmcard.core.security.CryptoVault
import com.njust.warmcard.core.settings.UserSettingsStore
import com.njust.warmcard.data.WarmCardRepository
import com.njust.warmcard.domain.usecase.CalculateWarmCardUseCase
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(app: Application) {
    val vault = CryptoVault(app)
    val settingsStore = UserSettingsStore(app)
    val cookieJar = PersistentCookieJar(vault)
    val casAuthClient = CasAuthClient(cookieJar)
    val authStateManager = AuthStateManager(vault, cookieJar, casAuthClient)
    val apiService = EcardNetworkFactory.createApiService(authStateManager)
    val database = WarmCardDatabase.build(app)
    val repository = WarmCardRepository(apiService, database.warmCardDao())
    val calculateWarmCardUseCase = CalculateWarmCardUseCase()
}

class WarmCardApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        appScope.launch {
            container.authStateManager.initialize()
        }
    }
}
