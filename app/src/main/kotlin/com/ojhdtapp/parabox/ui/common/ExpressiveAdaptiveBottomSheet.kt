package com.ojhdtapp.parabox.ui.common

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.neverEqualPolicy
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * Registry that hoists in-window modal overlays (dialogs, expressive bottom sheets) into the
 * Activity's root Box so they always render above [NavigationSuite] (floating bar / rail) and
 * across all split-screen panes, while remaining in the Activity window so [PredictiveBackHandler]
 * receives system back and predictive-back gestures reliably.
 */
@Stable
class WindowOverlayRegistry {
    internal class Entry(
        val key: Any,
        zIndex: Float,
        content: @Composable () -> Unit,
    ) {
        var zIndex by mutableStateOf(zIndex)
        // Use neverEqualPolicy() because Compose memoizes @Composable lambdas as the same
        // ComposableLambdaImpl instance across recompositions; structural equality would skip
        // invalidating WindowOverlayHost when captured state (e.g. visible) changes.
        var content by mutableStateOf(content, neverEqualPolicy())
    }

    internal val entries = mutableStateListOf<Entry>()

    internal fun upsert(key: Any, zIndex: Float, content: @Composable () -> Unit) {
        val existing = entries.firstOrNull { it.key == key }
        if (existing != null) {
            existing.zIndex = zIndex
            existing.content = content
        } else {
            entries.add(Entry(key, zIndex, content))
        }
    }

    internal fun remove(key: Any) {
        entries.removeAll { it.key == key }
    }
}

val LocalWindowOverlayRegistry = compositionLocalOf<WindowOverlayRegistry?> { null }

@Composable
fun WindowOverlayHost(
    registry: WindowOverlayRegistry,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier.fillMaxSize()) {
        registry.entries.forEach { entry ->
            key(entry.key) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .zIndex(entry.zIndex),
                ) {
                    entry.content()
                }
            }
        }
    }
}

@Composable
fun WindowOverlay(
    zIndex: Float = 25f,
    content: @Composable () -> Unit,
) {
    val registry = LocalWindowOverlayRegistry.current
    if (registry == null) {
        content()
        return
    }
    val overlayKey = remember { Any() }
    SideEffect {
        registry.upsert(overlayKey, zIndex, content)
    }
    DisposableEffect(registry, overlayKey) {
        onDispose { registry.remove(overlayKey) }
    }
}

enum class ExpressiveSheetStyle {
    /**
     * 3-detent bottom sheet: opens half-expanded (~58% height), draggable via handle or nested
     * scroll to full screen or dismiss. Best for scrollable lists and rich editors.
     */
    Expandable,

    /**
     * Wraps content height (up to 85% screen height) with swipe-down to dismiss.
     * Best for short action sheets.
     */
    WrapContent,
}

private enum class ExpressiveSheetDetent {
    EXPANDED,
    PARTIALLY_EXPANDED,
    HIDDEN,
}

