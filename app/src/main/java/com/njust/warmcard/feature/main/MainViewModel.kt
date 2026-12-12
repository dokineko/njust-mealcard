package com.njust.warmcard.feature.main

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.njust.warmcard.AppContainer
import com.njust.warmcard.core.auth.AuthStateManager
import com.njust.warmcard.core.auth.CasAuthResult
import com.njust.warmcard.core.common.BeijingTime
import com.njust.warmcard.core.database.entity.MerchantRuleEntity
import com.njust.warmcard.core.database.entity.MonthSyncEntity
import com.njust.warmcard.core.settings.AppThemePalette
import com.njust.warmcard.core.settings.UserSettings
import com.njust.warmcard.core.settings.UserSettingsStore
import com.njust.warmcard.data.WarmCardRepository
import com.njust.warmcard.domain.model.CardBalance
import com.njust.warmcard.domain.model.TransactionItem
import com.njust.warmcard.domain.model.WarmCardReport
import com.njust.warmcard.domain.usecase.CalculateWarmCardUseCase
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.YearMonth
import java.time.format.DateTimeFormatter

enum class TransactionFilter(val label: String) {
    ALL("全部"),
    CANTEEN("食堂餐饮"),
    NON_CANTEEN("非食堂"),
    SUBSIDY("补助与充值")
}

