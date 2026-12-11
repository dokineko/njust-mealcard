package com.njust.warmcard.core.network

import com.njust.warmcard.core.network.dto.ApiEnvelope
import com.njust.warmcard.core.network.dto.CardQueryDataDto
import com.njust.warmcard.core.network.dto.TurnoverCountDto
import com.njust.warmcard.core.network.dto.TurnoverPageDto
import retrofit2.http.GET
import retrofit2.http.Query

interface EcardApiService {

    @GET("berserker-search/search/personal/turnover")
    suspend fun getTurnover(
        @Query("size") size: Int = 100,
        @Query("current") current: Int = 1,
        @Query("timeFrom") timeFrom: String,
        @Query("timeTo") timeTo: String,
        @Query("synAccessSource") synAccessSource: String = "pc"
    ): ApiEnvelope<TurnoverPageDto>

    @GET("berserker-search/statistics/turnover/count")
    suspend fun getTurnoverCount(
        @Query("timeFrom") timeFrom: String,
        @Query("timeTo") timeTo: String,
        @Query("synAccessSource") synAccessSource: String = "pc"
    ): ApiEnvelope<TurnoverCountDto>

    /** 注意：实测必须使用 GET，POST 返回 405 */
    @GET("berserker-app/ykt/tsm/queryCard")
    suspend fun queryCard(
        @Query("synAccessSource") synAccessSource: String = "pc"
    ): ApiEnvelope<CardQueryDataDto>
}
