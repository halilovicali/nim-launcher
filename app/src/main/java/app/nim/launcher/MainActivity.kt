package app.nim.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.graphics.Typeface
import android.os.Bundle
import android.provider.Settings
import android.view.WindowManager
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.TextAutoSize
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var preferences: NimPreferences
    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var holdsHomeRole by mutableStateOf(false)
    private var isForeground by mutableStateOf(false)
    private var themePreference by mutableStateOf(ThemePreference.System)
    private var flashlight: FlashlightToggle? = null

    private val roleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        updateHomeRoleState()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        preferences = NimPreferences(this)
        themePreference = preferences.themePreference
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
        )

        setContent {
            NimTheme(themePreference) { isDark ->
                NimApp(
                    apps = apps,
                    preferences = preferences,
                    themePreference = themePreference,
                    isDark = isDark,
                    onThemeChange = { preference ->
                        themePreference = preference
                        preferences.themePreference = preference
                    },
                    holdsHomeRole = holdsHomeRole,
                    isForeground = isForeground,
                    onRequestHomeRole = ::requestHomeRole,
                    onWindowAppearanceChange = ::setWindowAppearance,
                    onToggleFlashlight = ::toggleFlashlight,
                )
            }
        }

        if (!preferences.homeRoleRequested) {
            preferences.homeRoleRequested = true
            window.decorView.post(::requestHomeRole)
        }
    }

    override fun onResume() {
        super.onResume()
        isForeground = true
        apps = AppCatalog.load(this)
        updateHomeRoleState()
    }

    override fun onPause() {
        isForeground = false
        super.onPause()
    }

    override fun onDestroy() {
        flashlight?.close()
        super.onDestroy()
    }

    private fun toggleFlashlight() {
        val controller = flashlight ?: runCatching { FlashlightToggle(applicationContext) }
            .getOrElse {
                Toast.makeText(this, "Flashlight unavailable", Toast.LENGTH_SHORT).show()
                return
            }.also { flashlight = it }
        controller.toggle()
    }

    private fun setWindowAppearance(showWallpaper: Boolean, background: Color, darkSystemIcons: Boolean) {
        val flag = WindowManager.LayoutParams.FLAG_SHOW_WALLPAPER
        if (showWallpaper) {
            window.addFlags(flag)
        } else {
            window.clearFlags(flag)
        }
        window.setBackgroundDrawable(ColorDrawable(background.toArgb()))
        WindowCompat.getInsetsController(window, window.decorView).apply {
            isAppearanceLightStatusBars = darkSystemIcons
            isAppearanceLightNavigationBars = darkSystemIcons
        }
    }

    private fun requestHomeRole() {
        val roleManager = getSystemService(RoleManager::class.java)
        if (roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            !roleManager.isRoleHeld(RoleManager.ROLE_HOME)
        ) {
            roleRequest.launch(roleManager.createRequestRoleIntent(RoleManager.ROLE_HOME))
        }
    }

    private fun updateHomeRoleState() {
        val roleManager = getSystemService(RoleManager::class.java)
        holdsHomeRole = roleManager.isRoleAvailable(RoleManager.ROLE_HOME) &&
            roleManager.isRoleHeld(RoleManager.ROLE_HOME)
    }
}

private enum class NimScreen { Home, Settings }

