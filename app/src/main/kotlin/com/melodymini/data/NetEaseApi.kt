package com.melodymini.data

import retrofit2.http.*

interface NetEaseApi {

    @FormUrlEncoded
    @POST("api/search/get")
    suspend fun search(
        @Field("s") keywords: String,
        @Field("type") type: Int = 1,
        @Field("limit") limit: Int = 15,
        @Field("offset") offset: Int = 0
    ): NetEaseSearchResponse

    @GET("api/song/lyric")
    suspend fun getLyric(
        @Query("os") os: String = "pc",
        @Query("id") id: Long,
        @Query("lv") lv: Int = -1,
        @Query("tv") tv: Int = -1
    ): NetEaseLyricResponse

    @GET("api/song/detail")
    suspend fun getSongDetail(
        @Query("ids") ids: String // format: "[id]"
    ): NetEaseDetailResponse
}
