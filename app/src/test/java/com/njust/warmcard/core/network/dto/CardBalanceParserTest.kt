package com.njust.warmcard.core.network.dto

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Test

class CardBalanceParserTest {

    private val json = Json { ignoreUnknownKeys = true; isLenient = true }

    @Test
    fun `parses elec_accamt and unsettle_amount when db_balance is zero`() {
        val raw = """
            {
              "db_balance": 0,
              "unsettle_amount": 500,
              "elec_accamt": 1000,
              "cardname": "学生卡",
              "department_name": "计算机学院"
            }
        """.trimIndent()
        val parsed = CardBalanceParser.parseCard(json.parseToJsonElement(raw).jsonObject)
        assertEquals(0L, parsed.dbBalanceFen)
        assertEquals(500L, parsed.unsettleFen)
        assertEquals(1000L, parsed.elecBalanceFen)
        assertEquals(1500L, parsed.totalBalanceFen)
    }

    @Test
    fun `falls back to accinfo electronic account without double counting`() {
        val raw = """
            {
              "db_balance": "0",
              "unsettle_amount": "0",
              "accinfo": [
                { "type": "000", "name": "校园卡", "balance": 0 },
                { "type": "001", "name": "电子账户", "balance": 1000 }
              ]
            }
        """.trimIndent()
        val parsed = CardBalanceParser.parseCard(json.parseToJsonElement(raw).jsonObject)
        assertEquals(0L, parsed.dbBalanceFen)
        assertEquals(1000L, parsed.elecBalanceFen)
        assertEquals(1000L, parsed.totalBalanceFen)

        val withBoth = """
            {
              "db_balance": 2000,
              "elec_accamt": 1000,
              "accinfo": [
                { "type": "000", "name": "校园卡", "balance": 2000 },
                { "type": "001", "name": "电子账户", "balance": 1000 }
              ]
            }
        """.trimIndent()
        val parsedBoth = CardBalanceParser.parseCard(json.parseToJsonElement(withBoth).jsonObject)
        assertEquals(3000L, parsedBoth.totalBalanceFen)
    }

    @Test
    fun `parseBestCard selects non-zero balance card when multiple cards exist`() {
        val c1 = json.parseToJsonElement("""{"db_balance": 0}""").jsonObject
        val c2 = json.parseToJsonElement("""{"db_balance": 0, "elec_accamt": 2350}""").jsonObject
        val best = CardBalanceParser.parseBestCard(listOf(c1, c2))
        assertNotNull(best)
        assertEquals(2350L, best!!.totalBalanceFen)
    }
}
