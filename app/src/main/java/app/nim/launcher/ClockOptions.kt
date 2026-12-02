package app.nim.launcher

import androidx.compose.ui.AbsoluteAlignment
import androidx.compose.ui.Alignment

internal enum class ClockPosition(
    val label: String,
    val alignment: Alignment.Horizontal,
    val atBottom: Boolean = false,
) {
    TopLeft("Top left", AbsoluteAlignment.Left),
    TopCenter("Top center", Alignment.CenterHorizontally),
    TopRight("Top right", AbsoluteAlignment.Right),
    BottomLeft("Bottom left", AbsoluteAlignment.Left, atBottom = true),
    BottomCenter("Bottom center", Alignment.CenterHorizontally, atBottom = true),
    BottomRight("Bottom right", AbsoluteAlignment.Right, atBottom = true),
}

internal data class ClockOptions(
    val position: ClockPosition,
    val use24HourTime: Boolean,
    val sizeLevel: Int,
)
