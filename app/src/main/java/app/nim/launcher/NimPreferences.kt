package app.nim.launcher

import android.content.Context
import org.json.JSONObject

class NimPreferences(context: Context) {
    private val store = context.getSharedPreferences("nim_settings", Context.MODE_PRIVATE)

    internal var themePreference: ThemePreference
        get() {
            val selected = store.getString(KEY_THEME, null)
            return ThemePreference.entries.firstOrNull { it.name == selected } ?: ThemePreference.System
        }
        set(value) = store.edit().putString(KEY_THEME, value.name).apply()

    var wallpaperDimLevel: Int
        get() = store.getInt(KEY_WALLPAPER_DIM_LEVEL, 0).coerceIn(0, 5)
        set(value) = store.edit().putInt(KEY_WALLPAPER_DIM_LEVEL, value.coerceIn(0, 5)).apply()

    internal var clockOptions: ClockOptions
        get() {
            val position = store.getString(KEY_CLOCK_POSITION, null)
            return ClockOptions(
                position = ClockPosition.entries.firstOrNull { it.name == position } ?: ClockPosition.TopLeft,
                use24HourTime = store.getBoolean(KEY_CLOCK_24_HOUR, true),
            )
        }
        set(value) = store.edit()
            .putString(KEY_CLOCK_POSITION, value.position.name)
            .putBoolean(KEY_CLOCK_24_HOUR, value.use24HourTime)
            .apply()

    var homeAppSpacing: Int
        get() = store.getInt(KEY_HOME_APP_SPACING, 2).coerceIn(0, 24)
        set(value) = store.edit().putInt(KEY_HOME_APP_SPACING, value.coerceIn(0, 24)).apply()

    var homeAppMonospace: Boolean
        get() = store.getBoolean(KEY_HOME_APP_MONOSPACE, false)
        set(value) = store.edit().putBoolean(KEY_HOME_APP_MONOSPACE, value).apply()

    var weatherEnabled: Boolean
        get() = store.getBoolean(KEY_WEATHER_ENABLED, false)
        set(value) = store.edit().putBoolean(KEY_WEATHER_ENABLED, value).apply()

    var weatherCity: String
        get() = store.getString(KEY_WEATHER_CITY, "") ?: ""
        set(value) = store.edit().putString(KEY_WEATHER_CITY, value).apply()

    var weatherUsesLocation: Boolean
        get() = store.getBoolean(KEY_WEATHER_LOCATION, false)
        set(value) = store.edit().putBoolean(KEY_WEATHER_LOCATION, value).apply()

    var weatherLocationAsked: Boolean
        get() = store.getBoolean(KEY_WEATHER_LOCATION_ASKED, false)
        set(value) = store.edit().putBoolean(KEY_WEATHER_LOCATION_ASKED, value).apply()

    internal fun cachedWeather(sourceKey: String): CachedWeather? {
        val saved = store.getString(KEY_WEATHER_CACHE, null) ?: return null
        return runCatching {
            val json = JSONObject(saved)
            if (json.getString("source") != sourceKey) return null
            CachedWeather(
                reading = WeatherReading(
                    location = json.getString("location"),
                    temperature = json.getInt("temperature"),
                    unit = json.getString("unit"),
                    description = json.getString("description"),
                ),
                fetchedAtMillis = json.getLong("time"),
            )
        }.getOrNull()
    }

    internal fun cacheWeather(sourceKey: String, weather: CachedWeather) {
        val reading = weather.reading
        val json = JSONObject()
            .put("source", sourceKey)
            .put("location", reading.location)
            .put("temperature", reading.temperature)
            .put("unit", reading.unit)
            .put("description", reading.description)
            .put("time", weather.fetchedAtMillis)
        store.edit().putString(KEY_WEATHER_CACHE, json.toString()).apply()
    }

    var homeRoleRequested: Boolean
        get() = store.getBoolean(KEY_HOME_ROLE_REQUESTED, false)
        set(value) = store.edit().putBoolean(KEY_HOME_ROLE_REQUESTED, value).apply()

    fun favoriteKeys(): Set<String> =
        store.getStringSet(KEY_FAVORITES, emptySet())?.toSet().orEmpty()

    fun homeAppOrder(): List<String>? =
        store.getString(KEY_HOME_APP_ORDER, null)?.lineSequence()?.filter(String::isNotEmpty)?.distinct()?.toList()

    fun setHomeAppOrder(keys: List<String>) {
        store.edit().putString(KEY_HOME_APP_ORDER, keys.joinToString("\n")).apply()
    }

    fun customName(appKey: String): String? = store.getString("app_name:$appKey", null)

    fun setCustomName(appKey: String, name: String?) {
        store.edit().putString("app_name:$appKey", name).apply()
    }

    internal fun swipeTargetKey(swipe: HomeSwipe): String? =
        store.getString("swipe_app:${swipe.preferenceKey}", null)

    internal fun setSwipeTarget(swipe: HomeSwipe, target: SwipeTarget?) {
        store.edit().putString("swipe_app:${swipe.preferenceKey}", target?.key).apply()
    }

    companion object {
        private const val KEY_THEME = "theme"
        private const val KEY_CLOCK_POSITION = "clock_position"
        private const val KEY_CLOCK_24_HOUR = "clock_24_hour"
        private const val KEY_HOME_APP_MONOSPACE = "home_app_monospace"
        private const val KEY_HOME_APP_SPACING = "home_app_spacing"
        private const val KEY_WALLPAPER_DIM_LEVEL = "wallpaper_dim_level"
        private const val KEY_WEATHER_ENABLED = "weather_enabled"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_WEATHER_LOCATION = "weather_location"
        private const val KEY_WEATHER_LOCATION_ASKED = "weather_location_asked"
        private const val KEY_WEATHER_CACHE = "weather_cache"
        private const val KEY_HOME_ROLE_REQUESTED = "home_role_requested"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_HOME_APP_ORDER = "home_app_order"
    }
}
