package com.njust.warmcard.core.database.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "transactions",
    indices = [
        Index(value = ["yearMonth"]),
        Index(value = ["toAccount"])
    ]
)
data class TransactionEntity(
    @PrimaryKey
    val orderId: String,
    val tranamtFen: Long,
    val jndatetimeStr: String,
    val timestampMs: Long,
    val yearMonth: String,
    val resume: String,
    val merchantName: String,
    val typeId: String,
    val turnoverType: String,
    val toAccount: Long,
    val posCode: Int,
    val payIcon: String?,
    val cardBalanceFen: Long
)

@Entity(tableName = "merchant_rules")
data class MerchantRuleEntity(
    @PrimaryKey
    val toAccount: Long,
    val sampleName: String,
    val isCanteen: Boolean,
    val isUserOverridden: Boolean,
    val updatedAtMs: Long
)

@Entity(tableName = "month_sync_state")
data class MonthSyncEntity(
    @PrimaryKey
    val yearMonth: String,
    val lastSyncAtMs: Long,
    val totalRecords: Int,
    val isArchived: Boolean
)
