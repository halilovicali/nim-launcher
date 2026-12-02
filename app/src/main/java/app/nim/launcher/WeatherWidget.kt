package app.nim.launcher

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Address
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import android.os.Build
import android.os.CancellationSignal
import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.math.round

internal sealed interface WeatherSource {
    val key: String

    data class City(val name: String) : WeatherSource {
        override val key = "city:${name.lowercase(Locale.ROOT)}"
    }

    data object CurrentLocation : WeatherSource {
        override val key = "current_location"
    }
}

internal data class CachedWeather(val reading: WeatherReading, val fetchedAtMillis: Long)

internal sealed interface WeatherState {
    data object Hidden : WeatherState
    data object Loading : WeatherState
    data class Ready(val reading: WeatherReading, val stale: Boolean = false) : WeatherState
    data class Failed(val message: String) : WeatherState
}

private const val refreshIntervalMillis = 30 * 60 * 1_000L
internal const val weatherLocationPermission = Manifest.permission.ACCESS_COARSE_LOCATION

internal fun hasWeatherLocationPermission(context: Context): Boolean =
    ContextCompat.checkSelfPermission(context, weatherLocationPermission) == PackageManager.PERMISSION_GRANTED

@Composable
internal fun rememberWeather(
    preferences: NimPreferences,
    source: WeatherSource?,
    homeVisible: Boolean,
    locationPermissionGranted: Boolean,
): WeatherState {
    if (source == null) return WeatherState.Hidden
    if (source == WeatherSource.CurrentLocation && !locationPermissionGranted) {
        return WeatherState.Failed("Allow location in weather settings")
    }

    val context = LocalContext.current.applicationContext
    val canRefresh by rememberUpdatedState(homeVisible)
    val cached = remember(source.key) { preferences.cachedWeather(source.key) }
    var state by remember(source.key) {
        mutableStateOf<WeatherState>(cached?.let { WeatherState.Ready(it.reading) } ?: WeatherState.Loading)
    }
    LaunchedEffect(source.key, context) {
        var reading = cached?.reading
        val age = cached?.let { System.currentTimeMillis() - it.fetchedAtMillis }
        val remaining = if (age != null && age in 0 until refreshIntervalMillis) refreshIntervalMillis - age else 0L
        var nextRefresh = SystemClock.elapsedRealtime() + remaining

        while (isActive) {
            delay((nextRefresh - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            snapshotFlow { canRefresh }.first { it }
            try {
                val updated = when (source) {
                    is WeatherSource.City -> withContext(Dispatchers.IO) { WeatherClient.fetch(source.name) }
                    WeatherSource.CurrentLocation -> fetchLocalWeather(context)
                }
                reading = updated
                state = WeatherState.Ready(updated)
                preferences.cacheWeather(source.key, CachedWeather(updated, System.currentTimeMillis()))
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (failure: Exception) {
                state = reading?.let { WeatherState.Ready(it, stale = true) }
                    ?: WeatherState.Failed(failure.message ?: "Weather unavailable")
            }
            nextRefresh = SystemClock.elapsedRealtime() + refreshIntervalMillis
        }
    }
    return state
}

private suspend fun fetchLocalWeather(context: Context): WeatherReading = coroutineScope {
    val location = currentLocation(context) ?: error("Current location unavailable")
    val latitude = round(location.latitude * 100) / 100
    val longitude = round(location.longitude * 100) / 100
    val place = async { locationName(context, latitude, longitude) }
    val weather = withContext(Dispatchers.IO) { WeatherClient.fetch(latitude, longitude) }
    weather.copy(location = place.await() ?: weather.location)
}

@SuppressLint("MissingPermission")
private suspend fun currentLocation(context: Context): Location? {
    if (!hasWeatherLocationPermission(context)) return null
    val manager = context.getSystemService(LocationManager::class.java)
    if (!LocationManagerCompat.isLocationEnabled(manager)) return null
    for (provider in listOf(LocationManager.FUSED_PROVIDER, LocationManager.NETWORK_PROVIDER)) {
        if (!manager.isProviderEnabled(provider)) continue
        val location = withTimeoutOrNull(8_000) {
            suspendCancellableCoroutine { continuation ->
                val signal = CancellationSignal()
                continuation.invokeOnCancellation { signal.cancel() }
                try {
                    LocationManagerCompat.getCurrentLocation(manager, provider, signal, context.mainExecutor) {
                        continuation.resume(it)
                    }
                } catch (_: SecurityException) {
                    continuation.resume(null)
                } catch (_: IllegalArgumentException) {
                    continuation.resume(null)
                }
            }
        }
        if (location != null) return location
    }
    return null
}

private suspend fun locationName(context: Context, latitude: Double, longitude: Double): String? {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU || !Geocoder.isPresent()) return null
    val address = withTimeoutOrNull(3_500) {
        suspendCancellableCoroutine { continuation ->
            val result = object : Geocoder.GeocodeListener {
                override fun onGeocode(addresses: MutableList<Address>) {
                    continuation.resume(addresses.firstOrNull())
                }

                override fun onError(errorMessage: String?) {
                    continuation.resume(null)
                }
            }
            runCatching { Geocoder(context).getFromLocation(latitude, longitude, 1, result) }
                .onFailure { continuation.resume(null) }
        }
    }
    return address?.locality ?: address?.subAdminArea
}
