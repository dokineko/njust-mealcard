package com.njust.warmcard.domain.usecase

import com.njust.warmcard.core.database.entity.MerchantRuleEntity

/**
 * 商户名称清洗与三级食堂分类判定引擎：
 * 1. 用户手动覆盖规则（按 toAccount）最高优先；
 * 2. 非食堂黑名单关键词次优先；
 * 3. 食堂白名单与默认餐饮兜底。
 */
object MerchantClassifier {

    private val NON_CANTEEN_KEYWORDS = listOf(
        "电子账户", "购电", "用电", "水电", "电控", "电费", "电表", "充电",
        "水控", "热水", "饮水", "空调", "宿舍", "公寓", "浴",
        "超市", "便利", "网费", "校园网", "打印", "洗衣", "校车",
        "医院", "理发", "书店", "教材", "快递", "转账", "代扣"
    )

    private val PAY_SUFFIX_REGEX = Regex(
        "-(微信支付缴费|支付宝支付缴费|聚合支付缴费|微信支付|支付宝支付|二维码支付|实体卡消费|校园卡扣款)$"
    )

    fun cleanMerchantName(resume: String): String {
        val cleaned = resume.trim().replace(PAY_SUFFIX_REGEX, "").trim()
        return cleaned.ifEmpty { resume.trim() }
    }

    fun isCanteenByDefault(resume: String): Boolean {
        val cleaned = cleanMerchantName(resume)
        return NON_CANTEEN_KEYWORDS.none { keyword -> cleaned.contains(keyword) }
    }

    fun classify(resume: String, rule: MerchantRuleEntity?): Pair<Boolean, Boolean> {
        if (rule != null && rule.isUserOverridden) {
            return rule.isCanteen to true
        }
        return isCanteenByDefault(resume) to false
    }
}
