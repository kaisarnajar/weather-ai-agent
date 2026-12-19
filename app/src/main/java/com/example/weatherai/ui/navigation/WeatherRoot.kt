package com.example.weatherai.ui.navigation

import android.Manifest
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.DateRange
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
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
import com.example.weatherai.ui.search.LocationSearch
import com.example.weatherai.ui.search.splitPlaceName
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

private val destinations =
    listOf(
        BottomDestination(Route.Today, "Today", Icons.Outlined.WbSunny),
        BottomDestination(Route.Week, "7 days", Icons.Outlined.CalendarMonth),
        BottomDestination(Route.Extended, "16 days", Icons.Outlined.DateRange),
        BottomDestination(Route.Chat, "Chat", Icons.AutoMirrored.Outlined.Chat),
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

    val place by sharedVm.place.collectAsStateWithLifecycle()
    val query by sharedVm.searchQuery.collectAsStateWithLifecycle()
    val results by sharedVm.searchResults.collectAsStateWithLifecycle()
    val searching by sharedVm.searching.collectAsStateWithLifecycle()

    val globalError by sharedVm.error.collectAsStateWithLifecycle()
    LaunchedEffect(globalError) {
        val msg = globalError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        sharedVm.consumeError()
    }

    val chatError by chatVm.error.collectAsStateWithLifecycle()
    LaunchedEffect(chatError) {
        val msg = chatError ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        chatVm.consumeError()
    }

    val permissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { grants ->
            val ok =
                grants[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    grants[Manifest.permission.ACCESS_COARSE_LOCATION] == true
            if (ok) {
                scope.launch { sharedVm.loadFromDeviceLocation() }
            } else {
                scope.launch { snackbarHostState.showSnackbar("Location permission denied. Search for a city instead.") }
            }
        }

    val onTab = currentDestination == null || destinations.any { currentDestination.hasRoute(it.route::class) }
    val onChat = currentDestination?.hasRoute(Route.Chat::class) == true

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            if (onTab) {
                Column {
                    TopAppBar(
                        title = { PlaceTitle(place?.name) },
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
                                Icon(Icons.Outlined.MyLocation, contentDescription = "Use my location")
                            }
                            IconButton(onClick = { navController.navigate(Route.Settings) }) {
                                Icon(Icons.Outlined.Settings, contentDescription = "Settings")
                            }
                        },
                    )
                    if (!onChat) {
                        LocationSearch(
                            query = query,
                            results = results,
                            searching = searching,
                            onQueryChange = sharedVm::onSearchQueryChange,
                            onSearch = sharedVm::search,
                            onSelect = sharedVm::selectPlace,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 8.dp),
                        )
                    }
                }
            }
        },
        bottomBar = {
            if (onTab) {
                NavigationBar {
                    destinations.forEach { dest ->
                        val selected = currentDestination?.hierarchy?.any { it.hasRoute(dest.route::class) } == true
                        NavigationBarItem(
                            selected = selected,
                            onClick = {
                                navController.navigate(dest.route) {
                                    popUpTo(navController.graph.findStartDestination().id) { saveState = true }
                                    launchSingleTop = true
                                    restoreState = true
                                }
                            },
                            icon = { Icon(dest.icon, contentDescription = null) },
                            label = { Text(dest.label) },
                        )
                    }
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
            composable<Route.Chat> { ChatRoute(sharedVm, chatVm, onOpenSettings = { navController.navigate(Route.Settings) }) }
            composable<Route.Settings> { SettingsRoute(onBack = { navController.popBackStack() }) }
        }
    }
}

@Composable
private fun PlaceTitle(name: String?) {
    if (name == null) {
        Text("Weather AI")
        return
    }
    val (city, region) = splitPlaceName(name)
    Column {
        Text(city, maxLines = 1, overflow = TextOverflow.Ellipsis)
        if (region != null) {
            Text(
                region,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}
