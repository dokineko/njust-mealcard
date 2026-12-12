package com.njust.warmcard.domain.model

import java.time.YearMonth

enum class MealPeriod(val label: String) {
    BREAKFAST("早餐"),
    LUNCH("午餐"),
    DINNER("晚餐"),
    SUPPER("夜宵")
}

data class TransactionItem(
    val orderId: String,
    val tranamtFen: Long,
    val jndatetimeStr: String,
    val timestampMs: Long,
    val dayOfMonth: Int,
    val timeHm: String,
    val mealPeriod: MealPeriod,
    val resume: String,
    val merchantName: String,
    val typeId: String,
    val turnoverType: String,
    val toAccount: Long,
    val payIcon: String?,
    val isCanteen: Boolean,
    val isUserOverridden: Boolean
) {
    val isExpense: Boolean get() = typeId == "1" || typeId == "4"
    val isRecharge: Boolean get() = typeId == "2"
    val isRefund: Boolean get() = typeId == "3"
    val isSubsidy: Boolean get() = typeId == "5"
}

data class CardBalance(
    val balanceFen: Long,
    val unsettleFen: Long,
    val elecBalanceFen: Long = 0L,
    val cardName: String,
    val departmentName: String
) {
    val totalBalanceFen: Long get() = balanceFen + unsettleFen + elecBalanceFen
}

data class DailySummary(
    val dayOfMonth: Int,
    val canteenSpendFen: Long = 0L,
    val nonCanteenSpendFen: Long = 0L,
    val canteenCount: Int = 0,
    val mealSpendFen: Map<MealPeriod, Long> = MealPeriod.entries.associateWith { 0L },
    val mealCounts: Map<MealPeriod, Int> = MealPeriod.entries.associateWith { 0 }
) {
    val totalSpendFen: Long get() = canteenSpendFen + nonCanteenSpendFen
}

data class WarmCardReport(
    val yearMonth: YearMonth,
    val daysTotal: Int,
    val daysPassed: Int,
    val isCurrentMonth: Boolean = true,
    val isEarlyMonth: Boolean,
    val targetCount: Int,
    val targetSpendFen: Long,
    val canteenCount: Int,
    val canteenSpendFen: Long,
    val nonCanteenSpendFen: Long,
    val subsidyFen: Long,
    val countProgress: Float,
    val amountRatio: Float,
    val projectedCount: Int,
    val projectedSpendFen: Long,
    val avgPerMealFen: Long,
    val todayMealSpendFen: Map<MealPeriod, Long>,
    val periodCounts: Map<MealPeriod, Int>,
    val periodSpendFen: Map<MealPeriod, Long>,
    val dailyCanteenSpendFen: Map<Int, Long>,
    val dailySummaries: Map<Int, DailySummary> = emptyMap(),
    val topMerchants: List<MerchantRank>
) {
    fun dailySummaryOf(day: Int): DailySummary {
        return dailySummaries[day] ?: DailySummary(dayOfMonth = day)
    }
}

data class MerchantRank(
    val merchantName: String,
    val count: Int,
    val totalFen: Long
)
