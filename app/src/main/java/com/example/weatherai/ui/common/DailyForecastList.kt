package com.example.weatherai.ui.common

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weatherai.data.model.DayBlock
import kotlin.math.roundToInt

/** Scrollable list of daily forecasts with a header; used by the 7-day and 16-day tabs. */
@Composable
fun DailyForecastList(
    days: List<DayBlock>,
    title: String,
    subtitle: String? = null,
) {
    val lows = days.mapNotNull { it.tempMinC }
    val highs = days.mapNotNull { it.tempMaxC }
    val rangeMin = lows.minOrNull() ?: highs.minOrNull() ?: 0.0
    val rangeMax = highs.maxOrNull() ?: lows.maxOrNull() ?: 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "header") {
            Column(modifier = Modifier.padding(bottom = 4.dp)) {
                Text(title, style = MaterialTheme.typography.titleLarge)
                if (subtitle != null) {
                    Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }
        items(days, key = { it.dateIso }) { day ->
            DayRow(day = day, rangeMin = rangeMin, rangeMax = rangeMax)
        }
    }
}

@Composable
fun DayRow(day: DayBlock, rangeMin: Double, rangeMax: Double) {
    Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.large,
    ) {
        Column(modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Column(modifier = Modifier.width(92.dp)) {
                    Text(
                        formatDayLabel(day.dateIso),
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        formatShortDate(day.dateIso),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                WeatherCodeIcon(
                    code = day.weatherCode,
                    contentDescription = weatherDescription(day.weatherCode),
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp),
                )
                Spacer(Modifier.width(12.dp))
                Text(
                    formatTemp(day.tempMinC),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.width(36.dp),
                )
                TemperatureRangeBar(
                    low = day.tempMinC,
                    high = day.tempMaxC,
                    rangeMin = rangeMin,
                    rangeMax = rangeMax,
                    modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                )
                Text(formatTemp(day.tempMaxC), style = MaterialTheme.typography.titleMedium)
            }
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(
                    weatherDescription(day.weatherCode),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                day.precipitationMm?.takeIf { it >= 0.1 }?.let {
                    InfoChip(Icons.Outlined.WaterDrop, "%.1f mm".format(it))
                }
                day.windMaxKmh?.let { InfoChip(Icons.Outlined.Air, "${it.roundToInt()} km/h") }
            }
        }
    }
}

@Composable
private fun InfoChip(icon: ImageVector, text: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(icon, contentDescription = null, modifier = Modifier.size(14.dp), tint = MaterialTheme.colorScheme.primary)
        Spacer(Modifier.width(4.dp))
        Text(text, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

/** A track spanning [rangeMin]..[rangeMax] with a coloured segment for this day's [low]..[high]. */
@Composable
private fun TemperatureRangeBar(
    low: Double?,
    high: Double?,
    rangeMin: Double,
    rangeMax: Double,
    modifier: Modifier = Modifier,
) {
    val span = (rangeMax - rangeMin).takeIf { it > 0 } ?: 1.0
    val start = (((low ?: rangeMin) - rangeMin) / span).toFloat().coerceIn(0f, 1f)
    val end = (((high ?: rangeMax) - rangeMin) / span).toFloat().coerceIn(start, 1f)
    BoxWithConstraints(
        modifier = modifier
            .height(6.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
    ) {
        Box(
            modifier = Modifier
                .offset(x = maxWidth * start)
                .width((maxWidth * (end - start)).coerceAtLeast(6.dp))
                .height(6.dp)
                .clip(CircleShape)
                .background(Brush.horizontalGradient(listOf(Color(0xFF4FC3F7), Color(0xFFFFB74D)))),
        )
    }
}