@Composable
private fun NimApp(
    apps: List<AppEntry>,
    preferences: NimPreferences,
    themePreference: ThemePreference,
    isDark: Boolean,
    onThemeChange: (ThemePreference) -> Unit,
    holdsHomeRole: Boolean,
    isForeground: Boolean,
    onRequestHomeRole: () -> Unit,
    onWindowAppearanceChange: (Boolean, Color, Boolean) -> Unit,
    onToggleFlashlight: () -> Unit,
) {
    val context = LocalContext.current
    var screen by rememberSaveable { mutableStateOf(NimScreen.Home) }
    var searchOpen by remember { mutableStateOf(false) }
    var wallpapersOpen by rememberSaveable { mutableStateOf(false) }
    var setsOpen by rememberSaveable { mutableStateOf(false) }
    var scrollSettingsToSets by rememberSaveable { mutableStateOf(false) }
    var appSets by remember { mutableStateOf(preferences.appSets()) }
    var activeSetId by remember {
        mutableStateOf(preferences.activeAppSetId.takeIf { id -> appSets.any { it.id == id } } ?: DEFAULT_APP_SET_ID)
    }
    val activeSet = appSets.firstOrNull { it.id == activeSetId } ?: appSets.first()
    val appKeys = remember(apps) { apps.map(AppEntry::key) }
    remember(appSets, appKeys) {
        appSets.filterNot(AppSet::isDefault).forEach { set ->
            preferences.ensureSetProfile(set.id, appKeys)
        }
    }
    var appNameRevision by remember { mutableStateOf(0) }
    val activeApps = remember(apps, activeSetId, appNameRevision) {
        apps.map { app -> app.copy(customName = preferences.customName(app.key, activeSetId)) }
    }
    val scope = rememberCoroutineScope()
    val setWallpapers = remember(context) { AppSetWallpapers(context.applicationContext) }
    val wallpaperStore = remember(context) { RecentWallpapers(context.applicationContext) }
    LaunchedEffect(setWallpapers, wallpaperStore) {
        withContext(Dispatchers.IO) {
            val defaultSet = AppSet(DEFAULT_APP_SET_ID, "Default", false)
            if (setWallpapers.resolve(defaultSet) == null) {
                wallpaperStore.list().firstOrNull()?.let { setWallpapers.save(DEFAULT_APP_SET_ID, it) }
            }
        }
    }
    val legacyFavorites = remember { preferences.favoriteKeys() }
    var savedHomeOrder by remember(activeSetId) { mutableStateOf(preferences.homeAppOrder(activeSetId)) }
    val appsByKey = remember(activeApps) { activeApps.associateBy(AppEntry::key) }
    val homeOrder = remember(activeApps, savedHomeOrder) {
        savedHomeOrder ?: if (activeSet.isDefault) {
            activeApps.map(AppEntry::key).filter { it in legacyFavorites } + legacyFavorites.filterNot { it in appsByKey }
        } else {
            emptyList()
        }
    }
    val shownApps = remember(homeOrder, appsByKey) { homeOrder.mapNotNull(appsByKey::get) }

    fun saveHomeOrder(order: List<String>) {
        savedHomeOrder = order
        preferences.setHomeAppOrder(activeSetId, order)
    }

    fun selectSet(id: String) {
        val set = appSets.firstOrNull { it.id == id } ?: return
        if (id == activeSetId) return
        activeSetId = id
        preferences.activeAppSetId = id
        scope.launch {
            val wallpaper = withContext(Dispatchers.IO) { setWallpapers.resolve(set) }
            if (wallpaper != null) {
                runCatching { withContext(Dispatchers.IO) { wallpaperStore.apply(wallpaper) } }
                    .onFailure { Toast.makeText(context, "Couldn’t switch wallpaper", Toast.LENGTH_SHORT).show() }
            }
        }
    }

    fun createSet(name: String) {
        val sourceSet = activeSet
        val inheritsDefaultWallpaper = sourceSet.isDefault || sourceSet.usesDefaultWallpaper
        val set = preferences.newAppSet(name).copy(usesDefaultWallpaper = inheritsDefaultWallpaper)
        preferences.copySetProfile(sourceSet.id, set.id, appKeys)
        preferences.setHomeAppOrder(set.id, homeOrder)
        appSets = appSets + set
        preferences.setAppSets(appSets)
        if (inheritsDefaultWallpaper) {
            selectSet(set.id)
        } else {
            scope.launch {
                val copied = withContext(Dispatchers.IO) {
                    runCatching {
                        val source = setWallpapers.resolve(sourceSet)
                            ?: error("Source wallpaper is unavailable")
                        setWallpapers.save(set.id, source)
                    }
                }
                if (copied.isFailure) {
                    appSets = appSets.map {
                        if (it.id == set.id) it.copy(usesDefaultWallpaper = true) else it
                    }
                    preferences.setAppSets(appSets)
                    Toast.makeText(context, "Couldn’t copy the custom wallpaper", Toast.LENGTH_SHORT).show()
                }
                selectSet(set.id)
            }
        }
    }

    fun deleteSet(set: AppSet) {
        if (set.isDefault) return
        if (activeSetId == set.id) selectSet(DEFAULT_APP_SET_ID)
        appSets = appSets.filterNot { it.id == set.id }
        preferences.setAppSets(appSets)
        preferences.removeAppSetData(set.id)
        scope.launch(Dispatchers.IO) { setWallpapers.delete(set.id) }
    }

    fun setUseDefaultWallpaper(set: AppSet, useDefault: Boolean) {
        appSets = appSets.map {
            if (it.id == set.id) it.copy(usesDefaultWallpaper = useDefault) else it
        }
        preferences.setAppSets(appSets)
        if (activeSetId == set.id) {
            scope.launch {
                val updatedSet = appSets.first { it.id == set.id }
                val wallpaper = withContext(Dispatchers.IO) { setWallpapers.resolve(updatedSet) }
                if (wallpaper != null) {
                    runCatching { withContext(Dispatchers.IO) { wallpaperStore.apply(wallpaper) } }
                }
            }
        }
    }

    val previewAppsBySet = remember(appSets, apps, activeSetId, homeOrder, appNameRevision) {
        appSets.associate { set ->
            val order = when {
                set.id == activeSetId -> homeOrder
                preferences.homeAppOrder(set.id) != null -> preferences.homeAppOrder(set.id).orEmpty()
                set.isDefault -> apps.map(AppEntry::key).filter { it in legacyFavorites }
                else -> emptyList()
            }
            val namedApps = apps.associateBy(AppEntry::key).mapValues { (_, app) ->
                app.copy(customName = preferences.customName(app.key, set.id))
            }
            set.id to order.mapNotNull(namedApps::get)
        }
    }
    var swipeKeys by remember(activeSetId) {
        mutableStateOf(HomeSwipe.entries.associateWith { preferences.swipeTargetKey(it, activeSetId) })
    }
    val swipeTargets = remember(activeApps, swipeKeys) {
        swipeKeys.mapNotNull { (swipe, key) ->
            val target = SwipeTarget.actions.firstOrNull { it.key == key }
                ?: activeApps.firstOrNull { it.key == key }?.let { SwipeTarget.App(it) }
            target?.let { swipe to it }
        }.toMap()
    }
    var setOptions by remember(activeSetId) { mutableStateOf(preferences.setOptions(activeSetId)) }
    fun updateSetOptions(update: (SetOptions) -> SetOptions) {
        val updated = update(setOptions)
        setOptions = updated
        preferences.setOptions(activeSetId, updated)
    }
    val notificationCounts by NimNotificationListenerService.counts.collectAsState()
    val notificationAccessGranted = remember(isForeground) {
        NimNotificationListenerService.hasAccess(context)
    }
    val weatherSource = when {
        !setOptions.weatherEnabled -> null
        setOptions.weatherCity.isNotBlank() -> WeatherSource.City(setOptions.weatherCity.trim())
        else -> null
    }

    fun requestNotificationAccess() {
        runCatching { context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
            .onFailure {
                Toast.makeText(context, "Notification access settings unavailable", Toast.LENGTH_SHORT).show()
            }
    }

    val showWallpaper = screen == NimScreen.Home && !searchOpen
    val windowBackground = if (showWallpaper) Color.Transparent else MaterialTheme.colorScheme.background
    val homeTextColor = wallpaperTextColor(setOptions.wallpaperDimLevel)
    val darkSystemIcons = if (showWallpaper) homeTextColor == Color.Black else !isDark
    SideEffect {
        onWindowAppearanceChange(showWallpaper, windowBackground, darkSystemIcons)
    }

    val weatherState = rememberWeather(preferences, weatherSource, showWallpaper && isForeground)

    BackHandler {
        when {
            searchOpen -> searchOpen = false
            setsOpen -> setsOpen = false
            screen == NimScreen.Settings -> screen = NimScreen.Home
        }
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        when {
            searchOpen -> SearchOverlay(
                apps = activeApps,
                useMonospace = setOptions.homeAppMonospace,
                onClose = { searchOpen = false },
                onLaunch = {
                    searchOpen = false
                    AppCatalog.launch(context, it)
                },
            )

            screen == NimScreen.Settings -> SettingsScreen(
                apps = activeApps,
                appSets = appSets,
                activeSet = activeSet,
                onSelectSet = ::selectSet,
                onCreateSet = ::createSet,
                onRenameSet = { set, name ->
                    appSets = appSets.map { if (it.id == set.id) it.copy(name = name.trim()) else it }
                    preferences.setAppSets(appSets)
                },
                onDeleteSet = ::deleteSet,
                onUseDefaultWallpaperChange = ::setUseDefaultWallpaper,
                scrollToSets = scrollSettingsToSets,
                onScrollToSetsHandled = { scrollSettingsToSets = false },
                themePreference = themePreference,
                onThemeChange = onThemeChange,
                clockOptions = setOptions.clockOptions,
                onClockOptionsChange = { options ->
                    updateSetOptions { it.copy(clockOptions = options) }
                },
                homeAppMonospace = setOptions.homeAppMonospace,
                onHomeAppMonospaceChange = { enabled ->
                    updateSetOptions { it.copy(homeAppMonospace = enabled) }
                },
                homeAppRightAligned = setOptions.homeAppRightAligned,
                onHomeAppRightAlignedChange = { rightAligned ->
                    updateSetOptions { it.copy(homeAppRightAligned = rightAligned) }
                },
                showNotificationCounts = setOptions.showNotificationCounts,
                notificationAccessGranted = notificationAccessGranted,
                onShowNotificationCountsChange = { enabled ->
                    updateSetOptions { it.copy(showNotificationCounts = enabled) }
                    if (enabled && !notificationAccessGranted) requestNotificationAccess()
                },
                onRequestNotificationAccess = ::requestNotificationAccess,
                homeFontWeightLevel = setOptions.homeFontWeightLevel,
                onHomeFontWeightLevelChange = { level ->
                    updateSetOptions { it.copy(homeFontWeightLevel = level) }
                },
                homeTextStrokeLevel = setOptions.homeTextStrokeLevel,
                onHomeTextStrokeLevelChange = { level ->
                    updateSetOptions { it.copy(homeTextStrokeLevel = level) }
                },
                homeLetterSpacingLevel = setOptions.homeLetterSpacingLevel,
                onHomeLetterSpacingLevelChange = { level ->
                    updateSetOptions { it.copy(homeLetterSpacingLevel = level) }
                },
                homeAppSpacing = setOptions.homeAppSpacing,
                onHomeAppSpacingChange = { spacing ->
                    updateSetOptions { it.copy(homeAppSpacing = spacing) }
                },
                homeListTopOffsetLevel = setOptions.homeListTopOffsetLevel,
                onHomeListTopOffsetLevelChange = { level ->
                    updateSetOptions { it.copy(homeListTopOffsetLevel = level) }
                },
                wallpaperDimLevel = setOptions.wallpaperDimLevel,
                onWallpaperDimLevelChange = { level ->
                    updateSetOptions { it.copy(wallpaperDimLevel = level) }
                },
                previewWallpaperFile = setWallpapers.resolve(activeSet),
                previewWeatherState = weatherState,
                previewNotificationCounts = notificationCounts,
                previewTextColor = homeTextColor,
                onRenameApp = { app, customName ->
                    val name = customName?.trim()?.takeIf { it.isNotEmpty() && it != app.label }
                    preferences.setCustomName(app.key, name, activeSetId)
                    appNameRevision++
                },
                shownApps = shownApps,
                swipeTargets = swipeTargets,
                onSwipeTargetChange = { swipe, target ->
                    swipeKeys = swipeKeys + (swipe to target?.key)
                    preferences.setSwipeTarget(swipe, target, activeSetId)
                },
                weatherEnabled = setOptions.weatherEnabled,
                weatherCity = setOptions.weatherCity,
                holdsHomeRole = holdsHomeRole,
                onBack = { screen = NimScreen.Home },
                onWeatherEnabledChange = { enabled ->
                    updateSetOptions { it.copy(weatherEnabled = enabled) }
                },
                onWeatherCityChange = { city ->
                    updateSetOptions { it.copy(weatherCity = city) }
                },
                onFavoriteChange = { key, selected ->
                    saveHomeOrder(if (selected) (homeOrder - key) + key else homeOrder - key)
                },
                onShownOrderChange = { order ->
                    saveHomeOrder(order + homeOrder.filterNot { it in appsByKey })
                },
                onRequestHomeRole = onRequestHomeRole,
            )

            else -> {
                CompositionLocalProvider(
                    LocalHomeFontWeight provides homeFontWeightSteps[setOptions.homeFontWeightLevel].second,
                    LocalHomeTextStrokeWidth provides homeTextStrokeWidths[setOptions.homeTextStrokeLevel],
                    LocalHomeTextStrokeColor provides if (homeTextColor == Color.Black) Color.White else Color.Black,
                    LocalTextStyle provides LocalTextStyle.current.copy(
                        color = homeTextColor,
                        shadow = null,
                    ),
                ) {
                    HomeScreen(
                        favoriteApps = shownApps,
                        useMonospace = setOptions.homeAppMonospace,
                        rightAligned = setOptions.homeAppRightAligned,
                        showNotificationCounts = setOptions.showNotificationCounts && notificationAccessGranted,
                        notificationCounts = notificationCounts,
                        homeLetterSpacingLevel = setOptions.homeLetterSpacingLevel,
                        homeAppSpacing = setOptions.homeAppSpacing,
                        homeListTopOffsetLevel = setOptions.homeListTopOffsetLevel,
                        wallpaperDimLevel = setOptions.wallpaperDimLevel,
                        clockOptions = setOptions.clockOptions,
                        swipeTargets = swipeTargets,
                        weatherEnabled = setOptions.weatherEnabled,
                        weatherState = weatherState,
                        showWeatherHint = setOptions.weatherEnabled && setOptions.weatherCity.isBlank(),
                        onOpenSettings = { screen = NimScreen.Settings },
                        onOpenSetOverview = { setsOpen = true },
                        onLaunch = { AppCatalog.launch(context, it) },
                        onSwipeTarget = { target ->
                            when (target) {
                                is SwipeTarget.App -> AppCatalog.launch(context, target.entry)
                                SwipeTarget.OpenSearch -> searchOpen = true
                                SwipeTarget.Flashlight -> onToggleFlashlight()
                                SwipeTarget.OpenSetSwitcher -> setsOpen = true
                                is SwipeTarget.SystemAction -> runCatching {
                                    context.startActivity(Intent(target.intentAction))
                                }.onFailure {
                                    Toast.makeText(context, "Action unavailable", Toast.LENGTH_SHORT).show()
                                }
                            }
                        },
                    )
                }
                if (wallpapersOpen) {
                    WallpaperHistoryDialog(
                        setName = activeSet.name.lowercase(),
                        onWallpaperApplied = { photo ->
                            withContext(Dispatchers.IO) { setWallpapers.save(activeSet.id, photo) }
                            if (!activeSet.isDefault && activeSet.usesDefaultWallpaper) {
                                appSets = appSets.map {
                                    if (it.id == activeSet.id) it.copy(usesDefaultWallpaper = false) else it
                                }
                                preferences.setAppSets(appSets)
                            }
                        },
                        onClose = { wallpapersOpen = false },
                    )
                }
                if (setsOpen) {
                    AppSetOverviewDialog(
                        sets = appSets,
                        selected = activeSet,
                        appsBySet = previewAppsBySet,
                        wallpapers = setWallpapers,
                        onSelect = {
                            selectSet(it.id)
                        },
                        onWallpaper = {
                            setsOpen = false
                            wallpapersOpen = true
                        },
                        onManage = {
                            setsOpen = false
                            scrollSettingsToSets = true
                            screen = NimScreen.Settings
                        },
                        onUseDefaultWallpaperChange = ::setUseDefaultWallpaper,
                        onCreateSet = ::createSet,
                        onDeleteSet = ::deleteSet,
                        onClose = { setsOpen = false },
                    )
                }
            }
        }
    }
}

private val homeFontWeightSteps = listOf(
    "Regular" to FontWeight.Normal,
    "Medium" to FontWeight.Medium,
    "Semi-bold" to FontWeight.SemiBold,
    "Bold" to FontWeight.Bold,
    "Extra-bold" to FontWeight.ExtraBold,
    "Black" to FontWeight.Black,
)
private val clockSizeSteps = listOf(58, 67, 74, 82, 91, 101)
private val homeTextStrokeWidths = listOf(0f, 0.5f, 1f, 1.5f, 2f, 2.5f, 3f)
private val homeTextStrokeLabels = listOf("Off", "Very thin", "Thin", "Medium", "Strong", "Heavy", "Maximum")
private val LocalHomeFontWeight = staticCompositionLocalOf { FontWeight.Normal }
private val LocalHomeTextStrokeWidth = staticCompositionLocalOf { 0f }
private val LocalHomeTextStrokeColor = staticCompositionLocalOf { Color.Black }

@Composable
private fun rememberHomeFontFamily(name: String, weight: FontWeight): FontFamily =
    remember(name, weight) {
        val base = Typeface.create(name, Typeface.NORMAL)
        FontFamily(Typeface.create(base, weight.weight, false))
    }

@Composable
private fun HomeText(
    text: String,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    autoSize: TextAutoSize? = null,
) = HomeText(
    text = AnnotatedString(text),
    modifier = modifier,
    fontFamily = fontFamily,
    fontSize = fontSize,
    letterSpacing = letterSpacing,
    textAlign = textAlign,
    maxLines = maxLines,
    overflow = overflow,
    autoSize = autoSize,
)

@Composable
private fun HomeText(
    text: AnnotatedString,
    modifier: Modifier = Modifier,
    fontFamily: FontFamily? = null,
    fontSize: TextUnit = TextUnit.Unspecified,
    letterSpacing: TextUnit = TextUnit.Unspecified,
    textAlign: TextAlign = TextAlign.Start,
    maxLines: Int = Int.MAX_VALUE,
    overflow: TextOverflow = TextOverflow.Clip,
    autoSize: TextAutoSize? = null,
) {
    val strokeWidth = with(LocalDensity.current) { LocalHomeTextStrokeWidth.current.dp.toPx() }
    val style = LocalTextStyle.current.merge(
        TextStyle(
            fontFamily = fontFamily,
            fontSize = fontSize,
            fontWeight = LocalHomeFontWeight.current,
            letterSpacing = letterSpacing,
        ),
    )
    Box(
        modifier = modifier,
        contentAlignment = when (textAlign) {
            TextAlign.Center -> Alignment.Center
            TextAlign.End -> Alignment.CenterEnd
            else -> Alignment.CenterStart
        },
    ) {
        if (strokeWidth > 0f) {
            val outlineStyle = style.copy(
                color = LocalHomeTextStrokeColor.current,
                drawStyle = Stroke(width = strokeWidth),
                textAlign = textAlign,
            )
            if (autoSize != null) {
                BasicText(
                    text = text,
                    modifier = Modifier.clearAndSetSemantics { },
                    style = outlineStyle,
                    softWrap = false,
                    maxLines = maxLines,
                    overflow = overflow,
                    autoSize = autoSize,
                )
            } else {
                Text(
                    text = text,
                    modifier = Modifier.clearAndSetSemantics { },
                    style = outlineStyle,
                    textAlign = textAlign,
                    maxLines = maxLines,
                    overflow = overflow,
                )
            }
        }
        if (autoSize != null) {
            BasicText(
                text = text,
                style = style.copy(textAlign = textAlign),
                softWrap = false,
                maxLines = maxLines,
                overflow = overflow,
                autoSize = autoSize,
            )
        } else {
            Text(
                text = text,
                style = style,
                textAlign = textAlign,
                maxLines = maxLines,
                overflow = overflow,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen(
    favoriteApps: List<AppEntry>,
    useMonospace: Boolean,
    rightAligned: Boolean,
    showNotificationCounts: Boolean,
    notificationCounts: Map<String, Int>,
    homeLetterSpacingLevel: Int,
    homeAppSpacing: Int,
    homeListTopOffsetLevel: Int,
    wallpaperDimLevel: Int,
    clockOptions: ClockOptions,
    swipeTargets: Map<HomeSwipe, SwipeTarget>,
    weatherEnabled: Boolean,
    weatherState: WeatherState,
    showWeatherHint: Boolean,
    onOpenSettings: () -> Unit,
    onOpenSetOverview: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onSwipeTarget: (SwipeTarget) -> Unit,
) {
    val fontWeight = LocalHomeFontWeight.current
    val widgetFont = if (useMonospace) rememberHomeFontFamily("monospace", fontWeight) else null
    val appFont = widgetFont ?: rememberHomeFontFamily("sans-serif-condensed", fontWeight)
    val performSwipeTarget by rememberUpdatedState(onSwipeTarget)
    val hasFavorites = favoriteApps.isNotEmpty()
    var homeOrigin by remember { mutableStateOf(Offset.Zero) }
    var appListBounds by remember { mutableStateOf(Rect.Zero) }
    var clockBounds by remember { mutableStateOf(Rect.Zero) }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { homeOrigin = it.positionInRoot() }
            .background(Color.Black.copy(alpha = wallpaperDimLevel / 10f))
            .then(sideSwipeExclusion(fromLeft = true))
            .then(sideSwipeExclusion(fromLeft = false))
            .pointerInput(swipeTargets, hasFavorites) {
                val swipeDistance = 48.dp.toPx()
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                    if (down.position.y >= size.height * homeGestureHeightFraction) return@awaitEachGesture
                    val startedInList = hasFavorites && appListBounds.contains(homeOrigin + down.position)

                    var action: (() -> Unit)? = null
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.singleOrNull()?.takeIf { it.id == down.id } ?: break
                        if (change.isConsumed) break
                        if (!change.pressed) {
                            action?.let {
                                change.consume()
                                it()
                            }
                            break
                        }

                        val offset = change.position - down.position
                        if (action == null) {
                            val horizontal = abs(offset.x) > abs(offset.y)
                            val distance = if (horizontal) offset.x else offset.y
                            if (abs(distance) <= viewConfiguration.touchSlop) continue
                            if (!horizontal && startedInList) break
                            val target = when {
                                horizontal && distance > 0 -> swipeTargets[HomeSwipe.Left]
                                horizontal -> swipeTargets[HomeSwipe.Right]
                                distance > 0 -> swipeTargets[HomeSwipe.Top]
                                else -> swipeTargets[HomeSwipe.Bottom]
                            }
                            if (target == null) break
                            if (abs(distance) < swipeDistance) continue
                            action = { performSwipeTarget(target) }
                        }
                        change.consume()
                    }
                }
            }
            .pointerInput(hasFavorites, appListBounds, clockBounds) {
                detectTapGestures(onLongPress = { position ->
                    val rootPosition = homeOrigin + position
                    val inAppList = hasFavorites && appListBounds.contains(rootPosition)
                    if (!inAppList && !clockBounds.contains(rootPosition)) onOpenSetOverview()
                })
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp, vertical = 20.dp),
    ) {
        val widgetTextAlign = when (clockOptions.position) {
            ClockPosition.TopLeft, ClockPosition.BottomLeft -> TextAlign.Start
            ClockPosition.TopCenter, ClockPosition.BottomCenter -> TextAlign.Center
            ClockPosition.TopRight, ClockPosition.BottomRight -> TextAlign.End
        }
        val clockAndWeather: @Composable () -> Unit = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = clockOptions.position.alignment,
            ) {
                Clock(
                    fontFamily = widgetFont,
                    use24HourTime = clockOptions.use24HourTime,
                    fontSize = clockSizeSteps[clockOptions.sizeLevel].sp,
                    textAlign = widgetTextAlign,
                    onLongPress = onOpenSettings,
                    modifier = Modifier
                        .fillMaxWidth()
                        .onGloballyPositioned { clockBounds = it.boundsInRoot() },
                )
                if (weatherEnabled) {
                    Spacer(Modifier.height(8.dp))
                    WeatherLine(
                        state = weatherState,
                        showCityHint = showWeatherHint,
                        fontFamily = widgetFont,
                        textAlign = widgetTextAlign,
                    )
                }
            }
        }
        if (!clockOptions.position.atBottom) {
            clockAndWeather()
            Spacer(Modifier.height((8 + homeListTopOffsetSteps[homeListTopOffsetLevel]).dp))
        } else if (homeListTopOffsetLevel > 0) {
            Spacer(Modifier.height(homeListTopOffsetSteps[homeListTopOffsetLevel].dp))
        }

        if (favoriteApps.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                HomeText(
                    text = "Long-press the clock to choose apps",
                    fontSize = 15.sp,
                )
            }
        } else {
            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                val listState = rememberLazyListState()
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = maxHeight * 0.7f)
                        .onGloballyPositioned { appListBounds = it.boundsInRoot() }
                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                        .drawWithContent {
                            drawContent()
                            if (listState.canScrollForward) {
                                val fadeHeight = 24.dp.toPx().coerceAtMost(size.height)
                                val fadeStart = size.height - fadeHeight
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colors = listOf(Color.Black, Color.Transparent),
                                        startY = fadeStart,
                                        endY = size.height,
                                    ),
                                    topLeft = Offset(0f, fadeStart),
                                    size = size.copy(height = fadeHeight),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                        },
                    verticalArrangement = Arrangement.spacedBy(homeAppSpacing.dp),
                ) {
                    items(favoriteApps, key = AppEntry::key) { app ->
                        HomeText(
                            text = notificationCounts[app.packageName]
                                ?.takeIf { showNotificationCounts && it > 0 }
                                ?.let { count -> "${app.displayName} ($count)" }
                                ?: app.displayName,
                            fontFamily = appFont,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onLaunch(app) }
                                .padding(vertical = 13.dp),
                            fontSize = 22.sp,
                            letterSpacing = homeLetterSpacingSteps[homeLetterSpacingLevel].sp,
                            textAlign = if (rightAligned) TextAlign.End else TextAlign.Start,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (clockOptions.position.atBottom) {
            clockAndWeather()
        }
    }
}

