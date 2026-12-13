package com.ojhdtapp.parabox.ui.common.drag_drop

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.spring
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.lazy.LazyItemScope
import androidx.compose.foundation.lazy.LazyListItemInfo
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.zIndex

@Composable
fun rememberDragDropState(
    lazyListState: LazyListState,
    itemsCountBeforeDrag: Int,
    dragItemCount: Int,
    onSwap: (Int, Int) -> Unit,
): DragDropState {
    val currentOnSwap by rememberUpdatedState(onSwap)
    return remember(lazyListState, itemsCountBeforeDrag, dragItemCount) {
        DragDropState(
            state = lazyListState,
            itemsCountBeforeDrag = itemsCountBeforeDrag,
            dragItemCount = dragItemCount,
            onSwap = { from, to -> currentOnSwap(from, to) },
        )
    }
}

fun LazyListState.getVisibleItemInfoFor(absoluteIndex: Int): LazyListItemInfo? {
    return this.layoutInfo.visibleItemsInfo.firstOrNull { it.index == absoluteIndex }
}

val LazyListItemInfo.offsetEnd: Int
    get() = this.offset + this.size

@ExperimentalFoundationApi
@Composable
fun LazyItemScope.DraggableItem(
    dragDropState: DragDropState,
    index: Int,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.(isDragging: Boolean) -> Unit,
) {
    val dragging = index == dragDropState.currentIndexOfDraggedItem
    val dragScale by animateFloatAsState(
        targetValue = if (dragging) 1.02f else 1f,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = 450f),
        label = "dragItemScale",
    )
    val otherTranslationY: Float by animateFloatAsState(
        targetValue = if (dragging || dragDropState.currentIndexOfDraggedItem == null) {
            0f
        } else {
            val draggedIndex = dragDropState.currentIndexOfDraggedItem!!
            val target = dragDropState.targetIndex
            when {
                index > draggedIndex && target != null && target >= index ->
                    -dragDropState.draggingItemSize.toFloat()
                index < draggedIndex && target != null && target <= index ->
                    dragDropState.draggingItemSize.toFloat()
                else -> 0f
            }
        },
        animationSpec = if (dragDropState.currentIndexOfDraggedItem == null) {
            snap(0)
        } else {
            spring(dampingRatio = 0.8f, stiffness = 380f)
        },
        label = "dragOtherTranslationY",
    )

    val draggingModifier = if (dragging) {
        Modifier
            .zIndex(2f)
            .graphicsLayer {
                translationY = dragDropState.draggedDistance
                scaleX = dragScale
                scaleY = dragScale
            }
    } else {
        Modifier
            .graphicsLayer {
                translationY = otherTranslationY
            }
    }
    Column(modifier = modifier.then(draggingModifier)) {
        content(dragging)
    }
}
