package com.example.weatherai.ui.today

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.NightsStay
import androidx.compose.material.icons.outlined.Umbrella
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material.icons.outlined.WbTwilight
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.weatherai.data.model.DayBlock
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.model.HourBlock
import com.example.weatherai.ui.common.WeatherCodeIcon
import com.example.weatherai.ui.common.WeatherCondition
import com.example.weatherai.ui.common.formatClock
import com.example.weatherai.ui.common.formatHour
import com.example.weatherai.ui.common.formatTemp
import com.example.weatherai.ui.common.isNight
import com.example.weatherai.ui.common.weatherDescription
import com.example.weatherai.ui.shared.SharedWeatherViewModel
import java.text.DateFormat
import java.time.LocalDateTime
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Date
import kotlin.math.max
import kotlin.math.roundToInt

@Composable
fun TodayRoute(sharedVm: SharedWeatherViewModel) {
    val forecast by sharedVm.forecast.collectAsStateWithLifecycle()
    val loading by sharedVm.loading.collectAsStateWithLifecycle()
    val place by sharedVm.place.collectAsStateWithLifecycle()

    WeatherRefreshBox(sharedVm = sharedVm, refreshing = loading) {
        val current = forecast
        when {
            place == null -> EmptyLocationHint()
            current != null -> TodayContent(current)
            !loading -> EmptyForecastHint(onRetry = { sharedVm.refreshForecast() })
            else -> Box(modifier = Modifier.fillMaxWidth().height(120.dp))
        }
    }
}

/** The next [count] hours starting at the current hour in the forecast's own time zone. */
internal fun upcomingHours(forecast: Forecast, count: Int = 24, now: LocalDateTime? = null): List<HourBlock> {
    val zone = forecast.timezone?.let { runCatching { ZoneId.of(it) }.getOrNull() } ?: ZoneId.systemDefault()
    val currentHour = (now ?: LocalDateTime.now(zone)).truncatedTo(ChronoUnit.HOURS)
    val start = forecast.hourly.indexOfFirst { h ->
        runCatching { !LocalDateTime.parse(h.timeIso).isBefore(currentHour) }.getOrDefault(false)
    }.takeIf { it >= 0 } ?: 0
    return forecast.hourly.drop(start).take(count)
}

@Composable
private fun TodayContent(forecast: Forecast) {
    val hours = remember(forecast) { upcomingHours(forecast) }
    val today = forecast.daily.firstOrNull()
    val now = hours.firstOrNull()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        if (now != null) {
            item(key = "hero") { HeroCard(now = now, today = today, fetchedAt = forecast.fetchedAtEpochMs) }
        }
        if (hours.isNotEmpty()) {
            item(key = "hourly-title") { SectionTitle("Next 24 hours") }
            item(key = "hourly") { HourlyStrip(hours = hours, today = today) }
            item(key = "chart") { TemperatureChart(hours = hours) }
        }
        if (now != null) {
            item(key = "details-title") { SectionTitle("Details") }
            item(key = "details") { DetailsGrid(now = now, today = today) }
        }
    }
}

@Composable
private fun HeroCard(now: HourBlock, today: DayBlock?, fetchedAt: Long) {
    val night = isNight(now.timeIso, today?.sunrise, today?.sunset)
    val condition = WeatherCondition.fromCode(now.weatherCode)
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(MaterialTheme.shapes.extraLarge)
            .background(Brush.linearGradient(condition.gradient(night)))
            .padding(24.dp),
    ) {
        Column {
            Row(verticalAlignment = Alignment.Top) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = formatTemp(now.temperatureC),
                        style = MaterialTheme.typography.displayLarge,
                        color = Color.White,
                    )
                    Text(
                        text = weatherDescription(now.weatherCode),
                        style = MaterialTheme.typography.titleLarge,
                        color = Color.White,
                    )
                }
                WeatherCodeIcon(
                    code = now.weatherCode,
                    contentDescription = null,
                    isNight = night,
                    tint = Color.White.copy(alpha = 0.9f),
                    modifier = Modifier.size(72.dp),
                )
            }
            Spacer(Modifier.height(12.dp))
            if (today != null) {
                Text(
                    text = "H ${formatTemp(today.tempMaxC)}  ·  L ${formatTemp(today.tempMinC)}",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
            Text(
                text = "Updated ${DateFormat.getTimeInstance(DateFormat.SHORT).format(Date(fetchedAt))}",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White.copy(alpha = 0.75f),
            )
        }
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(text, style = MaterialTheme.typography.titleMedium, modifier = Modifier.padding(top = 4.dp))
}

