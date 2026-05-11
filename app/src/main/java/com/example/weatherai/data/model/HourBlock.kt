package com.example.weatherai.data.model

import kotlinx.serialization.Serializable

@Serializable
data class HourBlock(
    val timeIso: String,
    val temperatureC: Double?,
    val precipitationProbabilityPercent: Int?,
    val humidityPercent: Int?,
    val windSpeedKmh: Double?,
    val uvIndex: Double?,
    val weatherCode: Int,
)
