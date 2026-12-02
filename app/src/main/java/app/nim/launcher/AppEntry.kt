package app.nim.launcher

import android.content.ComponentName

data class AppEntry(
    val label: String,
    val packageName: String,
    val componentName: ComponentName,
    val customName: String? = null,
) {
    val key: String = componentName.flattenToString()
    val displayName: String get() = customName ?: label
}
