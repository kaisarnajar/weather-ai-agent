package com.example.weatherai.ui.common

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudQueue
import androidx.compose.material.icons.outlined.Foggy
import androidx.compose.material.icons.outlined.Grain
import androidx.compose.material.icons.outlined.Thunderstorm
import androidx.compose.material.icons.outlined.WbCloudy
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.AcUnit
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.vector.ImageVector

fun weatherCodeIcon(code: Int): ImageVector =
    when (code) {
        0 -> Icons.Outlined.WbSunny
        in 1..3 -> Icons.Outlined.WbCloudy
        in 45..48 -> Icons.Outlined.Cloud
        in 51..57 -> Icons.Outlined.CloudQueue
        in 61..67 -> Icons.Outlined.Grain
        in 71..77 -> Icons.Outlined.AcUnit
        in 80..82 -> Icons.Outlined.Grain
        in 95..99 -> Icons.Outlined.Thunderstorm
        else -> Icons.Outlined.Cloud
    }

@Composable
fun WeatherCodeIcon(code: Int, contentDescription: String?) {
    androidx.compose.material3.Icon(
        imageVector = weatherCodeIcon(code),
        contentDescription = contentDescription,
    )
}
