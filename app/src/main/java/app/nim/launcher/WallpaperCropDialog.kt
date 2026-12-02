package app.nim.launcher

import android.graphics.Bitmap
import android.graphics.Rect
import android.net.Uri
import android.content.res.Resources
import android.os.Build
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
internal fun WallpaperCropDialog(
    store: RecentWallpapers,
    uri: Uri,
    aspect: Float,
    displayScale: Float,
    busy: Boolean,
    error: String?,
    onCancel: () -> Unit,
    onApply: (Bitmap, Rect) -> Unit,
) {
    val photoResult by produceState<Result<Bitmap>?>(null, uri) {
        value = withContext(Dispatchers.IO) { runCatching { store.loadPhoto(uri) } }
    }
    val photo = photoResult?.getOrNull()
    var frame by remember(photo) {
        mutableStateOf(CropFrame(center = Offset((photo?.width ?: 0) / 2f, (photo?.height ?: 0) / 2f)))
    }

    NimDialog(
        title = "adjust wallpaper",
        onDismissRequest = { if (!busy) onCancel() },
        modifier = Modifier.fillMaxHeight(0.9f),
        actions = {
            TextButton(onClick = onCancel, enabled = !busy) { Text("Cancel") }
            TextButton(
                enabled = photo != null && !busy,
                onClick = {
                    if (photo != null) onApply(photo, frame.bounds(IntSize(photo.width, photo.height), aspect))
                },
            ) { Text(if (busy) "Applying…" else "Apply") }
        },
    ) {
        if (photo != null) {
            Text("Drag to move. Pinch or use the slider to zoom.")
        }
        Box(modifier = Modifier.weight(1f).fillMaxWidth(), contentAlignment = Alignment.Center) {
            if (photo == null) {
                Text(if (photoResult == null) "Loading photo…" else "Couldn’t open this photo.")
            } else {
                val image = remember(photo) { photo.asImageBitmap() }
                val imageSize = remember(photo) { IntSize(photo.width, photo.height) }
                Canvas(
                    modifier = Modifier.aspectRatio(aspect, matchHeightConstraintsFirst = true)
                        .clip(RoundedCornerShape(8.dp))
                        .pointerInput(photo, aspect, displayScale, busy) {
                            if (!busy) {
                                detectTransformGestures { centroid, pan, zoom, _ ->
                                    frame = frame.transform(imageSize, aspect, size, centroid, pan, zoom, displayScale)
                                }
                            }
                        },
                ) {
                    val crop = frame.bounds(imageSize, aspect).visibleAtScale(displayScale)
                    drawImage(
                        image = image,
                        srcOffset = IntOffset(crop.left, crop.top),
                        srcSize = IntSize(crop.width(), crop.height()),
                        dstSize = IntSize(size.width.roundToInt(), size.height.roundToInt()),
                        filterQuality = FilterQuality.Medium,
                    )
                }
            }
        }
        if (photo != null) {
            Slider(
                value = frame.zoom,
                onValueChange = { frame = frame.copy(zoom = it) },
                valueRange = 1f..5f,
                enabled = !busy,
                modifier = Modifier.semantics { contentDescription = "Zoom wallpaper" },
            )
        }
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

private data class CropFrame(val center: Offset, val zoom: Float = 1f) {
    private fun cropSize(image: IntSize, aspect: Float): IntSize {
        val width = minOf(image.width.toFloat(), image.height * aspect) / zoom
        return IntSize(
            width.roundToInt().coerceIn(1, image.width),
            (width / aspect).roundToInt().coerceIn(1, image.height),
        )
    }

    fun bounds(image: IntSize, aspect: Float): Rect {
        val crop = cropSize(image, aspect)
        val left = (center.x - crop.width / 2f).roundToInt().coerceIn(0, image.width - crop.width)
        val top = (center.y - crop.height / 2f).roundToInt().coerceIn(0, image.height - crop.height)
        return Rect(left, top, left + crop.width, top + crop.height)
    }

    fun transform(
        image: IntSize,
        aspect: Float,
        viewport: IntSize,
        centroid: Offset,
        pan: Offset,
        zoomFactor: Float,
        displayScale: Float,
    ): CropFrame {
        val old = bounds(image, aspect)
        val next = copy(zoom = (zoom * zoomFactor).coerceIn(1f, 5f))
        val crop = next.cropSize(image, aspect)
        val x = old.exactCenterX() + (centroid.x / viewport.width - 0.5f) * old.width() / displayScale -
            ((centroid.x + pan.x) / viewport.width - 0.5f) * crop.width / displayScale
        val y = old.exactCenterY() + (centroid.y / viewport.height - 0.5f) * old.height() / displayScale -
            ((centroid.y + pan.y) / viewport.height - 0.5f) * crop.height / displayScale
        return next.copy(
            center = Offset(
                x.coerceIn(crop.width / 2f, image.width - crop.width / 2f),
                y.coerceIn(crop.height / 2f, image.height - crop.height / 2f),
            ),
        )
    }
}

private fun Rect.visibleAtScale(scale: Float): Rect {
    val visibleWidth = (width() / scale).roundToInt().coerceIn(1, width())
    val visibleHeight = (height() / scale).roundToInt().coerceIn(1, height())
    val x = left + (width() - visibleWidth) / 2
    val y = top + (height() - visibleHeight) / 2
    return Rect(x, y, x + visibleWidth, y + visibleHeight)
}

internal fun systemWallpaperScale(resources: Resources): Float {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.R) return 1f
    // Android's wallpaper picker reads this same device-overlay resource.
    val scale = runCatching {
        val id = Resources.getSystem().getIdentifier("config_wallpaperMaxScale", "dimen", "android")
        resources.getFloat(id)
    }.getOrNull()
    return scale?.takeIf { it.isFinite() && it >= 1f } ?: 1.1f
}
