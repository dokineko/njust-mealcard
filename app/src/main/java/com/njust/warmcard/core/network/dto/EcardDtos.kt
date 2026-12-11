package com.njust.warmcard.core.network.dto

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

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
    val card: List<CardInfoDto> = emptyList()
)

@Serializable
data class CardInfoDto(
    @SerialName("db_balance")
    val dbBalance: Long = 0L,
    @SerialName("unsettle_amount")
    val unsettleAmount: Long = 0L,
    val account: String = "",
    val cardname: String? = null,
    @SerialName("department_name")
    val departmentName: String? = null
)
