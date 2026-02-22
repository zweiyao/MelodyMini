package com.melodymini.data

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.gson.GsonConverterFactory
import java.util.concurrent.TimeUnit

object NetworkModule {

    private const val UA = "Mozilla/5.0 (Linux; Android 13; Pixel 7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Mobile Safari/537.36"

    // --- NetEase ---
    private val netEaseClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", UA)
                    .header("Referer", "https://music.163.com/")
                    .build()
                chain.proceed(request)
            })
            .followRedirects(true)
            .build()
    }

    val netEaseApi: NetEaseApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://music.163.com/")
            .client(netEaseClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(NetEaseApi::class.java)
    }

    // --- Bilibili ---
    private val bilibiliClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", UA)
                    .header("Referer", "https://search.bilibili.com/")
                    .header("Origin", "https://search.bilibili.com")
                    .build()
                chain.proceed(request)
            })
            .followRedirects(true)
            .build()
    }

    val bilibiliApi: BilibiliApi by lazy {
        Retrofit.Builder()
            .baseUrl("https://api.bilibili.com/")
            .client(bilibiliClient)
            .addConverterFactory(GsonConverterFactory.create())
            .build()
            .create(BilibiliApi::class.java)
    }

    // --- Song URL client (third-party, no special headers) ---
    val genericClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .followRedirects(true)
            .build()
    }

    // --- Bilibili audio download client (needs Referer for 403 bypass) ---
    val bilibiliDownloadClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .addInterceptor(Interceptor { chain ->
                val request = chain.request().newBuilder()
                    .header("User-Agent", UA)
                    .header("Referer", "https://www.bilibili.com/")
                    .header("Origin", "https://www.bilibili.com")
                    .build()
                chain.proceed(request)
            })
            .build()
    }
}
