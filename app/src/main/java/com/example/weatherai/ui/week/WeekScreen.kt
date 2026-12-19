package com.example.weatherai.ui.week

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.weatherai.ui.common.DailyForecastList
import com.example.weatherai.ui.shared.SharedWeatherViewModel
import com.example.weatherai.ui.today.EmptyForecastHint
import com.example.weatherai.ui.today.EmptyLocationHint
import com.example.weatherai.ui.today.WeatherRefreshBox

@Composable
fun WeekRoute(sharedVm: SharedWeatherViewModel) {
    val forecast by sharedVm.forecast.collectAsStateWithLifecycle()
    val loading by sharedVm.loading.collectAsStateWithLifecycle()
    val place by sharedVm.place.collectAsStateWithLifecycle()

    WeatherRefreshBox(sharedVm = sharedVm, refreshing = loading) {
        val current = forecast
        when {
            place == null -> EmptyLocationHint()
            current != null -> DailyForecastList(days = current.daily.take(7), title = "Next 7 days")
            !loading -> EmptyForecastHint(onRetry = { sharedVm.refreshForecast() })
            else -> Box(modifier = Modifier.fillMaxWidth().height(120.dp))
        }
    }
}
