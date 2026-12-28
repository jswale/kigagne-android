package fr.kigagne.app

import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.toOffset
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.zIndex

/** Drag and drop of the items of a grid after a long press. Item keys are the ids being ordered. */
class Reorder(private val grid: LazyGridState, private val ids: () -> List<String>, private val onDrop: (List<String>) -> Unit) {
    /** Temporary order, null when nothing is dragged. */
    var order by mutableStateOf<List<String>?>(null)
        private set
    var dragged by mutableStateOf<String?>(null)
        private set
    private var position by mutableStateOf(Offset.Zero)

    private fun item(id: String?) = grid.layoutInfo.visibleItemsInfo.find { it.key == id }

    private fun start(id: String) {
        position = item(id)?.offset?.toOffset() ?: return
        order = ids()
        dragged = id
    }

    private fun move(delta: Offset) {
        val item = item(dragged) ?: return
        val current = order ?: return
        position += delta
        val center = Rect(position, item.size.toSize()).center
        val target = grid.layoutInfo.visibleItemsInfo.find {
            it.key != dragged && it.key in current && Rect(it.offset.toOffset(), it.size.toSize()).contains(center)
        }
        if (target != null) {
            val to = current.indexOf(target.key)
            order = (current - item.key as String).toMutableList().apply { add(to, item.key as String) }
            // otherwise the grid scrolls to follow its first item when that one moves
            grid.requestScrollToItem(grid.firstVisibleItemIndex, grid.firstVisibleItemScrollOffset)
        }
        // scrolls when the item is dragged past an edge
        val info = grid.layoutInfo
        val below = position.y + item.size.height - info.viewportEndOffset
        val above = position.y - info.viewportStartOffset
        if (below > 0) grid.dispatchRawDelta(below / 4) else if (above < 0) grid.dispatchRawDelta(above / 4)
    }

    private fun stop(save: Boolean) {
        if (save) order?.let(onDrop)
        order = null
        dragged = null
    }

    fun modifier(id: String, onStart: () -> Unit): Modifier = Modifier
        .zIndex(if (dragged == id) 1f else 0f)
        .graphicsLayer {
            if (dragged == id) item(id)?.let {
                translationX = position.x - it.offset.x
                translationY = position.y - it.offset.y
                scaleX = 1.03f
                scaleY = 1.03f
            }
        }
        .pointerInput(id) {
            detectDragGesturesAfterLongPress(
                onDragStart = { start(id); onStart() },
                onDragEnd = { stop(save = true) },
                onDragCancel = { stop(save = false) },
            ) { change, delta ->
                change.consume()
                move(delta)
            }
        }
}