@Composable
private fun sideSwipeExclusion(fromLeft: Boolean): Modifier {
    val density = LocalDensity.current
    val width = with(density) { 56.dp.toPx() }
    return Modifier.systemGestureExclusion { coordinates ->
        val screenWidth = coordinates.size.width.toFloat()
        val left = if (fromLeft) 0f else (screenWidth - width).coerceAtLeast(0f)
        val right = if (fromLeft) width.coerceAtMost(screenWidth) else screenWidth
        Rect(left, 0f, right, coordinates.size.height * homeGestureHeightFraction)
    }
}

private const val homeGestureHeightFraction = 0.97f

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(
    fontFamily: FontFamily?,
    use24HourTime: Boolean,
    fontSize: TextUnit,
    textAlign: TextAlign,
    onLongPress: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            now = LocalDateTime.now()
            delay(1_000L)
        }
    }

    val timeFormatter = remember(use24HourTime) {
        DateTimeFormatter.ofPattern(if (use24HourTime) "HH:mm" else "h:mm")
    }
    val periodFormatter = remember { DateTimeFormatter.ofPattern("a") }
    val time = buildAnnotatedString {
        append(now.format(timeFormatter))
        if (!use24HourTime) {
            append(' ')
            withStyle(SpanStyle(fontSize = 20.sp, letterSpacing = 0.sp)) {
                append(now.format(periodFormatter))
            }
        }
    }
    HomeText(
        text = time,
        fontFamily = fontFamily,
        modifier = modifier.combinedClickable(onClick = {}, onLongClick = onLongPress),
        fontSize = fontSize,
        letterSpacing = (-2).sp,
        textAlign = textAlign,
        maxLines = 1,
        autoSize = TextAutoSize.StepBased(
            minFontSize = 12.sp,
            maxFontSize = fontSize,
            stepSize = 1.sp,
        ),
    )
}

