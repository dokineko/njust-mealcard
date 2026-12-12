package com.njust.warmcard.feature.transactions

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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ArrowDropDown
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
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
import com.njust.warmcard.feature.main.MainUiState
import com.njust.warmcard.feature.main.TransactionFilter
import com.njust.warmcard.ui.components.YearMonthPickerDialog
import java.time.YearMonth

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TransactionsScreen(
    uiState: MainUiState,
    onSelectMonth: (YearMonth) -> Unit,
    onFilterChange: (TransactionFilter) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleMerchantCanteen: (TransactionItem, Boolean) -> Unit
) {
    var selectedItem by remember { mutableStateOf<TransactionItem?>(null) }
    var showMonthPicker by remember { mutableStateOf(false) }

    if (showMonthPicker) {
        YearMonthPickerDialog(
            selectedMonth = uiState.selectedMonth,
            onDismiss = { showMonthPicker = false },
            onSelectMonth = onSelectMonth
        )
    }

    val filtered = remember(uiState.transactions, uiState.filter, uiState.searchQuery) {
        val q = uiState.searchQuery.trim().lowercase()
        uiState.transactions.filter { tx ->
            val matchFilter = when (uiState.filter) {
                TransactionFilter.ALL -> true
                TransactionFilter.CANTEEN -> tx.isExpense && tx.isCanteen
                TransactionFilter.NON_CANTEEN -> tx.isExpense && !tx.isCanteen
                TransactionFilter.SUBSIDY -> tx.isSubsidy || tx.isRecharge
            }
            val matchQuery = q.isEmpty() ||
                tx.merchantName.lowercase().contains(q) ||
                tx.resume.lowercase().contains(q)
            matchFilter && matchQuery
        }
    }

    val groupedByDay = remember(filtered) {
        filtered.groupBy { it.dayOfMonth }.toSortedMap(compareByDescending { it })
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(text = "账单流水", style = MaterialTheme.typography.titleLarge)
                Text(
                    text = "点击任意条可改归类",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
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
                        text = "${uiState.selectedMonth.year}年${uiState.selectedMonth.monthValue}月",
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

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = onSearchChange,
            placeholder = { Text("搜索食堂窗口或商户...", style = MaterialTheme.typography.bodySmall) },
            trailingIcon = if (uiState.searchQuery.isNotEmpty()) {
                {
                    IconButton(onClick = { onSearchChange("") }) {
                        Icon(Icons.Outlined.Close, contentDescription = "清空搜索")
                    }
                }
            } else {
                null
            },
            singleLine = true,
            shape = RoundedCornerShape(16.dp),
            modifier = Modifier.fillMaxWidth()
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            TransactionFilter.entries.forEach { f ->
                FilterChip(
                    selected = uiState.filter == f,
                    onClick = { onFilterChange(f) },
                    label = { Text(f.label, style = MaterialTheme.typography.labelMedium) }
                )
            }
        }

        if (groupedByDay.isEmpty()) {
            Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    text = "暂无符合条件的流水记录",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = 16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                groupedByDay.forEach { (day, itemsInDay) ->
                    item(key = "header_$day") {
                        val daySummary = uiState.report?.dailySummaryOf(day)
                        val mealBreakdownText = daySummary?.let { summary ->
                            MealPeriod.entries.mapNotNull { period ->
                                val fen = summary.mealSpendFen[period] ?: 0L
                                if (fen > 0L) {
                                    val shortLabel = period.label.first()
                                    "$shortLabel ${MoneyFormatter.fenToCurrency(fen)}"
                                } else {
                                    null
                                }
                            }.joinToString(" · ")
                        }.orEmpty()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .animateItem()
                                .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "${uiState.selectedMonth.monthValue}月${day}日",
                                    style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                if (daySummary != null && daySummary.totalSpendFen > 0L) {
                                    Text(
                                        text = if (daySummary.nonCanteenSpendFen > 0L) {
                                            "共 ${MoneyFormatter.fenToCurrency(daySummary.totalSpendFen)}（食堂 ${MoneyFormatter.fenToCurrency(daySummary.canteenSpendFen)}）"
                                        } else {
                                            "当日支出 ${MoneyFormatter.fenToCurrency(daySummary.totalSpendFen)}"
                                        },
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            if (mealBreakdownText.isNotEmpty()) {
                                Text(
                                    text = mealBreakdownText,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                    items(itemsInDay, key = { it.orderId }) { tx ->
                        TransactionRowCard(
                            item = tx,
                            modifier = Modifier.animateItem(),
                            onClick = { selectedItem = tx }
                        )
                    }
                }
            }
        }
    }

    selectedItem?.let { item ->
        val sheetState = rememberModalBottomSheetState()
        ModalBottomSheet(
            onDismissRequest = { selectedItem = null },
            sheetState = sheetState
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 28.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(text = item.merchantName, style = MaterialTheme.typography.titleMedium)
                Text(
                    text = "原始摘要：${item.resume}\n商户账号 ID：${item.toAccount} · ${item.jndatetimeStr}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                if (item.isSubsidy || item.isRecharge) {
                    Text(
                        text = "该记录属于「${item.turnoverType}」，独立统计，不计入食堂消费支出。",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.secondary
                    )
                } else {
                    Card(
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "计入「暖心饭卡」食堂统计",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold)
                                )
                                Text(
                                    text = "按商户账号永久记住，并立即重算全月进度",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = item.isCanteen,
                                onCheckedChange = { checked ->
                                    onToggleMerchantCanteen(item, checked)
                                    selectedItem = null
                                }
                            )
                        }
                    }
                }
                Spacer(Modifier.height(4.dp))
            }
        }
    }
}

@Composable
private fun TransactionRowCard(
    item: TransactionItem,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val amountPrefix = if (item.isSubsidy || item.isRecharge || item.isRefund) "+" else "-"
    val amountColor = if (item.isSubsidy || item.isRecharge || item.isRefund) {
        MaterialTheme.colorScheme.secondary
    } else {
        MaterialTheme.colorScheme.onSurface
    }

    val (badgeText, badgeBg, badgeFg) = when {
        item.isSubsidy -> Triple(
            "补助",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        item.isRecharge -> Triple(
            "充值",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        item.isRefund -> Triple(
            "退款",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer
        )
        item.isCanteen -> Triple(
            "计入食堂",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer
        )
        else -> Triple(
            "已排除",
            MaterialTheme.colorScheme.surfaceContainerHigh,
            MaterialTheme.colorScheme.onSurfaceVariant
        )
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        modifier = modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                Text(
                    text = item.merchantName,
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (item.isExpense && item.isCanteen) {
                        "${item.timeHm} · ${item.mealPeriod.label} · ${item.turnoverType}"
                    } else {
                        "${item.timeHm} · ${item.turnoverType}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = "$amountPrefix${MoneyFormatter.fenToCurrency(item.tranamtFen)}",
                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                    color = amountColor
                )
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(999.dp))
                        .background(badgeBg)
                        .padding(horizontal = 8.dp, vertical = 2.dp)
                ) {
                    Text(text = badgeText, style = MaterialTheme.typography.labelMedium, color = badgeFg)
                }
            }
        }
    }
}