data class MainUiState(
    val selectedMonth: YearMonth = BeijingTime.currentYearMonth(),
    val report: WarmCardReport? = null,
    val transactions: List<TransactionItem> = emptyList(),
    val cardBalance: CardBalance? = null,
    val lastSyncLabel: String = "尚未同步",
    val isSyncing: Boolean = false,
    val syncError: String? = null,
    val filter: TransactionFilter = TransactionFilter.ALL,
    val searchQuery: String = ""
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(
    private val authStateManager: AuthStateManager,
    private val repository: WarmCardRepository,
    private val calculateUseCase: CalculateWarmCardUseCase,
    private val settingsStore: UserSettingsStore
) : ViewModel() {

    val sessionState = authStateManager.sessionState

    val userSettings: StateFlow<UserSettings> = settingsStore.settingsFlow.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = UserSettings()
    )

    val overriddenRules: StateFlow<List<MerchantRuleEntity>> =
        repository.observeOverriddenMerchantRules().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val selectedMonth = MutableStateFlow(BeijingTime.currentYearMonth())
    private val isSyncing = MutableStateFlow(false)
    private val syncError = MutableStateFlow<String?>(null)
    private val cardBalance = MutableStateFlow<CardBalance?>(null)
    private val filter = MutableStateFlow(TransactionFilter.ALL)
    private val searchQuery = MutableStateFlow("")
    private var syncJob: Job? = null

    private val _loginLoading = MutableStateFlow(false)
    val loginLoading: StateFlow<Boolean> = _loginLoading.asStateFlow()

    private val _loginError = MutableStateFlow<String?>(null)
    val loginError: StateFlow<String?> = _loginError.asStateFlow()

    private val monthTransactions = selectedMonth.flatMapLatest { ym ->
        repository.observeMonthTransactions(ym)
    }

    private val monthSyncState = selectedMonth.flatMapLatest { ym ->
        repository.observeMonthSyncState(ym)
    }

    private val syncTimeFormatter = DateTimeFormatter.ofPattern("HH:mm").withZone(BeijingTime.ZONE)

    val uiState: StateFlow<MainUiState> = combine(
        selectedMonth,
        monthTransactions,
        monthSyncState,
        cardBalance,
        isSyncing,
        syncError,
        filter,
        searchQuery,
        userSettings
    ) { values ->
        val ym = values[0] as YearMonth
        @Suppress("UNCHECKED_CAST")
        val txs = values[1] as List<TransactionItem>
        val syncMeta = values[2] as MonthSyncEntity?
        val balance = values[3] as CardBalance?
        val syncing = values[4] as Boolean
        val error = values[5] as String?
        val curFilter = values[6] as TransactionFilter
        val query = values[7] as String
        val curSettings = values[8] as UserSettings

        val report = calculateUseCase.execute(
            yearMonth = ym,
            transactions = txs,
            today = BeijingTime.today(),
            targetCount = curSettings.targetCount,
            targetSpendFen = curSettings.targetSpendFen,
            mergeMealsWithin20Min = curSettings.mergeMealsWithin20Min
        )
        val syncLabel = syncMeta?.lastSyncAtMs?.let { ts ->
            val hm = syncTimeFormatter.format(Instant.ofEpochMilli(ts))
            if (syncMeta.isArchived) "已归档 · $hm" else "更新于 $hm"
        } ?: "尚未同步"

        MainUiState(
            selectedMonth = ym,
            report = report,
            transactions = txs,
            cardBalance = balance,
            lastSyncLabel = syncLabel,
            isSyncing = syncing,
            syncError = error,
            filter = curFilter,
            searchQuery = query
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000),
        initialValue = MainUiState()
    )

    fun login(username: String, password: String) {
        if (username.isBlank() || password.isBlank()) {
            _loginError.value = "请输入学号和统一身份认证密码"
            return
        }
        viewModelScope.launch {
            _loginLoading.value = true
            _loginError.value = null
            when (val res = authStateManager.login(username, password)) {
                is CasAuthResult.Success -> syncCurrentMonth(forceRefresh = true)
                is CasAuthResult.CaptchaRequired -> _loginError.value = res.message
                is CasAuthResult.Failure -> _loginError.value = res.message
            }
            _loginLoading.value = false
        }
    }

    fun openWebViewLogin() {
        _loginError.value = null
        authStateManager.openWebViewLogin()
    }

    fun cancelWebViewLogin() {
        authStateManager.cancelWebViewLogin()
    }

    fun completeWebViewLogin(token: String, idsCookies: String?, ecardCookies: String?) {
        viewModelScope.launch {
            authStateManager.completeWebViewLogin(token, idsCookies, ecardCookies)
            syncCurrentMonth(forceRefresh = true)
        }
    }

    fun syncCurrentMonth(forceRefresh: Boolean = true) {
        syncJob?.cancel()
        val ym = selectedMonth.value
        syncJob = viewModelScope.launch {
            isSyncing.value = true
            syncError.value = null
            try {
                val txResult = repository.syncMonth(ym, forceRefresh = forceRefresh)
                txResult.onFailure { e ->
                    syncError.value = e.message ?: "同步账单失败"
                }
                repository.fetchCardBalance().onSuccess { bal ->
                    cardBalance.value = bal
                }
            } finally {
                if (selectedMonth.value == ym) {
                    isSyncing.value = false
                }
            }
        }
    }

    fun syncRecent3Months() {
        syncJob?.cancel()
        syncJob = viewModelScope.launch {
            isSyncing.value = true
            syncError.value = null
            try {
                repository.syncRecentMonths(3).onFailure { e ->
                    syncError.value = e.message ?: "归档历史账单失败"
                }
            } finally {
                isSyncing.value = false
            }
        }
    }

    fun changeMonth(deltaMonths: Long) {
        selectMonth(selectedMonth.value.plusMonths(deltaMonths))
    }

    fun selectMonth(target: YearMonth) {
        val current = BeijingTime.currentYearMonth()
        val clamped = if (target.isAfter(current)) current else target
        if (clamped == selectedMonth.value) return
        selectedMonth.value = clamped
        syncCurrentMonth(forceRefresh = false)
    }

    fun setFilter(newFilter: TransactionFilter) {
        filter.value = newFilter
    }

    fun setSearchQuery(query: String) {
        searchQuery.value = query
    }

    fun toggleMerchantCanteen(item: TransactionItem, isCanteen: Boolean) {
        viewModelScope.launch {
            repository.setMerchantCanteenOverride(
                toAccount = item.toAccount,
                sampleName = item.merchantName,
                isCanteen = isCanteen
            )
        }
    }

    fun toggleMerchantRule(rule: MerchantRuleEntity, isCanteen: Boolean) {
        viewModelScope.launch {
            repository.setMerchantCanteenOverride(
                toAccount = rule.toAccount,
                sampleName = rule.sampleName,
                isCanteen = isCanteen
            )
        }
    }

    fun resetMerchantRule(toAccount: Long) {
        viewModelScope.launch {
            repository.resetMerchantRule(toAccount)
        }
    }

    fun updateTargetCount(count: Int) {
        viewModelScope.launch { settingsStore.updateTargetCount(count) }
    }

    fun updateTargetSpendFen(spendFen: Long) {
        viewModelScope.launch { settingsStore.updateTargetSpendFen(spendFen) }
    }

    fun updateMergeMeals(enabled: Boolean) {
        viewModelScope.launch { settingsStore.updateMergeMeals(enabled) }
    }

    fun updateThemePalette(palette: AppThemePalette) {
        viewModelScope.launch { settingsStore.updateThemePalette(palette) }
    }

    fun logout() {
        viewModelScope.launch {
            authStateManager.logout()
            repository.clearLocalCache()
            cardBalance.value = null
        }
    }

    companion object {
        fun factory(container: AppContainer): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return MainViewModel(
                        authStateManager = container.authStateManager,
                        repository = container.repository,
                        calculateUseCase = container.calculateWarmCardUseCase,
                        settingsStore = container.settingsStore
                    ) as T
                }
            }
    }
}
