package app.nim.launcher

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import java.util.Locale

internal sealed interface WeatherSource {
    val key: String

    data class City(val name: String) : WeatherSource {
        override val key = "city:${name.lowercase(Locale.ROOT)}"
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
@Composable
internal fun rememberWeather(
    preferences: NimPreferences,
    source: WeatherSource?,
    homeVisible: Boolean,
): WeatherState {
    if (source == null) return WeatherState.Hidden

    val canRefresh by rememberUpdatedState(homeVisible)
    val cached = remember(source.key) { preferences.cachedWeather(source.key) }
    var state by remember(source.key) {
        mutableStateOf<WeatherState>(cached?.let { WeatherState.Ready(it.reading) } ?: WeatherState.Loading)
    }
    LaunchedEffect(source.key) {
        var reading = cached?.reading
        val age = cached?.let { System.currentTimeMillis() - it.fetchedAtMillis }
        val remaining = if (age != null && age in 0 until refreshIntervalMillis) refreshIntervalMillis - age else 0L
        var nextRefresh = SystemClock.elapsedRealtime() + remaining

        while (isActive) {
            delay((nextRefresh - SystemClock.elapsedRealtime()).coerceAtLeast(0L))
            snapshotFlow { canRefresh }.first { it }
            try {
                val updated = withContext(Dispatchers.IO) {
                    WeatherClient.fetch((source as WeatherSource.City).name)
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
