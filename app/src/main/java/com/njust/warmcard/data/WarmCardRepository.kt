package com.njust.warmcard.data

import com.njust.warmcard.core.common.BeijingTime
import com.njust.warmcard.core.database.dao.WarmCardDao
import com.njust.warmcard.core.database.entity.MerchantRuleEntity
import com.njust.warmcard.core.database.entity.MonthSyncEntity
import com.njust.warmcard.core.database.entity.TransactionEntity
import com.njust.warmcard.core.network.EcardApiService
import com.njust.warmcard.core.network.dto.CardBalanceParser
import com.njust.warmcard.domain.model.CardBalance
import com.njust.warmcard.domain.model.TransactionItem
import com.njust.warmcard.domain.usecase.MerchantClassifier
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import java.time.YearMonth

class WarmCardRepository(
    private val api: EcardApiService,
    private val dao: WarmCardDao
) {

    fun observeMonthTransactions(yearMonth: YearMonth): Flow<List<TransactionItem>> {
        val ymKey = yearMonth.toString()
        return combine(
            dao.observeTransactionsByMonth(ymKey),
            dao.observeAllMerchantRules()
        ) { entities, rules ->
            val ruleMap = rules.associateBy { it.toAccount }
            entities.map { e ->
                val (isCanteen, isOverridden) = MerchantClassifier.classify(e.resume, ruleMap[e.toAccount])
                val dt = runCatching { BeijingTime.parseDateTime(e.jndatetimeStr) }.getOrNull()
                TransactionItem(
                    orderId = e.orderId,
                    tranamtFen = e.tranamtFen,
                    jndatetimeStr = e.jndatetimeStr,
                    timestampMs = e.timestampMs,
                    dayOfMonth = dt?.dayOfMonth ?: 1,
                    timeHm = BeijingTime.formatHm(e.jndatetimeStr),
                    mealPeriod = BeijingTime.mealPeriodOf(e.jndatetimeStr),
                    resume = e.resume,
                    merchantName = e.merchantName,
                    typeId = e.typeId,
                    turnoverType = e.turnoverType,
                    toAccount = e.toAccount,
                    payIcon = e.payIcon,
                    isCanteen = isCanteen,
                    isUserOverridden = isOverridden
                )
            }
        }
    }

    fun observeMonthSyncState(yearMonth: YearMonth): Flow<MonthSyncEntity?> {
        return dao.observeMonthSyncState(yearMonth.toString())
    }

    /** 分页拉取指定月份的全部流水并 upsert 至 Room */
    suspend fun syncMonth(yearMonth: YearMonth, forceRefresh: Boolean = false): Result<Int> {
        val ymKey = yearMonth.toString()
        val isHistorical = yearMonth.isBefore(BeijingTime.currentYearMonth())
        if (!forceRefresh && isHistorical) {
            val cached = dao.getMonthSyncState(ymKey)
            if (cached?.isArchived == true) {
                return Result.success(cached.totalRecords)
            }
        }

        return runCatching {
            val timeFrom = BeijingTime.formatDate(yearMonth.atDay(1))
            val timeTo = BeijingTime.formatDate(yearMonth.atEndOfMonth())
            val allEntities = mutableListOf<TransactionEntity>()

            var page = 1
            var totalPages = 1
            var totalCount = 0

            while (page <= totalPages) {
                val resp = api.getTurnover(
                    size = 100,
                    current = page,
                    timeFrom = timeFrom,
                    timeTo = timeTo
                )
                if (!resp.success || resp.data == null) {
                    throw IllegalStateException(resp.msg ?: "获取账单失败（code=${resp.code}）")
                }
                totalPages = resp.data.pages.coerceAtLeast(1)
                totalCount = resp.data.total

                resp.data.records.forEach { r ->
                    if (r.orderId.isBlank() || r.jndatetimeStr.isBlank()) return@forEach
                    allEntities += TransactionEntity(
                        orderId = r.orderId,
                        tranamtFen = r.tranamt,
                        jndatetimeStr = r.jndatetimeStr,
                        timestampMs = runCatching { BeijingTime.toEpochMilli(r.jndatetimeStr) }.getOrDefault(0L),
                        yearMonth = BeijingTime.extractYearMonth(r.jndatetimeStr),
                        resume = r.resume,
                        merchantName = MerchantClassifier.cleanMerchantName(r.resume),
                        typeId = r.typeId,
                        turnoverType = r.turnoverType,
                        toAccount = r.toAccount,
                        posCode = r.posCode,
                        payIcon = r.payIcon,
                        cardBalanceFen = r.cardBalance
                    )
                }
                page++
            }

            if (allEntities.isNotEmpty()) {
                dao.upsertTransactions(allEntities)
            }
            dao.upsertMonthSyncState(
                MonthSyncEntity(
                    yearMonth = ymKey,
                    lastSyncAtMs = System.currentTimeMillis(),
                    totalRecords = totalCount,
                    isArchived = isHistorical
                )
            )
            allEntities.size
        }
    }

    suspend fun fetchCardBalance(): Result<CardBalance> {
        return runCatching {
            val resp = api.queryCard()
            val card = CardBalanceParser.parseBestCard(resp.data?.card.orEmpty())
                ?: throw IllegalStateException(resp.msg ?: "未获取到校园卡信息")
            CardBalance(
                balanceFen = card.dbBalanceFen,
                unsettleFen = card.unsettleFen,
                elecBalanceFen = card.elecBalanceFen,
                cardName = card.cardName,
                departmentName = card.departmentName
            )
        }
    }

    suspend fun setMerchantCanteenOverride(
        toAccount: Long,
        sampleName: String,
        isCanteen: Boolean
    ) {
        dao.upsertMerchantRule(
            MerchantRuleEntity(
                toAccount = toAccount,
                sampleName = sampleName,
                isCanteen = isCanteen,
                isUserOverridden = true,
                updatedAtMs = System.currentTimeMillis()
            )
        )
    }

    fun observeOverriddenMerchantRules(): Flow<List<MerchantRuleEntity>> {
        return dao.observeOverriddenMerchantRules()
    }

    suspend fun resetMerchantRule(toAccount: Long) {
        dao.deleteMerchantRule(toAccount)
    }

    suspend fun syncRecentMonths(monthCount: Int = 3): Result<Int> {
        return runCatching {
            val current = BeijingTime.currentYearMonth()
            var totalSynced = 0
            for (offset in 0 until monthCount) {
                val ym = current.minusMonths(offset.toLong())
                val count = syncMonth(ym, forceRefresh = (offset == 0)).getOrThrow()
                totalSynced += count
            }
            totalSynced
        }
    }

    suspend fun clearLocalCache() {
        dao.clearAllTransactions()
    }
}
