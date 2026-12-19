package com.example.weatherai.data.remote

import com.example.weatherai.data.model.Place
import com.example.weatherai.data.remote.dto.DailySection
import com.example.weatherai.data.remote.dto.HourlySection
import com.example.weatherai.data.remote.dto.OpenMeteoForecastResponse
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ForecastMapperTest {
    private val place = Place("Paris", 48.85, 2.35)

    @Test
    fun mapsHourlyAndDailyByIndex() {
        val response = OpenMeteoForecastResponse(
            latitude = 48.85,
            longitude = 2.35,
            timezone = "Europe/Paris",
            hourly = HourlySection(
                time = listOf("2026-12-19T00:00", "2026-12-19T01:00"),
                temperature2m = listOf(8.5, 8.1),
                precipitationProbability = listOf(10, 20),
                relativeHumidity2m = listOf(80, 82),
                windSpeed10m = listOf(12.0, 14.0),
                uvIndex = listOf(0.0, 0.0),
                weatherCode = listOf(3, 61),
            ),
            daily = DailySection(
                time = listOf("2026-12-19"),
                temperature2mMax = listOf(12.0),
                temperature2mMin = listOf(7.0),
                precipitationSum = listOf(1.2),
                windSpeed10mMax = listOf(20.0),
                sunrise = listOf("2026-12-19T08:40"),
                sunset = listOf("2026-12-19T16:55"),
                weatherCode = listOf(61),
            ),
        )

        val forecast = response.toForecast(place, fetchedAt = 42L)

        assertEquals(place, forecast.place)
        assertEquals("Europe/Paris", forecast.timezone)
        assertEquals(42L, forecast.fetchedAtEpochMs)
        assertEquals(2, forecast.hourly.size)
        assertEquals(8.1, forecast.hourly[1].temperatureC!!, 0.0)
        assertEquals(61, forecast.hourly[1].weatherCode)
        assertEquals("2026-12-19T16:55", forecast.daily.single().sunset)
        assertEquals(7.0, forecast.daily.single().tempMinC!!, 0.0)
    }

    @Test
    fun shortValueListsBecomeNullsAndMissingCodesBecomeZero() {
        val response = OpenMeteoForecastResponse(
            latitude = 0.0,
            longitude = 0.0,
            hourly = HourlySection(time = listOf("2026-12-19T00:00", "2026-12-19T01:00"), temperature2m = listOf(5.0)),
        )

        val forecast = response.toForecast(place, fetchedAt = 0L)

        assertNull(forecast.hourly[1].temperatureC)
        assertNull(forecast.hourly[0].precipitationProbabilityPercent)
        assertEquals(0, forecast.hourly[1].weatherCode)
        assertTrue(forecast.daily.isEmpty())
    }
}
