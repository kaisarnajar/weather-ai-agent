package com.example.weatherai.ui.navigation

import kotlinx.serialization.Serializable

/** Type-safe navigation destinations. */
@Serializable
sealed interface Route {
    @Serializable data object Today : Route

    @Serializable data object Week : Route

    @Serializable data object Extended : Route

    @Serializable data object Chat : Route

    @Serializable data object Settings : Route
}
