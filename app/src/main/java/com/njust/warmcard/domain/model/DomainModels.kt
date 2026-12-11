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
    val cardName: String,
    val departmentName: String
)

data class WarmCardReport(
    val yearMonth: YearMonth,
    val daysTotal: Int,
    val daysPassed: Int,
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
    val topMerchants: List<MerchantRank>
)

data class MerchantRank(
    val merchantName: String,
    val count: Int,
    val totalFen: Long
)
