package app.nim.launcher

internal enum class HomeSwipe(val preferenceKey: String, val label: String) {
    Left("left", "Swipe right"),
    Right("right", "Swipe left"),
    Top("top", "Swipe down"),
}

internal sealed interface SwipeTarget {
    val key: String
    val label: String

    data class App(val entry: AppEntry) : SwipeTarget {
        override val key get() = entry.key
        override val label get() = entry.displayName
    }

    data object Flashlight : SwipeTarget {
        override val key = "action:flashlight"
        override val label = "Toggle flashlight"
    }
}
