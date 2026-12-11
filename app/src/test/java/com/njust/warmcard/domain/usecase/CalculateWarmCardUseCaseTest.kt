package com.njust.warmcard.domain.usecase

import com.njust.warmcard.core.common.MoneyFormatter
import com.njust.warmcard.core.database.entity.MerchantRuleEntity
import com.njust.warmcard.domain.model.MealPeriod
import com.njust.warmcard.domain.model.TransactionItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.YearMonth

class CalculateWarmCardUseCaseTest {

    private val useCase = CalculateWarmCardUseCase()

    @Test
    fun `merchant classifier prioritizes user override over default keywords`() {
        assertEquals("明苑自选组", MerchantClassifier.cleanMerchantName("明苑自选组-微信支付缴费"))
        assertFalse(MerchantClassifier.isCanteenByDefault("教育超市-微信支付缴费"))
        assertTrue(MerchantClassifier.isCanteenByDefault("明苑自选组-微信支付缴费"))

        val overrideRule = MerchantRuleEntity(
            toAccount = 1000888L,
            sampleName = "教育超市",
            isCanteen = true,
            isUserOverridden = true,
            updatedAtMs = 1L
        )
        val (isCanteen, isOverridden) = MerchantClassifier.classify("教育超市-微信支付缴费", overrideRule)
        assertTrue(isCanteen)
        assertTrue(isOverridden)
    }

    @Test
    fun `report deducts matching full refund and separates subsidy and non-canteen`() {
        val ym = YearMonth.of(2026, 12)
        val today = LocalDate.of(2026, 12, 11)
        val items = listOf(
            sampleTx("1", 1230, 11, MealPeriod.DINNER, "1", 1001, isCanteen = true),
            sampleTx("2", 1450, 11, MealPeriod.LUNCH, "4", 1002, isCanteen = true),
            // 同日同商户等额退款，应扣减金额并减 1 次计数
            sampleTx("3", 1450, 11, MealPeriod.LUNCH, "3", 1002, isCanteen = true),
            // 非食堂消费
            sampleTx("4", 890, 10, MealPeriod.SUPPER, "4", 2001, isCanteen = false),
            // 补助入账
            sampleTx("5", 5000, 1, MealPeriod.LUNCH, "5", 3001, isCanteen = false)
        )

        val report = useCase.execute(yearMonth = ym, transactions = items, today = today)

        assertEquals(1, report.canteenCount)
        assertEquals(1230L, report.canteenSpendFen)
        assertEquals(890L, report.nonCanteenSpendFen)
        assertEquals(5000L, report.subsidyFen)
        assertEquals("¥12.30", MoneyFormatter.fenToCurrency(report.avgPerMealFen))
        assertFalse(report.isEarlyMonth)
    }

    @Test
    fun `early month flag is enabled when daysPassed is less than 3`() {
        val report = useCase.execute(
            yearMonth = YearMonth.of(2026, 12),
            transactions = emptyList(),
            today = LocalDate.of(2026, 12, 2)
        )
        assertTrue(report.isEarlyMonth)
        assertEquals(2, report.daysPassed)
    }

    @Test
    fun `mergeMealsWithin20Min merges swipes within 20 minutes in same meal period`() {
        val baseTs = 1_700_000_000_000L
        val items = listOf(
            sampleTx("a", 1200, 11, MealPeriod.LUNCH, "4", 1001, isCanteen = true, ts = baseTs),
            // 10 分钟后买豆浆，同餐次合并
            sampleTx("b", 250, 11, MealPeriod.LUNCH, "4", 1002, isCanteen = true, ts = baseTs + 10 * 60_000L),
            // 35 分钟后再次刷卡，不合并
            sampleTx("c", 600, 11, MealPeriod.LUNCH, "4", 1003, isCanteen = true, ts = baseTs + 45 * 60_000L)
        )
        val merged = useCase.execute(
            yearMonth = YearMonth.of(2026, 12),
            transactions = items,
            today = LocalDate.of(2026, 12, 11),
            mergeMealsWithin20Min = true
        )
        val raw = useCase.execute(
            yearMonth = YearMonth.of(2026, 12),
            transactions = items,
            today = LocalDate.of(2026, 12, 11),
            mergeMealsWithin20Min = false
        )
        assertEquals(2, merged.canteenCount)
        assertEquals(3, raw.canteenCount)
        assertEquals(2050L, merged.canteenSpendFen)
    }

    private fun sampleTx(
        id: String,
        fen: Long,
        day: Int,
        period: MealPeriod,
        typeId: String,
        toAccount: Long,
        isCanteen: Boolean,
        ts: Long = day * 86_400_000L
    ) = TransactionItem(
        orderId = id,
        tranamtFen = fen,
        jndatetimeStr = "2026-12-${day.toString().padStart(2, '0')} 12:00:00",
        timestampMs = ts,
        dayOfMonth = day,
        timeHm = "12:00",
        mealPeriod = period,
        resume = "窗口$toAccount",
        merchantName = "窗口$toAccount",
        typeId = typeId,
        turnoverType = "测试",
        toAccount = toAccount,
        payIcon = null,
        isCanteen = isCanteen,
        isUserOverridden = false
    )
}