@Composable
private fun WeatherLine(
    state: WeatherState,
    showCityHint: Boolean,
    fontFamily: FontFamily?,
    textAlign: TextAlign,
    fontSize: TextUnit = 14.sp,
) {
    val text = when {
        showCityHint -> "Set a city in settings"
        state is WeatherState.Loading -> "Checking weather"
        state is WeatherState.Ready -> with(state.reading) {
            "$description · $temperature$unit · $location" + if (state.stale) " · last reading" else ""
        }
        state is WeatherState.Failed -> state.message
        else -> null
    }
    if (text != null) {
        HomeText(
            text = text,
            fontFamily = fontFamily,
            fontSize = fontSize,
            textAlign = textAlign,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SettingsHomePreview(
    apps: List<AppEntry>,
    wallpaperFile: java.io.File?,
    wallpaperDimLevel: Int,
    clockOptions: ClockOptions,
    weatherEnabled: Boolean,
    weatherState: WeatherState,
    showWeatherHint: Boolean,
    useMonospace: Boolean,
    rightAligned: Boolean,
    showNotificationCounts: Boolean,
    notificationCounts: Map<String, Int>,
    homeLetterSpacingLevel: Int,
    homeAppSpacing: Int,
    homeListTopOffsetLevel: Int,
    homeFontWeightLevel: Int,
    homeTextStrokeLevel: Int,
    textColor: Color,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current.applicationContext
    val wallpaperStore = remember(context) { RecentWallpapers(context) }
    val wallpaper by produceState<android.graphics.Bitmap?>(null, wallpaperFile) {
        value = wallpaperFile?.let { file ->
            withContext(Dispatchers.IO) {
                runCatching { wallpaperStore.preview(file) }.getOrNull()
            }
        }
    }
    val fontWeight = homeFontWeightSteps[homeFontWeightLevel].second
    val widgetFont = if (useMonospace) rememberHomeFontFamily("monospace", fontWeight) else null
    val appFont = widgetFont ?: rememberHomeFontFamily("sans-serif-condensed", fontWeight)
    val textAlign = if (rightAligned) TextAlign.End else TextAlign.Start
    val widgetTextAlign = when (clockOptions.position) {
        ClockPosition.TopLeft, ClockPosition.BottomLeft -> TextAlign.Start
        ClockPosition.TopCenter, ClockPosition.BottomCenter -> TextAlign.Center
        ClockPosition.TopRight, ClockPosition.BottomRight -> TextAlign.End
    }
    val density = LocalDensity.current
    val configuration = LocalConfiguration.current
    val root = LocalView.current.rootView
    val screenWidth = with(density) {
        if (root.width > 0) root.width.toDp() else configuration.screenWidthDp.dp
    }
    val screenHeight = with(density) {
        if (root.height > 0) root.height.toDp() else configuration.screenHeightDp.dp
    }
    val systemInsets = ViewCompat.getRootWindowInsets(root)?.getInsets(
        WindowInsetsCompat.Type.systemBars() or WindowInsetsCompat.Type.displayCutout(),
    )
    val safeLeft = with(density) { (systemInsets?.left ?: 0).toDp() }
    val safeTop = with(density) { (systemInsets?.top ?: 0).toDp() }
    val safeRight = with(density) { (systemInsets?.right ?: 0).toDp() }
    val safeBottom = with(density) { (systemInsets?.bottom ?: 0).toDp() }
    val wallpaperScale = remember(context) { systemWallpaperScale(context.resources) }
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (isActive) {
            now = LocalDateTime.now()
            delay(1_000L)
        }
    }
    val timeFormatter = remember(clockOptions.use24HourTime) {
        DateTimeFormatter.ofPattern(if (clockOptions.use24HourTime) "HH:mm" else "h:mm")
    }
    val periodFormatter = remember { DateTimeFormatter.ofPattern("a") }

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val previewScale = minOf(
            maxWidth.value / screenWidth.value.coerceAtLeast(1f),
            maxHeight.value / screenHeight.value.coerceAtLeast(1f),
        )
        val previewWidth = screenWidth * previewScale
        val previewHeight = screenHeight * previewScale
        val clockSize = (clockSizeSteps[clockOptions.sizeLevel] * previewScale).sp
        val previewTime = buildAnnotatedString {
            append(now.format(timeFormatter))
            if (!clockOptions.use24HourTime) {
                append(' ')
                withStyle(SpanStyle(fontSize = (20f * previewScale).sp, letterSpacing = 0.sp)) {
                    append(now.format(periodFormatter))
                }
            }
        }

        CompositionLocalProvider(
            LocalHomeFontWeight provides homeFontWeightSteps[homeFontWeightLevel].second,
            LocalHomeTextStrokeWidth provides homeTextStrokeWidths[homeTextStrokeLevel] * previewScale,
            LocalHomeTextStrokeColor provides if (textColor.luminance() > 0.5f) Color.Black else Color.White,
        ) {
            val textStyle = LocalTextStyle.current
            val lineHeight = textStyle.lineHeight
            CompositionLocalProvider(
                LocalTextStyle provides textStyle.copy(
                    color = textColor,
                    fontFamily = FontFamily.Default,
                    lineHeight = if (lineHeight.isSp) lineHeight * previewScale else lineHeight,
                ),
            ) {
                Box(
                    modifier = Modifier
                        .size(previewWidth, previewHeight)
                        .clip(RoundedCornerShape(16.dp))
                        .background(Color.Black),
                ) {
                    wallpaper?.let {
                        Image(
                            bitmap = it.asImageBitmap(),
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize().graphicsLayer {
                                scaleX = wallpaperScale
                                scaleY = wallpaperScale
                            },
                        )
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = wallpaperDimLevel / 10f)),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(
                                start = (safeLeft.value + 28f).dp * previewScale,
                                top = (safeTop.value + 20f).dp * previewScale,
                                end = (safeRight.value + 28f).dp * previewScale,
                                bottom = (safeBottom.value + 20f).dp * previewScale,
                            ),
                    ) {
                        val clockAndWeather: @Composable () -> Unit = {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = clockOptions.position.alignment,
                            ) {
                                HomeText(
                                    text = previewTime,
                                    fontFamily = widgetFont,
                                    modifier = Modifier.fillMaxWidth(),
                                    fontSize = clockSize,
                                    letterSpacing = (-2f * previewScale).sp,
                                    textAlign = widgetTextAlign,
                                    maxLines = 1,
                                    autoSize = TextAutoSize.StepBased(
                                        minFontSize = (12f * previewScale).sp,
                                        maxFontSize = clockSize,
                                        stepSize = 0.25.sp,
                                    ),
                                )
                                if (weatherEnabled) {
                                    Spacer(Modifier.height(8.dp * previewScale))
                                    WeatherLine(
                                        state = weatherState,
                                        showCityHint = showWeatherHint,
                                        fontFamily = widgetFont,
                                        textAlign = widgetTextAlign,
                                        fontSize = (14f * previewScale).sp,
                                    )
                                }
                            }
                        }
                        if (!clockOptions.position.atBottom) {
                            clockAndWeather()
                            Spacer(
                                Modifier.height(
                                    (8 + homeListTopOffsetSteps[homeListTopOffsetLevel]).dp * previewScale,
                                ),
                            )
                        } else if (homeListTopOffsetLevel > 0) {
                            Spacer(
                                Modifier.height(homeListTopOffsetSteps[homeListTopOffsetLevel].dp * previewScale),
                            )
                        }

                        if (apps.isEmpty()) {
                            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                                HomeText(
                                    text = "Long-press the clock to choose apps",
                                    fontSize = (15f * previewScale).sp,
                                )
                            }
                        } else {
                            BoxWithConstraints(modifier = Modifier.weight(1f).fillMaxWidth()) {
                                val listState = rememberLazyListState()
                                LazyColumn(
                                    state = listState,
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .heightIn(max = maxHeight * 0.7f)
                                        .graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }
                                        .drawWithContent {
                                            drawContent()
                                            if (listState.canScrollForward) {
                                                val fadeHeight = (24.dp * previewScale).toPx().coerceAtMost(size.height)
                                                val fadeStart = size.height - fadeHeight
                                                drawRect(
                                                    brush = Brush.verticalGradient(
                                                        colors = listOf(Color.Black, Color.Transparent),
                                                        startY = fadeStart,
                                                        endY = size.height,
                                                    ),
                                                    topLeft = Offset(0f, fadeStart),
                                                    size = size.copy(height = fadeHeight),
                                                    blendMode = BlendMode.DstIn,
                                                )
                                            }
                                        },
                                    verticalArrangement = Arrangement.spacedBy(homeAppSpacing.dp * previewScale),
                                    userScrollEnabled = false,
                                ) {
                                    items(apps, key = AppEntry::key) { app ->
                                        HomeText(
                                            text = notificationCounts[app.packageName]
                                                ?.takeIf { showNotificationCounts && it > 0 }
                                                ?.let { count -> "${app.displayName} ($count)" }
                                                ?: app.displayName,
                                            fontFamily = appFont,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .padding(vertical = 13.dp * previewScale),
                                            fontSize = (22f * previewScale).sp,
                                            letterSpacing = (
                                                homeLetterSpacingSteps[homeLetterSpacingLevel] * previewScale
                                            ).sp,
                                            textAlign = textAlign,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }

                        if (clockOptions.position.atBottom) clockAndWeather()
                    }
                }
            }
        }
    }
}

