package com.example.weatherai.ui.week

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.weatherai.data.model.DayBlock
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.ui.common.WeatherCodeIcon
import com.example.weatherai.ui.shared.SharedWeatherViewModel
import com.example.weatherai.ui.today.EmptyForecastHint
import com.example.weatherai.ui.today.EmptyLocationHint
import com.example.weatherai.ui.today.WeatherRefreshBox

@Composable
fun WeekRoute(sharedVm: SharedWeatherViewModel) {
    val forecast by sharedVm.forecast.collectAsState()
    val loading by sharedVm.loading.collectAsState()
    val place by sharedVm.place.collectAsState()

    WeatherRefreshBox(sharedVm = sharedVm, refreshing = loading) {
        when {
            place == null -> EmptyLocationHint()
            forecast == null && !loading -> EmptyForecastHint()
            forecast != null -> WeekContent(forecast!!)
            else -> Spacer(modifier = Modifier.height(120.dp))
        }
    }
}

@Composable
private fun WeekContent(forecast: Forecast) {
    val days = forecast.daily.take(7)
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text("Next 7 days", style = MaterialTheme.typography.titleMedium)
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(days, key = { it.dateIso }) { day ->
                DayRow(day)
            }
            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}

@Composable
fun DayRow(day: DayBlock) {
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
                WeatherCodeIcon(code = day.weatherCode, contentDescription = null)
                Column {
                    Text(
                        text = day.dateIso,
                        style = MaterialTheme.typography.titleSmall,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text =
                            buildString {
                                day.sunrise?.let { append("Sunrise $it") }
                                if (day.sunrise != null && day.sunset != null) append(" • ")
                                day.sunset?.let { append("Sunset $it") }
                            },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                Text(
                    text =
                        "${day.tempMaxC?.let { "${it.toInt()}°" } ?: "—"} / ${day.tempMinC?.let { "${it.toInt()}°" } ?: "—"}",
                    style = MaterialTheme.typography.titleMedium,
                )
                Text(
                    text =
                        buildString {
                            day.precipitationMm?.let { append("%.1f mm precip".format(it)) }
                            if (day.precipitationMm != null && day.windMaxKmh != null) append(" • ")
                            day.windMaxKmh?.let { append("%.0f km/h".format(it)) }
                        },
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}
