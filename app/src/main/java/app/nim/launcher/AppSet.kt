package app.nim.launcher

internal const val DEFAULT_APP_SET_ID = "default"

internal data class AppSet(
    val id: String,
    val name: String,
    val usesDefaultWallpaper: Boolean,
) {
    val isDefault: Boolean get() = id == DEFAULT_APP_SET_ID
}
