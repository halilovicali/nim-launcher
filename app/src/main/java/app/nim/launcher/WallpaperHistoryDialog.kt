package app.nim.launcher

import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.Alignment
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
internal fun WallpaperHistoryDialog(
    setName: String,
    onWallpaperApplied: suspend (File) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current.applicationContext
    val store = remember(context) { RecentWallpapers(context) }
    val displayScale = remember(context) { systemWallpaperScale(context.resources) }
    val scope = rememberCoroutineScope()
    var photos by remember { mutableStateOf<List<File>?>(null) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var pendingPhoto by rememberSaveable { mutableStateOf<Uri?>(null) }

    LaunchedEffect(store) {
        photos = withContext(Dispatchers.IO) { store.list() }
    }

    fun update(failure: String, closeAfter: Boolean, action: () -> File?) {
        if (busy) return
        busy = true
        error = null
        scope.launch {
            try {
                val applied = withContext(Dispatchers.IO) { action() }
                if (applied != null) onWallpaperApplied(applied)
                photos = withContext(Dispatchers.IO) { store.list() }
                if (closeAfter) onClose()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                error = failure
            } finally {
                busy = false
            }
        }
    }

    val picker = rememberLauncherForActivityResult(PickVisualMedia()) { uri ->
        if (uri != null) {
            error = null
            pendingPhoto = uri
        }
    }
    pendingPhoto?.let { uri ->
        val configuration = LocalConfiguration.current
        val root = LocalView.current.rootView
        val aspect = if (root.width > 0 && root.height > 0) {
            root.width.toFloat() / root.height
        } else {
            configuration.screenWidthDp.toFloat() / configuration.screenHeightDp.coerceAtLeast(1)
        }
        WallpaperCropDialog(
            store = store,
            uri = uri,
            aspect = aspect.coerceAtLeast(0.1f),
            displayScale = displayScale,
            busy = busy,
            error = error,
            onCancel = {
                pendingPhoto = null
                error = null
            },
            onApply = { bitmap, crop ->
                update("Couldn’t set that photo as wallpaper.", closeAfter = true) {
                    store.addAndApply(bitmap, crop)
                }
            },
        )
        return
    }

    NimDialog(
        title = "$setName / choose wallpaper",
        onDismissRequest = { if (!busy) onClose() },
        actions = {
            TextButton(onClick = onClose, enabled = !busy) { Text("Close") }
            TextButton(
                enabled = !busy && photos != null,
                onClick = { picker.launch(PickVisualMediaRequest(PickVisualMedia.ImageOnly)) },
            ) { Text("Add wallpaper") }
        },
    ) {
        val recent = photos
        when {
            recent == null -> Text("Loading wallpapers…")
            recent.isEmpty() -> Text("Photos you set through nim will appear here.")
            else -> LazyVerticalGrid(
                columns = GridCells.Fixed(3),
                modifier = Modifier.weight(1f, fill = false).fillMaxWidth().heightIn(max = 360.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                itemsIndexed(recent, key = { _, photo -> photo.name }) { index, photo ->
                    WallpaperThumbnail(
                        store = store,
                        photo = photo,
                        enabled = !busy,
                        position = index + 1,
                        onClick = {
                            update("Couldn’t set this wallpaper.", closeAfter = true) {
                                store.apply(photo)
                                photo
                            }
                        },
                        onRemove = {
                            update("Couldn’t remove this wallpaper.", closeAfter = false) {
                                store.remove(photo)
                                null
                            }
                        },
                    )
                }
            }
        }
        if (busy) Text("Updating wallpapers…")
        error?.let { Text(it, color = MaterialTheme.colorScheme.error) }
    }
}

@Composable
private fun WallpaperThumbnail(
    store: RecentWallpapers,
    photo: File,
    enabled: Boolean,
    position: Int,
    onClick: () -> Unit,
    onRemove: () -> Unit,
) {
    val preview by produceState<Bitmap?>(null, photo) {
        value = withContext(Dispatchers.IO) { runCatching { store.thumbnail(photo) }.getOrNull() }
    }
    Box(
        modifier = Modifier.fillMaxWidth().aspectRatio(0.7f)
            .clip(RoundedCornerShape(10.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant)
            .clickable(enabled = enabled, onClickLabel = "Use wallpaper $position", onClick = onClick),
    ) {
        preview?.let {
            Image(
                bitmap = it.asImageBitmap(),
                contentDescription = null,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop,
            )
        }
        IconButton(
            onClick = onRemove,
            enabled = enabled,
            modifier = Modifier.align(Alignment.TopEnd).padding(8.dp).size(40.dp)
                .background(Color.Black.copy(alpha = 0.7f), CircleShape),
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_delete),
                contentDescription = "Remove wallpaper $position",
                tint = Color.White,
            )
        }
    }
}
