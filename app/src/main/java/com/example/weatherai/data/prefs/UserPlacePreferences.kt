package com.example.weatherai.data.prefs

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.weatherai.data.model.Place
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject
import javax.inject.Singleton

private val Context.placeDataStore: DataStore<Preferences> by preferencesDataStore(name = "place_prefs")

@Singleton
class UserPlacePreferences @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val ds get() = context.placeDataStore

    private object Keys {
        val NAME = stringPreferencesKey("place_name")
        val LAT = doublePreferencesKey("place_lat")
        val LON = doublePreferencesKey("place_lon")
    }

    val savedPlaceFlow: Flow<Place?> = ds.data.map { prefs ->
        val name = prefs[Keys.NAME] ?: return@map null
        val lat = prefs[Keys.LAT] ?: return@map null
        val lon = prefs[Keys.LON] ?: return@map null
        Place(name = name, latitude = lat, longitude = lon)
    }

    suspend fun savePlace(place: Place) {
        ds.edit { prefs ->
            prefs[Keys.NAME] = place.name
            prefs[Keys.LAT] = place.latitude
            prefs[Keys.LON] = place.longitude
        }
    }

    suspend fun clear() {
        ds.edit { it.clear() }
    }
}
