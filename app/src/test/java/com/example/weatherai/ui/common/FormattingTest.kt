package com.example.weatherai.ui.common

import com.example.weatherai.ui.search.splitPlaceName
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import java.time.LocalDate
import java.util.Locale

class FormattingTest {
    private lateinit var savedLocale: Locale

    @Before
    fun setUp() {
        savedLocale = Locale.getDefault()
        Locale.setDefault(Locale.US)
    }

    @After
    fun tearDown() {
        Locale.setDefault(savedLocale)
    }

    @Test
    fun formatTemp_roundsAndHandlesMissing() {
        assertEquals("21°", formatTemp(20.6))
        assertEquals("-3°", formatTemp(-2.6))
        assertEquals("—", formatTemp(null))
    }

    @Test
    fun formatHour_usesLocaleHourStyle() {
        assertEquals("3 PM", formatHour("2026-12-19T15:00"))
        assertEquals("25:00", formatHour("2026-12-19T25:00"))
    }

    @Test
    fun formatDayLabel_namesTodayAndTomorrow() {
        val today = LocalDate.of(2026, 12, 19)
        assertEquals("Today", formatDayLabel("2026-12-19", today))
        assertEquals("Tomorrow", formatDayLabel("2026-12-20", today))
        assertEquals("Mon", formatDayLabel("2026-12-21", today))
    }

    @Test
    fun formatShortDate_formatsMonthAndDay() {
        assertEquals("Dec 19", formatShortDate("2026-12-19"))
    }

    @Test
    fun isNight_comparesAgainstSunriseAndSunset() {
        val sunrise = "2026-12-19T08:40"
        val sunset = "2026-12-19T16:55"
        assertTrue(isNight("2026-12-19T06:00", sunrise, sunset))
        assertFalse(isNight("2026-12-19T12:00", sunrise, sunset))
        assertTrue(isNight("2026-12-19T16:55", sunrise, sunset))
        assertFalse(isNight("2026-12-19T23:00", null, sunset))
    }

    @Test
    fun weatherCodes_mapToConditionsAndDescriptions() {
        assertEquals(WeatherCondition.Clear, WeatherCondition.fromCode(0))
        assertEquals(WeatherCondition.PartlyCloudy, WeatherCondition.fromCode(2))
        assertEquals(WeatherCondition.Fog, WeatherCondition.fromCode(48))
        assertEquals(WeatherCondition.Rain, WeatherCondition.fromCode(63))
        assertEquals(WeatherCondition.Snow, WeatherCondition.fromCode(86))
        assertEquals(WeatherCondition.Thunderstorm, WeatherCondition.fromCode(99))
        assertEquals(WeatherCondition.Cloudy, WeatherCondition.fromCode(1234))

        assertEquals("Overcast", weatherDescription(3))
        assertEquals("Thunderstorm with hail", weatherDescription(96))
        assertEquals("Unknown", weatherDescription(-1))
    }

    @Test
    fun splitPlaceName_separatesCityFromRegion() {
        assertEquals("London" to "England, United Kingdom", splitPlaceName("London, England, United Kingdom"))
        val (city, region) = splitPlaceName("Paris")
        assertEquals("Paris", city)
        assertNull(region)
    }
}
