package app.nim.launcher

import android.app.WallpaperManager
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.graphics.Rect
import android.net.Uri
import java.io.File
import java.io.IOException
import kotlin.math.roundToInt

internal class RecentWallpapers(private val context: Context) {
    private val directory = File(context.filesDir, "recent_wallpapers")

    fun list(): List<File> = directory.listFiles { file -> file.extension == "jpg" }
        ?.sortedByDescending(File::lastModified)
        .orEmpty()

    fun loadPhoto(uri: Uri): Bitmap = decode(ImageDecoder.createSource(context.contentResolver, uri), 3200)

    fun addAndApply(source: Bitmap, crop: Rect): File {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot store wallpaper")
        val temporary = File.createTempFile("wallpaper_", ".tmp", directory)
        val photo = File(directory, "${temporary.nameWithoutExtension}.jpg")
        var applied = false
        try {
            val bitmap = Bitmap.createBitmap(source, crop.left, crop.top, crop.width(), crop.height())
            try {
                temporary.outputStream().use { output ->
                    if (!bitmap.compress(Bitmap.CompressFormat.JPEG, 94, output)) {
                        throw IOException("Cannot save wallpaper")
                    }
                }
            } finally {
                if (bitmap !== source) bitmap.recycle()
            }
            if (!temporary.renameTo(photo)) throw IOException("Cannot save wallpaper")
            apply(photo)
            applied = true
            list().drop(12).forEach { it.delete() }
            return photo
        } finally {
            temporary.delete()
            if (!applied) photo.delete()
        }
    }

    fun apply(photo: File) {
        val manager = WallpaperManager.getInstance(context)
        check(manager.isWallpaperSupported && manager.isSetWallpaperAllowed)
        val dimensions = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeFile(photo.path, dimensions)
        if (dimensions.outWidth <= 0 || dimensions.outHeight <= 0) throw IOException("Cannot read wallpaper")
        val bounds = Rect(0, 0, dimensions.outWidth, dimensions.outHeight)
        val destinations = WallpaperManager.FLAG_SYSTEM or WallpaperManager.FLAG_LOCK
        photo.inputStream().use { input ->
            if (manager.setStream(input, bounds, false, destinations) == 0) {
                throw IOException("Cannot set wallpaper")
            }
        }
        photo.setLastModified(System.currentTimeMillis())
    }

    fun remove(photo: File) {
        if (!photo.delete() && photo.exists()) throw IOException("Cannot remove wallpaper")
    }

    fun thumbnail(photo: File): Bitmap = decode(ImageDecoder.createSource(photo), 400)

    fun preview(photo: File): Bitmap = decode(ImageDecoder.createSource(photo), 2400)

    private fun decode(source: ImageDecoder.Source, maxSide: Int): Bitmap =
        ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            val size = info.size
            val largestSide = maxOf(size.width, size.height)
            if (largestSide > maxSide) {
                val scale = maxSide.toFloat() / largestSide
                decoder.setTargetSize(
                    (size.width * scale).roundToInt().coerceAtLeast(1),
                    (size.height * scale).roundToInt().coerceAtLeast(1),
                )
            }
        }
}
