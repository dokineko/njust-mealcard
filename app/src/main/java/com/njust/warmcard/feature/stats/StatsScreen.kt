package com.njust.warmcard.feature.stats

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.njust.warmcard.core.common.MoneyFormatter
import com.njust.warmcard.domain.model.MealPeriod
import com.njust.warmcard.domain.model.TransactionItem
import com.njust.warmcard.domain.model.WarmCardReport
import com.njust.warmcard.feature.main.MainUiState
import com.njust.warmcard.ui.components.YearMonthPickerDialog
import java.time.YearMonth
import kotlin.math.max

@Composable
fun StatsScreen(
    uiState: MainUiState,
    onSelectMonth: (YearMonth) -> Unit
) {
    val report = uiState.report
    var showMonthPicker by remember { mutableStateOf(false) }

    if (showMonthPicker) {
        YearMonthPickerDialog(
            selectedMonth = uiState.selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = onSelectMonth
        )
    }

    if (report == null) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "暂无统计数据",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        return
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "消费统计", style = MaterialTheme.typography.titleLarge)
                Surface(
                    onClick = { showMonthPicker = true },
                    shape = RoundedCornerShape(10.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "${report.yearMonth.year}年${report.yearMonth.monthValue}月",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Icon(
                            imageVector = Icons.Outlined.ArrowDropDown,
                            contentDescription = "切换月份",
                            modifier = Modifier.size(18.dp),
                            tint = MaterialTheme.colorScheme.primary
                        )
                    }
                }
            }
        }

        // 1. 收支结构概览
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    label = "食堂餐饮",
                    value = MoneyFormatter.fenToCurrency(report.canteenSpendFen),
                    sub = "${report.canteenCount} 次"
                )
                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    label = "非食堂支出",
                    value = MoneyFormatter.fenToCurrency(report.nonCanteenSpendFen),
                    sub = "超市/水控等"
                )
                MiniStatCard(
                    modifier = Modifier.weight(1f),
                    label = "补助入账",
                    value = "+${MoneyFormatter.fenToCurrency(report.subsidyFen)}",
                    sub = "独立统计"
                )
            }
        }

        // 2. 每日消费柱状图 + 选中日期三餐及明细
        item {
            DailySpendChartCard(
                report = report,
                transactions = uiState.transactions
            )
        }

        // 3. 三餐与夜宵分布
        item {
            MealDistributionCard(report = report)
        }

        // 4. Top 5 常去食堂窗口
        item {
            TopMerchantsCard(report = report)
        }
    }
}

