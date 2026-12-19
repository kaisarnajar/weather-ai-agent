package com.example.weatherai.data.repository

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.os.Build
import androidx.core.content.ContextCompat
import com.example.weatherai.data.model.Place
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import javax.inject.Inject
import javax.inject.Singleton
import kotlin.coroutines.resume

@Singleton
class LocationRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val fusedClient by lazy { LocationServices.getFusedLocationProviderClient(context) }

    fun hasLocationPermission(): Boolean =
        ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_COARSE_LOCATION) ==
            PackageManager.PERMISSION_GRANTED

    /**
     * The device's location as a [Place], named via the platform geocoder when possible.
     * Uses the last known fix, or asks for a fresh one when there is none. Null if it can't be found.
     */
    @SuppressLint("MissingPermission")
    suspend fun getCurrentPlace(): Place? {
        if (!hasLocationPermission()) return null
        val location = runCatching { fusedClient.lastLocation.await() }.getOrNull()
            ?: withTimeoutOrNull(15_000) {
                val cancellation = CancellationTokenSource()
                try {
                    runCatching {
                        fusedClient.getCurrentLocation(Priority.PRIORITY_BALANCED_POWER_ACCURACY, cancellation.token).await()
                    }.getOrNull()
                } finally {
                    cancellation.cancel()
                }
            }
            ?: return null
        val name = reverseGeocode(location.latitude, location.longitude)
            ?: "%.3f°, %.3f°".format(Locale.US, location.latitude, location.longitude)
        return Place(name = name, latitude = location.latitude, longitude = location.longitude)
    }

    /** "City, Region, Country" for the coordinates, or null when the geocoder is unavailable. */
    private suspend fun reverseGeocode(lat: Double, lon: Double): String? {
        if (!Geocoder.isPresent()) return null
        val geocoder = Geocoder(context, Locale.getDefault())
        val address: Address? = runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                withTimeoutOrNull(5_000) {
                    suspendCancellableCoroutine { cont ->
                        geocoder.getFromLocation(
                            lat,
                            lon,
                            1,
                            object : Geocoder.GeocodeListener {
                                override fun onGeocode(addresses: MutableList<Address>) {
                                    cont.resume(addresses.firstOrNull())
                                }

                                override fun onError(errorMessage: String?) {
                                    cont.resume(null)
                                }
                            },
                        )
                    }
                }
            } else {
                withContext(Dispatchers.IO) {
                    @Suppress("DEPRECATION")
                    geocoder.getFromLocation(lat, lon, 1)?.firstOrNull()
                }
            }
        }.getOrNull()
        if (address == null) return null
        val city = address.locality ?: address.subAdminArea ?: return null
        return listOfNotNull(city, address.adminArea, address.countryName)
            .distinct()
            .joinToString(", ")
    }
}
