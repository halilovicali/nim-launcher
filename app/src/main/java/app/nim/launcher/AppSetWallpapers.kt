package app.nim.launcher

import android.content.Context
import java.io.File
import java.io.IOException

internal class AppSetWallpapers(context: Context) {
    private val directory = File(context.filesDir, "app_set_wallpapers")

    fun save(setId: String, source: File): File {
        if (!directory.isDirectory && !directory.mkdirs()) throw IOException("Cannot store set wallpaper")
        val destination = file(setId)
        val temporary = File.createTempFile("set_", ".tmp", directory)
        try {
            source.inputStream().use { input -> temporary.outputStream().use(input::copyTo) }
            if (destination.exists() && !destination.delete()) throw IOException("Cannot replace set wallpaper")
            if (!temporary.renameTo(destination)) throw IOException("Cannot store set wallpaper")
            return destination
        } finally {
            temporary.delete()
        }
    }

    fun resolve(set: AppSet): File? {
        val owner = if (!set.isDefault && set.usesDefaultWallpaper) DEFAULT_APP_SET_ID else set.id
        return file(owner).takeIf(File::isFile)
    }

    fun delete(setId: String) {
        file(setId).delete()
    }

    private fun file(setId: String): File = File(directory, "$setId.jpg")
}
