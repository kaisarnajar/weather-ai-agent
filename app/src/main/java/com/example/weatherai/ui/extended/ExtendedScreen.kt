package com.example.weatherai.ui.extended

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.ui.shared.SharedWeatherViewModel
import com.example.weatherai.ui.today.EmptyForecastHint
import com.example.weatherai.ui.today.EmptyLocationHint
import com.example.weatherai.ui.today.WeatherRefreshBox
import com.example.weatherai.ui.week.DayRow

@Composable
fun ExtendedRoute(sharedVm: SharedWeatherViewModel) {
    val forecast by sharedVm.forecast.collectAsState()
    val loading by sharedVm.loading.collectAsState()
    val place by sharedVm.place.collectAsState()

    WeatherRefreshBox(sharedVm = sharedVm, refreshing = loading) {
        when {
            place == null -> EmptyLocationHint()
            forecast == null && !loading -> EmptyForecastHint()
            forecast != null -> ExtendedContent(forecast!!)
            else -> Spacer(modifier = Modifier.height(120.dp))
        }
    }
}

@Composable
private fun ExtendedContent(forecast: Forecast) {
    val days = forecast.daily
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Extended outlook (${days.size} days available)",
            style = MaterialTheme.typography.titleMedium,
        )
        LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(days, key = { it.dateIso }) { day ->
                DayRow(day)
            }
            item { Spacer(modifier = Modifier.height(88.dp)) }
        }
    }
}
