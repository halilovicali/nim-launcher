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
        val suffix = ":$setId"
        store.edit().apply {
            store.all.keys.filter { it.endsWith(suffix) }.forEach(::remove)
            remove(profileMarker(setId))
        }.apply()
    }

    internal fun setOptions(setId: String): SetOptions = SetOptions(
        wallpaperDimLevel = intForSet(KEY_WALLPAPER_DIM_LEVEL, setId, 0).coerceIn(0, 5),
        clockOptions = ClockOptions(
            position = ClockPosition.entries.firstOrNull {
                it.name == stringForSet(KEY_CLOCK_POSITION, setId, null)
            } ?: ClockPosition.TopLeft,
            use24HourTime = booleanForSet(KEY_CLOCK_24_HOUR, setId, true),
            sizeLevel = intForSet(KEY_CLOCK_SIZE, setId, 3).coerceIn(0, 5),
        ),
        homeLetterSpacingLevel = intForSet(KEY_HOME_LETTER_SPACING, setId, 2).coerceIn(0, 5),
        homeAppSpacing = intForSet(KEY_HOME_APP_SPACING, setId, 2).coerceIn(0, 24),
        homeListTopOffsetLevel = intForSet(KEY_HOME_LIST_TOP_OFFSET, setId, 0).coerceIn(0, 5),
        homeAppMonospace = booleanForSet(KEY_HOME_APP_MONOSPACE, setId, false),
        homeAppRightAligned = booleanForSet(KEY_HOME_APP_RIGHT_ALIGNED, setId, false),
        showNotificationCounts = booleanForSet(KEY_SHOW_NOTIFICATION_COUNTS, setId, false),
        homeFontWeightLevel = intForSet(KEY_HOME_FONT_WEIGHT, setId, homeFontWeightLevel).coerceIn(0, 5),
        homeTextStrokeLevel = intForSet(KEY_HOME_TEXT_STROKE, setId, 2).coerceIn(0, 6),
        weatherEnabled = booleanForSet(KEY_WEATHER_ENABLED, setId, false),
        weatherCity = stringForSet(KEY_WEATHER_CITY, setId, "").orEmpty(),
    )

    internal fun setOptions(setId: String, options: SetOptions) {
        store.edit()
            .putInt(scopedKey(KEY_WALLPAPER_DIM_LEVEL, setId), options.wallpaperDimLevel.coerceIn(0, 5))
            .putString(scopedKey(KEY_CLOCK_POSITION, setId), options.clockOptions.position.name)
            .putBoolean(scopedKey(KEY_CLOCK_24_HOUR, setId), options.clockOptions.use24HourTime)
            .putInt(scopedKey(KEY_CLOCK_SIZE, setId), options.clockOptions.sizeLevel.coerceIn(0, 5))
            .putInt(scopedKey(KEY_HOME_LETTER_SPACING, setId), options.homeLetterSpacingLevel.coerceIn(0, 5))
            .putInt(scopedKey(KEY_HOME_APP_SPACING, setId), options.homeAppSpacing.coerceIn(0, 24))
            .putInt(scopedKey(KEY_HOME_LIST_TOP_OFFSET, setId), options.homeListTopOffsetLevel.coerceIn(0, 5))
            .putBoolean(scopedKey(KEY_HOME_APP_MONOSPACE, setId), options.homeAppMonospace)
            .putBoolean(scopedKey(KEY_HOME_APP_RIGHT_ALIGNED, setId), options.homeAppRightAligned)
            .putBoolean(scopedKey(KEY_SHOW_NOTIFICATION_COUNTS, setId), options.showNotificationCounts)
            .putInt(scopedKey(KEY_HOME_FONT_WEIGHT, setId), options.homeFontWeightLevel.coerceIn(0, 5))
            .putBoolean(scopedKey(KEY_HOME_FONT_WEIGHT_REGULAR_SCALE, setId), true)
            .putInt(scopedKey(KEY_HOME_TEXT_STROKE, setId), options.homeTextStrokeLevel.coerceIn(0, 6))
            .putBoolean(scopedKey(KEY_WEATHER_ENABLED, setId), options.weatherEnabled)
            .putString(scopedKey(KEY_WEATHER_CITY, setId), options.weatherCity)
            .apply()
    }

    internal fun ensureSetProfile(setId: String, appKeys: List<String>) {
        if (setId == DEFAULT_APP_SET_ID || store.getBoolean(profileMarker(setId), false)) return
        copySetProfile(DEFAULT_APP_SET_ID, setId, appKeys, copyAppOrder = false)
    }

    internal fun copySetProfile(
        sourceSetId: String,
        destinationSetId: String,
        appKeys: List<String>,
        copyAppOrder: Boolean = true,
    ) {
        setOptions(destinationSetId, setOptions(sourceSetId))
        HomeSwipe.entries.forEach { swipe ->
            val target = swipeTargetKey(swipe, sourceSetId) ?: NO_SWIPE_TARGET
            store.edit().putString(scopedKey("swipe_app:${swipe.preferenceKey}", destinationSetId), target).apply()
        }
        appKeys.forEach { appKey ->
            setCustomName(appKey, customName(appKey, sourceSetId), destinationSetId)
        }
        if (copyAppOrder) {
            homeAppOrder(sourceSetId)?.let { setHomeAppOrder(destinationSetId, it) }
        }
        store.edit().putBoolean(profileMarker(destinationSetId), true).apply()
    }

    fun customName(appKey: String, setId: String = DEFAULT_APP_SET_ID): String? =
        store.getString(appNameKey(appKey, setId), null)

    fun setCustomName(appKey: String, name: String?, setId: String = DEFAULT_APP_SET_ID) {
        store.edit().putString(appNameKey(appKey, setId), name).apply()
    }

    internal fun swipeTargetKey(swipe: HomeSwipe, setId: String = DEFAULT_APP_SET_ID): String? {
        val preference = scopedKey("swipe_app:${swipe.preferenceKey}", setId)
        return when {
            store.contains(preference) -> store.getString(preference, null)
            swipe == HomeSwipe.Bottom -> SwipeTarget.OpenSearch.key
            else -> null
        }
    }

    internal fun setSwipeTarget(swipe: HomeSwipe, target: SwipeTarget?, setId: String = DEFAULT_APP_SET_ID) {
        store.edit()
            .putString(scopedKey("swipe_app:${swipe.preferenceKey}", setId), target?.key ?: NO_SWIPE_TARGET)
            .apply()
    }

    private fun scopedKey(base: String, setId: String): String =
        if (setId == DEFAULT_APP_SET_ID) base else "$base:$setId"

    private fun profileMarker(setId: String): String = "set_profile:$setId"

    private fun appNameKey(appKey: String, setId: String): String =
        if (setId == DEFAULT_APP_SET_ID) "app_name:$appKey" else "app_name:$appKey:$setId"

    private fun intForSet(base: String, setId: String, fallback: Int): Int {
        val key = scopedKey(base, setId)
        return if (store.contains(key)) store.getInt(key, fallback) else fallback
    }

    private fun booleanForSet(base: String, setId: String, fallback: Boolean): Boolean {
        val key = scopedKey(base, setId)
        return if (store.contains(key)) store.getBoolean(key, fallback) else fallback
    }

    private fun stringForSet(base: String, setId: String, fallback: String?): String? {
        val key = scopedKey(base, setId)
        return if (store.contains(key)) store.getString(key, fallback) else fallback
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
        private const val KEY_HOME_LETTER_SPACING = "home_letter_spacing"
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
