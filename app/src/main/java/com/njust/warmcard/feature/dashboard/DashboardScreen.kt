package com.njust.warmcard.feature.dashboard

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.njust.warmcard.core.common.BeijingTime
import com.njust.warmcard.core.common.MoneyFormatter
import com.njust.warmcard.domain.model.MealPeriod
import com.njust.warmcard.domain.model.WarmCardReport
import com.njust.warmcard.feature.main.MainUiState
import com.njust.warmcard.ui.components.YearMonthPickerDialog
import java.time.YearMonth

@Composable
fun DashboardScreen(
    uiState: MainUiState,
    onPrevMonth: () -> Unit,
    onNextMonth: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    onRefresh: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val report = uiState.report
    val canGoNext = uiState.selectedMonth.isBefore(BeijingTime.currentYearMonth())
    val hasSyncError = !uiState.syncError.isNullOrBlank()
    var showMonthPicker by remember { mutableStateOf(false) }
    var showSyncErrorDialog by remember { mutableStateOf(false) }

    if (showMonthPicker) {
        YearMonthPickerDialog(
            selectedMonth = uiState.selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = onSelectMonth
        )
    }

    if (showSyncErrorDialog && hasSyncError) {
        AlertDialog(
            onDismissRequest = { showSyncErrorDialog = false },
            title = { Text("数据未能同步为最新") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = uiState.syncError.orEmpty(),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.error
                    )
                    if (uiState.lastSyncLabel.isNotBlank() && uiState.lastSyncLabel != "尚未同步") {
                        Text(
                            text = "当前展示缓存数据（${uiState.lastSyncLabel}）",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            },
            dismissButton = {
                TextButton(onClick = { showSyncErrorDialog = false }) {
                    Text("关闭")
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showSyncErrorDialog = false
                        onRefresh()
                    }
                ) {
                    Text("重新同步")
                }
            }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // 顶部月份栏与操作按钮
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = onPrevMonth, modifier = Modifier.size(32.dp)) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "上个月")
                    }
                    Surface(
                        onClick = { showMonthPicker = true },
                        shape = RoundedCornerShape(10.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerLow
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            AnimatedContent(
                                targetState = uiState.selectedMonth,
                                transitionSpec = {
                                    val forward = targetState.isAfter(initialState)
                                    (fadeIn(tween(180)) + slideInVertically(tween(200)) { if (forward) it / 3 else -it / 3 }) togetherWith
                                        (fadeOut(tween(140)) + slideOutVertically(tween(160)) { if (forward) -it / 3 else it / 3 })
                                },
                                label = "month_label_anim"
                            ) { ym ->
                                Text(
                                    text = "${ym.year}年${ym.monthValue}月",
                                    style = MaterialTheme.typography.titleLarge
                                )
                            }
                            Icon(
                                imageVector = Icons.Outlined.ArrowDropDown,
                                contentDescription = "选择任意月份",
                                modifier = Modifier.size(20.dp),
                                tint = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                    IconButton(
                        onClick = onNextMonth,
                        enabled = canGoNext,
                        modifier = Modifier.size(32.dp)
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "下个月")
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = {
                            if (hasSyncError) {
                                showSyncErrorDialog = true
                            } else {
                                onRefresh()
                            }
                        },
                        enabled = !uiState.isSyncing
                    ) {
                        when {
                            uiState.isSyncing -> {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                            }
                            hasSyncError -> {
                                Icon(
                                    Icons.Outlined.ErrorOutline,
                                    contentDescription = "同步失败，点击查看原因",
                                    tint = MaterialTheme.colorScheme.error
                                )
                            }
                            else -> {
                                Icon(
                                    Icons.Outlined.Refresh,
                                    contentDescription = "刷新",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    }
                    IconButton(onClick = onOpenSettings) {
                        Icon(
                            Icons.Outlined.Settings,
                            contentDescription = "设置与规则管理",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // 核心卡片 A：暖心饭卡完成度 Hero Card
        if (report != null) {
            item {
                WarmCardHeroCard(report = report)
            }

            // 核心卡片 B：每日就餐与三餐消费（支持按日切换）
            item {
                DailyMealsCard(report = report)
            }

            // 核心卡片 C：校园卡余额与补助
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "校园卡当前余额",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = uiState.cardBalance?.let { MoneyFormatter.fenToCurrency(it.totalBalanceFen) } ?: "--",
                                style = MaterialTheme.typography.headlineSmall
                            )
                            val balanceDetail = uiState.cardBalance?.let { bal ->
                                val parts = mutableListOf<String>()
                                if (bal.elecBalanceFen > 0L || bal.unsettleFen > 0L) {
                                    parts += "卡内 ${MoneyFormatter.fenToCurrency(bal.balanceFen)}"
                                }
                                if (bal.elecBalanceFen > 0L) {
                                    parts += "电子账户 ${MoneyFormatter.fenToCurrency(bal.elecBalanceFen)}"
                                }
                                if (bal.unsettleFen > 0L) {
                                    parts += "待圈存 ${MoneyFormatter.fenToCurrency(bal.unsettleFen)}"
                                }
                                parts.joinToString(" · ")
                            }.orEmpty()
                            if (balanceDetail.isNotEmpty()) {
                                Spacer(Modifier.height(2.dp))
                                Text(
                                    text = balanceDetail,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                text = if (report.isCurrentMonth) "本月补助入账" else "当月补助入账",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "+${MoneyFormatter.fenToCurrency(report.subsidyFen)}",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.secondary
                            )
                        }
                    }
                }
            }
        }

        // 底部免责声明
        item {
            Text(
                text = "提示：完成度仅作个人规律就餐与食堂消费标尺参考，实际「瑞华暖心饭卡」资助以学校大数据模型及学院审核为准。",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 6.dp)
            )
        }
    }
}