@Composable
private fun SearchOverlay(
    apps: List<AppEntry>,
    useMonospace: Boolean,
    onClose: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
) {
    val fontFamily = if (useMonospace) FontFamily.Monospace else null
    var query by remember { mutableStateOf("") }
    val results = remember(query, apps) { FuzzySearch.search(query, apps) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current
    val closeSearch by rememberUpdatedState {
        keyboard?.hide()
        onClose()
    }

    fun launchFirst() {
        results.firstOrNull()?.let {
            keyboard?.hide()
            onLaunch(it)
        }
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    val dismissOnBlankTap = if (query.isEmpty()) {
        Modifier.pointerInput(Unit) { detectTapGestures(onTap = { closeSearch() }) }
    } else {
        Modifier
    }
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .then(dismissOnBlankTap)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 24.dp, vertical = 20.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                modifier = Modifier
                    .weight(1f)
                    .focusRequester(focusRequester)
                    .onPreviewKeyEvent { event ->
                        if (event.type == KeyEventType.KeyDown && event.key == Key.Enter) {
                            launchFirst()
                            true
                        } else {
                            false
                        }
                    },
                textStyle = LocalTextStyle.current.copy(fontFamily = fontFamily),
                placeholder = { Text("Search apps", fontFamily = fontFamily) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { launchFirst() }),
            )
            TextButton(onClick = closeSearch) { Text("close", fontFamily = fontFamily) }
        }
        Spacer(Modifier.height(16.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            items(results, key = AppEntry::key) { app ->
                Text(
                    text = app.displayName,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable {
                            keyboard?.hide()
                            onLaunch(app)
                        }
                        .padding(vertical = 14.dp),
                    color = MaterialTheme.colorScheme.onBackground,
                    fontFamily = fontFamily,
                    fontSize = 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SettingsScreen(
    apps: List<AppEntry>,
    appSets: List<AppSet>,
    activeSet: AppSet,
    onSelectSet: (String) -> Unit,
    onCreateSet: (String) -> Unit,
    onRenameSet: (AppSet, String) -> Unit,
    onDeleteSet: (AppSet) -> Unit,
    onUseDefaultWallpaperChange: (AppSet, Boolean) -> Unit,
    themePreference: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit,
    clockOptions: ClockOptions,
    onClockOptionsChange: (ClockOptions) -> Unit,
    homeAppMonospace: Boolean,
    onHomeAppMonospaceChange: (Boolean) -> Unit,
    homeAppRightAligned: Boolean,
    onHomeAppRightAlignedChange: (Boolean) -> Unit,
    showNotificationCounts: Boolean,
    notificationAccessGranted: Boolean,
    onShowNotificationCountsChange: (Boolean) -> Unit,
    onRequestNotificationAccess: () -> Unit,
    homeFontWeightLevel: Int,
    onHomeFontWeightLevelChange: (Int) -> Unit,
    homeTextStrokeLevel: Int,
    onHomeTextStrokeLevelChange: (Int) -> Unit,
    homeLetterSpacingLevel: Int,
    onHomeLetterSpacingLevelChange: (Int) -> Unit,
    homeAppSpacing: Int,
    onHomeAppSpacingChange: (Int) -> Unit,
    homeListTopOffsetLevel: Int,
    onHomeListTopOffsetLevelChange: (Int) -> Unit,
    wallpaperDimLevel: Int,
    onWallpaperDimLevelChange: (Int) -> Unit,
    previewWallpaperFile: java.io.File?,
    previewWeatherState: WeatherState,
    previewNotificationCounts: Map<String, Int>,
    previewTextColor: Color,
    onRenameApp: (AppEntry, String?) -> Unit,
    shownApps: List<AppEntry>,
    swipeTargets: Map<HomeSwipe, SwipeTarget>,
    onSwipeTargetChange: (HomeSwipe, SwipeTarget?) -> Unit,
    weatherEnabled: Boolean,
    weatherCity: String,
    holdsHomeRole: Boolean,
    scrollToSets: Boolean,
    onScrollToSetsHandled: () -> Unit,
    onBack: () -> Unit,
    onWeatherEnabledChange: (Boolean) -> Unit,
    onWeatherCityChange: (String) -> Unit,
    onFavoriteChange: (String, Boolean) -> Unit,
    onShownOrderChange: (List<String>) -> Unit,
    onRequestHomeRole: () -> Unit,
) {
    val sortedApps = remember(apps) {
        apps.sortedWith(compareBy(String.CASE_INSENSITIVE_ORDER, AppEntry::displayName))
    }
    var appToRename by remember { mutableStateOf<AppEntry?>(null) }
    var appSearchDestination by remember { mutableStateOf<Boolean?>(null) }
    var setToRename by remember { mutableStateOf<AppSet?>(null) }
    var setToDelete by remember { mutableStateOf<AppSet?>(null) }
    var creatingSet by remember { mutableStateOf(false) }
    var swipeToEdit by remember { mutableStateOf<HomeSwipe?>(null) }
    var showLivePreview by rememberSaveable { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val reorder = remember(listState) { ShownAppReorder(listState) }
    val shownByKey = remember(shownApps) { shownApps.associateBy(AppEntry::key) }
    val shownKeys = remember(shownApps) { shownApps.map(AppEntry::key) }
    val notShown = remember(sortedApps, shownByKey) { sortedApps.filterNot { it.key in shownByKey } }
    val latestShownKeys by rememberUpdatedState(shownKeys)
    val saveShownOrder by rememberUpdatedState(onShownOrderChange)
    val draggedKey = reorder.key
    val displayedOrder = if (draggedKey == null) shownKeys else reorder.order
    val direction = LocalLayoutDirection.current
    val density = LocalDensity.current

    LaunchedEffect(scrollToSets, holdsHomeRole) {
        if (scrollToSets) {
            val setsItemIndex = if (holdsHomeRole) 1 else 2
            listState.animateScrollToItem(setsItemIndex)
            onScrollToSetsHandled()
        }
    }

    LaunchedEffect(draggedKey, density) {
        if (draggedKey != null) {
            val edge = with(density) { 52.dp.toPx() }
            val maxDelta = with(density) { 12.dp.toPx() }
            while (isActive) {
                withFrameNanos { }
                val delta = reorder.scrollDelta(edge, maxDelta)
                if (delta != 0f && listState.scrollBy(delta) != 0f) reorder.updateAfterScroll()
            }
        }
    }

    val swipe = swipeToEdit
    if (swipe != null) {
        BackHandler { swipeToEdit = null }
        GestureSettingsScreen(
            swipe = swipe,
            apps = sortedApps,
            selectedTarget = swipeTargets[swipe],
            onBack = { swipeToEdit = null },
            onSelect = { onSwipeTargetChange(swipe, it) },
        )
        return
    }

    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = condensedSansFont)) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing),
        ) {
            val livePreviewHeight = maxHeight * 0.36f
            Column(modifier = Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "settings",
                        modifier = Modifier.weight(1f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 28.sp,
                    )
                    IconButton(onClick = { showLivePreview = !showLivePreview }) {
                        Icon(
                            painter = painterResource(R.drawable.ic_visibility),
                            contentDescription = if (showLivePreview) "Hide live preview" else "Show live preview",
                            tint = if (showLivePreview) NimOrange else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    TextButton(onClick = onBack) { Text("back", fontFamily = condensedSansFont) }
                }
                if (showLivePreview) {
                    SettingsHomePreview(
                        apps = shownApps,
                        wallpaperFile = previewWallpaperFile,
                        wallpaperDimLevel = wallpaperDimLevel,
                        clockOptions = clockOptions,
                        weatherEnabled = weatherEnabled,
                        weatherState = previewWeatherState,
                        showWeatherHint = weatherEnabled && weatherCity.isBlank(),
                        useMonospace = homeAppMonospace,
                        rightAligned = homeAppRightAligned,
                        showNotificationCounts = showNotificationCounts && notificationAccessGranted,
                        notificationCounts = previewNotificationCounts,
                        homeAppSpacing = homeAppSpacing,
                        homeListTopOffsetLevel = homeListTopOffsetLevel,
                        homeFontWeightLevel = homeFontWeightLevel,
                        homeTextStrokeLevel = homeTextStrokeLevel,
                        homeLetterSpacingLevel = homeLetterSpacingLevel,
                        textColor = previewTextColor,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(livePreviewHeight)
                            .padding(bottom = 12.dp),
                    )
                }
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .pointerInput(direction) {
                    val handleWidth = 48.dp.toPx()
                    awaitEachGesture {
                        val down = awaitFirstDown(pass = PointerEventPass.Initial)
                        val fromStart = if (direction == LayoutDirection.Ltr) down.position.x else size.width - down.position.x
                        if (fromStart > handleWidth) return@awaitEachGesture
                        val keys = latestShownKeys
                        val key = reorder.keyAt(down.position.y, keys) ?: return@awaitEachGesture
                        try {
                            while (true) {
                                val event = awaitPointerEvent(PointerEventPass.Initial)
                                val change = event.changes.singleOrNull()?.takeIf { it.id == down.id } ?: break
                                if (change.isConsumed) break
                                if (!change.pressed) {
                                    if (reorder.key != null) {
                                        change.consume()
                                        if (reorder.order != keys && latestShownKeys == keys) saveShownOrder(reorder.order)
                                    }
                                    break
                                }
                                if (reorder.key == null) {
                                    val offset = change.position - down.position
                                    if (abs(offset.x) > viewConfiguration.touchSlop && abs(offset.x) > abs(offset.y)) break
                                    if (abs(offset.y) <= viewConfiguration.touchSlop) continue
                                    if (!reorder.start(key, down.position.y, keys)) break
                                }
                                change.consume()
                                reorder.move(change.position.y)
                            }
                        } finally {
                            reorder.stop()
                        }
                    }
                        },
                ) {

            if (!holdsHomeRole) {
                item {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("nim is not the default launcher", modifier = Modifier.weight(1f))
                        TextButton(onClick = onRequestHomeRole) { Text("make default") }
                    }
                }
            }

            item {
                SettingsSection("theme") {
                    Text(
                        "Theme is shared by every set.",
                        modifier = Modifier.padding(bottom = 8.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontSize = 13.sp,
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        ThemePreference.entries.forEach { preference ->
                            FilterChip(
                                selected = themePreference == preference,
                                onClick = { onThemeChange(preference) },
                                label = { Text(preference.label, fontFamily = condensedSansFont) },
                            )
                        }
                    }
                }
            }

            item {
                SettingsSection("sets") {
                    Text(
                        "Sets are independent home profiles. Each set has its own clock, weather, wallpaper, home-list appearance, gestures, and apps.",
                        modifier = Modifier.padding(bottom = 10.dp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Column(modifier = Modifier.selectableGroup()) {
                        appSets.forEach { set ->
                            Row(
                                modifier = Modifier.fillMaxWidth()
                                    .selectable(
                                        selected = set.id == activeSet.id,
                                        role = Role.RadioButton,
                                        onClick = { onSelectSet(set.id) },
                                    )
                                    .height(56.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                RadioButton(selected = set.id == activeSet.id, onClick = null)
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    set.name,
                                    modifier = Modifier.weight(1f),
                                    fontSize = 16.sp,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                if (!set.isDefault) {
                                    IconButton(onClick = { setToRename = set }) {
                                        Icon(
                                            painterResource(R.drawable.ic_edit),
                                            contentDescription = "Rename ${set.name}",
                                        )
                                    }
                                    IconButton(onClick = { setToDelete = set }) {
                                        Icon(
                                            painterResource(R.drawable.ic_delete),
                                            contentDescription = "Delete ${set.name}",
                                        )
                                    }
                                }
                            }
                        }
                    }
                    TextButton(
                        onClick = { creatingSet = true },
                        modifier = Modifier.align(Alignment.Start),
                        contentPadding = PaddingValues(horizontal = 0.dp),
                    ) { Text("Add set") }
                    if (!activeSet.isDefault) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text("Use wallpaper from default set", modifier = Modifier.weight(1f))
                            Switch(
                                checked = activeSet.usesDefaultWallpaper,
                                onCheckedChange = { onUseDefaultWallpaperChange(activeSet, it) },
                            )
                        }
                    }
                }
            }

            if (!activeSet.isDefault) {
                stickyHeader {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.background)
                            .padding(vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            "editing set / ",
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontSize = 18.sp,
                        )
                        Text(
                            activeSet.name.lowercase(),
                            fontFamily = FontFamily.Monospace,
                            color = NimOrange,
                            fontSize = 18.sp,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                item {
                    Spacer(Modifier.height(20.dp))
                }
            }

            item {
                SettingsSection("clock") {
                    Text("Position", fontSize = 16.sp)
                    ClockPositionPicker(
                        selected = clockOptions.position,
                        onSelect = { onClockOptionsChange(clockOptions.copy(position = it)) },
                    )
                    Text("Time format", modifier = Modifier.padding(top = 16.dp), fontSize = 16.sp)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = !clockOptions.use24HourTime,
                            onClick = { onClockOptionsChange(clockOptions.copy(use24HourTime = false)) },
                            label = { Text("AM/PM", fontFamily = condensedSansFont) },
                        )
                        FilterChip(
                            selected = clockOptions.use24HourTime,
                            onClick = { onClockOptionsChange(clockOptions.copy(use24HourTime = true)) },
                            label = { Text("24-hour", fontFamily = condensedSansFont) },
                        )
                    }
                    Text("Clock size", modifier = Modifier.padding(top = 16.dp), fontSize = 16.sp)
                    Slider(
                        value = clockOptions.sizeLevel.toFloat(),
                        onValueChange = {
                            onClockOptionsChange(clockOptions.copy(sizeLevel = it.roundToInt()))
                        },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Clock size"
                            stateDescription = "Level ${clockOptions.sizeLevel + 1} of 6"
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Small", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        Text("Large", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }

            item {
                SettingsSection("weather") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Enable weather widget", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Switch(checked = weatherEnabled, onCheckedChange = onWeatherEnabledChange)
                    }
                    OutlinedTextField(
                        value = weatherCity,
                        onValueChange = onWeatherCityChange,
                        modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                        enabled = weatherEnabled,
                        label = { Text("City", fontFamily = condensedSansFont) },
                        textStyle = LocalTextStyle.current,
                        singleLine = true,
                    )
                }
            }

            item {
                SettingsSection("wallpaper") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Dimming", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Text("${wallpaperDimLevel * 10}%")
                    }
                    Slider(
                        value = wallpaperDimLevel.toFloat(),
                        onValueChange = { onWallpaperDimLevelChange(it.roundToInt()) },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.fillMaxWidth()
                            .semantics {
                                contentDescription = "Wallpaper dimming"
                                stateDescription = "${wallpaperDimLevel * 10}%"
                            },
                    )
                }
            }

            item {
                SettingsSection("text") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Use monospace font", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Switch(
                            checked = homeAppMonospace,
                            onCheckedChange = onHomeAppMonospaceChange,
                            modifier = Modifier.semantics { contentDescription = "Use monospace font" },
                        )
                    }
                    Text("Spacing between letters", fontSize = 16.sp)
                    Slider(
                        value = homeLetterSpacingLevel.toFloat(),
                        onValueChange = { onHomeLetterSpacingLevelChange(it.roundToInt()) },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Spacing between letters"
                            stateDescription = "Level ${homeLetterSpacingLevel + 1} of 6"
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Compact", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        Text("Spacious", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                    Text(
                        "Font weight · ${homeFontWeightSteps[homeFontWeightLevel].first}",
                        modifier = Modifier.padding(top = 10.dp),
                        fontSize = 16.sp,
                    )
                    Slider(
                        value = homeFontWeightLevel.toFloat(),
                        onValueChange = { onHomeFontWeightLevelChange(it.roundToInt()) },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Home text font weight"
                            stateDescription = homeFontWeightSteps[homeFontWeightLevel].first
                        },
                    )
                    Text(
                        "Text outline · ${homeTextStrokeLabels[homeTextStrokeLevel]}",
                        fontSize = 16.sp,
                    )
                    Slider(
                        value = homeTextStrokeLevel.toFloat(),
                        onValueChange = { onHomeTextStrokeLevelChange(it.roundToInt()) },
                        valueRange = 0f..6f,
                        steps = 5,
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Home text outline"
                            stateDescription = homeTextStrokeLabels[homeTextStrokeLevel]
                        },
                    )
                }
            }

            item {
                SettingsSection("home list") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Alignment", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = !homeAppRightAligned,
                                onClick = { onHomeAppRightAlignedChange(false) },
                                label = { Text("Left", fontFamily = condensedSansFont) },
                            )
                            FilterChip(
                                selected = homeAppRightAligned,
                                onClick = { onHomeAppRightAlignedChange(true) },
                                label = { Text("Right", fontFamily = condensedSansFont) },
                            )
                        }
                    }
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Show notification counts", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Switch(
                            checked = showNotificationCounts,
                            onCheckedChange = onShowNotificationCountsChange,
                            modifier = Modifier.semantics { contentDescription = "Show notification counts" },
                        )
                    }
                    if (showNotificationCounts && !notificationAccessGranted) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                "Notification access is required",
                                modifier = Modifier.weight(1f),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                fontSize = 13.sp,
                            )
                            TextButton(onClick = onRequestNotificationAccess) { Text("Allow access") }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 12.dp))
                    val spacingLevel = homeAppSpacingSteps.indices.minBy { index ->
                        abs(homeAppSpacingSteps[index] - homeAppSpacing)
                    }
                    Text("Spacing between apps", fontSize = 16.sp)
                    Slider(
                        value = spacingLevel.toFloat(),
                        onValueChange = { level ->
                            onHomeAppSpacingChange(homeAppSpacingSteps[level.roundToInt()])
                        },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.fillMaxWidth()
                            .semantics {
                                contentDescription = "Spacing between apps"
                                stateDescription = "Level ${spacingLevel + 1} of 6"
                            },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Compact", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        Text("Spacious", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                    Text("Top offset", fontSize = 16.sp)
                    Slider(
                        value = homeListTopOffsetLevel.toFloat(),
                        onValueChange = { onHomeListTopOffsetLevelChange(it.roundToInt()) },
                        valueRange = 0f..5f,
                        steps = 4,
                        modifier = Modifier.fillMaxWidth().semantics {
                            contentDescription = "Home list top offset"
                            stateDescription = if (homeListTopOffsetLevel == 0) {
                                "No offset"
                            } else {
                                "Level ${homeListTopOffsetLevel + 1} of 6"
                            }
                        },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("No offset", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        Text("Large", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                }
            }

            item {
                SettingsSection("gestures") {
                    HomeSwipe.entries.forEachIndexed { index, swipe ->
                        if (index > 0) HorizontalDivider()
                        Row(
                            modifier = Modifier.fillMaxWidth()
                                .clickable { swipeToEdit = swipe }
                                .padding(vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(swipe.label, modifier = Modifier.weight(1f))
                            Text(
                                swipeTargets[swipe]?.label ?: "None",
                                modifier = Modifier.weight(1f).padding(start = 12.dp),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.End,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            item {
                SettingsHeading("apps")
                AppGroupHeading("shown", onSearch = { appSearchDestination = true })
            }

            if (shownApps.isEmpty()) {
                item {
                    Text("No apps shown", modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(displayedOrder, key = { it }, contentType = { "shown app" }) { key ->
                val app = shownByKey[key] ?: return@items
                AppSettingRow(
                    app = app,
                    shown = true,
                    modifier = if (key == draggedKey) {
                        Modifier.zIndex(1f).graphicsLayer { translationY = reorder.translation() }
                    } else Modifier,
                    onRename = { appToRename = app },
                    onVisibilityChange = { onFavoriteChange(key, false) },
                )
            }

            item {
                Spacer(Modifier.height(20.dp))
                AppGroupHeading("not shown", onSearch = { appSearchDestination = false })
            }
            if (notShown.isEmpty()) {
                item {
                    Text("All apps are shown", modifier = Modifier.padding(12.dp), color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            items(notShown, key = AppEntry::key, contentType = { "not shown app" }) { app ->
                AppSettingRow(
                    app = app,
                    shown = false,
                    onRename = { appToRename = app },
                    onVisibilityChange = { onFavoriteChange(app.key, true) },
                )
            }

            item { Spacer(Modifier.height(32.dp)) }
                }
            }

        appToRename?.let { app ->
            RenameAppDialog(
                app = app,
                onDismiss = { appToRename = null },
                onSave = { name ->
                    onRenameApp(app, name)
                    appToRename = null
                },
            )
        }

        appSearchDestination?.let { addToShown ->
            AppGroupSearchDialog(
                destination = if (addToShown) "shown" else "not shown",
                apps = if (addToShown) notShown else shownApps,
                onDismiss = { appSearchDestination = null },
                onSelect = { app ->
                    onFavoriteChange(app.key, addToShown)
                    appSearchDestination = null
                },
            )
        }

        if (creatingSet) {
            AppSetNameDialog(
                title = "new set",
                initialName = "",
                action = "Create",
                usedNames = appSets.map(AppSet::name).toSet(),
                onDismiss = { creatingSet = false },
                onSave = {
                    onCreateSet(it)
                    creatingSet = false
                },
            )
        }
        setToRename?.let { set ->
            AppSetNameDialog(
                title = "rename set",
                initialName = set.name,
                action = "Save",
                usedNames = appSets.filterNot { it.id == set.id }.map(AppSet::name).toSet(),
                onDismiss = { setToRename = null },
                onSave = {
                    onRenameSet(set, it)
                    setToRename = null
                },
            )
        }
        setToDelete?.let { set ->
            NimDialog(
                title = "delete set",
                onDismissRequest = { setToDelete = null },
                actions = {
                    TextButton(onClick = { setToDelete = null }) { Text("Cancel") }
                    TextButton(onClick = {
                        onDeleteSet(set)
                        setToDelete = null
                    }) { Text("Delete") }
                },
            ) {
                Text("Delete ${set.name}? Its app layout and wallpaper will be removed.")
            }
        }
        }
    }
}

private val condensedSansFont = FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))
private val homeLetterSpacingSteps = listOf(-1f, -0.5f, 0f, 2f, 4f, 7f)
private val homeAppSpacingSteps = listOf(0, 5, 10, 14, 19, 24)
private val homeListTopOffsetSteps = listOf(0, 12, 24, 36, 48, 60)

@Composable
private fun ClockPositionPicker(
    selected: ClockPosition,
    onSelect: (ClockPosition) -> Unit,
) {
    val positions = ClockPosition.entries
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(152.dp)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(14.dp))
            .background(
                MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.28f),
                RoundedCornerShape(14.dp),
            )
            .padding(6.dp)
            .selectableGroup(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        positions.chunked(3).forEach { rowPositions ->
            Row(
                modifier = Modifier.weight(1f).fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                rowPositions.forEach { position ->
                    val isSelected = position == selected
                    val cellShape = RoundedCornerShape(9.dp)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                shape = cellShape,
                            )
                            .border(
                                width = if (isSelected) 2.dp else 1.dp,
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant
                                },
                                shape = cellShape,
                            )
                            .semantics {
                                contentDescription = position.label
                                stateDescription = if (isSelected) "Selected" else "Not selected"
                            }
                            .selectable(
                                selected = isSelected,
                                role = Role.RadioButton,
                                onClick = { onSelect(position) },
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSelected) {
                            Text(
                                text = position.label,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.SemiBold,
                                textAlign = TextAlign.Center,
                            )
                        } else {
                            Box(
                                modifier = Modifier
                                    .size(6.dp)
                                    .background(
                                        MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f),
                                        RoundedCornerShape(50),
                                    ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AppGroupHeading(title: String, onSearch: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .padding(start = 12.dp, end = 8.dp, top = 4.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = title,
            modifier = Modifier.weight(1f).semantics { heading() },
            fontFamily = FontFamily.Monospace,
            fontSize = 14.sp,
        )
        IconButton(onClick = onSearch) {
            Icon(
                painter = painterResource(R.drawable.ic_search),
                contentDescription = "Search $title apps",
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun SettingsHeading(title: String) {
    Text(
        text = title,
        modifier = Modifier.padding(bottom = 9.dp).semantics { heading() },
        fontFamily = FontFamily.Monospace,
        fontSize = 16.sp,
        letterSpacing = 0.6.sp,
    )
}

@Composable
private fun SettingsSection(title: String, content: @Composable ColumnScope.() -> Unit) {
    SettingsHeading(title)
    Column(
        modifier = Modifier.fillMaxWidth()
            .padding(bottom = 24.dp)
            .background(MaterialTheme.colorScheme.surfaceContainer, RoundedCornerShape(12.dp))
            .padding(horizontal = 16.dp, vertical = 10.dp),
        content = content,
    )
}

@Composable
private fun GestureSettingsScreen(
    swipe: HomeSwipe,
    apps: List<AppEntry>,
    selectedTarget: SwipeTarget?,
    onBack: () -> Unit,
    onSelect: (SwipeTarget?) -> Unit,
) {
    var showActions by remember(swipe) { mutableStateOf(selectedTarget != null && selectedTarget !is SwipeTarget.App) }
    ProvideTextStyle(LocalTextStyle.current.copy(fontFamily = condensedSansFont)) {
        Column(
            modifier = Modifier.fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "gesture / ${swipe.label.lowercase()}",
                    modifier = Modifier.weight(1f).semantics { heading() },
                    fontFamily = FontFamily.Monospace,
                    fontSize = 20.sp,
                )
                TextButton(onClick = onBack) { Text("back", fontFamily = condensedSansFont) }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !showActions,
                    onClick = { showActions = false },
                    label = { Text("Launch app", fontFamily = condensedSansFont) },
                )
                FilterChip(
                    selected = showActions,
                    onClick = { showActions = true },
                    label = { Text("Perform action", fontFamily = condensedSansFont) },
                )
            }
            TextButton(onClick = { onSelect(null) }, enabled = selectedTarget != null) {
                Text("Clear shortcut", fontFamily = condensedSansFont)
            }
            HorizontalDivider()
            if (showActions) {
                Column(modifier = Modifier.selectableGroup()) {
                    SwipeTarget.actions.forEach { action ->
                        GestureTargetRow(action.label, selectedTarget == action) { onSelect(action) }
                    }
                }
            } else {
                LazyColumn(modifier = Modifier.weight(1f).selectableGroup()) {
                    items(apps, key = AppEntry::key) { app ->
                        val target = SwipeTarget.App(app)
                        GestureTargetRow(target.label, target.key == selectedTarget?.key) { onSelect(target) }
                    }
                }
            }
        }
    }
}

@Composable
private fun GestureTargetRow(label: String, selected: Boolean, onSelect: () -> Unit) {
    Row(
        modifier = Modifier.fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onSelect)
            .padding(vertical = 14.dp, horizontal = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        RadioButton(selected = selected, onClick = null)
        Text(label, fontSize = 16.sp)
    }
    HorizontalDivider()
}

@Composable
private fun AppGroupSearchDialog(
    destination: String,
    apps: List<AppEntry>,
    onDismiss: () -> Unit,
    onSelect: (AppEntry) -> Unit,
) {
    var query by remember { mutableStateOf("") }
    val results = remember(query, apps) { FuzzySearch.search(query, apps) }
    val focusRequester = remember { FocusRequester() }
    val keyboard = LocalSoftwareKeyboardController.current

    fun select(app: AppEntry) {
        keyboard?.hide()
        onSelect(app)
    }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
        keyboard?.show()
    }

    NimDialog(
        title = "apps / $destination",
        onDismissRequest = {
            keyboard?.hide()
            onDismiss()
        },
        actions = {
            TextButton(onClick = {
                keyboard?.hide()
                onDismiss()
            }) { Text("Close") }
        },
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            modifier = Modifier.fillMaxWidth()
                .focusRequester(focusRequester)
                .onPreviewKeyEvent { event ->
                    if (event.type == KeyEventType.KeyDown && event.key == Key.Enter) {
                        results.firstOrNull()?.let(::select)
                        true
                    } else {
                        false
                    }
                },
            placeholder = { Text("Search apps") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = { results.firstOrNull()?.let(::select) },
            ),
        )
        when {
            apps.isEmpty() -> Text(
                if (destination == "shown") "All apps are already shown." else "No shown apps to move.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            query.isBlank() -> Text(
                "Type an app name to search.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            results.isEmpty() -> Text(
                "No matching apps.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            else -> LazyColumn(modifier = Modifier.fillMaxWidth().heightIn(max = 360.dp)) {
                items(results, key = AppEntry::key) { app ->
                    Text(
                        app.displayName,
                        modifier = Modifier.fillMaxWidth()
                            .clickable { select(app) }
                            .padding(horizontal = 4.dp, vertical = 14.dp),
                        fontSize = 18.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@Composable
private fun AppSetOverviewDialog(
    sets: List<AppSet>,
    selected: AppSet,
    appsBySet: Map<String, List<AppEntry>>,
    wallpapers: AppSetWallpapers,
    onSelect: (AppSet) -> Unit,
    onWallpaper: () -> Unit,
    onManage: () -> Unit,
    onUseDefaultWallpaperChange: (AppSet, Boolean) -> Unit,
    onCreateSet: (String) -> Unit,
    onDeleteSet: (AppSet) -> Unit,
    onClose: () -> Unit,
) {
    var creatingSet by remember { mutableStateOf(false) }
    var setToDelete by remember { mutableStateOf<AppSet?>(null) }
    var wallpaperMenuOpen by remember(selected.id) { mutableStateOf(false) }
    var carouselPositioned by remember { mutableStateOf(false) }
    val density = LocalDensity.current
    val listState = rememberLazyListState(
        initialFirstVisibleItemIndex = sets.indexOfFirst { it.id == selected.id }.coerceAtLeast(0),
    )
    LaunchedEffect(selected.id, sets, density) {
        val index = sets.indexOfFirst { it.id == selected.id }
        if (index >= 0) {
            while (listState.layoutInfo.viewportSize.width == 0) withFrameNanos { }
            val cardWidth = with(density) { 190.dp.roundToPx() }
            val centerOffset = ((listState.layoutInfo.viewportSize.width - cardWidth) / 2).coerceAtLeast(0)
            if (carouselPositioned) {
                listState.animateScrollToItem(index, -centerOffset)
            } else {
                listState.scrollToItem(index, -centerOffset)
                carouselPositioned = true
            }
        }
    }
    NimDialog(
        title = "home sets",
        onDismissRequest = onClose,
        actions = {
            TextButton(onClick = onClose) { Text("Close") }
        },
        headerActions = {
            IconButton(onClick = {
                if (selected.isDefault) onWallpaper() else wallpaperMenuOpen = true
            }) {
                Icon(
                    painter = painterResource(R.drawable.ic_wallpaper),
                    contentDescription = "Choose wallpaper",
                    tint = if (!selected.isDefault && !selected.usesDefaultWallpaper) NimOrange else Color.White,
                )
            }
            IconButton(onClick = onManage) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = "Edit sets",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            IconButton(onClick = { creatingSet = true }) {
                Icon(
                    painter = painterResource(R.drawable.ic_add),
                    contentDescription = "New set",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        },
    ) {
        LazyRow(
            state = listState,
            modifier = Modifier.fillMaxWidth().height(310.dp),
            contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp, end = 24.dp),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            items(sets, key = AppSet::id) { set ->
                AppSetPreviewCard(
                    set = set,
                    apps = appsBySet[set.id].orEmpty(),
                    wallpaperFile = wallpapers.resolve(set),
                    selected = set.id == selected.id,
                    onClick = { onSelect(set) },
                    onDelete = if (set.isDefault) null else ({ setToDelete = set }),
                )
            }
        }
        Text(
            "Swipe through previews, then tap a card to switch.",
            modifier = Modifier.fillMaxWidth(),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontSize = 13.sp,
            textAlign = TextAlign.Center,
        )
    }
    if (creatingSet) {
        AppSetNameDialog(
            title = "new set",
            initialName = "",
            action = "Create",
            usedNames = sets.map(AppSet::name).toSet(),
            onDismiss = { creatingSet = false },
            onSave = {
                onCreateSet(it)
                creatingSet = false
            },
        )
    }
    if (wallpaperMenuOpen) {
        NimDialog(
            title = "${selected.name.lowercase()} / wallpaper",
            onDismissRequest = { wallpaperMenuOpen = false },
            actions = {
                TextButton(onClick = { wallpaperMenuOpen = false }) { Text("Close") }
            },
        ) {
            WallpaperMenuOption(
                label = "Use default wallpaper",
                selected = selected.usesDefaultWallpaper,
                onClick = {
                    onUseDefaultWallpaperChange(selected, true)
                    wallpaperMenuOpen = false
                },
            )
            WallpaperMenuOption(
                label = "Choose custom wallpaper",
                selected = !selected.usesDefaultWallpaper,
                onClick = {
                    wallpaperMenuOpen = false
                    onWallpaper()
                },
            )
        }
    }
    setToDelete?.let { set ->
        NimDialog(
            title = "delete set",
            onDismissRequest = { setToDelete = null },
            actions = {
                TextButton(onClick = { setToDelete = null }) { Text("Cancel") }
                TextButton(onClick = {
                    onDeleteSet(set)
                    setToDelete = null
                }) { Text("Delete") }
            },
        ) {
            Text("Delete ${set.name}? Its settings, app layout, and custom wallpaper will be removed.")
        }
    }
}

@Composable
private fun WallpaperMenuOption(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = if (selected) "\u2713" else "",
            modifier = Modifier.width(20.dp),
            color = if (selected) NimOrange else MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.Bold,
            textAlign = TextAlign.Center,
        )
        Text(label, fontSize = 16.sp)
    }
}

@Composable
private fun AppSetPreviewCard(
    set: AppSet,
    apps: List<AppEntry>,
    wallpaperFile: java.io.File?,
    selected: Boolean,
    onClick: () -> Unit,
    onDelete: (() -> Unit)?,
) {
    val context = LocalContext.current.applicationContext
    val wallpaperStore = remember(context) { RecentWallpapers(context) }
    val preview by produceState<android.graphics.Bitmap?>(null, wallpaperFile) {
        value = wallpaperFile?.let { file ->
            withContext(Dispatchers.IO) { runCatching { wallpaperStore.thumbnail(file) }.getOrNull() }
        }
    }
    Surface(
        modifier = Modifier
            .width(190.dp)
            .height(286.dp)
            .graphicsLayer {
                scaleX = if (selected) 1f else 0.93f
                scaleY = if (selected) 1f else 0.93f
                alpha = if (selected) 1f else 0.72f
            }
            .clickable(onClickLabel = "Switch to ${set.name}", onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
        ),
    ) {
        Box(Modifier.fillMaxSize()) {
            preview?.let { bitmap ->
                Image(
                    bitmap = bitmap.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier.fillMaxSize().clip(RoundedCornerShape(18.dp)),
                    contentScale = ContentScale.Crop,
                )
            }
            Box(Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.42f)))
            Column(
                modifier = Modifier.fillMaxSize().padding(18.dp),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    set.name.lowercase(),
                    color = Color.White,
                    fontFamily = FontFamily.Monospace,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Spacer(Modifier.height(20.dp))
                apps.take(6).forEach { app ->
                    Text(
                        app.displayName,
                        color = Color.White.copy(alpha = 0.92f),
                        fontSize = 15.sp,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(vertical = 3.dp),
                    )
                }
                if (apps.isEmpty()) {
                    Text("No shown apps", color = Color.White.copy(alpha = 0.7f), fontSize = 14.sp)
                }
                Spacer(Modifier.weight(1f))
                if (!set.isDefault && set.usesDefaultWallpaper) {
                    Text("default wallpaper", color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp)
                }
            }
            if (onDelete != null) {
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 10.dp, end = 12.dp)
                        .size(40.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .background(Color.Black.copy(alpha = 0.68f), CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.ic_delete),
                            contentDescription = "Delete ${set.name}",
                            modifier = Modifier.size(19.dp),
                            tint = Color.White,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AppSetNameDialog(
    title: String,
    initialName: String,
    action: String,
    usedNames: Set<String>,
    onDismiss: () -> Unit,
    onSave: (String) -> Unit,
) {
    var name by remember(initialName) { mutableStateOf(initialName) }
    val normalized = name.trim()
    val duplicate = usedNames.any { it.equals(normalized, ignoreCase = true) }
    NimDialog(
        title = title,
        onDismissRequest = onDismiss,
        actions = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
            TextButton(
                onClick = { onSave(normalized) },
                enabled = normalized.isNotBlank() && !duplicate,
            ) { Text(action) }
        },
    ) {
        OutlinedTextField(
            value = name,
            onValueChange = { name = it.take(30) },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("Set name") },
            singleLine = true,
            supportingText = if (duplicate) ({ Text("A set with this name already exists") }) else null,
        )
        if (initialName.isEmpty()) {
            Text(
                "The new set starts with a copy of your current app layout.",
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontSize = 13.sp,
            )
        }
    }
}

@Composable
private fun RenameAppDialog(
    app: AppEntry,
    onDismiss: () -> Unit,
    onSave: (String?) -> Unit,
) {
    var name by remember(app.key) { mutableStateOf(app.displayName) }
    NimDialog(
        title = "rename app",
        onDismissRequest = onDismiss,
        actions = {
            if (app.customName != null) {
                TextButton(onClick = { onSave(null) }) { Text("Reset") }
            }
            TextButton(onClick = onDismiss) { Text("Cancel") }
            TextButton(onClick = { onSave(name) }, enabled = name.isNotBlank()) { Text("Save") }
        },
    ) {
        if (app.customName != null) {
            OutlinedTextField(
                value = app.label,
                onValueChange = {},
                modifier = Modifier.fillMaxWidth(),
                enabled = false,
                label = { Text("Original app name") },
                singleLine = true,
            )
        }
        OutlinedTextField(
            value = name,
            onValueChange = { name = it },
            modifier = Modifier.fillMaxWidth(),
            label = { Text("App name") },
            singleLine = true,
        )
    }
}

@Composable
private fun AppSettingRow(
    app: AppEntry,
    shown: Boolean,
    onRename: () -> Unit,
    onVisibilityChange: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val rule = MaterialTheme.colorScheme.outlineVariant
    val iconTint = MaterialTheme.colorScheme.onSurfaceVariant
    Row(
        modifier = modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .drawBehind {
                drawLine(rule, Offset(0f, size.height - 0.5f), Offset(size.width, size.height - 0.5f))
            }
            .padding(end = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (shown) {
            Box(modifier = Modifier.size(width = 48.dp, height = 48.dp), contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.ic_drag_handle),
                    contentDescription = null,
                    tint = iconTint,
                )
            }
        }
        Row(
            modifier = Modifier
                .weight(1f)
                .clickable(onClickLabel = "Rename app", onClick = onRename)
                .padding(start = if (shown) 0.dp else 12.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(app.displayName, modifier = Modifier.weight(1f, fill = false), fontSize = 16.sp)
            if (app.customName != null) {
                Icon(
                    painter = painterResource(R.drawable.ic_edit),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                    tint = iconTint,
                )
            }
        }
        IconButton(onClick = onVisibilityChange) {
            Icon(
                painter = painterResource(if (shown) R.drawable.ic_visibility_off else R.drawable.ic_visibility),
                contentDescription = if (shown) "Hide ${app.displayName} from Home" else "Show ${app.displayName} on Home",
                tint = iconTint,
            )
        }
    }
}

