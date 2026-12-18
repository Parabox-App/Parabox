package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned

@Stable
class TransformItemState(
    initialIntrinsicSize: Size = Size.Unspecified,
) {
    var intrinsicSize: Size by mutableStateOf(initialIntrinsicSize)
}

@Composable
fun rememberTransformItemState(): TransformItemState = remember { TransformItemState() }

/**
 * App-owned state holder for the fullscreen media previewer ([MyImagePreviewer]),
 * replacing the legacy precompiled `imageViewer.aar` state.
 */
@Stable
class ImagePreviewerState(
    val pageCount: () -> Int,
    val getKey: (Int) -> Any,
) {
    var visible: Boolean by mutableStateOf(false)
        internal set

    var targetPage: Int by mutableIntStateOf(0)
        internal set

    var currentPage: Int by mutableIntStateOf(0)
        internal set

    var pendingScrollPage: Int? by mutableStateOf(null)
        internal set

    val canOpen: Boolean
        get() = !visible

    val canClose: Boolean
        get() = visible

    val animating: Boolean
        get() = false

    private val itemBounds = mutableMapOf<Any, Rect>()

    fun registerBounds(key: Any, rect: Rect) {
        if (!rect.isEmpty) {
            itemBounds[key] = rect
        }
    }

    fun unregisterBounds(key: Any) {
        itemBounds.remove(key)
    }

    fun boundsForPage(page: Int): Rect? {
        val count = pageCount()
        if (page !in 0 until count) return null
        return itemBounds[getKey(page)]
    }

    @Suppress("RedundantSuspendModifier")
    suspend fun openTransform(index: Int) {
        val count = pageCount()
        val safeIndex = if (count > 0) index.coerceIn(0, count - 1) else 0
        targetPage = safeIndex
        currentPage = safeIndex
        pendingScrollPage = safeIndex
        visible = true
    }

    @Suppress("RedundantSuspendModifier")
    suspend fun closeTransform() {
        visible = false
    }

    @Suppress("RedundantSuspendModifier")
    suspend fun scrollToPage(index: Int, @Suppress("UNUSED_PARAMETER") offset: Float = 0f) {
        val count = pageCount()
        if (count <= 0) return
        val safeIndex = index.coerceIn(0, count - 1)
        currentPage = safeIndex
        pendingScrollPage = safeIndex
    }
}

@Composable
fun TransformImageView(
    key: Any,
    painter: Painter,
    previewerState: ImagePreviewerState,
    modifier: Modifier = Modifier,
    contentScale: ContentScale = ContentScale.Crop,
) {
    DisposableEffect(previewerState, key) {
        onDispose { previewerState.unregisterBounds(key) }
    }
    Image(
        painter = painter,
        contentDescription = null,
        contentScale = contentScale,
        modifier = modifier.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                previewerState.registerBounds(key, coords.boundsInWindow())
            }
        },
    )
}

@Composable
fun TransformImageView(
    key: Any,
    itemState: TransformItemState,
    previewerState: ImagePreviewerState,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    @Suppress("UNUSED_VARIABLE")
    val ignored = itemState
    DisposableEffect(previewerState, key) {
        onDispose { previewerState.unregisterBounds(key) }
    }
    Box(
        modifier = modifier.onGloballyPositioned { coords ->
            if (coords.isAttached) {
                previewerState.registerBounds(key, coords.boundsInWindow())
            }
        },
    ) {
        content()
    }
}
