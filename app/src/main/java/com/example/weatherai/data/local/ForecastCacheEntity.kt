package com.example.weatherai.data.local

import androidx.room.Entity

@Entity(tableName = "forecast_cache", primaryKeys = ["latitude", "longitude"])
data class ForecastCacheEntity(
    val latitude: Double,
    val longitude: Double,
    val placeName: String,
    val timezone: String?,
    val forecastJson: String,
    val cachedAtEpochMs: Long,
)
