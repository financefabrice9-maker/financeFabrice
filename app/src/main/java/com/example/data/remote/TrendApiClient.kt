package com.example.data.remote

import com.squareup.moshi.Moshi
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.POST
import java.util.Locale
import java.util.concurrent.TimeUnit

interface TrendApiService {
    @GET("health")
    suspend fun health(): HealthResponseDto

    @POST("api/v1/trends/analyze")
    suspend fun analyzeTrends(@Body request: AnalyzeRequestDto): AnalyzeResponseDto
}

object TrendApiClient {
    private val moshi: Moshi = Moshi.Builder().build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(6, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .writeTimeout(10, TimeUnit.SECONDS)
        .build()

    fun isAllowedBaseUrl(rawUrl: String): Boolean {
        val clean = rawUrl.trim().trimEnd('/')
        if (clean.isEmpty() || clean.length > 300) return false
        val lower = clean.lowercase(Locale.ROOT)
        return lower.startsWith("https://") ||
            lower.startsWith("http://10.0.2.2") ||
            lower.startsWith("http://localhost") ||
            lower.startsWith("http://127.0.0.1")
    }

    private fun createService(baseUrl: String): TrendApiService {
        val normalized = baseUrl.trim().trimEnd('/') + "/"
        require(isAllowedBaseUrl(baseUrl)) {
            "URL API non sécurisée. Utilisez HTTPS (ou 10.0.2.2 / localhost en développement)."
        }
        return Retrofit.Builder()
            .baseUrl(normalized)
            .client(okHttpClient)
            .addConverterFactory(MoshiConverterFactory.create(moshi))
            .build()
            .create(TrendApiService::class.java)
    }

    suspend fun checkHealth(baseUrl: String): Result<HealthResponseDto> = runCatching {
        createService(baseUrl).health()
    }

    suspend fun analyze(
        baseUrl: String,
        request: AnalyzeRequestDto,
    ): Result<AnalyzeResponseDto> = runCatching {
        createService(baseUrl).analyzeTrends(request)
    }
}
