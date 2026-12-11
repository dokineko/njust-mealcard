package com.njust.warmcard.core.common

import java.math.BigDecimal
import java.math.RoundingMode

object MoneyFormatter {
    private val HUNDRED = BigDecimal(100)

    /** 将单位为「分」的整数格式化为保留两位小数的「元」字符串（如 1230 -> "12.30"） */
    fun fenToYuanString(fen: Long): String {
        return BigDecimal.valueOf(fen)
            .divide(HUNDRED, 2, RoundingMode.HALF_UP)
            .toPlainString()
    }

    /** 带货币符号格式化（如 1230 -> "¥12.30"） */
    fun fenToCurrency(fen: Long): String = "¥${fenToYuanString(fen)}"
}
