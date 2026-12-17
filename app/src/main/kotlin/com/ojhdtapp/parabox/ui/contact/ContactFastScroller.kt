package com.ojhdtapp.parabox.ui.contact

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.consumeAsFlow
import kotlin.math.roundToInt

/**
 * High-performance Material Design 3 Expressive fast scroller for [ContactPage].
 *
 * Key performance properties:
 * - Thumb & bubble vertical offsets run strictly in the graphicsLayer phase (zero recomposition per frame).
 * - Pointer drag events are conflated through a [Channel.CONFLATED] so [LazyListState.scrollToItem]
 *   runs at most once per frame without coroutine queue buildup.
 * - Floating letter indicator reads precomputed [entryIndexToLetter] in O(1) without Pinyin or Paging work.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContactFastScroller(
    listState: LazyListState,
    entryIndexToLetter: List<String>,
    headerItemCount: Int,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    if (entryIndexToLetter.isEmpty()) return

    val canScroll by remember(listState) {
        derivedStateOf { listState.canScrollForward || listState.canScrollBackward }
    }
    if (!canScroll) return

    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme

    val thumbHeightDp = 48.dp
    val bubbleSizeDp = 68.dp
    val thumbHeightPx = with(density) { thumbHeightDp.toPx() }
    val bubbleSizePx = with(density) { bubbleSizeDp.toPx() }

    var trackHeightPx by remember { mutableIntStateOf(0) }
    var isDragging by remember { mutableStateOf(false) }
    var dragFraction by remember { mutableFloatStateOf(0f) }
    var activeLetter by remember { mutableStateOf("") }

    // Keep latest mapping accessible inside pointerInput without restarting the gesture handler
    val latestLetters by rememberUpdatedState(entryIndexToLetter)
    val latestHeaderCount by rememberUpdatedState(headerItemCount)

    // Conflated scroll request channel: drops intermediate drag positions automatically
    val scrollChannel = remember { Channel<Int>(Channel.CONFLATED) }
    LaunchedEffect(listState) {
        scrollChannel.consumeAsFlow().collect { targetLazyIndex ->
            listState.scrollToItem(targetLazyIndex)
        }
    }

    // Auto-hide scrollbar when idle
    var isBarVisible by remember { mutableStateOf(false) }
    LaunchedEffect(listState.isScrollInProgress, isDragging) {
        if (listState.isScrollInProgress || isDragging) {
            isBarVisible = true
        } else {
            delay(1_200L)
            isBarVisible = false
        }
    }

    val barAlpha by animateFloatAsState(
        targetValue = if (isBarVisible) 1f else 0f,
        animationSpec = tween(durationMillis = if (isBarVisible) 150 else 350),
        label = "fast_scroller_alpha",
    )

    val rawThumbWidth by animateDpAsState(
        targetValue = if (isDragging) 8.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "fast_scroller_thumb_width",
    )
    val thumbWidth = rawThumbWidth.coerceAtLeast(2.dp)

    val thumbColor by animateColorAsState(
        targetValue = if (isDragging) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "fast_scroller_thumb_color",
    )

    // Compute normalized scroll fraction from LazyListState when not actively dragging
    val scrollFraction by remember(listState, headerItemCount) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val totalItems = layoutInfo.totalItemsCount
            val visibleItems = layoutInfo.visibleItemsInfo
            if (totalItems <= 0 || visibleItems.isEmpty()) return@derivedStateOf 0f

            val maxFirstIndex = (totalItems - visibleItems.size).coerceAtLeast(1)
            val firstVisible = visibleItems.first()
            val itemFraction = if (firstVisible.size > 0) {
                (-firstVisible.offset.toFloat() / firstVisible.size.toFloat()).coerceIn(0f, 1f)
            } else {
                0f
            }
            ((firstVisible.index + itemFraction) / maxFirstIndex.toFloat()).coerceIn(0f, 1f)
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .padding(contentPadding)
            .padding(vertical = 8.dp),
    ) {
        // Right-edge interactive track (generous 32.dp touch target, slim visual thumb)
        Box(
            modifier = Modifier
                .align(Alignment.CenterEnd)
                .fillMaxHeight()
                .width(32.dp)
                .onSizeChanged { trackHeightPx = it.height }
                .pointerInput(Unit) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        val letters = latestLetters
                        if (letters.isEmpty() || trackHeightPx <= 0) return@awaitEachGesture

                        fun updateFromY(y: Float) {
                            val scrollablePx = (trackHeightPx - thumbHeightPx).coerceAtLeast(1f)
                            val fraction = ((y - thumbHeightPx * 0.5f) / scrollablePx).coerceIn(0f, 1f)
                            dragFraction = fraction

                            val entryIndex = (fraction * (letters.size - 1))
                                .roundToInt()
                                .coerceIn(0, letters.lastIndex)
                            val letter = letters[entryIndex]
                            if (letter != activeLetter) {
                                activeLetter = letter
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            scrollChannel.trySend(latestHeaderCount + entryIndex)
                        }

                        down.consume()
                        isDragging = true
                        updateFromY(down.position.y)

                        try {
                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id }
                                    ?: event.changes.firstOrNull()
                                if (change == null || !change.pressed) {
                                    break
                                }
                                change.consume()
                                updateFromY(change.position.y)
                            }
                        } finally {
                            isDragging = false
                        }
                    }
                },
        ) {
            // Pill thumb positioned purely in graphicsLayer phase
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(end = 4.dp)
                    .graphicsLayer {
                        alpha = barAlpha
                        val scrollablePx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
                        val fraction = if (isDragging) dragFraction else scrollFraction
                        translationY = fraction * scrollablePx
                    }
                    .size(width = thumbWidth, height = thumbHeightDp)
                    .background(color = thumbColor, shape = CircleShape),
            )
        }

        // Expressive floating teardrop letter indicator bubble
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .padding(end = 40.dp)
                .graphicsLayer {
                    val scrollablePx = (trackHeightPx - thumbHeightPx).coerceAtLeast(0f)
                    val thumbCenterY = dragFraction * scrollablePx + thumbHeightPx * 0.5f
                    val maxBubbleY = (trackHeightPx - bubbleSizePx).coerceAtLeast(0f)
                    translationY = (thumbCenterY - bubbleSizePx * 0.85f).coerceIn(0f, maxBubbleY)
                },
        ) {
            AnimatedVisibility(
                visible = isDragging && activeLetter.isNotEmpty(),
                enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + scaleIn(
                    initialScale = 0.72f,
                    transformOrigin = TransformOrigin(1f, 0.85f),
                    animationSpec = motionScheme.fastSpatialSpec(),
                ),
                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + scaleOut(
                    targetScale = 0.78f,
                    transformOrigin = TransformOrigin(1f, 0.85f),
                    animationSpec = motionScheme.fastEffectsSpec(),
                ),
            ) {
                Surface(
                    modifier = Modifier.size(bubbleSizeDp),
                    shape = RoundedCornerShape(
                        topStart = 34.dp,
                        topEnd = 34.dp,
                        bottomEnd = 8.dp,
                        bottomStart = 34.dp,
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    shadowElevation = 4.dp,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = activeLetter,
                            style = MaterialTheme.typography.headlineMedium,
                            fontWeight = FontWeight.SemiBold,
                        )
                    }
                }
            }
        }
    }
}