@Composable
private fun WarmCardHeroCard(report: WarmCardReport) {
    val onTrack = report.projectedCount >= report.targetCount &&
        report.projectedSpendFen <= report.targetSpendFen

    val targetBadgeBg = when {
        !report.isCurrentMonth -> MaterialTheme.colorScheme.primaryContainer
        report.isEarlyMonth -> MaterialTheme.colorScheme.surfaceContainerHigh
        onTrack -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.errorContainer
    }
    val targetBadgeFg = when {
        !report.isCurrentMonth -> MaterialTheme.colorScheme.onPrimaryContainer
        report.isEarlyMonth -> MaterialTheme.colorScheme.onSurfaceVariant
        onTrack -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.error
    }
    val badgeBg by animateColorAsState(targetValue = targetBadgeBg, animationSpec = tween(260), label = "badge_bg")
    val badgeFg by animateColorAsState(targetValue = targetBadgeFg, animationSpec = tween(260), label = "badge_fg")
    val badgeText = when {
        !report.isCurrentMonth -> "共 ${report.canteenCount} 次"
        report.isEarlyMonth -> "月初样本较少 · 3日后预测"
        onTrack -> "稳步达标 · 预计 ${report.projectedCount} 次"
        else -> "进度偏慢 · 预计 ${report.projectedCount} 次"
    }

    val animatedCountProgress by animateFloatAsState(
        targetValue = report.countProgress.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "count_progress"
    )
    val animatedAmountRatio by animateFloatAsState(
        targetValue = report.amountRatio.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
        label = "amount_ratio"
    )

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "暖心饭卡完成度", style = MaterialTheme.typography.titleMedium)
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(badgeBg)
                        .padding(horizontal = 10.dp, vertical = 4.dp)
                ) {
                    AnimatedContent(
                        targetState = badgeText,
                        transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(140)) },
                        label = "badge_text_anim"
                    ) { text ->
                        Text(text = text, style = MaterialTheme.typography.labelMedium, color = badgeFg)
                    }
                }
            }

            // 次数进度
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "食堂就餐次数基准（≥ ${report.targetCount} 次）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${report.canteenCount} / ${report.targetCount} 次",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedCountProgress },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.primary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            // 金额基准
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom
                ) {
                    Text(
                        text = "月度金额基准（≤ ${MoneyFormatter.fenToCurrency(report.targetSpendFen)}）",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        text = "${MoneyFormatter.fenToCurrency(report.canteenSpendFen)} / ¥${report.targetSpendFen / 100}",
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                LinearProgressIndicator(
                    progress = { animatedAmountRatio },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(RoundedCornerShape(999.dp)),
                    color = MaterialTheme.colorScheme.secondary,
                    trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                )
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            Row(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (report.isCurrentMonth) "月底预计消费" else "当月食堂消费",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = when {
                            !report.isCurrentMonth -> MoneyFormatter.fenToCurrency(report.canteenSpendFen)
                            report.isEarlyMonth -> "数据积累中"
                            else -> MoneyFormatter.fenToCurrency(report.projectedSpendFen)
                        },
                        style = MaterialTheme.typography.titleMedium
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "食堂单餐均价",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = MoneyFormatter.fenToCurrency(report.avgPerMealFen),
                        style = MaterialTheme.typography.titleMedium
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyMealsCard(report: WarmCardReport) {
    val today = remember { BeijingTime.today() }
    val pageCount = report.daysPassed.coerceAtLeast(1)
    val defaultDay = if (report.isCurrentMonth) {
        today.dayOfMonth.coerceIn(1, pageCount)
    } else {
        (report.dailySummaries.keys.filter { it <= pageCount }.maxOrNull() ?: pageCount)
            .coerceIn(1, pageCount)
    }
    val defaultPage = (defaultDay - 1).coerceIn(0, pageCount - 1)
    val scope = rememberCoroutineScope()

    key(report.yearMonth, pageCount) {
        val pagerState = rememberPagerState(
            initialPage = defaultPage,
            pageCount = { pageCount }
        )
        val currentDay = (pagerState.currentPage + 1).coerceIn(1, pageCount)
        val isViewingToday = report.isCurrentMonth && currentDay == today.dayOfMonth
        val canJumpBack = pagerState.currentPage != defaultPage

        Card(
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = if (isViewingToday) {
                        "今日 · ${report.yearMonth.monthValue}月${currentDay}日"
                    } else {
                        "${report.yearMonth.monthValue}月${currentDay}日"
                    },
                    style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                    color = if (canJumpBack) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable(enabled = canJumpBack) {
                            scope.launch {
                                pagerState.animateScrollToPage(defaultPage)
                            }
                        }
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                )

                HorizontalPager(
                    state = pagerState,
                    pageSpacing = 12.dp,
                    modifier = Modifier.fillMaxWidth()
                ) { page ->
                    val day = page + 1
                    val daySummary = report.dailySummaryOf(day)

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        // 当日总消费摘要条
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "当日总消费",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = MoneyFormatter.fenToCurrency(daySummary.totalSpendFen),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }

                        // 四餐花费卡片
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            MealPeriod.entries.forEach { period ->
                                val fen = daySummary.mealSpendFen[period] ?: 0L
                                val cnt = daySummary.mealCounts[period] ?: 0
                                val done = fen > 0L
                                Surface(
                                    modifier = Modifier.weight(1f),
                                    shape = RoundedCornerShape(14.dp),
                                    color = if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface,
                                    border = if (done) null else BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 10.dp, horizontal = 4.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Text(
                                            text = if (cnt > 1) "${period.label}·${cnt}次" else period.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (done) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = if (done) MoneyFormatter.fenToCurrency(fen) else "未消费",
                                            style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                            color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
