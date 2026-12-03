package app.nim.launcher

internal data class SetOptions(
    val wallpaperDimLevel: Int,
    val clockOptions: ClockOptions,
    val homeLetterSpacingLevel: Int,
    val homeAppSpacing: Int,
    val homeListTopOffsetLevel: Int,
    val homeAppMonospace: Boolean,
    val homeAppRightAligned: Boolean,
    val showNotificationCounts: Boolean,
    val homeFontWeightLevel: Int,
    val homeTextStrokeLevel: Int,
    val weatherEnabled: Boolean,
    val weatherCity: String,
)
