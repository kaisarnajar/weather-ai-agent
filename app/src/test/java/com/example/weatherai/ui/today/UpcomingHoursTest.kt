package com.example.weatherai.ui.today

import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.model.HourBlock
import com.example.weatherai.data.model.Place
import org.junit.Assert.assertEquals
import org.junit.Test
import java.time.LocalDateTime

class UpcomingHoursTest {
    private val forecast = Forecast(
        place = Place("Paris", 48.85, 2.35),
        hourly = (0 until 48).map { i ->
            val time = LocalDateTime.of(2026, 12, 19, 0, 0).plusHours(i.toLong())
            HourBlock(time.toString(), i.toDouble(), null, null, null, null, 0)
        },
        daily = emptyList(),
        timezone = "Europe/Paris",
        fetchedAtEpochMs = 0L,
    )

    @Test
    fun startsAtTheCurrentHour() {
        val hours = upcomingHours(forecast, count = 24, now = LocalDateTime.of(2026, 12, 19, 16, 31))
        assertEquals("2026-12-19T16:00", hours.first().timeIso)
        assertEquals(24, hours.size)
    }

    @Test
    fun returnsFewerHoursNearTheEndOfTheData() {
        val hours = upcomingHours(forecast, count = 24, now = LocalDateTime.of(2026, 12, 20, 20, 0))
        assertEquals(4, hours.size)
    }

    @Test
    fun fallsBackToTheStartWhenNowIsPastAllData() {
        val hours = upcomingHours(forecast, count = 3, now = LocalDateTime.of(2027, 1, 1, 0, 0))
        assertEquals("2026-12-19T00:00", hours.first().timeIso)
    }
}
