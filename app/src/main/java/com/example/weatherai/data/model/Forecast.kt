package com.example.weatherai.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Forecast(
    val place: Place,
    val hourly: List<HourBlock>,
    val daily: List<DayBlock>,
    val timezone: String?,
    val fetchedAtEpochMs: Long,
)