@Composable
private fun HourlyStrip(hours: List<HourBlock>, today: DayBlock?) {
    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        itemsIndexed(hours, key = { _, h -> h.timeIso }) { index, hour ->
            val isNow = index == 0
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = if (isNow) {
                        MaterialTheme.colorScheme.primaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                ),
                shape = MaterialTheme.shapes.large,
            ) {
                Column(
                    modifier = Modifier.width(68.dp).padding(vertical = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (isNow) "Now" else formatHour(hour.timeIso),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                    )
                    WeatherCodeIcon(
                        code = hour.weatherCode,
                        contentDescription = weatherDescription(hour.weatherCode),
                        isNight = isNight(hour.timeIso, today?.sunrise, today?.sunset),
                    )
                    Text(formatTemp(hour.temperatureC), style = MaterialTheme.typography.titleMedium)
                    val rain = hour.precipitationProbabilityPercent
                    Text(
                        text = if (rain != null && rain > 0) "$rain%" else " ",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}

@Composable
private fun TemperatureChart(hours: List<HourBlock>) {
    val points = hours.mapNotNull { h -> h.temperatureC?.let { h.timeIso to it } }
    if (points.size < 2) return
    val temps = points.map { it.second }
    val minT = temps.min()
    val maxT = temps.max()
    val pad = max(1.0, (maxT - minT) * 0.2)
    val low = minT - pad
    val high = maxT + pad
    val line = MaterialTheme.colorScheme.primary
    val fill = Brush.verticalGradient(listOf(line.copy(alpha = 0.35f), line.copy(alpha = 0f)))

    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(modifier = Modifier.fillMaxWidth()) {
                Text("Temperature", style = MaterialTheme.typography.labelLarge, modifier = Modifier.weight(1f))
                Text(
                    "${formatTemp(minT)} – ${formatTemp(maxT)}",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            Spacer(Modifier.height(12.dp))
            Canvas(modifier = Modifier.fillMaxWidth().height(120.dp)) {
                val n = temps.size
                fun x(i: Int) = i / (n - 1f) * size.width
                fun y(t: Double) = (size.height - ((t - low) / (high - low)).toFloat() * size.height)

                val path = Path().apply {
                    moveTo(x(0), y(temps[0]))
                    for (i in 1 until n) {
                        val midX = (x(i - 1) + x(i)) / 2
                        cubicTo(midX, y(temps[i - 1]), midX, y(temps[i]), x(i), y(temps[i]))
                    }
                }
                val area = Path().apply {
                    addPath(path)
                    lineTo(x(n - 1), size.height)
                    lineTo(x(0), size.height)
                    close()
                }
                drawPath(area, brush = fill)
                drawPath(path, color = line, style = Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round))
                val maxIndex = temps.indexOf(maxT)
                val minIndex = temps.indexOf(minT)
                listOf(maxIndex, minIndex).forEach { i ->
                    drawCircle(color = line, radius = 4.dp.toPx(), center = Offset(x(i), y(temps[i])))
                }
            }
            Spacer(Modifier.height(8.dp))
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                val labelIndexes = listOf(0, points.size / 4, points.size / 2, points.size * 3 / 4, points.size - 1)
                labelIndexes.distinct().forEach { i ->
                    Text(
                        text = if (i == 0) "Now" else formatHour(points[i].first),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun DetailsGrid(now: HourBlock, today: DayBlock?) {
    val tiles = listOf(
        Triple(Icons.Outlined.Umbrella, "Chance of rain", now.precipitationProbabilityPercent?.let { "$it%" }),
        Triple(Icons.Outlined.WaterDrop, "Humidity", now.humidityPercent?.let { "$it%" }),
        Triple(Icons.Outlined.Air, "Wind", now.windSpeedKmh?.let { "${it.roundToInt()} km/h" }),
        Triple(Icons.Outlined.LightMode, "UV index", now.uvIndex?.let { uvLabel(it) }),
        Triple(Icons.Outlined.WbTwilight, "Sunrise", formatClock(today?.sunrise)),
        Triple(Icons.Outlined.NightsStay, "Sunset", formatClock(today?.sunset)),
    ).filter { it.third != null }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        tiles.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                row.forEach { (icon, label, value) ->
                    MetricTile(icon = icon, label = label, value = value.orEmpty(), modifier = Modifier.weight(1f))
                }
                if (row.size == 1) Spacer(Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun MetricTile(icon: ImageVector, label: String, value: String, modifier: Modifier = Modifier) {
    Card(
        modifier = modifier,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(6.dp))
                Text(
                    label,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(value, style = MaterialTheme.typography.titleLarge)
        }
    }
}

private fun uvLabel(uv: Double): String {
    val level = when {
        uv < 3 -> "Low"
        uv < 6 -> "Moderate"
        uv < 8 -> "High"
        uv < 11 -> "Very high"
        else -> "Extreme"
    }
    return "${uv.roundToInt()} · $level"
}
