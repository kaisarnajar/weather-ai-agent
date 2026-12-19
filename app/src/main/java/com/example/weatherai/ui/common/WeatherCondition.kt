package com.example.weatherai.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.Dehaze
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

/** Broad weather groups derived from WMO weather codes, used for icons and backgrounds. */
enum class WeatherCondition(
    val icon: ImageVector,
    private val dayGradient: List<Color>,
    private val nightGradient: List<Color>,
) {
    Clear(Icons.Outlined.WbSunny, listOf(Color(0xFF2F80ED), Color(0xFF56CCF2)), listOf(Color(0xFF0F2027), Color(0xFF2C5364))),
    PartlyCloudy(Icons.Outlined.WbCloudy, listOf(Color(0xFF4A79C9), Color(0xFF8FB8E8)), listOf(Color(0xFF1C2541), Color(0xFF3A506B))),
    Cloudy(Icons.Outlined.Cloud, listOf(Color(0xFF5B6B7F), Color(0xFF93A3B5)), listOf(Color(0xFF232B36), Color(0xFF465566))),
    Fog(Icons.Outlined.Dehaze, listOf(Color(0xFF757F9A), Color(0xFFB8C0CF)), listOf(Color(0xFF2E3440), Color(0xFF555E70))),
    Drizzle(Icons.Outlined.Grain, listOf(Color(0xFF4B6584), Color(0xFF7F9CB8)), listOf(Color(0xFF1F2A3A), Color(0xFF3B4D63))),
    Rain(Icons.Outlined.Umbrella, listOf(Color(0xFF34495E), Color(0xFF5D7A99)), listOf(Color(0xFF16202C), Color(0xFF2F4256))),
    Showers(Icons.Outlined.WaterDrop, listOf(Color(0xFF3D5A80), Color(0xFF6C8EBF)), listOf(Color(0xFF182335), Color(0xFF33475F))),
    Snow(Icons.Outlined.AcUnit, listOf(Color(0xFF7A9CC6), Color(0xFFB6D0EA)), listOf(Color(0xFF26344A), Color(0xFF4A5F7D))),
    Thunderstorm(Icons.Outlined.Thunderstorm, listOf(Color(0xFF2C2F48), Color(0xFF55597A)), listOf(Color(0xFF141526), Color(0xFF33354D))),
    ;

    fun gradient(isNight: Boolean): List<Color> = if (isNight) nightGradient else dayGradient

    fun icon(isNight: Boolean): ImageVector = if (isNight && this == Clear) Icons.Outlined.NightsStay else icon

    companion object {
        fun fromCode(code: Int): WeatherCondition =
            when (code) {
                0, 1 -> Clear
                2 -> PartlyCloudy
                3 -> Cloudy
                45, 48 -> Fog
                in 51..57 -> Drizzle
                in 61..67 -> Rain
                in 80..82 -> Showers
                in 71..77, 85, 86 -> Snow
                in 95..99 -> Thunderstorm
                else -> Cloudy
            }
    }
}

/** Human-readable text for a WMO weather code (as used by Open-Meteo). */
fun weatherDescription(code: Int): String =
    when (code) {
        0 -> "Clear sky"
        1 -> "Mainly clear"
        2 -> "Partly cloudy"
        3 -> "Overcast"
        45 -> "Fog"
        48 -> "Freezing fog"
        51 -> "Light drizzle"
        53 -> "Drizzle"
        55 -> "Heavy drizzle"
        56, 57 -> "Freezing drizzle"
        61 -> "Light rain"
        63 -> "Rain"
        65 -> "Heavy rain"
        66, 67 -> "Freezing rain"
        71 -> "Light snow"
        73 -> "Snow"
        75 -> "Heavy snow"
        77 -> "Snow grains"
        80 -> "Light showers"
        81 -> "Showers"
        82 -> "Heavy showers"
        85 -> "Snow showers"
        86 -> "Heavy snow showers"
        95 -> "Thunderstorm"
        96, 99 -> "Thunderstorm with hail"
        else -> "Unknown"
    }

@Composable
fun WeatherCodeIcon(
    code: Int,
    contentDescription: String?,
    modifier: Modifier = Modifier,
    isNight: Boolean = false,
    tint: Color = Color.Unspecified,
) {
    Icon(
        imageVector = WeatherCondition.fromCode(code).icon(isNight),
        contentDescription = contentDescription,
        modifier = modifier,
        tint = if (tint == Color.Unspecified) LocalContentColor.current else tint,
    )
}
