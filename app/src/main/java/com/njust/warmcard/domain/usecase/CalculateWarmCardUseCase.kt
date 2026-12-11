package com.njust.warmcard.domain.usecase

import com.njust.warmcard.domain.model.MealPeriod
import com.njust.warmcard.domain.model.MerchantRank
import com.njust.warmcard.domain.model.TransactionItem
import com.njust.warmcard.domain.model.WarmCardReport
import java.time.LocalDate
import java.time.YearMonth
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.roundToLong

class CalculateWarmCardUseCase {

    companion object {
        const val DEFAULT_TARGET_COUNT = 60
        const val DEFAULT_TARGET_SPEND_FEN = 75_000L // 750.00 元
        private const val MERGE_WINDOW_MS = 20L * 60L * 1000L
    }

    fun execute(
        yearMonth: YearMonth,
        transactions: List<TransactionItem>,
        today: LocalDate,
        targetCount: Int = DEFAULT_TARGET_COUNT,
        targetSpendFen: Long = DEFAULT_TARGET_SPEND_FEN,
        mergeMealsWithin20Min: Boolean = false
    ): WarmCardReport {
        val daysTotal = yearMonth.lengthOfMonth()
        val isCurrentMonth = YearMonth.from(today) == yearMonth
        val daysPassed = if (isCurrentMonth) max(1, today.dayOfMonth) else daysTotal
        val isEarlyMonth = isCurrentMonth && daysPassed < 3

        var rawCanteenCount = 0
        var canteenSpendFen = 0L
        var nonCanteenSpendFen = 0L
        var subsidyFen = 0L

        val todayMealSpend = MealPeriod.entries.associateWith { 0L }.toMutableMap()
        val periodCounts = MealPeriod.entries.associateWith { 0 }.toMutableMap()
        val periodSpend = MealPeriod.entries.associateWith { 0L }.toMutableMap()
        val dailySpend = mutableMapOf<Int, Long>()
        val merchantAgg = mutableMapOf<String, Pair<Int, Long>>()

        val canteenExpenses = mutableListOf<TransactionItem>()
        val refunds = mutableListOf<TransactionItem>()

        for (tx in transactions) {
            when {
                tx.isSubsidy -> subsidyFen += tx.tranamtFen
                tx.isExpense -> {
                    if (tx.isCanteen) {
                        canteenExpenses += tx
                        rawCanteenCount += 1
                        canteenSpendFen += tx.tranamtFen
                        periodCounts[tx.mealPeriod] = (periodCounts[tx.mealPeriod] ?: 0) + 1
                        periodSpend[tx.mealPeriod] = (periodSpend[tx.mealPeriod] ?: 0L) + tx.tranamtFen
                        dailySpend[tx.dayOfMonth] = (dailySpend[tx.dayOfMonth] ?: 0L) + tx.tranamtFen
                        val prev = merchantAgg[tx.merchantName] ?: (0 to 0L)
                        merchantAgg[tx.merchantName] = (prev.first + 1) to (prev.second + tx.tranamtFen)
                        if (isCurrentMonth && tx.dayOfMonth == today.dayOfMonth) {
                            todayMealSpend[tx.mealPeriod] = (todayMealSpend[tx.mealPeriod] ?: 0L) + tx.tranamtFen
                        }
                    } else {
                        nonCanteenSpendFen += tx.tranamtFen
                    }
                }
                tx.isRefund -> refunds += tx
            }
        }

        // 退款抵扣：按商户归属扣减金额；若同日同商户存在等额消费则同步减 1 次计数
        var refundedCanteenCount = 0
        for (refund in refunds) {
            if (refund.isCanteen) {
                canteenSpendFen = max(0L, canteenSpendFen - refund.tranamtFen)
                val matchedFullExpense = canteenExpenses.any {
                    it.toAccount == refund.toAccount &&
                        it.dayOfMonth == refund.dayOfMonth &&
                        it.tranamtFen == refund.tranamtFen
                }
                if (matchedFullExpense) {
                    refundedCanteenCount += 1
                }
            } else {
                nonCanteenSpendFen = max(0L, nonCanteenSpendFen - refund.tranamtFen)
            }
        }

        val effectiveRawCount = if (mergeMealsWithin20Min) {
            countMergedMeals(canteenExpenses)
        } else {
            rawCanteenCount
        }
        val netCanteenCount = max(0, effectiveRawCount - refundedCanteenCount)
        val countProgress = min(netCanteenCount.toFloat() / targetCount.toFloat(), 1f)
        val amountRatio = canteenSpendFen.toFloat() / targetSpendFen.toFloat()
        val projectedCount = (netCanteenCount.toDouble() * daysTotal / daysPassed).roundToInt()
        val projectedSpendFen = (canteenSpendFen.toDouble() * daysTotal / daysPassed).roundToLong()
        val avgPerMealFen = if (netCanteenCount > 0) canteenSpendFen / netCanteenCount else 0L

        val topMerchants = merchantAgg.entries
            .map { (name, pair) -> MerchantRank(name, pair.first, pair.second) }
            .sortedWith(compareByDescending<MerchantRank> { it.count }.thenByDescending { it.totalFen })
            .take(5)

        return WarmCardReport(
            yearMonth = yearMonth,
            daysTotal = daysTotal,
            daysPassed = daysPassed,
            isEarlyMonth = isEarlyMonth,
            targetCount = targetCount,
            targetSpendFen = targetSpendFen,
            canteenCount = netCanteenCount,
            canteenSpendFen = canteenSpendFen,
            nonCanteenSpendFen = nonCanteenSpendFen,
            subsidyFen = subsidyFen,
            countProgress = countProgress,
            amountRatio = amountRatio,
            projectedCount = projectedCount,
            projectedSpendFen = projectedSpendFen,
            avgPerMealFen = avgPerMealFen,
            todayMealSpendFen = todayMealSpend,
            periodCounts = periodCounts,
            periodSpendFen = periodSpend,
            dailyCanteenSpendFen = dailySpend,
            topMerchants = topMerchants
        )
    }

    /** 同一天、同一餐次且相邻间隔 <= 20 分钟的多次食堂刷卡合并计为 1 次就餐 */
    private fun countMergedMeals(canteenExpenses: List<TransactionItem>): Int {
        if (canteenExpenses.isEmpty()) return 0
        val sorted = canteenExpenses.sortedBy { it.timestampMs }
        var count = 0
        var lastDay = -1
        var lastPeriod: MealPeriod? = null
        var lastTs = Long.MIN_VALUE
        for (tx in sorted) {
            val isSameMealWindow = tx.dayOfMonth == lastDay &&
                tx.mealPeriod == lastPeriod &&
                (tx.timestampMs - lastTs) in 0L..MERGE_WINDOW_MS
            if (!isSameMealWindow) {
                count += 1
            }
            lastDay = tx.dayOfMonth
            lastPeriod = tx.mealPeriod
            lastTs = tx.timestampMs
        }
        return count
    }
}
