package com.example.service

import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.google.android.gms.location.LocationServices
import com.squareup.moshi.Json
import com.squareup.moshi.Moshi
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.OkHttpClient
import retrofit2.Retrofit
import retrofit2.converter.moshi.MoshiConverterFactory
import retrofit2.http.GET
import retrofit2.http.Query
import java.util.concurrent.TimeUnit
import kotlin.coroutines.resume

data class OpenMeteoResponse(
    @Json(name = "current") val current: CurrentWeatherDto?
)

data class CurrentWeatherDto(
    @Json(name = "temperature_2m") val temperature: Double?,
    @Json(name = "relative_humidity_2m") val humidity: Int?,
    @Json(name = "apparent_temperature") val feelsLike: Double?,
    @Json(name = "weather_code") val weatherCode: Int?,
    @Json(name = "wind_speed_10m") val windSpeed: Double?,
    @Json(name = "is_day") val isDay: Int?
)

data class GeocodingResponse(
    @Json(name = "results") val results: List<GeocodingResultDto>?
)

data class GeocodingResultDto(
    @Json(name = "name") val name: String,
    @Json(name = "country") val country: String?,
    @Json(name = "admin1") val admin1: String?,
    @Json(name = "latitude") val latitude: Double,
    @Json(name = "longitude") val longitude: Double
)

interface OpenMeteoForecastApi {
    @GET("v1/forecast")
    suspend fun getCurrentWeather(
        @Query("latitude") latitude: Double,
        @Query("longitude") longitude: Double,
        @Query("current") current: String = "temperature_2m,relative_humidity_2m,apparent_temperature,weather_code,wind_speed_10m,is_day",
        @Query("timezone") timezone: String = "auto"
    ): OpenMeteoResponse
}

interface OpenMeteoGeocodingApi {
    @GET("v1/search")
    suspend fun searchCity(
        @Query("name") name: String,
        @Query("count") count: Int = 5,
        @Query("language") language: String = "en",
        @Query("format") format: String = "json"
    ): GeocodingResponse
}

data class WeatherUiData(
    val city: String = "New Delhi",
    val temperatureC: Double? = null,
    val feelsLikeC: Double? = null,
    val humidityPercent: Int? = null,
    val windKmh: Double? = null,
    val conditionEn: String = "Tap refresh for live weather",
    val conditionHi: String = "लाइव मौसम के लिए रिफ्रेश करें",
    val weatherCode: Int = 0,
    val isDay: Boolean = true,
    val isLoading: Boolean = false,
    val error: String? = null,
    val lastUpdatedMillis: Long = 0L
)

class WeatherRepository(private val context: Context) {

    private val moshi: Moshi = Moshi.Builder()
        .addLast(KotlinJsonAdapterFactory())
        .build()

    private val okHttpClient: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(12, TimeUnit.SECONDS)
        .readTimeout(12, TimeUnit.SECONDS)
        .build()

    private val forecastApi: OpenMeteoForecastApi = Retrofit.Builder()
        .baseUrl("https://api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoForecastApi::class.java)

    private val geocodingApi: OpenMeteoGeocodingApi = Retrofit.Builder()
        .baseUrl("https://geocoding-api.open-meteo.com/")
        .client(okHttpClient)
        .addConverterFactory(MoshiConverterFactory.create(moshi))
        .build()
        .create(OpenMeteoGeocodingApi::class.java)

    suspend fun fetchWeather(city: String, lat: Double, lon: Double): Result<WeatherUiData> {
        return try {
            val response = forecastApi.getCurrentWeather(latitude = lat, longitude = lon)
            val current = response.current
                ?: return Result.failure(IllegalStateException("Weather data unavailable"))
            val code = current.weatherCode ?: 0
            val (en, hi) = mapWmoCode(code)
            Result.success(
                WeatherUiData(
                    city = city,
                    temperatureC = current.temperature,
                    feelsLikeC = current.feelsLike,
                    humidityPercent = current.humidity,
                    windKmh = current.windSpeed,
                    conditionEn = en,
                    conditionHi = hi,
                    weatherCode = code,
                    isDay = (current.isDay ?: 1) == 1,
                    isLoading = false,
                    error = null,
                    lastUpdatedMillis = System.currentTimeMillis()
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun searchCity(query: String): Result<List<GeocodingResultDto>> {
        if (query.trim().length < 2) return Result.success(emptyList())
        return try {
            val res = geocodingApi.searchCity(query.trim())
            Result.success(res.results.orEmpty())
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    @SuppressLint("MissingPermission")
    suspend fun getCoarseCoordinatesIfPermitted(): Pair<Double, Double>? {
        val granted = ContextCompat.checkSelfPermission(
            context,
            android.Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        if (!granted) return null

        return suspendCancellableCoroutine { cont ->
            try {
                val client = LocationServices.getFusedLocationProviderClient(context)
                client.lastLocation
                    .addOnSuccessListener { loc ->
                        if (cont.isActive) {
                            if (loc != null) cont.resume(loc.latitude to loc.longitude)
                            else cont.resume(null)
                        }
                    }
                    .addOnFailureListener {
                        if (cont.isActive) cont.resume(null)
                    }
            } catch (_: Exception) {
                if (cont.isActive) cont.resume(null)
            }
        }
    }

    private fun mapWmoCode(code: Int): Pair<String, String> = when (code) {
        0 -> "Clear Sky" to "साफ आसमान"
        1, 2 -> "Partly Cloudy" to "आंशिक बादल"
        3 -> "Overcast" to "घने बादल"
        45, 48 -> "Misty / Foggy" to "कोहरा / धुंध"
        51, 53, 55 -> "Light Drizzle" to "हल्की बूंदाबांदी"
        61, 63, 65 -> "Rainy" to "बारिश"
        71, 73, 75 -> "Snowfall" to "बर्फबारी"
        80, 81, 82 -> "Rain Showers" to "तेज बौछारें"
        95, 96, 99 -> "Thunderstorm" to "आंधी-तूफान"
        else -> "Pleasant" to "सुहावना मौसम"
    }
}
