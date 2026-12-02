package app.nim.launcher

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

internal class ShownAppReorder(private val listState: LazyListState) {
    var key by mutableStateOf<String?>(null)
        private set
    var order by mutableStateOf(emptyList<String>())
        private set
    private var pointerY by mutableFloatStateOf(0f)
    private var grabOffset = 0f
    private var rowHeight = 0

    fun keyAt(y: Float, shownKeys: List<String>): String? =
        listState.layoutInfo.visibleItemsInfo.firstOrNull {
            it.key in shownKeys && y >= it.offset && y < it.offset + it.size
        }?.key as? String

    fun start(key: String, y: Float, shownKeys: List<String>): Boolean {
        val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return false
        grabOffset = y - row.offset
        rowHeight = row.size
        pointerY = y
        order = shownKeys
        this.key = key
        return true
    }

    fun move(y: Float) {
        val draggedKey = key ?: return
        pointerY = y
        val from = order.indexOf(draggedKey)
        val center = y - grabOffset + rowHeight / 2f
        val rows = listState.layoutInfo.visibleItemsInfo
        val current = rows.firstOrNull { it.key == draggedKey } ?: return
        val currentCenter = current.offset + current.size / 2f
        val candidates = if (center > currentCenter) rows.asReversed() else rows
        val target = candidates.firstOrNull { row ->
            val index = order.indexOf(row.key)
            val rowCenter = row.offset + row.size / 2f
            index >= 0 && ((index > from && center >= rowCenter && rowCenter > currentCenter) ||
                (index < from && center <= rowCenter && rowCenter < currentCenter))
        } ?: return
        val to = order.indexOf(target.key)
        if (current.index == listState.firstVisibleItemIndex) {
            listState.requestScrollToItem(current.index, listState.firstVisibleItemScrollOffset)
        }
        order = order.toMutableList().apply {
            removeAt(from)
            add(to, draggedKey)
        }
    }

    fun translation(): Float {
        val row = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.key == key } ?: return 0f
        return pointerY - grabOffset - row.offset
    }

    fun scrollDelta(edge: Float, maxDelta: Float): Float {
        if (key == null) return 0f
        val layout = listState.layoutInfo
        val rows = layout.visibleItemsInfo
        val first = rows.firstOrNull { it.key == order.firstOrNull() }
        val last = rows.lastOrNull { it.key == order.lastOrNull() }
        val fromTop = pointerY - layout.viewportStartOffset
        val fromBottom = layout.viewportEndOffset - pointerY
        return when {
            fromTop < edge && (first == null || first.offset < layout.viewportStartOffset) ->
                -maxDelta * (1f - fromTop / edge).coerceIn(0f, 1f)
            fromBottom < edge && (last == null || last.offset + last.size > layout.viewportEndOffset) ->
                maxDelta * (1f - fromBottom / edge).coerceIn(0f, 1f)
            else -> 0f
        }
    }

    fun updateAfterScroll() = move(pointerY)

    fun stop() {
        key = null
    }
}
