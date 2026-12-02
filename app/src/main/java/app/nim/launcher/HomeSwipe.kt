package app.nim.launcher

import android.provider.AlarmClock
import android.provider.Settings

internal enum class HomeSwipe(val preferenceKey: String, val label: String) {
    Left("left", "Swipe right"),
    Right("right", "Swipe left"),
    Top("top", "Swipe down"),
    Bottom("bottom", "Swipe up"),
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

    data object OpenSearch : SwipeTarget {
        override val key = "action:open_search"
        override val label = "Open search"
    }

    sealed interface SystemAction : SwipeTarget {
        val intentAction: String
    }

    data object VolumeControls : SystemAction {
        override val key = "action:volume"
        override val label = "Volume controls"
        override val intentAction = Settings.Panel.ACTION_VOLUME
    }

    data object InternetControls : SystemAction {
        override val key = "action:internet"
        override val label = "Internet controls"
        override val intentAction = Settings.Panel.ACTION_INTERNET_CONNECTIVITY
    }

    data object SetTimer : SystemAction {
        override val key = "action:set_timer"
        override val label = "Set timer"
        override val intentAction = AlarmClock.ACTION_SET_TIMER
    }

    data object ShowAlarms : SystemAction {
        override val key = "action:show_alarms"
        override val label = "Show alarms"
        override val intentAction = AlarmClock.ACTION_SHOW_ALARMS
    }

    data object OpenSetSwitcher : SwipeTarget {
        override val key = "action:open_set_switcher"
        override val label = "Open set switcher"
    }

    data object NextSet : SwipeTarget {
        override val key = "action:next_set"
        override val label = "Next set"
    }

    data object PreviousSet : SwipeTarget {
        override val key = "action:previous_set"
        override val label = "Previous set"
    }

    companion object {
        val actions: List<SwipeTarget> = listOf(
            OpenSearch,
            Flashlight,
            VolumeControls,
            InternetControls,
            SetTimer,
            ShowAlarms,
            OpenSetSwitcher,
            NextSet,
            PreviousSet,
        )
    }
}
