package com.njust.warmcard.core.common

import com.njust.warmcard.domain.model.MealPeriod
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.YearMonth
import java.time.ZoneId
import java.time.format.DateTimeFormatter

object BeijingTime {
    val ZONE: ZoneId = ZoneId.of("Asia/Shanghai")
    private val DATE_TIME_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")
    private val DATE_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
    private val TIME_HM_FORMATTER: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm")

    fun now(): LocalDateTime = LocalDateTime.now(ZONE)

    fun today(): LocalDate = LocalDate.now(ZONE)

    fun currentYearMonth(): YearMonth = YearMonth.now(ZONE)

    fun parseDateTime(jndatetimeStr: String): LocalDateTime {
        return LocalDateTime.parse(jndatetimeStr.trim(), DATE_TIME_FORMATTER)
    }

    fun toEpochMilli(jndatetimeStr: String): Long {
        return parseDateTime(jndatetimeStr).atZone(ZONE).toInstant().toEpochMilli()
    }

    fun extractYearMonth(jndatetimeStr: String): String {
        return jndatetimeStr.trim().take(7)
    }

    fun formatDate(date: LocalDate): String = date.format(DATE_FORMATTER)

    fun formatHm(jndatetimeStr: String): String {
        return runCatching { parseDateTime(jndatetimeStr).format(TIME_HM_FORMATTER) }
            .getOrElse { jndatetimeStr.substringAfter(' ').take(5) }
    }

    /**
     * 按南理工 frontInfo 官方餐次配置切分（依据北京时间 jndatetimeStr）：
     * - 早餐：00:00 – 09:59
     * - 午餐：10:00 – 15:59
     * - 晚餐：16:00 – 20:59
     * - 夜宵：21:00 – 23:59
     */
    fun mealPeriodOf(jndatetimeStr: String): MealPeriod {
        val hour = runCatching { parseDateTime(jndatetimeStr).hour }.getOrDefault(12)
        return when (hour) {
            in 0..9 -> MealPeriod.BREAKFAST
            in 10..15 -> MealPeriod.LUNCH
            in 16..20 -> MealPeriod.DINNER
            else -> MealPeriod.SUPPER
        }
    }
}
