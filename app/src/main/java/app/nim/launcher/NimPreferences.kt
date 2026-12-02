package app.nim.launcher

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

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
                sizeLevel = store.getInt(KEY_CLOCK_SIZE, 3).coerceIn(0, 5),
            )
        }
        set(value) = store.edit()
            .putString(KEY_CLOCK_POSITION, value.position.name)
            .putBoolean(KEY_CLOCK_24_HOUR, value.use24HourTime)
            .putInt(KEY_CLOCK_SIZE, value.sizeLevel.coerceIn(0, 5))
            .apply()

    var homeAppSpacing: Int
        get() = store.getInt(KEY_HOME_APP_SPACING, 2).coerceIn(0, 24)
        set(value) = store.edit().putInt(KEY_HOME_APP_SPACING, value.coerceIn(0, 24)).apply()

    var homeListTopOffsetLevel: Int
        get() = store.getInt(KEY_HOME_LIST_TOP_OFFSET, 0).coerceIn(0, 5)
        set(value) = store.edit().putInt(KEY_HOME_LIST_TOP_OFFSET, value.coerceIn(0, 5)).apply()

    var homeAppMonospace: Boolean
        get() = store.getBoolean(KEY_HOME_APP_MONOSPACE, false)
        set(value) = store.edit().putBoolean(KEY_HOME_APP_MONOSPACE, value).apply()

    var homeAppRightAligned: Boolean
        get() = store.getBoolean(KEY_HOME_APP_RIGHT_ALIGNED, false)
        set(value) = store.edit().putBoolean(KEY_HOME_APP_RIGHT_ALIGNED, value).apply()

    var showNotificationCounts: Boolean
        get() = store.getBoolean(KEY_SHOW_NOTIFICATION_COUNTS, false)
        set(value) = store.edit().putBoolean(KEY_SHOW_NOTIFICATION_COUNTS, value).apply()

    var homeFontWeightLevel: Int
        get() {
            if (!store.getBoolean(KEY_HOME_FONT_WEIGHT_REGULAR_SCALE, false)) {
                val migrated = (store.getInt(KEY_HOME_FONT_WEIGHT, 2) - 2).coerceIn(0, 5)
                store.edit()
                    .putInt(KEY_HOME_FONT_WEIGHT, migrated)
                    .putBoolean(KEY_HOME_FONT_WEIGHT_REGULAR_SCALE, true)
                    .apply()
                return migrated
            }
            return store.getInt(KEY_HOME_FONT_WEIGHT, 0).coerceIn(0, 5)
        }
        set(value) = store.edit()
            .putInt(KEY_HOME_FONT_WEIGHT, value.coerceIn(0, 5))
            .putBoolean(KEY_HOME_FONT_WEIGHT_REGULAR_SCALE, true)
            .apply()

    var homeTextStrokeLevel: Int
        get() = store.getInt(KEY_HOME_TEXT_STROKE, 2).coerceIn(0, 6)
        set(value) = store.edit().putInt(KEY_HOME_TEXT_STROKE, value.coerceIn(0, 6)).apply()

    var weatherEnabled: Boolean
        get() = store.getBoolean(KEY_WEATHER_ENABLED, false)
        set(value) = store.edit().putBoolean(KEY_WEATHER_ENABLED, value).apply()

    var weatherCity: String
        get() = store.getString(KEY_WEATHER_CITY, "") ?: ""
        set(value) = store.edit().putString(KEY_WEATHER_CITY, value).apply()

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

    internal fun appSets(): List<AppSet> {
        val saved = store.getString(KEY_APP_SETS, null)
        val parsed = runCatching {
            val array = JSONArray(saved ?: return@runCatching emptyList())
            buildList<AppSet> {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    val id = item.getString("id")
                    val name = item.getString("name").trim()
                    if (id.isNotBlank() && name.isNotBlank() && none { it.id == id }) {
                        add(AppSet(id, name, item.optBoolean("defaultWallpaper", id != DEFAULT_APP_SET_ID)))
                    }
                }
            }
        }.getOrNull().orEmpty()
        val default = parsed.firstOrNull { it.isDefault }
            ?.copy(name = "Default", usesDefaultWallpaper = false)
            ?: AppSet(DEFAULT_APP_SET_ID, "Default", false)
        return listOf(default) + parsed.filterNot(AppSet::isDefault)
    }

    internal fun setAppSets(sets: List<AppSet>) {
        val array = JSONArray()
        sets.forEach { set ->
            array.put(JSONObject()
                .put("id", set.id)
                .put("name", set.name)
                .put("defaultWallpaper", !set.isDefault && set.usesDefaultWallpaper))
        }
        store.edit().putString(KEY_APP_SETS, array.toString()).apply()
    }

    internal var activeAppSetId: String
        get() = store.getString(KEY_ACTIVE_APP_SET, DEFAULT_APP_SET_ID) ?: DEFAULT_APP_SET_ID
        set(value) = store.edit().putString(KEY_ACTIVE_APP_SET, value).apply()

    internal fun newAppSet(name: String): AppSet = AppSet(
        id = UUID.randomUUID().toString(),
        name = name.trim(),
        usesDefaultWallpaper = true,
    )

    fun homeAppOrder(setId: String = DEFAULT_APP_SET_ID): List<String>? {
        val key = if (setId == DEFAULT_APP_SET_ID) KEY_HOME_APP_ORDER else "$KEY_HOME_APP_ORDER:$setId"
        return store.getString(key, null)?.lineSequence()?.filter(String::isNotEmpty)?.distinct()?.toList()
    }

    fun setHomeAppOrder(setId: String = DEFAULT_APP_SET_ID, keys: List<String>) {
        val key = if (setId == DEFAULT_APP_SET_ID) KEY_HOME_APP_ORDER else "$KEY_HOME_APP_ORDER:$setId"
        store.edit().putString(key, keys.joinToString("\n")).apply()
    }

    internal fun removeAppSetData(setId: String) {
        store.edit().remove("$KEY_HOME_APP_ORDER:$setId").apply()
    }

    fun customName(appKey: String): String? = store.getString("app_name:$appKey", null)

    fun setCustomName(appKey: String, name: String?) {
        store.edit().putString("app_name:$appKey", name).apply()
    }

    internal fun swipeTargetKey(swipe: HomeSwipe): String? {
        val preference = "swipe_app:${swipe.preferenceKey}"
        return when {
            store.contains(preference) -> store.getString(preference, null)
            swipe == HomeSwipe.Bottom -> SwipeTarget.OpenSearch.key
            else -> null
        }
    }

    internal fun setSwipeTarget(swipe: HomeSwipe, target: SwipeTarget?) {
        store.edit().putString("swipe_app:${swipe.preferenceKey}", target?.key ?: NO_SWIPE_TARGET).apply()
    }

    companion object {
        private const val KEY_THEME = "theme"
        private const val KEY_CLOCK_POSITION = "clock_position"
        private const val KEY_CLOCK_24_HOUR = "clock_24_hour"
        private const val KEY_CLOCK_SIZE = "clock_size"
        private const val KEY_HOME_APP_MONOSPACE = "home_app_monospace"
        private const val KEY_HOME_APP_RIGHT_ALIGNED = "home_app_right_aligned"
        private const val KEY_SHOW_NOTIFICATION_COUNTS = "show_notification_counts"
        private const val KEY_HOME_FONT_WEIGHT = "home_font_weight"
        private const val KEY_HOME_FONT_WEIGHT_REGULAR_SCALE = "home_font_weight_regular_scale"
        private const val KEY_HOME_TEXT_STROKE = "home_text_stroke"
        private const val KEY_HOME_APP_SPACING = "home_app_spacing"
        private const val KEY_HOME_LIST_TOP_OFFSET = "home_list_top_offset"
        private const val KEY_WALLPAPER_DIM_LEVEL = "wallpaper_dim_level"
        private const val KEY_WEATHER_ENABLED = "weather_enabled"
        private const val KEY_WEATHER_CITY = "weather_city"
        private const val KEY_WEATHER_CACHE = "weather_cache"
        private const val KEY_HOME_ROLE_REQUESTED = "home_role_requested"
        private const val KEY_FAVORITES = "favorites"
        private const val KEY_HOME_APP_ORDER = "home_app_order"
        private const val KEY_APP_SETS = "app_sets"
        private const val KEY_ACTIVE_APP_SET = "active_app_set"
        private const val NO_SWIPE_TARGET = "none"
    }
}
