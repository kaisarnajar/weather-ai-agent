package com.example.weatherai.ui.shared

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.weatherai.data.model.Forecast
import com.example.weatherai.data.model.Place
import com.example.weatherai.data.prefs.UserPlacePreferences
import com.example.weatherai.data.repository.ForecastLoadResult
import com.example.weatherai.data.repository.LocationRepository
import com.example.weatherai.data.repository.WeatherRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SharedWeatherViewModel @Inject constructor(
    private val weatherRepository: WeatherRepository,
    private val locationRepository: LocationRepository,
    private val userPlacePreferences: UserPlacePreferences,
) : ViewModel() {

    private val _place = MutableStateFlow<Place?>(null)
    val place: StateFlow<Place?> = _place.asStateFlow()

    private val _forecast = MutableStateFlow<Forecast?>(null)
    val forecast: StateFlow<Forecast?> = _forecast.asStateFlow()

    private val _loading = MutableStateFlow(false)
    val loading: StateFlow<Boolean> = _loading.asStateFlow()

    private val _error = MutableStateFlow<String?>(null)
    val error: StateFlow<String?> = _error.asStateFlow()

    private val _searchResults = MutableStateFlow<List<Place>>(emptyList())
    val searchResults: StateFlow<List<Place>> = _searchResults.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _searching = MutableStateFlow(false)
    val searching: StateFlow<Boolean> = _searching.asStateFlow()

    init {
        observeSearchQuery()
        viewModelScope.launch {
            userPlacePreferences.savedPlaceFlow.collect { saved ->
                if (saved == null) return@collect
                val current = _place.value
                if (current == null ||
                    current.latitude != saved.latitude ||
                    current.longitude != saved.longitude
                ) {
                    _place.value = saved
                    refreshForecast()
                }
            }
        }
    }

    fun onSearchQueryChange(q: String) {
        _searchQuery.value = q
    }

    /** Runs the search right away (keyboard Search action). */
    fun search() {
        viewModelScope.launch { runSearch(_searchQuery.value) }
    }

    /** Searches automatically a moment after the user stops typing. */
    @OptIn(FlowPreview::class)
    private fun observeSearchQuery() {
        viewModelScope.launch {
            _searchQuery
                .debounce(350)
                .distinctUntilChanged()
                .collectLatest { runSearch(it) }
        }
    }

    private suspend fun runSearch(query: String) {
        val q = query.trim()
        if (q.length < 2) {
            _searchResults.value = emptyList()
            return
        }
        _searching.value = true
        try {
            weatherRepository.searchPlaces(q).fold(
                onSuccess = { _searchResults.value = it },
                onFailure = {
                    if (it is CancellationException) throw it
                    _error.value = "Search failed. Check your connection."
                    _searchResults.value = emptyList()
                },
            )
        } finally {
            _searching.value = false
        }
    }

    fun clearSearchResults() {
        _searchResults.value = emptyList()
    }

    fun selectPlace(place: Place) {
        viewModelScope.launch {
            userPlacePreferences.savePlace(place)
            _place.value = place
            _searchResults.value = emptyList()
            _searchQuery.value = ""
            refreshForecast()
        }
    }

    fun refreshForecast() {
        val p = _place.value ?: return
        viewModelScope.launch {
            _loading.value = true
            _error.value = null
            when (val result = weatherRepository.loadForecast(p, forecastDays = 16)) {
                is ForecastLoadResult.Success -> {
                    _forecast.value = result.forecast
                }
                is ForecastLoadResult.Failure -> {
                    _error.value = result.message
                    if (result.cachedForecast != null) {
                        _forecast.value = result.cachedForecast
                    }
                }
            }
            _loading.value = false
        }
    }

    suspend fun loadFromDeviceLocation(): Boolean {
        if (!locationRepository.hasLocationPermission()) return false
        _loading.value = true
        val p = try {
            locationRepository.getCurrentPlace()
        } finally {
            _loading.value = false
        }
        if (p == null) {
            _error.value = "Couldn't find your location. Make sure location is on, or search for a city."
            return false
        }
        userPlacePreferences.savePlace(p)
        _place.value = p
        refreshForecast()
        return true
    }

    fun consumeError() {
        _error.value = null
    }
}
