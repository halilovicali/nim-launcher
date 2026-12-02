package app.nim.launcher

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.graphics.drawable.ColorDrawable
import android.graphics.Typeface
import android.os.Bundle
import android.net.Uri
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
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.scrollBy
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.platform.ViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.zIndex
import androidx.core.view.WindowCompat
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import kotlin.math.abs
import kotlin.math.roundToInt

class MainActivity : ComponentActivity() {
    private lateinit var preferences: NimPreferences
    private var apps by mutableStateOf<List<AppEntry>>(emptyList())
    private var holdsHomeRole by mutableStateOf(false)
    private var isForeground by mutableStateOf(false)
    private var weatherLocationGranted by mutableStateOf(false)
    private var themePreference by mutableStateOf(ThemePreference.System)
    private var flashlight: FlashlightToggle? = null

    private val roleRequest = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult(),
    ) {
        updateHomeRoleState()
    }
    private val weatherLocationRequest = registerForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        weatherLocationGranted = granted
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
                    weatherLocationGranted = weatherLocationGranted,
                    onRequestWeatherLocation = ::requestWeatherLocation,
                    onRequestHomeRole = ::requestHomeRole,
                    onWindowAppearanceChange = ::setWindowAppearance,
                    onRenameApp = ::renameApp,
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
        weatherLocationGranted = hasWeatherLocationPermission(this)
        apps = AppCatalog.load(this).map { it.copy(customName = preferences.customName(it.key)) }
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

    private fun renameApp(app: AppEntry, customName: String?) {
        val name = customName?.trim()?.takeIf { it.isNotEmpty() && it != app.label }
        preferences.setCustomName(app.key, name)
        apps = apps.map { if (it.key == app.key) it.copy(customName = name) else it }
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

    private fun requestWeatherLocation() {
        if (hasWeatherLocationPermission(this)) {
            weatherLocationGranted = true
        } else if (preferences.weatherLocationAsked && !shouldShowRequestPermissionRationale(weatherLocationPermission)) {
            startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))
        } else {
            preferences.weatherLocationAsked = true
            weatherLocationRequest.launch(weatherLocationPermission)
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
    weatherLocationGranted: Boolean,
    onRequestWeatherLocation: () -> Unit,
    onRequestHomeRole: () -> Unit,
    onWindowAppearanceChange: (Boolean, Color, Boolean) -> Unit,
    onRenameApp: (AppEntry, String?) -> Unit,
    onToggleFlashlight: () -> Unit,
) {
    val context = LocalContext.current
    val systemViewConfiguration = LocalViewConfiguration.current
    val wallpaperViewConfiguration = remember(systemViewConfiguration) {
        object : ViewConfiguration by systemViewConfiguration {
            override val longPressTimeoutMillis: Long
                get() = maxOf(800L, systemViewConfiguration.longPressTimeoutMillis)
        }
    }
    var screen by rememberSaveable { mutableStateOf(NimScreen.Home) }
    var searchOpen by remember { mutableStateOf(false) }
    var wallpapersOpen by rememberSaveable { mutableStateOf(false) }
    val legacyFavorites = remember { preferences.favoriteKeys() }
    var savedHomeOrder by remember { mutableStateOf(preferences.homeAppOrder()) }
    val appsByKey = remember(apps) { apps.associateBy(AppEntry::key) }
    val homeOrder = remember(apps, savedHomeOrder) {
        savedHomeOrder ?: apps.map(AppEntry::key).filter { it in legacyFavorites } +
            legacyFavorites.filterNot { it in appsByKey }
    }
    val shownApps = remember(homeOrder, appsByKey) { homeOrder.mapNotNull(appsByKey::get) }

    fun saveHomeOrder(order: List<String>) {
        savedHomeOrder = order
        preferences.setHomeAppOrder(order)
    }
    var swipeKeys by remember { mutableStateOf(HomeSwipe.entries.associateWith(preferences::swipeTargetKey)) }
    val swipeTargets = remember(apps, swipeKeys) {
        swipeKeys.mapNotNull { (swipe, key) ->
            val target = when (key) {
                SwipeTarget.Flashlight.key -> SwipeTarget.Flashlight
                null -> null
                else -> apps.firstOrNull { it.key == key }?.let { SwipeTarget.App(it) }
            }
            target?.let { swipe to it }
        }.toMap()
    }
    var weatherEnabled by remember { mutableStateOf(preferences.weatherEnabled) }
    var wallpaperDimLevel by remember { mutableStateOf(preferences.wallpaperDimLevel) }
    var clockOptions by remember { mutableStateOf(preferences.clockOptions) }
    var homeAppSpacing by remember { mutableStateOf(preferences.homeAppSpacing) }
    var homeAppMonospace by remember { mutableStateOf(preferences.homeAppMonospace) }
    var weatherCity by remember { mutableStateOf(preferences.weatherCity) }
    var weatherUsesLocation by remember { mutableStateOf(preferences.weatherUsesLocation) }
    val weatherSource = when {
        !weatherEnabled -> null
        weatherUsesLocation -> WeatherSource.CurrentLocation
        weatherCity.isNotBlank() -> WeatherSource.City(weatherCity.trim())
        else -> null
    }

    val showWallpaper = screen == NimScreen.Home && !searchOpen
    val windowBackground = if (showWallpaper) Color.Transparent else MaterialTheme.colorScheme.background
    val homeTextColor = wallpaperTextColor(wallpaperDimLevel)
    val darkSystemIcons = if (showWallpaper) homeTextColor == Color.Black else !isDark
    LaunchedEffect(showWallpaper, windowBackground, darkSystemIcons) {
        onWindowAppearanceChange(showWallpaper, windowBackground, darkSystemIcons)
    }

    val weatherState = rememberWeather(preferences, weatherSource, showWallpaper && isForeground, weatherLocationGranted)

    BackHandler {
        when {
            searchOpen -> searchOpen = false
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
                apps = apps,
                onClose = { searchOpen = false },
                onLaunch = {
                    searchOpen = false
                    AppCatalog.launch(context, it)
                },
            )

            screen == NimScreen.Settings -> SettingsScreen(
                apps = apps,
                themePreference = themePreference,
                onThemeChange = onThemeChange,
                clockOptions = clockOptions,
                onClockOptionsChange = { options ->
                    clockOptions = options
                    preferences.clockOptions = options
                },
                homeAppMonospace = homeAppMonospace,
                onHomeAppMonospaceChange = { enabled ->
                    homeAppMonospace = enabled
                    preferences.homeAppMonospace = enabled
                },
                homeAppSpacing = homeAppSpacing,
                onHomeAppSpacingChange = { spacing ->
                    if (homeAppSpacing != spacing) {
                        homeAppSpacing = spacing
                        preferences.homeAppSpacing = spacing
                    }
                },
                wallpaperDimLevel = wallpaperDimLevel,
                onWallpaperDimLevelChange = { level ->
                    if (wallpaperDimLevel != level) {
                        wallpaperDimLevel = level
                        preferences.wallpaperDimLevel = level
                    }
                },
                onRenameApp = onRenameApp,
                shownApps = shownApps,
                swipeTargets = swipeTargets,
                onSwipeTargetChange = { swipe, target ->
                    swipeKeys = swipeKeys + (swipe to target?.key)
                    preferences.setSwipeTarget(swipe, target)
                },
                weatherEnabled = weatherEnabled,
                weatherCity = weatherCity,
                weatherUsesLocation = weatherUsesLocation,
                weatherLocationGranted = weatherLocationGranted,
                onRequestWeatherLocation = onRequestWeatherLocation,
                onWeatherUsesLocationChange = { useLocation ->
                    weatherUsesLocation = useLocation
                    preferences.weatherUsesLocation = useLocation
                    if (useLocation && !weatherLocationGranted) onRequestWeatherLocation()
                },
                holdsHomeRole = holdsHomeRole,
                onBack = { screen = NimScreen.Home },
                onWeatherEnabledChange = { enabled ->
                    weatherEnabled = enabled
                    preferences.weatherEnabled = enabled
                },
                onWeatherCityChange = { city ->
                    weatherCity = city
                    preferences.weatherCity = city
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
                    LocalViewConfiguration provides wallpaperViewConfiguration,
                    LocalTextStyle provides LocalTextStyle.current.copy(
                        color = homeTextColor,
                        shadow = Shadow(
                            color = if (homeTextColor == Color.Black) Color.White else Color.Black,
                            blurRadius = 6f,
                        ),
                    ),
                ) {
                    HomeScreen(
                        favoriteApps = shownApps,
                        useMonospace = homeAppMonospace,
                        homeAppSpacing = homeAppSpacing,
                        wallpaperDimLevel = wallpaperDimLevel,
                        clockOptions = clockOptions,
                        clockViewConfiguration = systemViewConfiguration,
                        swipeTargets = swipeTargets,
                        weatherEnabled = weatherEnabled,
                        weatherState = weatherState,
                        showWeatherHint = weatherEnabled && !weatherUsesLocation && weatherCity.isBlank(),
                        onOpenSettings = { screen = NimScreen.Settings },
                        onOpenWallpapers = { wallpapersOpen = true },
                        onOpenSearch = { searchOpen = true },
                        onLaunch = { AppCatalog.launch(context, it) },
                        onSwipeTarget = { target ->
                            when (target) {
                                is SwipeTarget.App -> AppCatalog.launch(context, target.entry)
                                SwipeTarget.Flashlight -> onToggleFlashlight()
                            }
                        },
                    )
                }
                if (wallpapersOpen) {
                    WallpaperHistoryDialog(onClose = { wallpapersOpen = false })
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun HomeScreen(
    favoriteApps: List<AppEntry>,
    useMonospace: Boolean,
    homeAppSpacing: Int,
    wallpaperDimLevel: Int,
    clockOptions: ClockOptions,
    clockViewConfiguration: ViewConfiguration,
    swipeTargets: Map<HomeSwipe, SwipeTarget>,
    weatherEnabled: Boolean,
    weatherState: WeatherState,
    showWeatherHint: Boolean,
    onOpenSettings: () -> Unit,
    onOpenWallpapers: () -> Unit,
    onOpenSearch: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
    onSwipeTarget: (SwipeTarget) -> Unit,
) {
    val widgetFont = if (useMonospace) FontFamily.Monospace else null
    val appFont = widgetFont ?: condensedSansFont
    val openSearch by rememberUpdatedState(onOpenSearch)
    val openWallpapers by rememberUpdatedState(onOpenWallpapers)
    val performSwipeTarget by rememberUpdatedState(onSwipeTarget)
    val hasFavorites = favoriteApps.isNotEmpty()
    var homeOrigin by remember { mutableStateOf(Offset.Zero) }
    var appListBounds by remember { mutableStateOf(Rect.Zero) }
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
                            val opensSearch = !horizontal && distance < 0
                            val target = when {
                                horizontal && distance > 0 -> swipeTargets[HomeSwipe.Left]
                                horizontal -> swipeTargets[HomeSwipe.Right]
                                distance > 0 -> swipeTargets[HomeSwipe.Top]
                                else -> null
                            }
                            if (!opensSearch && target == null) break
                            if (abs(distance) < swipeDistance) continue
                            action = if (target != null) ({ performSwipeTarget(target) }) else ({ openSearch() })
                        }
                        change.consume()
                    }
                }
            }
            .pointerInput(Unit) {
                detectTapGestures(onLongPress = { openWallpapers() })
            }
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(horizontal = 28.dp, vertical = 20.dp),
    ) {
        val clock: @Composable () -> Unit = {
            CompositionLocalProvider(LocalViewConfiguration provides clockViewConfiguration) {
                Clock(
                    fontFamily = widgetFont,
                    use24HourTime = clockOptions.use24HourTime,
                    onLongPress = onOpenSettings,
                    modifier = Modifier.align(clockOptions.position.alignment),
                )
            }
        }
        if (!clockOptions.position.atBottom) {
            clock()
        }
        if (weatherEnabled) {
            if (!clockOptions.position.atBottom) Spacer(Modifier.height(8.dp))
            WeatherLine(state = weatherState, showCityHint = showWeatherHint, fontFamily = widgetFont)
            Spacer(Modifier.height(38.dp))
        } else if (!clockOptions.position.atBottom) {
            Spacer(Modifier.height(14.dp))
        }

        if (favoriteApps.isEmpty()) {
            Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                Text(
                    text = "Long-press the time to choose apps",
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
                        Text(
                            text = app.displayName,
                            fontFamily = appFont,
                            modifier = Modifier
                                .fillMaxWidth()
                                .combinedClickable(
                                    onClick = { onLaunch(app) },
                                    onLongClickLabel = "Recent wallpapers",
                                    onLongClick = onOpenWallpapers,
                                )
                                .padding(vertical = 13.dp),
                            fontSize = 22.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }

        if (clockOptions.position.atBottom) {
            clock()
            Spacer(Modifier.height(8.dp))
        }
        Text(
            text = "swipe up to search",
            fontSize = 12.sp,
            modifier = Modifier.align(Alignment.CenterHorizontally),
        )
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

private const val homeGestureHeightFraction = 0.9f

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Clock(
    fontFamily: FontFamily?,
    use24HourTime: Boolean,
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
    Text(
        text = time,
        fontFamily = fontFamily,
        modifier = modifier.combinedClickable(onClick = {}, onLongClick = onLongPress),
        fontSize = 68.sp,
        fontWeight = FontWeight.Light,
        letterSpacing = (-2).sp,
        maxLines = 1,
    )
}

@Composable
private fun WeatherLine(state: WeatherState, showCityHint: Boolean, fontFamily: FontFamily?) {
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
        Text(
            text = text,
            fontFamily = fontFamily,
            fontSize = 14.sp,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun SearchOverlay(
    apps: List<AppEntry>,
    onClose: () -> Unit,
    onLaunch: (AppEntry) -> Unit,
) {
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
                placeholder = { Text("Search apps") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { launchFirst() }),
            )
            TextButton(onClick = closeSearch) { Text("close") }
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
                    fontSize = 22.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun SettingsScreen(
    apps: List<AppEntry>,
    themePreference: ThemePreference,
    onThemeChange: (ThemePreference) -> Unit,
    clockOptions: ClockOptions,
    onClockOptionsChange: (ClockOptions) -> Unit,
    homeAppMonospace: Boolean,
    onHomeAppMonospaceChange: (Boolean) -> Unit,
    homeAppSpacing: Int,
    onHomeAppSpacingChange: (Int) -> Unit,
    wallpaperDimLevel: Int,
    onWallpaperDimLevelChange: (Int) -> Unit,
    onRenameApp: (AppEntry, String?) -> Unit,
    shownApps: List<AppEntry>,
    swipeTargets: Map<HomeSwipe, SwipeTarget>,
    onSwipeTargetChange: (HomeSwipe, SwipeTarget?) -> Unit,
    weatherEnabled: Boolean,
    weatherCity: String,
    weatherUsesLocation: Boolean,
    weatherLocationGranted: Boolean,
    onRequestWeatherLocation: () -> Unit,
    onWeatherUsesLocationChange: (Boolean) -> Unit,
    holdsHomeRole: Boolean,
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
    var swipeToEdit by remember { mutableStateOf<HomeSwipe?>(null) }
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
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
                .windowInsetsPadding(WindowInsets.safeDrawing)
                .padding(horizontal = 20.dp)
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
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 12.dp, bottom = 24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "settings",
                        modifier = Modifier.weight(1f),
                        fontFamily = FontFamily.Monospace,
                        fontSize = 28.sp,
                    )
                    TextButton(onClick = onBack) { Text("back", fontFamily = condensedSansFont) }
                }
            }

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
                SettingsSection("clock") {
                    Text("Position", fontSize = 16.sp)
                    Column(modifier = Modifier.fillMaxWidth().selectableGroup()) {
                        ClockPosition.entries.chunked(3).forEach { positions ->
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                positions.forEach { position ->
                                    FilterChip(
                                        selected = clockOptions.position == position,
                                        onClick = { onClockOptionsChange(clockOptions.copy(position = position)) },
                                        modifier = Modifier.weight(1f),
                                        label = {
                                            Text(
                                                text = position.label,
                                                modifier = Modifier.fillMaxWidth(),
                                                fontFamily = condensedSansFont,
                                                textAlign = TextAlign.Center,
                                            )
                                        },
                                    )
                                }
                            }
                        }
                    }
                    HorizontalDivider(modifier = Modifier.padding(vertical = 8.dp))
                    Text("Time format", fontSize = 16.sp)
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
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text("Use current location", modifier = Modifier.weight(1f), fontSize = 16.sp)
                        Switch(
                            checked = weatherUsesLocation,
                            enabled = weatherEnabled,
                            onCheckedChange = onWeatherUsesLocationChange,
                            modifier = Modifier.semantics { contentDescription = "Use current location" },
                        )
                    }
                    if (!weatherUsesLocation) {
                        OutlinedTextField(
                            value = weatherCity,
                            onValueChange = onWeatherCityChange,
                            modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
                            enabled = weatherEnabled,
                            label = { Text("City", fontFamily = condensedSansFont) },
                            textStyle = LocalTextStyle.current,
                            singleLine = true,
                        )
                    } else if (weatherEnabled && !weatherLocationGranted) {
                        TextButton(onClick = onRequestWeatherLocation) { Text("Allow approximate location") }
                    }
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
                SettingsSection("home app list") {
                    Text("Spacing between apps", fontSize = 16.sp)
                    Slider(
                        value = homeAppSpacing.toFloat(),
                        onValueChange = { onHomeAppSpacingChange(it.roundToInt()) },
                        valueRange = 0f..24f,
                        steps = 11,
                        modifier = Modifier.fillMaxWidth()
                            .semantics {
                                contentDescription = "Spacing between apps"
                                stateDescription = "Level ${homeAppSpacing / 2 + 1} of 13"
                            },
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text("Compact", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                        Text("Spacious", color = MaterialTheme.colorScheme.onSurfaceVariant, fontSize = 14.sp)
                    }
                    HorizontalDivider()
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
                AppGroupHeading("shown")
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
                AppGroupHeading("not shown")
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

    }
}

private val condensedSansFont = FontFamily(Typeface.create("sans-serif-condensed", Typeface.NORMAL))

@Composable
private fun AppGroupHeading(title: String) {
    Text(
        text = title,
        modifier = Modifier.fillMaxWidth()
            .background(MaterialTheme.colorScheme.surfaceContainerHigh, RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp))
            .padding(horizontal = 12.dp, vertical = 10.dp)
            .semantics { heading() },
        fontFamily = FontFamily.Monospace,
        fontSize = 14.sp,
    )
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
    var showActions by remember(swipe) { mutableStateOf(selectedTarget is SwipeTarget.Flashlight) }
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
                    val flashlight = SwipeTarget.Flashlight
                    GestureTargetRow(flashlight.label, selectedTarget == flashlight) { onSelect(flashlight) }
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

