package com.njust.warmcard.core.network.dto

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.longOrNull
import kotlin.math.roundToLong

@Serializable
data class ApiEnvelope<T>(
    val code: Int = 0,
    val success: Boolean = false,
    val msg: String? = null,
    val data: T? = null
)

@Serializable
data class TurnoverPageDto(
    val total: Int = 0,
    val size: Int = 0,
    val current: Int = 1,
    val pages: Int = 1,
    val records: List<TurnoverRecordDto> = emptyList()
)

@Serializable
data class TurnoverRecordDto(
    val tranamt: Long = 0L,
    val jndatetime: String? = null,
    val jndatetimeStr: String = "",
    val effectdateStr: String? = null,
    val resume: String = "",
    val turnoverType: String = "",
    val typeId: String = "",
    val toAccount: Long = 0L,
    val posCode: Int = 0,
    val payIcon: String? = null,
    val orderId: String = "",
    val cardBalance: Long = 0L
)

@Serializable
data class TurnoverCountDto(
    val income: Double = 0.0,
    val expenses: Double = 0.0
)

@Serializable
data class CardQueryDataDto(
    val card: List<JsonObject> = emptyList()
)

data class ParsedCardInfo(
    val dbBalanceFen: Long,
    val unsettleFen: Long,
    val elecBalanceFen: Long,
    val cardName: String,
    val departmentName: String
) {
    val totalBalanceFen: Long get() = dbBalanceFen + unsettleFen + elecBalanceFen
}

object CardBalanceParser {

    fun parseBestCard(cards: List<JsonObject>): ParsedCardInfo? {
        if (cards.isEmpty()) return null
        val parsed = cards.map { parseCard(it) }
        return parsed.firstOrNull { it.totalBalanceFen > 0L } ?: parsed.first()
    }

    fun parseCard(obj: JsonObject): ParsedCardInfo {
        var dbBalance = obj.fenOf("db_balance")
            ?: obj.fenOf("card_balance")
            ?: obj.fenOf("balance")
            ?: 0L
        val unsettle = obj.fenOf("unsettle_amount")
            ?: obj.fenOf("unsettle_amt")
            ?: 0L
        var elecBalance = obj.fenOf("elec_accamt")
            ?: obj.fenOf("elec_balance")
            ?: obj.fenOf("ele_balance")
            ?: 0L

        val accInfo = obj["accinfo"] as? JsonArray
        if (accInfo != null && accInfo.isNotEmpty()) {
            val accEntries = accInfo.mapNotNull { it as? JsonObject }
            if (elecBalance == 0L) {
                val elecEntry = accEntries.firstOrNull { entry ->
                    val name = entry.strOf("name").orEmpty()
                    val type = entry.strOf("type").orEmpty()
                    name.contains("电子") || name.contains("虚拟") || type == "001"
                }
                elecBalance = elecEntry?.fenOf("balance") ?: 0L
            }
            if (dbBalance == 0L && unsettle == 0L && elecBalance == 0L) {
                val sumFromAcc = accEntries.sumOf { it.fenOf("balance") ?: 0L }
                if (sumFromAcc > 0L) {
                    dbBalance = sumFromAcc
                }
            }
        }

        return ParsedCardInfo(
            dbBalanceFen = dbBalance,
            unsettleFen = unsettle,
            elecBalanceFen = elecBalance,
            cardName = obj.strOf("cardname").orEmpty(),
            departmentName = obj.strOf("department_name").orEmpty()
        )
    }

    private fun JsonObject.strOf(key: String): String? {
        return (this[key] as? JsonPrimitive)?.contentOrNull?.trim()
    }

    private fun JsonObject.fenOf(key: String): Long? {
        val el: JsonElement = this[key] ?: return null
        val prim = el as? JsonPrimitive ?: return null
        prim.longOrNull?.let { return it }
        prim.doubleOrNull?.let { return it.roundToLong() }
        val text = prim.contentOrNull?.trim().orEmpty()
        if (text.isEmpty()) return null
        return text.toLongOrNull() ?: text.toDoubleOrNull()?.roundToLong()
    }
}
