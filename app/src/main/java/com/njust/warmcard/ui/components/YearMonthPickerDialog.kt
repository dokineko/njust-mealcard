package com.njust.warmcard.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.njust.warmcard.core.common.BeijingTime
import java.time.YearMonth

@Composable
fun YearMonthPickerDialog(
    selectedMonth: YearMonth,
    onDismiss: () -> Unit,
    onSelectMonth: (YearMonth) -> Unit,
    minYear: Int = 2020
) {
    val currentMonth = remember { BeijingTime.currentYearMonth() }
    var displayYear by remember(selectedMonth) { mutableIntStateOf(selectedMonth.year) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = { if (displayYear > minYear) displayYear-- },
                    enabled = displayYear > minYear,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowLeft, contentDescription = "上一年")
                }
                Text(
                    text = "${displayYear}年",
                    style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold)
                )
                IconButton(
                    onClick = { if (displayYear < currentMonth.year) displayYear++ },
                    enabled = displayYear < currentMonth.year,
                    modifier = Modifier.size(36.dp)
                ) {
                    Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "下一年")
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                for (row in 0 until 4) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        for (col in 0 until 3) {
                            val monthNum = row * 3 + col + 1
                            val candidate = YearMonth.of(displayYear, monthNum)
                            val isEnabled = !candidate.isAfter(currentMonth)
                            val isSelected = candidate == selectedMonth
                            val isCurrent = candidate == currentMonth

                            val containerColor = when {
                                isSelected -> MaterialTheme.colorScheme.primary
                                isEnabled -> MaterialTheme.colorScheme.surfaceContainerLow
                                else -> MaterialTheme.colorScheme.surfaceContainerLowest
                            }
                            val contentColor = when {
                                isSelected -> MaterialTheme.colorScheme.onPrimary
                                isEnabled -> MaterialTheme.colorScheme.onSurface
                                else -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
                            }
                            val border = when {
                                isSelected -> null
                                isCurrent -> BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary)
                                else -> BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f))
                            }

                            Surface(
                                onClick = {
                                    if (isEnabled) {
                                        onSelectMonth(candidate)
                                        onDismiss()
                                    }
                                },
                                enabled = isEnabled,
                                shape = RoundedCornerShape(12.dp),
                                color = containerColor,
                                border = border,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 4.dp),
                                    horizontalArrangement = Arrangement.Center,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        text = "${monthNum}月",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            fontWeight = if (isSelected || isCurrent) FontWeight.Bold else FontWeight.Normal
                                        ),
                                        color = contentColor,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(Modifier.height(2.dp))
                Text(
                    text = "可跨年、跨月直接切换任意历史月份账单",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.fillMaxWidth(),
                    textAlign = TextAlign.Center
                )
            }
        },
        dismissButton = {
            if (selectedMonth != currentMonth) {
                TextButton(
                    onClick = {
                        onSelectMonth(currentMonth)
                        onDismiss()
                    }
                ) {
                    Text("回到本月")
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("关闭")
            }
        }
    )
}
