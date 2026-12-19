package com.example.weatherai.ui.today

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import com.example.weatherai.ui.shared.SharedWeatherViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherRefreshBox(
    sharedVm: SharedWeatherViewModel,
    refreshing: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = { sharedVm.refreshForecast() },
        modifier = modifier.fillMaxSize(),
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            content()
        }
    }
}

@Composable
fun EmptyLocationHint() {
    Column(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Icon(Icons.Outlined.Info, contentDescription = null)
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = "Search for a city or use your device location from the top bar.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}

@Composable
fun EmptyForecastHint() {
    Column(modifier = Modifier.padding(24.dp)) {
        Text(
            text = "Pull to refresh or wait for the forecast to load.",
            style = MaterialTheme.typography.bodyLarge,
        )
    }
}
