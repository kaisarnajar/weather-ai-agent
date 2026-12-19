package com.example.weatherai.ui.navigation

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.Chat
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.navigation.NavDestination.Companion.hasRoute
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.weatherai.ui.chat.ChatRoute
import com.example.weatherai.ui.chat.ChatViewModel
import com.example.weatherai.ui.extended.ExtendedRoute
import com.example.weatherai.ui.settings.SettingsRoute
import com.example.weatherai.ui.shared.SharedWeatherViewModel
import com.example.weatherai.ui.today.TodayRoute
import com.example.weatherai.ui.week.WeekRoute
import kotlinx.coroutines.launch

private data class BottomDestination(
    val route: Route,
    val label: String,
    val icon: ImageVector,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WeatherRoot() {
    val activity = LocalContext.current as ComponentActivity
    val sharedVm: SharedWeatherViewModel = hiltViewModel(activity)
    val chatVm: ChatViewModel = hiltViewModel(activity)

    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentDestination = navBackStackEntry?.destination

    val place by sharedVm.place.collectAsState()
    val query by sharedVm.searchQuery.collectAsState()
    val results by sharedVm.searchResults.collectAsState()

    val globalError by sharedVm.error.collectAsState()
    LaunchedEffect(globalError) {
        val msg = globalError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        sharedVm.consumeError()
    }

    val chatError by chatVm.error.collectAsState()
    LaunchedEffect(chatError) {
        val msg = chatError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        chatVm.consumeError()
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.RequestMultiplePermissions(),
        ) { grants ->
            val ok =
                grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (ok) {
                scope.launch { sharedVm.loadFromDeviceLocation() }
            }
        }

    val destinations =
        listOf(
            BottomDestination(Route.Today, "Today", Icons.Outlined.WbSunny),
            BottomDestination(Route.Week, "7 days", Icons.Outlined.CalendarMonth),
            BottomDestination(Route.Extended, "16 days", Icons.Outlined.DateRange),
            BottomDestination(Route.Chat, "Chat", Icons.Outlined.Chat),
        )

    val onTab = currentDestination == null || destinations.any { currentDestination.hasRoute(it.route::class) }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (onTab) Column {
                TopAppBar(
                    title = { Text(place?.name ?: "Weather AI") },
                    actions = {
                        IconButton(
                            onClick = {
                                permissionLauncher.launch(
                                    arrayOf(
                                        Manifest.permission.ACCESS_FINE_LOCATION,
                                        Manifest.permission.ACCESS_COARSE_LOCATION,
                                    ),
                                )
                            },
                        ) {
                            Icon(Icons.Outlined.MyLocation, contentDescription = "Use device location")
                        }
                        IconButton(onClick = { navController.navigate(Route.Settings) }) {
                            Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                        }
                    },
                )
                Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    OutlinedTextField(
                        value = query,
                        onValueChange = sharedVm::onSearchQueryChange,
                        modifier = Modifier.fillMaxWidth(),
                        placeholder = { Text("Search city…") },
                        singleLine = true,
                        trailingIcon = {
                            IconButton(onClick = { sharedVm.search() }) {
                                Icon(Icons.Outlined.Search, contentDescription = "Search")
                            }
                        },
                    )
                    if (results.isNotEmpty()) {
                        LazyColumn(
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 280.dp)
                                    .padding(top = 8.dp),
                        ) {
                            items(results, key = { "${it.latitude}_${it.longitude}_${it.name}" }) { p ->
                                Card(
                                    onClick = { sharedVm.selectPlace(p) },
                                    modifier =
                                        Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 4.dp),
                                    colors =
                                        CardDefaults.cardColors(
                                            containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                        ),
                                ) {
                                    Text(
                                        text = p.name,
                                        modifier = Modifier.padding(12.dp),
                                        style = MaterialTheme.typography.bodyLarge,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        },
        bottomBar = {
            if (onTab) NavigationBar {
                destinations.forEach { dest ->
                    val selected =
                        currentDestination?.hierarchy?.any { it.hasRoute(dest.route::class) } == true
                    NavigationBarItem(
                        selected = selected,
                        onClick = {
                            navController.navigate(dest.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = { Icon(dest.icon, contentDescription = dest.label) },
                        label = { Text(dest.label) },
                    )
                }
            }
        },
    ) { innerPadding ->
        NavHost(
            navController = navController,
            startDestination = Route.Today,
            modifier = Modifier.padding(innerPadding).consumeWindowInsets(innerPadding),
        ) {
            composable<Route.Today> { TodayRoute(sharedVm) }
            composable<Route.Week> { WeekRoute(sharedVm) }
            composable<Route.Extended> { ExtendedRoute(sharedVm) }
            composable<Route.Chat> { ChatRoute(sharedVm, chatVm) }
            composable<Route.Settings> { SettingsRoute(onBack = { navController.popBackStack() }) }
        }
    }
}
