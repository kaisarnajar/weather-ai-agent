package com.example.weatherai.data.model

import kotlinx.serialization.Serializable

@Serializable
data class Place(
    val name: String,
    val latitude: Double,
    val longitude: Double,
)
