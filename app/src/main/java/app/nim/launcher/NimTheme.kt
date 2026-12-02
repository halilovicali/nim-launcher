package app.nim.launcher

import android.app.WallpaperManager
import android.os.Handler
import android.os.Looper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.compositeOver
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.withContext

internal enum class ThemePreference(val label: String) {
    System("System"),
    Light("Light"),
    Dark("Dark"),
}

internal val NimOrange = Color(0xFFFF5A36)

private val darkColors = darkColorScheme(
    primary = Color(0xFFE7E7E7),
    onPrimary = Color.Black,
    secondaryContainer = Color(0xFF333333),
    onSecondaryContainer = Color(0xFFF3F3F3),
    background = Color.Black,
    onBackground = Color(0xFFF3F3F3),
    surface = Color.Black,
    onSurface = Color(0xFFF3F3F3),
    surfaceVariant = Color(0xFF303030),
    onSurfaceVariant = Color(0xFFB8B8B8),
    outline = Color(0xFF757575),
    outlineVariant = Color(0xFF303030),
    surfaceContainer = Color(0xFF141414),
    surfaceContainerHigh = Color(0xFF252525),
)

private val lightColors = lightColorScheme(
    primary = Color(0xFF303030),
    onPrimary = Color.White,
    secondaryContainer = Color(0xFFDDDDDA),
    onSecondaryContainer = Color(0xFF242424),
    background = Color(0xFFFCFCFA),
    onBackground = Color(0xFF202020),
    surface = Color(0xFFFCFCFA),
    onSurface = Color(0xFF202020),
    surfaceVariant = Color(0xFFE9E9E6),
    onSurfaceVariant = Color(0xFF565654),
    outline = Color(0xFF777774),
    outlineVariant = Color(0xFFD2D2CF),
    surfaceContainer = Color(0xFFF1F1EE),
    surfaceContainerHigh = Color(0xFFE9E9E6),
)

@Composable
internal fun NimTheme(preference: ThemePreference, content: @Composable (isDark: Boolean) -> Unit) {
    val dark = when (preference) {
        ThemePreference.System -> isSystemInDarkTheme()
        ThemePreference.Light -> false
        ThemePreference.Dark -> true
    }
    MaterialTheme(colorScheme = if (dark) darkColors else lightColors) {
        content(dark)
    }
}

@Composable
internal fun wallpaperTextColor(dimLevel: Int): Color {
    val context = LocalContext.current.applicationContext
    val wallpaperColor by produceState<Color?>(null, context) {
        val manager = WallpaperManager.getInstance(context)
        var receivedUpdate = false
        val listener = WallpaperManager.OnColorsChangedListener { colors, which ->
            if ((which and WallpaperManager.FLAG_SYSTEM) != 0) {
                receivedUpdate = true
                value = colors?.primaryColor?.toArgb()?.let(::Color)
            }
        }
        manager.addOnColorsChangedListener(listener, Handler(Looper.getMainLooper()))
        try {
            val initial = withContext(Dispatchers.IO) {
                runCatching { manager.getWallpaperColors(WallpaperManager.FLAG_SYSTEM) }.getOrNull()
            }
            if (!receivedUpdate) value = initial?.primaryColor?.toArgb()?.let(::Color)
            awaitCancellation()
        } finally {
            manager.removeOnColorsChangedListener(listener)
        }
    }
    val base = wallpaperColor ?: Color.Black
    val dimmed = Color.Black.copy(alpha = dimLevel / 10f).compositeOver(base)
    return if (dimmed.luminance() > 0.179f) Color.Black else Color.White
}
