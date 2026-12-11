package com.njust.warmcard

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.List
import androidx.compose.material.icons.outlined.BarChart
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.njust.warmcard.core.auth.AuthSessionState
import com.njust.warmcard.feature.dashboard.DashboardScreen
import com.njust.warmcard.feature.login.CaptchaWebViewScreen
import com.njust.warmcard.feature.login.LoginScreen
import com.njust.warmcard.feature.main.MainViewModel
import com.njust.warmcard.feature.settings.SettingsScreen
import com.njust.warmcard.feature.stats.StatsScreen
import com.njust.warmcard.feature.transactions.TransactionsScreen
import com.njust.warmcard.ui.theme.WarmCardTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as WarmCardApplication).container
        setContent {
            WarmCardApp(container = container)
        }
    }
}

@Composable
private fun WarmCardApp(container: AppContainer) {
    val vm: MainViewModel = viewModel(factory = MainViewModel.factory(container))
    val session by vm.sessionState.collectAsStateWithLifecycle()
    val uiState by vm.uiState.collectAsStateWithLifecycle()
    val userSettings by vm.userSettings.collectAsStateWithLifecycle()
    val overriddenRules by vm.overriddenRules.collectAsStateWithLifecycle()
    val loginLoading by vm.loginLoading.collectAsStateWithLifecycle()
    val loginError by vm.loginError.collectAsStateWithLifecycle()

    WarmCardTheme(palette = userSettings.themePalette) {
        when (val curSession = session) {
            AuthSessionState.Loading -> {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    CircularProgressIndicator()
                }
            }
            AuthSessionState.LoggedOut -> {
                LoginScreen(
                    isLoading = loginLoading,
                    errorMessage = loginError,
                    onLoginClick = vm::login,
                    onOpenWebViewLogin = vm::openWebViewLogin
                )
            }
            is AuthSessionState.CaptchaBlocked -> {
                CaptchaWebViewScreen(
                    initialUrl = curSession.loginUrl,
                    tipMessage = curSession.message,
                    onBack = vm::cancelWebViewLogin,
                    onTokenCaptured = vm::completeWebViewLogin
                )
            }
            is AuthSessionState.Authenticated -> {
                LaunchedEffect(Unit) {
                    vm.syncCurrentMonth(forceRefresh = false)
                }
                var selectedTab by rememberSaveable { mutableIntStateOf(0) }
                var showSettings by rememberSaveable { mutableStateOf(false) }

                if (showSettings) {
                    SettingsScreen(
                        settings = userSettings,
                        overriddenRules = overriddenRules,
                        isSyncing = uiState.isSyncing,
                        onBack = { showSettings = false },
                        onTargetCountChange = vm::updateTargetCount,
                        onTargetSpendFenChange = vm::updateTargetSpendFen,
                        onMergeMealsChange = vm::updateMergeMeals,
                        onThemePaletteChange = vm::updateThemePalette,
                        onToggleRule = vm::toggleMerchantRule,
                        onResetRule = vm::resetMerchantRule,
                        onSyncRecent3Months = vm::syncRecent3Months,
                        onLogout = {
                            showSettings = false
                            vm.logout()
                        }
                    )
                } else {
                    Scaffold(
                        bottomBar = {
                            NavigationBar {
                                NavigationBarItem(
                                    selected = selectedTab == 0,
                                    onClick = { selectedTab = 0 },
                                    icon = { Icon(Icons.Outlined.Home, contentDescription = "首页") },
                                    label = { Text("首页") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 1,
                                    onClick = { selectedTab = 1 },
                                    icon = { Icon(Icons.AutoMirrored.Outlined.List, contentDescription = "流水") },
                                    label = { Text("流水") }
                                )
                                NavigationBarItem(
                                    selected = selectedTab == 2,
                                    onClick = { selectedTab = 2 },
                                    icon = { Icon(Icons.Outlined.BarChart, contentDescription = "统计") },
                                    label = { Text("统计") }
                                )
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.padding(innerPadding)) {
                            when (selectedTab) {
                                0 -> DashboardScreen(
                                    uiState = uiState,
                                    onPrevMonth = { vm.changeMonth(-1) },
                                    onNextMonth = { vm.changeMonth(1) },
                                    onRefresh = { vm.syncCurrentMonth(forceRefresh = true) },
                                    onOpenSettings = { showSettings = true }
                                )
                                1 -> TransactionsScreen(
                                    uiState = uiState,
                                    onFilterChange = vm::setFilter,
                                    onSearchChange = vm::setSearchQuery,
                                    onToggleMerchantCanteen = vm::toggleMerchantCanteen
                                )
                                else -> StatsScreen(uiState = uiState)
                            }
                        }
                    }
                }
            }
        }
    }
}
