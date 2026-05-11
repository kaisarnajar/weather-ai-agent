package com.example.weatherai.data.model

import kotlinx.serialization.Serializable

@Serializable
data class DayBlock(
    val dateIso: String,
    val tempMaxC: Double?,
    val tempMinC: Double?,
    val precipitationMm: Double?,
    val windMaxKmh: Double?,
    val sunrise: String?,
    val sunset: String?,
    val weatherCode: Int,
)