/**
 * Reusable Material Design 3 Expressive in-window adaptive bottom sheet:
 * - Compact portrait: slides in/out from bottom with spring spatial motion, drag handle,
 *   nested-scroll/drag dismissal (and 3-detent expansion in [ExpressiveSheetStyle.Expandable]),
 *   plus bottom-anchored predictive back scaling.
 * - Large screen / Landscape (`width >= 600.dp` or `width > height`): centered floating modal
 *   card capped to [maxDialogWidth] with scale+fade enter/exit and horizontal predictive back.
 * - Hosted via [WindowOverlay] at the Activity root so it never gets clipped by split-screen
 *   panes or covered by the floating navigation bar / rail.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveAdaptiveBottomSheet(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    style: ExpressiveSheetStyle = ExpressiveSheetStyle.Expandable,
    suppressBackHandler: Boolean = false,
    zIndex: Float = 25f,
    maxDialogWidth: Dp = 560.dp,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerLow,
    showDragHandle: Boolean = true,
    content: @Composable ColumnScope.(isLargeOrLandscape: Boolean) -> Unit,
) {
    WindowOverlay(zIndex = zIndex) {
        val motionScheme = MaterialTheme.motionScheme
        val keyboardController = LocalSoftwareKeyboardController.current
        val coroutineScope = rememberCoroutineScope()

        val backProgress = remember { Animatable(0f) }
        var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

        LaunchedEffect(visible) {
            if (visible) {
                backProgress.snapTo(0f)
            }
        }

        if (visible && !suppressBackHandler) {
            PredictiveBackHandler(enabled = true) { backEvents ->
                try {
                    backEvents.collect { event ->
                        swipeEdge = event.swipeEdge
                        backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                    }
                    keyboardController?.hide()
                    onDismiss()
                } catch (e: CancellationException) {
                    backProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    )
                }
            }
        }

        AnimatedVisibility(
            visible = visible,
            modifier = modifier.fillMaxSize(),
            enter = EnterTransition.None,
            exit = ExitTransition.None,
        ) {
            val currentBackProgress = backProgress.value
            val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

            BoxWithConstraints(
                modifier = Modifier.fillMaxSize(),
            ) {
                val screenMaxHeight = maxHeight
                val isLargeOrLandscape = maxWidth >= 600.dp || maxWidth > maxHeight
                val density = LocalDensity.current
                val containerHeightPx = with(density) { screenMaxHeight.toPx() }.coerceAtLeast(1f)

                if (isLargeOrLandscape) {
                    val scrimAlpha = lerp(0.42f, 0.12f, currentBackProgress)
                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .animateEnterExit(
                                    enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                    exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                )
                                .background(Color.Black.copy(alpha = scrimAlpha))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        keyboardController?.hide()
                                        onDismiss()
                                    },
                                ),
                        )
                        Surface(
                            modifier = Modifier
                                .animateEnterExit(
                                    enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + scaleIn(
                                        initialScale = 0.94f,
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                    ),
                                    exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + scaleOut(
                                        targetScale = 0.94f,
                                        animationSpec = motionScheme.fastEffectsSpec(),
                                    ),
                                )
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 28.dp, vertical = 16.dp)
                                .widthIn(min = 340.dp, max = maxDialogWidth)
                                .fillMaxWidth()
                                .heightIn(max = screenMaxHeight * 0.88f)
                                .graphicsLayer {
                                    val scale = lerp(1f, PredictiveBackDefaults.DialogMinScale, currentBackProgress)
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = direction * PredictiveBackDefaults.DialogMaxShift.toPx() * currentBackProgress
                                    alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentBackProgress)
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                            shape = RoundedCornerShape(28.dp),
                            color = containerColor,
                            tonalElevation = 2.dp,
                            shadowElevation = 8.dp,
                        ) {
                            Column(modifier = Modifier.fillMaxWidth()) {
                                content(true)
                            }
                        }
                    }
                } else if (style == ExpressiveSheetStyle.Expandable) {
                    val draggableState = remember {
                        AnchoredDraggableState(initialValue = ExpressiveSheetDetent.PARTIALLY_EXPANDED)
                    }
                    val halfExpandTopPx = containerHeightPx * 0.42f
                    val anchors = remember(containerHeightPx) {
                        DraggableAnchors {
                            ExpressiveSheetDetent.EXPANDED at 0f
                            ExpressiveSheetDetent.PARTIALLY_EXPANDED at halfExpandTopPx
                            ExpressiveSheetDetent.HIDDEN at containerHeightPx
                        }
                    }
                    LaunchedEffect(anchors) {
                        draggableState.updateAnchors(anchors, draggableState.currentValue)
                    }
                    LaunchedEffect(draggableState.settledValue) {
                        if (draggableState.settledValue == ExpressiveSheetDetent.HIDDEN) {
                            keyboardController?.hide()
                            onDismiss()
                        }
                    }

                    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
                        state = draggableState,
                        positionalThreshold = { distance -> distance * 0.35f },
                        animationSpec = motionScheme.defaultSpatialSpec(),
                    )

                    val sheetNestedScroll = remember(draggableState) {
                        object : NestedScrollConnection {
                            override fun onPreScroll(available: Offset, source: NestedScrollSource): Offset {
                                val delta = available.y
                                if (delta < 0f && source == NestedScrollSource.UserInput) {
                                    val currentOffset = draggableState.offset
                                    if (!currentOffset.isNaN() && currentOffset > 0.5f) {
                                        val consumed = draggableState.dispatchRawDelta(delta)
                                        return Offset(0f, consumed)
                                    }
                                }
                                return Offset.Zero
                            }

                            override fun onPostScroll(
                                consumed: Offset,
                                available: Offset,
                                source: NestedScrollSource,
                            ): Offset {
                                if (available.y > 0f && source == NestedScrollSource.UserInput) {
                                    val consumedBySheet = draggableState.dispatchRawDelta(available.y)
                                    return Offset(0f, consumedBySheet)
                                }
                                return Offset.Zero
                            }

                            override suspend fun onPostFling(consumed: Velocity, available: Velocity): Velocity {
                                if (available.y > 0f) {
                                    draggableState.settle(motionScheme.defaultSpatialSpec())
                                }
                                return Velocity.Zero
                            }
                        }
                    }

                    val rawOffsetPx = draggableState.offset.let { if (it.isNaN()) halfExpandTopPx else it }
                    val clampedOffsetPx = rawOffsetPx.coerceIn(0f, containerHeightPx)
                    val visibleSheetHeightDp = with(density) {
                        (containerHeightPx - clampedOffsetPx).coerceAtLeast(0f).toDp()
                    }
                    val expandFraction = (1f - (clampedOffsetPx / halfExpandTopPx).coerceIn(0f, 1f))
                    val openFraction = (1f - (clampedOffsetPx / containerHeightPx).coerceIn(0f, 1f))
                    val scrimAlpha = (0.42f * openFraction * lerp(1f, 0.25f, currentBackProgress)).coerceIn(0f, 0.45f)

                    val rawTopCorner by animateDpAsState(
                        targetValue = if (expandFraction > 0.92f) 16.dp else 28.dp,
                        animationSpec = motionScheme.fastSpatialSpec(),
                        label = "expressive_sheet_top_corner",
                    )
                    val topCorner = rawTopCorner.coerceAtLeast(0.dp)

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .animateEnterExit(
                                    enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                    exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                )
                                .background(Color.Black.copy(alpha = scrimAlpha))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        keyboardController?.hide()
                                        onDismiss()
                                    },
                                ),
                        )
                        Surface(
                            modifier = Modifier
                                .animateEnterExit(
                                    enter = slideInVertically(
                                        animationSpec = motionScheme.defaultSpatialSpec(),
                                        initialOffsetY = { it },
                                    ),
                                    exit = slideOutVertically(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        targetOffsetY = { it },
                                    ),
                                )
                                .fillMaxWidth()
                                .height(visibleSheetHeightDp)
                                .statusBarsPadding()
                                .graphicsLayer {
                                    val scaleXVal = lerp(1f, 0.92f, currentBackProgress)
                                    val scaleYVal = lerp(1f, 0.94f, currentBackProgress)
                                    scaleX = scaleXVal
                                    scaleY = scaleYVal
                                    translationY = 18.dp.toPx() * currentBackProgress
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                }
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                            shape = RoundedCornerShape(topStart = topCorner, topEnd = topCorner),
                            color = containerColor,
                            tonalElevation = 2.dp,
                            shadowElevation = 8.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .navigationBarsPadding()
                                    .imePadding(),
                            ) {
                                if (showDragHandle) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .anchoredDraggable(
                                                state = draggableState,
                                                orientation = Orientation.Vertical,
                                                flingBehavior = flingBehavior,
                                            )
                                            .clickable(
                                                interactionSource = remember { MutableInteractionSource() },
                                                indication = null,
                                            ) {
                                                coroutineScope.launch {
                                                    val next = if (draggableState.currentValue == ExpressiveSheetDetent.EXPANDED) {
                                                        ExpressiveSheetDetent.PARTIALLY_EXPANDED
                                                    } else {
                                                        ExpressiveSheetDetent.EXPANDED
                                                    }
                                                    draggableState.animateTo(
                                                        targetValue = next,
                                                        animationSpec = motionScheme.defaultSpatialSpec(),
                                                    )
                                                }
                                            }
                                            .padding(top = 12.dp, bottom = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(40.dp)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                ),
                                        )
                                    }
                                }
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .weight(1f)
                                        .nestedScroll(sheetNestedScroll),
                                ) {
                                    content(false)
                                }
                            }
                        }
                    }
                } else {
                    // Compact portrait WrapContent style: wraps content height with swipe-down to dismiss
                    val dragOffsetY = remember { Animatable(0f) }
                    val dismissThresholdPx = with(density) { 120.dp.toPx() }
                    LaunchedEffect(visible) {
                        if (visible) {
                            dragOffsetY.snapTo(0f)
                        }
                    }
                    val dragState = rememberDraggableState { delta ->
                        coroutineScope.launch {
                            dragOffsetY.snapTo((dragOffsetY.value + delta).coerceAtLeast(0f))
                        }
                    }
                    val dragFraction = (dragOffsetY.value / (dismissThresholdPx * 2f)).coerceIn(0f, 1f)
                    val scrimAlpha = (0.42f * (1f - dragFraction) * lerp(1f, 0.25f, currentBackProgress))
                        .coerceIn(0f, 0.45f)

                    Box(
                        modifier = Modifier.fillMaxSize(),
                        contentAlignment = Alignment.BottomCenter,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .animateEnterExit(
                                    enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                    exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                )
                                .background(Color.Black.copy(alpha = scrimAlpha))
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {
                                        keyboardController?.hide()
                                        onDismiss()
                                    },
                                ),
                        )
                        Surface(
                            modifier = Modifier
                                .animateEnterExit(
                                    enter = slideInVertically(
                                        animationSpec = motionScheme.defaultSpatialSpec(),
                                        initialOffsetY = { it },
                                    ),
                                    exit = slideOutVertically(
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                        targetOffsetY = { it },
                                    ),
                                )
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .heightIn(max = screenMaxHeight * 0.85f)
                                .graphicsLayer {
                                    val scaleXVal = lerp(1f, 0.92f, currentBackProgress)
                                    val scaleYVal = lerp(1f, 0.94f, currentBackProgress)
                                    scaleX = scaleXVal
                                    scaleY = scaleYVal
                                    translationY = 18.dp.toPx() * currentBackProgress + dragOffsetY.value
                                    transformOrigin = TransformOrigin(0.5f, 1f)
                                }
                                .draggable(
                                    state = dragState,
                                    orientation = Orientation.Vertical,
                                    onDragStopped = { velocity ->
                                        if (dragOffsetY.value > dismissThresholdPx || velocity > 900f) {
                                            keyboardController?.hide()
                                            onDismiss()
                                        } else {
                                            coroutineScope.launch {
                                                dragOffsetY.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                                )
                                            }
                                        }
                                    },
                                )
                                .clickable(
                                    interactionSource = remember { MutableInteractionSource() },
                                    indication = null,
                                    onClick = {},
                                ),
                            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                            color = containerColor,
                            tonalElevation = 2.dp,
                            shadowElevation = 8.dp,
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .navigationBarsPadding()
                                    .imePadding(),
                            ) {
                                if (showDragHandle) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 12.dp, bottom = 10.dp),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .width(40.dp)
                                                .height(4.dp)
                                                .clip(CircleShape)
                                                .background(
                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                                ),
                                        )
                                    }
                                }
                                content(false)
                            }
                        }
                    }
                }
            }
        }
    }
}
