package com.example.weatherai.data.remote

import com.example.weatherai.data.model.DayBlock
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.model.HourBlock
import com.example.weatherai.data.model.Place
import com.example.weatherai.data.remote.dto.OpenMeteoForecastResponse

private fun <T> List<T>.getOrNull(index: Int): T? = if (index in indices) this[index] else null

fun OpenMeteoForecastResponse.toForecast(place: Place, fetchedAt: Long): Forecast {
    val hourlySection = hourly
    val hourlyBlocks = buildList {
        if (hourlySection != null) {
            val n = hourlySection.time.size
            repeat(n) { i ->
                add(
                    HourBlock(
                        timeIso = hourlySection.time[i],
                        temperatureC = hourlySection.temperature2m.getOrNull(i),
                        precipitationProbabilityPercent = hourlySection.precipitationProbability.getOrNull(i),
                        humidityPercent = hourlySection.relativeHumidity2m.getOrNull(i),
                        windSpeedKmh = hourlySection.windSpeed10m.getOrNull(i),
                        uvIndex = hourlySection.uvIndex.getOrNull(i),
                        weatherCode = hourlySection.weatherCode.getOrNull(i) ?: 0,
                    ),
                )
            }
        }
    }

    val dailySection = daily
    val dailyBlocks = buildList {
        if (dailySection != null) {
            val n = dailySection.time.size
            repeat(n) { i ->
                add(
                    DayBlock(
                        dateIso = dailySection.time[i],
                        tempMaxC = dailySection.temperature2mMax.getOrNull(i),
                        tempMinC = dailySection.temperature2mMin.getOrNull(i),
                        precipitationMm = dailySection.precipitationSum.getOrNull(i),
                        windMaxKmh = dailySection.windSpeed10mMax.getOrNull(i),
                        sunrise = dailySection.sunrise.getOrNull(i),
                        sunset = dailySection.sunset.getOrNull(i),
                        weatherCode = dailySection.weatherCode.getOrNull(i) ?: 0,
                    ),
                )
            }
        }
    }

    return Forecast(
        place = place,
        hourly = hourlyBlocks,
        daily = dailyBlocks,
        timezone = timezone,
        fetchedAtEpochMs = fetchedAt,
    )
}
