package com.ojhdtapp.parabox.ui.common.drag_drop

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.geometry.Offset

class DragDropState internal constructor(
    val state: LazyListState,
    val itemsCountBeforeDrag: Int,
    val dragItemCount: Int,
    private val onSwap: (Int, Int) -> Unit,
) {
    var currentIndexOfDraggedItem by mutableStateOf<Int?>(null)
    var targetIndex by mutableStateOf<Int?>(null)
    var initialOffsets by mutableStateOf<Pair<Int, Int>?>(null)
    var draggedDistance by mutableFloatStateOf(0f)

    private val draggableStartIndex: Int
        get() = itemsCountBeforeDrag
    private val draggableEndIndex: Int
        get() = itemsCountBeforeDrag + dragItemCount - 1

    internal val draggingItemOffset: Float
        get() = (initialOffsets?.first ?: 0) + draggedDistance

    internal val draggingItemSize: Int
        get() = initialOffsets?.let { it.second - it.first } ?: 0

    val isDragging: Boolean
        get() = currentIndexOfDraggedItem != null

    fun onDragStart(offset: Offset): Boolean {
        if (dragItemCount <= 1) return false
        val touchY = offset.y.toInt() - state.layoutInfo.beforeContentPadding
        val matched = state.layoutInfo.visibleItemsInfo.firstOrNull { item ->
            item.index in draggableStartIndex..draggableEndIndex &&
                touchY in item.offset..(item.offset + item.size)
        } ?: return false

        currentIndexOfDraggedItem = matched.index
        targetIndex = matched.index
        initialOffsets = matched.offset to matched.offsetEnd
        draggedDistance = 0f
        return true
    }

    fun onDrag(offset: Offset): Boolean {
        val currentIdx = currentIndexOfDraggedItem ?: return false
        if (initialOffsets == null || dragItemCount <= 1) return false

        draggedDistance += offset.y
        val dragCenterY = (draggingItemOffset + draggingItemSize / 2f).toInt()
        val visibleDraggable = state.layoutInfo.visibleItemsInfo.filter {
            it.index in draggableStartIndex..draggableEndIndex
        }
        if (visibleDraggable.isEmpty()) return false

        val matched = visibleDraggable.firstOrNull { item ->
            dragCenterY in item.offset..(item.offset + item.size)
        }
        val nextTarget = when {
            matched != null -> matched.index
            dragCenterY < visibleDraggable.first().offset -> visibleDraggable.first().index
            dragCenterY > visibleDraggable.last().offsetEnd -> visibleDraggable.last().index
            else -> targetIndex ?: currentIdx
        }.coerceIn(draggableStartIndex, draggableEndIndex)

        val changed = nextTarget != targetIndex
        targetIndex = nextTarget
        return changed
    }

    fun onDragInterrupted() {
        val from = currentIndexOfDraggedItem
        val to = targetIndex
        currentIndexOfDraggedItem = null
        targetIndex = null
        initialOffsets = null
        draggedDistance = 0f
        if (from != null && to != null && from != to) {
            val fromLocal = from - itemsCountBeforeDrag
            val toLocal = to - itemsCountBeforeDrag
            if (fromLocal in 0 until dragItemCount && toLocal in 0 until dragItemCount) {
                onSwap(fromLocal, toLocal)
            }
        }
    }

    fun checkForOverScroll(): Float {
        return initialOffsets?.let {
            val startOffset = it.first + draggedDistance
            val endOffset = it.second + draggedDistance
            val viewportHeight = state.layoutInfo.viewportEndOffset - state.layoutInfo.beforeContentPadding
            when {
                draggedDistance > 0f -> (endOffset - viewportHeight + 60f).takeIf { diff -> diff > 0f }
                draggedDistance < 0f -> (startOffset - 60f).takeIf { diff -> diff < 0f }
                else -> null
            }
        } ?: 0f
    }
}