@Composable
private fun MiniStatCard(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
    sub: String
) {
    Card(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = sub,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun DailySpendChartCard(
    report: WarmCardReport,
    transactions: List<TransactionItem>
) {
    val defaultDay = remember(report.yearMonth, report.daysPassed, report.dailySummaries) {
        report.dailySummaries.keys.filter { it <= report.daysPassed }.maxOrNull() ?: report.daysPassed
    }
    var selectedDay by remember(report.yearMonth, report.daysPassed) {
        mutableIntStateOf(defaultDay)
    }
    val safeDay = selectedDay.coerceIn(1, report.daysPassed)
    val days = (1..report.daysPassed).toList()
    val maxFen = max(
        3_500L,
        days.maxOfOrNull { report.dailySummaryOf(it).totalSpendFen } ?: 3_500L
    )
    val scrollState = rememberScrollState()
    LaunchedEffect(report.yearMonth, report.daysPassed) {
        scrollState.scrollTo(scrollState.maxValue)
    }

    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(text = "每日消费与三餐", style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "点击柱子查看详情",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(scrollState),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Bottom
            ) {
                days.forEach { day ->
                    val fen = report.dailySummaryOf(day).totalSpendFen
                    val targetRatio = if (fen == 0L) 0.04f else (fen.toFloat() / maxFen.toFloat()).coerceIn(0.08f, 1f)
                    val animatedRatio by animateFloatAsState(
                        targetValue = targetRatio,
                        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
                        label = "bar_height_$day"
                    )
                    val isSelected = day == safeDay
                    val barColor by animateColorAsState(
                        targetValue = when {
                            isSelected -> MaterialTheme.colorScheme.primary
                            fen > 0L -> MaterialTheme.colorScheme.primaryContainer
                            else -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        animationSpec = tween(220),
                        label = "bar_color_$day"
                    )
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier
                            .width(28.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .clickable { selectedDay = day }
                            .padding(vertical = 2.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .height(104.dp)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.BottomCenter
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(18.dp)
                                    .fillMaxHeight(animatedRatio)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(barColor)
                            )
                        }
                        Text(
                            text = day.toString(),
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outline)

            // 选中日期详情（带平滑切换与高度过渡）
            AnimatedContent(
                targetState = safeDay,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateContentSize(animationSpec = tween(260, easing = FastOutSlowInEasing)),
                transitionSpec = {
                    val forward = targetState > initialState
                    (fadeIn(tween(200)) + slideInHorizontally(tween(220, easing = FastOutSlowInEasing)) {
                        if (forward) it / 8 else -it / 8
                    }) togetherWith (fadeOut(tween(140)) + slideOutHorizontally(tween(180)) {
                        if (forward) -it / 8 else it / 8
                    })
                },
                label = "selected_day_detail"
            ) { day ->
                val daySummary = report.dailySummaryOf(day)
                val dayExpenses = remember(transactions, day) {
                    transactions
                        .filter { it.dayOfMonth == day && it.isExpense }
                        .sortedBy { it.timestampMs }
                }
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${report.yearMonth.monthValue}月${day}日 消费明细",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold)
                            )
                            Text(
                                text = "总计 ${MoneyFormatter.fenToCurrency(daySummary.totalSpendFen)}",
                                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        Text(
                            text = "食堂 ${MoneyFormatter.fenToCurrency(daySummary.canteenSpendFen)}（${daySummary.canteenCount}次） · 非食堂 ${MoneyFormatter.fenToCurrency(daySummary.nonCanteenSpendFen)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 选中日期四餐拆解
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
                                shape = RoundedCornerShape(12.dp),
                                color = if (done) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainerLow
                            ) {
                                Column(
                                    modifier = Modifier.padding(vertical = 8.dp, horizontal = 4.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(3.dp)
                                ) {
                                    Text(
                                        text = if (cnt > 1) "${period.label}·${cnt}次" else period.label,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (done) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    Text(
                                        text = if (done) MoneyFormatter.fenToCurrency(fen) else "--",
                                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.Bold),
                                        color = if (done) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                            }
                        }
                    }

                    // 选中日期逐笔消费列表
                    if (dayExpenses.isEmpty()) {
                        Text(
                            text = "当日暂无消费记录",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            dayExpenses.forEach { tx ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = if (tx.isCanteen) "${tx.timeHm} ${tx.mealPeriod.label}" else "${tx.timeHm} 非食堂",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                        Text(
                                            text = tx.merchantName,
                                            style = MaterialTheme.typography.bodySmall,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                    Spacer(Modifier.width(8.dp))
                                    Text(
                                        text = "-${MoneyFormatter.fenToCurrency(tx.tranamtFen)}",
                                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.SemiBold),
                                        color = if (tx.isCanteen) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant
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

@Composable
private fun MealDistributionCard(report: WarmCardReport) {
    val totalCount = max(1, report.periodCounts.values.sum())
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Text(text = "三餐与夜宵分布", style = MaterialTheme.typography.titleMedium)
            MealPeriod.entries.forEach { period ->
                val count = report.periodCounts[period] ?: 0
                val fen = report.periodSpendFen[period] ?: 0L
                val ratio = if (report.canteenCount > 0) count.toFloat() / totalCount.toFloat() else 0f
                val animatedRatio by animateFloatAsState(
                    targetValue = ratio.coerceIn(0f, 1f),
                    animationSpec = tween(durationMillis = 480, easing = FastOutSlowInEasing),
                    label = "meal_dist_${period.name}"
                )
                val pct = (ratio * 100).toInt()
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(text = period.label, style = MaterialTheme.typography.bodyMedium)
                        Text(
                            text = "$count 次 · ${MoneyFormatter.fenToCurrency(fen)} ($pct%)",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    LinearProgressIndicator(
                        progress = { animatedRatio },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(RoundedCornerShape(999.dp)),
                        color = MaterialTheme.colorScheme.primary,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                }
            }
        }
    }
}

@Composable
private fun TopMerchantsCard(report: WarmCardReport) {
    Card(
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Text(text = "Top 5 常去食堂窗口", style = MaterialTheme.typography.titleMedium)
            if (report.topMerchants.isEmpty()) {
                Text(
                    text = "本月暂无食堂消费记录",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            } else {
                report.topMerchants.forEachIndexed { index, item ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(22.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "${index + 1}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Text(
                                text = item.merchantName,
                                style = MaterialTheme.typography.bodyMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = "${item.count} 次 · ${MoneyFormatter.fenToCurrency(item.totalFen)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    if (index < report.topMerchants.lastIndex) {
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}
