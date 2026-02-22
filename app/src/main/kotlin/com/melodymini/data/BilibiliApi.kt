package com.melodymini.data

import retrofit2.http.*

interface BilibiliApi {

    @GET("x/web-interface/search/all")
    suspend fun search(
        @Query("keyword") keyword: String,
        @Query("page") page: Int = 1,
        @Query("pagesize") pageSize: Int = 20
    ): BilibiliSearchResponse

    @GET("x/web-interface/view")
    suspend fun getVideoInfo(
        @Query("bvid") bvid: String
    ): BilibiliVideoInfoResponse

    @GET("x/player/playurl")
    suspend fun getPlayUrl(
        @Query("bvid") bvid: String,
        @Query("cid") cid: Long,
        @Query("fnval") fnval: Int = 16
    ): BilibiliPlayUrlResponse
}
