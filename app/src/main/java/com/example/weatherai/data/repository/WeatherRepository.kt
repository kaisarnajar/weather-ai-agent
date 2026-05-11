package com.example.weatherai.data.repository

import com.example.weatherai.data.local.WeatherDao
import com.example.weatherai.data.local.ForecastCacheEntity
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.model.Place
import com.example.weatherai.data.remote.OpenMeteoForecastApi
import com.example.weatherai.data.remote.OpenMeteoGeocodingApi
import com.example.weatherai.data.remote.dto.GeocodingResult
import com.example.weatherai.data.remote.toForecast
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import javax.inject.Singleton

private const val HOURLY =
    "temperature_2m,precipitation_probability,relative_humidity_2m,wind_speed_10m,uv_index,weather_code"
private const val DAILY =
    "temperature_2m_max,temperature_2m_min,precipitation_sum,wind_speed_10m_max,sunrise,sunset,weather_code"

sealed class ForecastLoadResult {
    data class Success(val forecast: Forecast, val fromCache: Boolean) : ForecastLoadResult()

    data class Failure(val message: String, val cachedForecast: Forecast?) : ForecastLoadResult()
}

@Singleton
class WeatherRepository @Inject constructor(
    private val forecastApi: OpenMeteoForecastApi,
    private val geocodingApi: OpenMeteoGeocodingApi,
    private val weatherDao: WeatherDao,
    private val json: Json,
) {
    suspend fun searchPlaces(query: String): Result<List<Place>> =
        runCatching {
            val trimmed = query.trim()
            require(trimmed.length >= 2) { "Enter at least 2 characters" }
            val results = geocodingApi.search(name = trimmed).results.orEmpty()
            results.map { it.toPlace() }
        }

    suspend fun loadForecast(place: Place, forecastDays: Int = 16): ForecastLoadResult {
        val cachedEntity = weatherDao.getForecast(place.latitude, place.longitude)
        val cachedForecast = cachedEntity?.let { decodeForecast(it) }

        return try {
            val response = forecastApi.getForecast(
                latitude = place.latitude,
                longitude = place.longitude,
                hourly = HOURLY,
                daily = DAILY,
                forecastDays = forecastDays.coerceIn(1, 16),
            )
            val now = System.currentTimeMillis()
            val forecast = response.toForecast(place, now)
            weatherDao.upsert(
                ForecastCacheEntity(
                    latitude = place.latitude,
                    longitude = place.longitude,
                    placeName = place.name,
                    timezone = forecast.timezone,
                    forecastJson = json.encodeToString(forecast),
                    cachedAtEpochMs = now,
                ),
            )
            ForecastLoadResult.Success(forecast = forecast, fromCache = false)
        } catch (e: Exception) {
            ForecastLoadResult.Failure(
                message = e.message ?: "Network error",
                cachedForecast = cachedForecast,
            )
        }
    }

    suspend fun getCachedForecast(place: Place): Forecast? {
        val entity = weatherDao.getForecast(place.latitude, place.longitude) ?: return null
        return decodeForecast(entity)
    }

    private fun decodeForecast(entity: ForecastCacheEntity): Forecast? =
        runCatching {
            json.decodeFromString<Forecast>(entity.forecastJson)
        }.getOrNull()
}

private fun GeocodingResult.toPlace(): Place {
    val label = buildString {
        append(name)
        admin1?.takeIf { it.isNotBlank() }?.let { append(", ").append(it) }
        when {
            country?.isNotBlank() == true -> append(", ").append(country)
            countryCode?.isNotBlank() == true -> append(", ").append(countryCode)
        }
    }
    return Place(name = label, latitude = latitude, longitude = longitude)
}
