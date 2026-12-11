package com.njust.warmcard.feature.settings

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.njust.warmcard.core.common.MoneyFormatter
import com.njust.warmcard.core.database.entity.MerchantRuleEntity
import com.njust.warmcard.core.settings.AppThemePalette
import com.njust.warmcard.core.settings.UserSettings
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    settings: UserSettings,
    overriddenRules: List<MerchantRuleEntity>,
    isSyncing: Boolean,
    onBack: () -> Unit,
    onTargetCountChange: (Int) -> Unit,
    onTargetSpendFenChange: (Long) -> Unit,
    onMergeMealsChange: (Boolean) -> Unit,
    onThemePaletteChange: (AppThemePalette) -> Unit,
    onToggleRule: (MerchantRuleEntity, Boolean) -> Unit,
    onResetRule: (Long) -> Unit,
    onSyncRecent3Months: () -> Unit,
    onLogout: () -> Unit
) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("设置与规则管理", style = MaterialTheme.typography.titleMedium) },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "返回")
                    }
                }
            )
        }
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // 1. 主题配色
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "主题配色", style = MaterialTheme.typography.titleMedium)
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            AppThemePalette.entries.forEach { palette ->
                                FilterChip(
                                    selected = settings.themePalette == palette,
                                    onClick = { onThemePaletteChange(palette) },
                                    label = { Text(palette.label) }
                                )
                            }
                        }
                    }
                }
            }

            // 2. 暖心饭卡统计口径配置
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Text(text = "暖心饭卡统计口径", style = MaterialTheme.typography.titleMedium)

                        Column {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("月度食堂次数基准", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "${settings.targetCount} 次",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Slider(
                                value = settings.targetCount.toFloat(),
                                onValueChange = { onTargetCountChange((it / 5f).roundToInt() * 5) },
                                valueRange = 30f..90f,
                                steps = 11
                            )
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text("月度金额基准线", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    MoneyFormatter.fenToCurrency(settings.targetSpendFen),
                                    style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Bold),
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                listOf(42_000L, 63_000L, 75_000L, 90_000L).forEach { preset ->
                                    FilterChip(
                                        selected = settings.targetSpendFen == preset,
                                        onClick = { onTargetSpendFenChange(preset) },
                                        label = { Text("¥${preset / 100}") }
                                    )
                                }
                            }
                        }

                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text("同餐次 20 分钟内合并计数", style = MaterialTheme.typography.bodyMedium)
                                Text(
                                    "如打菜后顺手买豆浆/馒头，合并计为 1 顿",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Switch(
                                checked = settings.mergeMealsWithin20Min,
                                onCheckedChange = onMergeMealsChange
                            )
                        }
                    }
                }
            }

            // 3. 商户分类自定义规则管理
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "自定义商户分类（${overriddenRules.size}）",
                            style = MaterialTheme.typography.titleMedium
                        )
                        if (overriddenRules.isEmpty()) {
                            Text(
                                text = "暂未手动覆盖任何商户分类。可在「流水」页点击任意记录进行切换。",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        } else {
                            overriddenRules.forEachIndexed { idx, rule ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(rule.sampleName, style = MaterialTheme.typography.bodyMedium)
                                        Text(
                                            "账号 ${rule.toAccount} · ${if (rule.isCanteen) "计入食堂" else "已排除"}",
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    Switch(
                                        checked = rule.isCanteen,
                                        onCheckedChange = { onToggleRule(rule, it) }
                                    )
                                    IconButton(onClick = { onResetRule(rule.toAccount) }) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "恢复默认",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (idx < overriddenRules.lastIndex) {
                                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                }
                            }
                        }
                    }
                }
            }

            // 4. 历史归档与账号管理
            item {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(text = "数据与账号", style = MaterialTheme.typography.titleMedium)
                        OutlinedButton(
                            onClick = onSyncRecent3Months,
                            enabled = !isSyncing,
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(if (isSyncing) "正在同步近 3 个月账单..." else "一键归档近 3 个月历史账单")
                        }
                        Button(
                            onClick = onLogout,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.error
                            ),
                            shape = RoundedCornerShape(14.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("退出登录并清除本地加密凭据")
                        }
                    }
                }
            }
        }
    }
}
