package com.example.weatherai.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.model.HourBlock
import com.example.weatherai.ui.common.WeatherCodeIcon
import com.example.weatherai.ui.shared.SharedWeatherViewModel
import kotlin.math.max
import kotlin.math.min

@Composable
fun TodayRoute(sharedVm: SharedWeatherViewModel) {
    val forecast by sharedVm.forecast.collectAsState()
    val loading by sharedVm.loading.collectAsState()
    val place by sharedVm.place.collectAsState()

    WeatherRefreshBox(sharedVm = sharedVm, refreshing = loading) {
        when {
            place == null ->
                EmptyLocationHint()

            forecast == null && !loading ->
                EmptyForecastHint()

            forecast != null ->
                TodayContent(forecast!!)

            else ->
                Box(modifier = Modifier.fillMaxWidth().height(120.dp))
        }
    }
}

@Composable
private fun TodayContent(forecast: Forecast) {
    val hours = forecast.hourly.take(24)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Next 24 hours (local forecast window)",
            style = MaterialTheme.typography.titleMedium,
        )
        HourlyTemperatureChart(hours = hours)
        LazyColumn(
            verticalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            items(hours, key = { it.timeIso }) { h ->
                HourRow(h)
            }
            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@Composable
private fun HourRow(h: HourBlock) {
    Card(
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.35f)),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                WeatherCodeIcon(code = h.weatherCode, contentDescription = null)
                Column {
                    Text(
                        text = formatHourLabel(h.timeIso),
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            buildString {
                                h.precipitationProbabilityPercent?.let { append("$it% rain • ") }
                                h.windSpeedKmh?.let { append("%.0f km/h wind".format(it)) }
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text = h.temperatureC?.let { "${it.toInt()}°C" } ?: "—",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                        buildString {
                            h.humidityPercent?.let { append("$it% RH") }
                            if (h.humidityPercent != null && h.uvIndex != null) append(" • ")
                            h.uvIndex?.let { append("UV %.1f".format(it)) }
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun HourlyTemperatureChart(hours: List<HourBlock>) {
    val temps = hours.mapNotNull { it.temperatureC }
    if (temps.isEmpty()) return

    val minT = temps.minOrNull() ?: return
    val maxT = temps.maxOrNull() ?: return
    val pad = max(1.0, (maxT - minT) * 0.15)
    val low = minT - pad
    val high = maxT + pad
    val primary = MaterialTheme.colorScheme.primary

    Card {
        Column(modifier = Modifier.padding(12.dp)) {
            Text("Temperature", style = MaterialTheme.typography.labelLarge)
            Spacer(modifier = Modifier.height(8.dp))
            Canvas(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(140.dp),
            ) {
                val w = size.width
                val h = size.height
                val n = temps.size
                if (n < 2) return@Canvas
                fun yFor(temp: Double): Float {
                    val t = ((temp - low) / (high - low)).coerceIn(0.0, 1.0)
                    return (h - (t * h)).toFloat()
                }
                val path = Path()
                temps.forEachIndexed { i, t ->
                    val x = i / (n - 1f) * w
                    val y = yFor(t)
                    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                }
                drawPath(
                    path = path,
                    color = primary,
                    style =
                        Stroke(
                            width = 4f,
                            cap = StrokeCap.Round,
                        ),
                )
                temps.forEachIndexed { i, t ->
                    val x = i / (n - 1f) * w
                    val y = yFor(t)
                    drawCircle(color = primary, radius = 5f, center = Offset(x, y))
                }
            }
        }
    }
}

private fun formatHourLabel(iso: String): String =
    runCatching {
        val part = iso.substringAfter('T')
        if (part.length >= 5) part.take(5) else iso
    }.getOrDefault(iso)
