package com.example.weatherai.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface WeatherDao {
    @Query("SELECT * FROM forecast_cache WHERE latitude = :lat AND longitude = :lon LIMIT 1")
    suspend fun getForecast(lat: Double, lon: Double): ForecastCacheEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: ForecastCacheEntity)
}
