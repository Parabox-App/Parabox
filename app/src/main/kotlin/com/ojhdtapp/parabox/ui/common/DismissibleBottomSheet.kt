package com.ojhdtapp.parabox.ui.common

import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.dismiss
import androidx.compose.ui.semantics.hideFromAccessibility
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

internal fun visibleChatPanelHeight(heightPx: Int, openFraction: Float): Int =
    (heightPx * openFraction.coerceIn(0f, 1f)).roundToInt()

@Stable
interface DismissibleBottomSheetScope {
    /** Current panel reveal progress in `[0f, 1f]`. */
    val openFraction: Float

    /** Whether the user is actively dragging the panel or input handle. */
    val isDragging: Boolean

    /**
     * Attaches bidirectional vertical drag handling (swipe up to expand, swipe down to collapse)
     * to a handle surface such as the chat input bar.
     */
    fun Modifier.panelDragHandle(enabled: Boolean = true): Modifier
}

/** Reserves the revealed part of the panel below the content as it animates. */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun DismissibleBottomSheet(
    sheetHeight: Dp,
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    sheetContent: @Composable () -> Unit,
    modifier: Modifier = Modifier,
    imeOccupiesBottom: Boolean = false,
    onRequestDismissIme: () -> Unit = {},
    gesturesEnabled: Boolean = true,
    predictiveBackEnabled: Boolean = true,
    content: @Composable DismissibleBottomSheetScope.() -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val hapticFeedback = LocalHapticFeedback.current
    val openFraction = remember { Animatable(0f) }
    val heightPx = with(LocalDensity.current) { sheetHeight.toPx() }
    val showPanel = expanded && !imeOccupiesBottom
    val latestShowPanel = rememberUpdatedState(showPanel)
    val latestImeOccupiesBottom = rememberUpdatedState(imeOccupiesBottom)
    val latestOnExpandedChange = rememberUpdatedState(onExpandedChange)
    val latestOnRequestDismissIme = rememberUpdatedState(onRequestDismissIme)
    val latestMotionScheme = rememberUpdatedState(motionScheme)
    val scope = rememberCoroutineScope()

    var isDragging by remember { mutableStateOf(false) }
    var imeDismissRequestedInDrag by remember { mutableStateOf(false) }
    var crossedThreshold by remember { mutableStateOf(false) }

    LaunchedEffect(showPanel, imeOccupiesBottom) {
        if (imeOccupiesBottom) {
            openFraction.snapTo(0f)
        } else if (!isDragging) {
            openFraction.animateTo(
                targetValue = if (showPanel) 1f else 0f,
                animationSpec = latestMotionScheme.value.defaultSpatialSpec(),
            )
        }
    }

    PredictiveBackHandler(enabled = predictiveBackEnabled && showPanel) { events ->
        try {
            events.collect { event ->
                openFraction.snapTo(1f - PredictiveBackDefaults.Easing.transform(event.progress))
            }
            latestOnExpandedChange.value(false)
        } catch (cancelled: CancellationException) {
            scope.launch {
                openFraction.animateTo(
                    targetValue = if (latestShowPanel.value) 1f else 0f,
                    animationSpec = latestMotionScheme.value.defaultSpatialSpec(),
                )
            }
            throw cancelled
        }
    }

    val dragState = rememberDraggableState { delta ->
        if (latestImeOccupiesBottom.value) {
            if (delta < -4f && !imeDismissRequestedInDrag) {
                imeDismissRequestedInDrag = true
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                latestOnRequestDismissIme.value()
                latestOnExpandedChange.value(true)
            }
            return@rememberDraggableState
        }
        if (heightPx > 0f) {
            val prev = openFraction.value
            val next = (prev - delta / heightPx).coerceIn(0f, 1f)
            val threshold = if (latestShowPanel.value) 0.65f else 0.35f
            val crossed = if (latestShowPanel.value) {
                prev >= threshold && next < threshold
            } else {
                prev < threshold && next >= threshold
            }
            if (crossed && !crossedThreshold) {
                crossedThreshold = true
                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
            scope.launch {
                openFraction.snapTo(next)
            }
        }
    }

    val handleDragStopped: suspend (Float) -> Unit = { velocity ->
        isDragging = false
        if (!imeDismissRequestedInDrag) {
            val wasOpen = latestShowPanel.value
            val shouldOpen = when {
                velocity < -600f -> true
                velocity > 600f -> false
                wasOpen -> openFraction.value >= 0.65f
                else -> openFraction.value >= 0.35f
            }
            if (shouldOpen != wasOpen) {
                latestOnExpandedChange.value(shouldOpen)
            }
            openFraction.animateTo(
                targetValue = if (shouldOpen) 1f else 0f,
                animationSpec = latestMotionScheme.value.defaultSpatialSpec(),
            )
        }
        imeDismissRequestedInDrag = false
        crossedThreshold = false
    }

    val sheetScope = remember(dragState, gesturesEnabled, sheetHeight) {
        object : DismissibleBottomSheetScope {
            override val openFraction: Float
                get() = openFraction.value.coerceIn(0f, 1f)

            override val isDragging: Boolean
                get() = isDragging

            override fun Modifier.panelDragHandle(enabled: Boolean): Modifier = this.draggable(
                state = dragState,
                orientation = Orientation.Vertical,
                enabled = enabled && gesturesEnabled && sheetHeight > 0.dp,
                onDragStarted = {
                    isDragging = true
                    imeDismissRequestedInDrag = false
                    crossedThreshold = false
                },
                onDragStopped = { velocity ->
                    scope.launch { handleDragStopped(velocity) }
                },
            )
        }
    }

    Layout(
        modifier = modifier.clipToBounds(),
        content = {
            Box { sheetScope.content() }
            Box(
                Modifier
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        enabled = gesturesEnabled && showPanel && sheetHeight > 0.dp,
                        onDragStarted = {
                            isDragging = true
                            imeDismissRequestedInDrag = false
                            crossedThreshold = false
                        },
                        onDragStopped = { velocity ->
                            scope.launch { handleDragStopped(velocity) }
                        },
                    )
                    .semantics {
                        if (showPanel) {
                            dismiss {
                                latestOnExpandedChange.value(false)
                                true
                            }
                        } else {
                            hideFromAccessibility()
                        }
                    },
            ) { sheetContent() }
        },
    ) { measurables, constraints ->
        val panelHeight = heightPx.roundToInt().coerceIn(0, constraints.maxHeight)
        val revealedHeight = if (imeOccupiesBottom) 0 else
            visibleChatPanelHeight(panelHeight, openFraction.value)
        val contentHeight = (constraints.maxHeight - revealedHeight).coerceAtLeast(0)
        val body = measurables[0].measure(
            constraints.copy(minHeight = contentHeight, maxHeight = contentHeight),
        )
        val panel = measurables[1].measure(
            constraints.copy(minHeight = panelHeight, maxHeight = panelHeight),
        )
        layout(body.width, constraints.maxHeight) {
            body.placeRelative(0, 0)
            if (revealedHeight > 0) panel.placeRelative(0, contentHeight)
        }
    }
}
