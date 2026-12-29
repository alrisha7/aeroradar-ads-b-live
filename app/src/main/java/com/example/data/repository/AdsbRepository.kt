package com.example.data.repository

import com.example.data.model.AdsbProvider
import com.example.data.model.Aircraft
import com.example.data.model.GeoMath
import com.example.data.model.RadarCenter
import com.example.data.remote.AdsbApiService
import com.example.data.remote.AdsbJsonParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import java.util.Locale
import java.util.concurrent.TimeUnit

sealed interface RadarScanResult {
    data class Success(
        val aircraft: List<Aircraft>,
        val activeProvider: String,
        val latencyMs: Long,
        val timestampMs: Long
    ) : RadarScanResult

    data class Error(
        val message: String
    ) : RadarScanResult
}

class AdsbRepository(
    private val apiService: AdsbApiService = createDefaultService()
) {

    suspend fun scanAirspace(
        center: RadarCenter,
        radiusNm: Int,
        preferredProvider: AdsbProvider
    ): RadarScanResult = withContext(Dispatchers.IO) {
        val clampedDist = radiusNm.coerceIn(10, 250)
        val providersToTry = when (preferredProvider) {
            AdsbProvider.AUTO -> listOf(
                AdsbProvider.ADSB_FI,
                AdsbProvider.ADSB_LOL,
                AdsbProvider.OPENSKY
            )
            else -> listOf(preferredProvider)
        }

        var lastFailure: String? = null
        for (provider in providersToTry) {
            val start = System.currentTimeMillis()
            val attempt = runCatching {
                fetchFromProvider(provider, center, clampedDist)
            }
            if (attempt.isSuccess) {
                val list = attempt.getOrThrow()
                return@withContext RadarScanResult.Success(
                    aircraft = list,
                    activeProvider = provider.shortLabel,
                    latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L),
                    timestampMs = System.currentTimeMillis()
                )
            } else {
                val cause = attempt.exceptionOrNull()?.message ?: "未知网络错误"
                lastFailure = "${provider.shortLabel}: $cause"
            }
        }

        RadarScanResult.Error(
            message = lastFailure ?: "无法连接到公开 ADS-B 数据源，请检查网络连接"
        )
    }

    private suspend fun fetchFromProvider(
        provider: AdsbProvider,
        center: RadarCenter,
        distNm: Int
    ): List<Aircraft> {
        val latStr = String.format(Locale.US, "%.4f", center.latitude)
        val lonStr = String.format(Locale.US, "%.4f", center.longitude)

        return when (provider) {
            AdsbProvider.ADSB_FI -> {
                val response = apiService.fetchAdsbFi(latStr, lonStr, distNm)
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code()}")
                }
                val body = response.body()?.string()
                    ?: throw IllegalStateException("空响应体")
                AdsbJsonParser.parseReadsbJson(body, center, distNm, "ADSB.fi")
            }

            AdsbProvider.ADSB_LOL -> {
                val response = apiService.fetchAdsbLol(latStr, lonStr, distNm)
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code()}")
                }
                val body = response.body()?.string()
                    ?: throw IllegalStateException("空响应体")
                AdsbJsonParser.parseReadsbJson(body, center, distNm, "ADSB.lol")
            }

            AdsbProvider.OPENSKY -> {
                val box = GeoMath.boundingBox(center.latitude, center.longitude, distNm)
                val response = apiService.fetchOpenSky(
                    minLat = String.format(Locale.US, "%.4f", box.minLat),
                    minLon = String.format(Locale.US, "%.4f", box.minLon),
                    maxLat = String.format(Locale.US, "%.4f", box.maxLat),
                    maxLon = String.format(Locale.US, "%.4f", box.maxLon)
                )
                if (!response.isSuccessful) {
                    throw IllegalStateException("HTTP ${response.code()}")
                }
                val body = response.body()?.string()
                    ?: throw IllegalStateException("空响应体")
                AdsbJsonParser.parseOpenSkyJson(body, center, distNm)
            }

            AdsbProvider.AUTO -> emptyList()
        }
    }

    companion object {
        private fun createDefaultService(): AdsbApiService {
            val client = OkHttpClient.Builder()
                .connectTimeout(10, TimeUnit.SECONDS)
                .readTimeout(12, TimeUnit.SECONDS)
                .addInterceptor { chain ->
                    val request = chain.request().newBuilder()
                        .header("User-Agent", "SkyScopeRadar-Android/1.0")
                        .header("Accept", "application/json")
                        .build()
                    chain.proceed(request)
                }
                .build()

            return Retrofit.Builder()
                .baseUrl("https://opendata.adsb.fi/")
                .client(client)
                .build()
                .create(AdsbApiService::class.java)
        }
    }
}
