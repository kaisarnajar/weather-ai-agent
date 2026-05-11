package com.example.weatherai.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.platform.LocalContext

private val DarkColors =
    darkColorScheme(
        primary = SeedBlue,
        secondary = SeedBlue,
        tertiary = SeedBlue,
    )

private val LightColors =
    lightColorScheme(
        primary = SeedBlue,
        secondary = SeedBlue,
        tertiary = SeedBlue,
    )

@Composable
fun WeatherAiTheme(content: @Composable () -> Unit) {
    val dark = isSystemInDarkTheme()
    val dynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val context = LocalContext.current
    val scheme =
        when {
            dynamic && dark -> dynamicDarkColorScheme(context)
            dynamic && !dark -> dynamicLightColorScheme(context)
            dark -> DarkColors
            else -> LightColors
        }
    MaterialTheme(colorScheme = scheme, typography = Typography, content = content)
}
