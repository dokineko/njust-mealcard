package com.njust.warmcard.core.database.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.njust.warmcard.core.database.entity.MerchantRuleEntity
import com.njust.warmcard.core.database.entity.MonthSyncEntity
import com.njust.warmcard.core.database.entity.TransactionEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface WarmCardDao {

    @Query("SELECT * FROM transactions WHERE yearMonth = :yearMonth ORDER BY timestampMs DESC")
    fun observeTransactionsByMonth(yearMonth: String): Flow<List<TransactionEntity>>

    @Upsert
    suspend fun upsertTransactions(items: List<TransactionEntity>)

    @Query("SELECT * FROM merchant_rules")
    fun observeAllMerchantRules(): Flow<List<MerchantRuleEntity>>

    @Query("SELECT * FROM merchant_rules WHERE isUserOverridden = 1 ORDER BY updatedAtMs DESC")
    fun observeOverriddenMerchantRules(): Flow<List<MerchantRuleEntity>>

    @Upsert
    suspend fun upsertMerchantRule(rule: MerchantRuleEntity)

    @Query("DELETE FROM merchant_rules WHERE toAccount = :toAccount")
    suspend fun deleteMerchantRule(toAccount: Long)

    @Query("SELECT * FROM month_sync_state WHERE yearMonth = :yearMonth LIMIT 1")
    suspend fun getMonthSyncState(yearMonth: String): MonthSyncEntity?

    @Query("SELECT * FROM month_sync_state WHERE yearMonth = :yearMonth LIMIT 1")
    fun observeMonthSyncState(yearMonth: String): Flow<MonthSyncEntity?>

    @Upsert
    suspend fun upsertMonthSyncState(state: MonthSyncEntity)

    @Query("DELETE FROM transactions")
    suspend fun clearAllTransactions()
}
