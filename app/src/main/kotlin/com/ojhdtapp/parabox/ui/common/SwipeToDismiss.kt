package com.ojhdtapp.parabox.ui.common

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FiniteAnimationSpec
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.AnchoredDraggableDefaults
import androidx.compose.foundation.gestures.AnchoredDraggableState
import androidx.compose.foundation.gestures.DraggableAnchors
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.anchoredDraggable
import androidx.compose.foundation.gestures.animateTo
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.CustomAccessibilityAction
import androidx.compose.ui.semantics.customActions
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.roundToInt

/**
 * Container and content colors for a single swipe direction in [SwipeToDismissBox].
 */
@Immutable
data class SwipeDismissColors(
    val inactiveContainerColor: Color,
    val inactiveContentColor: Color,
    val activeContainerColor: Color,
    val activeContentColor: Color,
)

/**
 * Configuration for one swipe direction (start-to-end or end-to-start) in [SwipeToDismissBox].
 */
@Immutable
data class SwipeDismissAction(
    val icon: ImageVector,
    val contentDescription: String,
    val colors: SwipeDismissColors,
    val label: String? = null,
    val onDismiss: () -> Unit,
)

/**
 * Material Design 3 Expressive defaults, motion tokens, and semantic color presets for
 * [SwipeToDismissBox].
 *
 * Spring parameters match `androidx.compose.material3.tokens.ExpressiveMotionTokens` (v0.14.0):
 * - Spatial specs use under-damped springs for tactile, interruptible movement and shape morphing.
 * - Effects specs use critically damped springs (`dampingRatio = 1.0f`) so color/alpha never overshoot.
 */
object SwipeToDismissDefaults {
    // Expressive Motion Tokens (Spatial — under-damped)
    private const val DefaultSpatialDamping = 0.8f
    private const val DefaultSpatialStiffness = 380.0f
    private const val FastSpatialDamping = 0.6f
    private const val FastSpatialStiffness = 800.0f

    // Expressive Motion Tokens (Effects — critically damped, zero overshoot)
    private const val DefaultEffectsDamping = 1.0f
    private const val DefaultEffectsStiffness = 1600.0f
    private const val FastEffectsDamping = 1.0f
    private const val FastEffectsStiffness = 3800.0f

    fun <T> defaultSpatialSpec(): FiniteAnimationSpec<T> = spring(
        dampingRatio = DefaultSpatialDamping,
        stiffness = DefaultSpatialStiffness,
    )

    fun <T> fastSpatialSpec(): FiniteAnimationSpec<T> = spring(
        dampingRatio = FastSpatialDamping,
        stiffness = FastSpatialStiffness,
    )

    fun <T> defaultEffectsSpec(): FiniteAnimationSpec<T> = spring(
        dampingRatio = DefaultEffectsDamping,
        stiffness = DefaultEffectsStiffness,
    )

    fun <T> fastEffectsSpec(): FiniteAnimationSpec<T> = spring(
        dampingRatio = FastEffectsDamping,
        stiffness = FastEffectsStiffness,
    )

    val MinThreshold: Dp = 88.dp
    const val ThresholdFraction: Float = 0.28f
    val DraggedCornerRadius: Dp = 24.dp
    val PillGap: Dp = 6.dp
    val IconSize: Dp = 24.dp
    val IconAnchorCenter: Dp = 36.dp
    val LabelRevealMinWidth: Dp = 132.dp
    const val AutoResetDelayMillis: Long = 350L

    /** Primary completion / dismiss action colors (e.g. mark done / hide). */
    @Composable
    fun primaryActionColors(): SwipeDismissColors = SwipeDismissColors(
        inactiveContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        inactiveContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        activeContainerColor = MaterialTheme.colorScheme.primary,
        activeContentColor = MaterialTheme.colorScheme.onPrimary,
    )

    /** Organizational / archive action colors (e.g. archive / unarchive). */
    @Composable
    fun archiveActionColors(): SwipeDismissColors = SwipeDismissColors(
        inactiveContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        inactiveContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        activeContainerColor = MaterialTheme.colorScheme.tertiary,
        activeContentColor = MaterialTheme.colorScheme.onTertiary,
    )

    /** Destructive action colors (e.g. delete). */
    @Composable
    fun destructiveActionColors(): SwipeDismissColors = SwipeDismissColors(
        inactiveContainerColor = MaterialTheme.colorScheme.errorContainer,
        inactiveContentColor = MaterialTheme.colorScheme.onErrorContainer,
        activeContainerColor = MaterialTheme.colorScheme.error,
        activeContentColor = MaterialTheme.colorScheme.onError,
    )
}

/**
 * Material Design 3 Expressive swipe-to-dismiss container.
 *
 * Features:
 * - Expressive spring physics (`AnchoredDraggableState` + `ExpressiveMotionTokens`) for fling,
 *   snap-back, and auto-reset animations.
 * - Foreground card shape morphing from grouped resting corners ([restingTopCornerRadius],
 *   [restingBottomCornerRadius]) to expressive rounded corners ([draggedCornerRadius]) while swiping.
 * - Detached rounded pill action background that tracks swipe offset in the layout phase (zero
 *   per-frame recomposition), locks direction during spring overshoot, and pops with spatial
 *   bounce + `GestureThresholdActivate` haptics at the exact dismiss threshold.
 * - Automatic safety reset when [resetAfterDismiss] is true and the item remains in composition
 *   after [SwipeDismissAction.onDismiss] (e.g., active filter retains the item or DB update fails).
 * - Built-in TalkBack custom accessibility actions for enabled swipe directions.
 */
@Composable
fun SwipeToDismissBox(
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startToEndAction: SwipeDismissAction? = null,
    endToStartAction: SwipeDismissAction? = null,
    restingTopCornerRadius: Dp = 0.dp,
    restingBottomCornerRadius: Dp = 0.dp,
    draggedCornerRadius: Dp = SwipeToDismissDefaults.DraggedCornerRadius,
    resetAfterDismiss: Boolean = true,
    onThresholdReached: (() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current

    val currentStartAction by rememberUpdatedState(startToEndAction)
    val currentEndAction by rememberUpdatedState(endToStartAction)
    val currentOnThresholdReached by rememberUpdatedState(onThresholdReached)

    val canDismissStartToEnd = enabled && startToEndAction != null
    val canDismissEndToStart = enabled && endToStartAction != null
    val gesturesEnabled = canDismissStartToEnd || canDismissEndToStart

    val interactionSource = remember { MutableInteractionSource() }
    val isDragged by interactionSource.collectIsDraggedAsState()
    val currentIsDragged by rememberUpdatedState(isDragged)

    val draggableState = remember {
        AnchoredDraggableState(initialValue = SwipeToDismissBoxValue.Settled)
    }

    var containerWidthPx by remember { mutableIntStateOf(0) }
    val minThresholdPx = with(density) { SwipeToDismissDefaults.MinThreshold.toPx() }
    val pillGapPx = with(density) { SwipeToDismissDefaults.PillGap.toPx() }

    val thresholdPx = remember(containerWidthPx, minThresholdPx) {
        if (containerWidthPx <= 0) {
            minThresholdPx
        } else {
            val widthFloat = containerWidthPx.toFloat()
            maxOf(minThresholdPx, widthFloat * SwipeToDismissDefaults.ThresholdFraction)
                .coerceAtMost(widthFloat * 0.5f)
        }
    }

    fun updateAnchors(widthPx: Int) {
        if (widthPx <= 0) return
        val widthFloat = widthPx.toFloat()
        val newAnchors = DraggableAnchors {
            SwipeToDismissBoxValue.Settled at 0f
            if (canDismissStartToEnd) {
                SwipeToDismissBoxValue.StartToEnd at widthFloat
            }
            if (canDismissEndToStart) {
                SwipeToDismissBoxValue.EndToStart at -widthFloat
            }
        }
        val currentTarget = draggableState.targetValue
        val validTarget = if (enabled && newAnchors.hasPositionFor(currentTarget)) {
            currentTarget
        } else {
            SwipeToDismissBoxValue.Settled
        }
        draggableState.updateAnchors(newAnchors, validTarget)
    }

    LaunchedEffect(containerWidthPx, canDismissStartToEnd, canDismissEndToStart) {
        updateAnchors(containerWidthPx)
    }

    val flingBehavior = AnchoredDraggableDefaults.flingBehavior(
        state = draggableState,
        positionalThreshold = { distance ->
            maxOf(minThresholdPx, distance * SwipeToDismissDefaults.ThresholdFraction)
                .coerceAtMost(distance * 0.5f)
        },
        animationSpec = SwipeToDismissDefaults.defaultSpatialSpec(),
    )

    // Lock the revealed direction during spring snap-back so an expressive under-damped overshoot
    // across 0f never flashes the opposite action pill.
    var revealedDirection by remember { mutableStateOf(SwipeToDismissBoxValue.Settled) }
    LaunchedEffect(draggableState) {
        snapshotFlow {
            val rawOffset = draggableState.offset
            val safeOffset = if (rawOffset.isNaN()) 0f else rawOffset
            Triple(safeOffset, currentIsDragged, draggableState.settledValue)
        }.collect { (offset, dragged, settled) ->
            when {
                settled != SwipeToDismissBoxValue.Settled -> {
                    revealedDirection = settled
                }
                dragged -> {
                    if (offset > 0.5f && canDismissStartToEnd) {
                        revealedDirection = SwipeToDismissBoxValue.StartToEnd
                    } else if (offset < -0.5f && canDismissEndToStart) {
                        revealedDirection = SwipeToDismissBoxValue.EndToStart
                    }
                }
                abs(offset) < 0.5f -> {
                    revealedDirection = SwipeToDismissBoxValue.Settled
                }
            }
        }
    }

    val isThresholdReached by remember(thresholdPx) {
        derivedStateOf {
            if (thresholdPx <= 0f) return@derivedStateOf false
            val rawOffset = draggableState.offset
            if (rawOffset.isNaN()) return@derivedStateOf false
            val directionalOffset = when (revealedDirection) {
                SwipeToDismissBoxValue.StartToEnd -> rawOffset.coerceAtLeast(0f)
                SwipeToDismissBoxValue.EndToStart -> (-rawOffset).coerceAtLeast(0f)
                SwipeToDismissBoxValue.Settled -> 0f
            }
            directionalOffset >= thresholdPx
        }
    }

    var hapticTriggeredForGesture by remember { mutableStateOf(false) }
    var wasThresholdReached by remember { mutableStateOf(false) }

    LaunchedEffect(isThresholdReached, isDragged) {
        if (isThresholdReached && !wasThresholdReached && isDragged) {
            hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
            currentOnThresholdReached?.invoke()
            hapticTriggeredForGesture = true
        }
        wasThresholdReached = isThresholdReached
    }

    LaunchedEffect(revealedDirection, isDragged) {
        if (revealedDirection == SwipeToDismissBoxValue.Settled && !isDragged) {
            hapticTriggeredForGesture = false
            wasThresholdReached = false
        }
    }

    // Trigger dismiss callback immediately once settled off-screen; auto-reset if still composed.
    LaunchedEffect(draggableState.settledValue) {
        val settled = draggableState.settledValue
        if (settled != SwipeToDismissBoxValue.Settled) {
            if (!hapticTriggeredForGesture) {
                hapticFeedback.performHapticFeedback(HapticFeedbackType.GestureThresholdActivate)
                currentOnThresholdReached?.invoke()
                hapticTriggeredForGesture = true
            }
            when (settled) {
                SwipeToDismissBoxValue.StartToEnd -> currentStartAction?.onDismiss?.invoke()
                SwipeToDismissBoxValue.EndToStart -> currentEndAction?.onDismiss?.invoke()
                SwipeToDismissBoxValue.Settled -> Unit
            }
            if (resetAfterDismiss) {
                delay(SwipeToDismissDefaults.AutoResetDelayMillis)
                draggableState.animateTo(
                    targetValue = SwipeToDismissBoxValue.Settled,
                    animationSpec = SwipeToDismissDefaults.defaultSpatialSpec(),
                )
            }
        }
    }

    val isActiveSwipe = isDragged || revealedDirection != SwipeToDismissBoxValue.Settled
    val animatedTopCorner by animateDpAsState(
        targetValue = if (isActiveSwipe) draggedCornerRadius else restingTopCornerRadius,
        animationSpec = SwipeToDismissDefaults.defaultSpatialSpec(),
        label = "swipe_top_corner",
    )
    val animatedBottomCorner by animateDpAsState(
        targetValue = if (isActiveSwipe) draggedCornerRadius else restingBottomCornerRadius,
        animationSpec = SwipeToDismissDefaults.defaultSpatialSpec(),
        label = "swipe_bottom_corner",
    )

    val restingShape = RoundedCornerShape(
        topStart = restingTopCornerRadius.coerceAtLeast(0.dp),
        topEnd = restingTopCornerRadius.coerceAtLeast(0.dp),
        bottomEnd = restingBottomCornerRadius.coerceAtLeast(0.dp),
        bottomStart = restingBottomCornerRadius.coerceAtLeast(0.dp),
    )
    val morphedForegroundShape = RoundedCornerShape(
        topStart = animatedTopCorner.coerceAtLeast(0.dp),
        topEnd = animatedTopCorner.coerceAtLeast(0.dp),
        bottomEnd = animatedBottomCorner.coerceAtLeast(0.dp),
        bottomStart = animatedBottomCorner.coerceAtLeast(0.dp),
    )

    val accessibilityActions = remember(
        enabled,
        startToEndAction,
        endToStartAction,
    ) {
        buildList {
            if (enabled && startToEndAction != null) {
                add(
                    CustomAccessibilityAction(label = startToEndAction.contentDescription) {
                        currentStartAction?.onDismiss?.invoke()
                        true
                    }
                )
            }
            if (enabled && endToStartAction != null) {
                add(
                    CustomAccessibilityAction(label = endToStartAction.contentDescription) {
                        currentEndAction?.onDismiss?.invoke()
                        true
                    }
                )
            }
        }
    }

    val activeAction = when (revealedDirection) {
        SwipeToDismissBoxValue.StartToEnd -> startToEndAction
        SwipeToDismissBoxValue.EndToStart -> endToStartAction
        SwipeToDismissBoxValue.Settled -> null
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .semantics {
                if (accessibilityActions.isNotEmpty()) {
                    customActions = accessibilityActions
                }
            }
            .clip(restingShape)
            .onSizeChanged { size ->
                if (size.width != containerWidthPx) {
                    containerWidthPx = size.width
                    updateAnchors(size.width)
                }
            }
            .anchoredDraggable(
                state = draggableState,
                orientation = Orientation.Horizontal,
                enabled = gesturesEnabled && draggableState.settledValue == SwipeToDismissBoxValue.Settled,
                interactionSource = interactionSource,
                flingBehavior = flingBehavior,
            ),
        propagateMinConstraints = true,
    ) {
        // Expressive detached pill reveal background
        if (activeAction != null && revealedDirection != SwipeToDismissBoxValue.Settled) {
            Box(
                modifier = Modifier.matchParentSize(),
                contentAlignment = when (revealedDirection) {
                    SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                    SwipeToDismissBoxValue.EndToStart -> Alignment.CenterEnd
                    SwipeToDismissBoxValue.Settled -> Alignment.Center
                },
            ) {
                ExpressiveSwipeActionPill(
                    action = activeAction,
                    direction = revealedDirection,
                    isThresholdReached = isThresholdReached,
                    cornerRadius = draggedCornerRadius,
                    pillGapPx = pillGapPx,
                    offsetProvider = {
                        val raw = draggableState.offset
                        if (raw.isNaN()) 0f else raw
                    },
                )
            }
        }

        // Foreground swipeable card with expressive corner morphing
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .offset {
                    val raw = draggableState.offset
                    IntOffset(
                        x = if (raw.isNaN()) 0 else raw.roundToInt(),
                        y = 0,
                    )
                }
                .clip(morphedForegroundShape),
        ) {
            content()
        }
    }
}

@Composable
private fun ExpressiveSwipeActionPill(
    action: SwipeDismissAction,
    direction: SwipeToDismissBoxValue,
    isThresholdReached: Boolean,
    cornerRadius: Dp,
    pillGapPx: Float,
    offsetProvider: () -> Float,
) {
    val density = LocalDensity.current
    val fadeDistancePx = with(density) { 40.dp.toPx() }
    val edgePaddingPx = with(density) {
        (SwipeToDismissDefaults.IconAnchorCenter - SwipeToDismissDefaults.IconSize / 2).toPx()
    }
    val labelMinWidthPx = with(density) { SwipeToDismissDefaults.LabelRevealMinWidth.toPx() }

    val containerColor by animateColorAsState(
        targetValue = if (isThresholdReached) {
            action.colors.activeContainerColor
        } else {
            action.colors.inactiveContainerColor
        },
        animationSpec = SwipeToDismissDefaults.defaultEffectsSpec(),
        label = "swipe_pill_container_color",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isThresholdReached) {
            action.colors.activeContentColor
        } else {
            action.colors.inactiveContentColor
        },
        animationSpec = SwipeToDismissDefaults.defaultEffectsSpec(),
        label = "swipe_pill_content_color",
    )
    val iconScale by animateFloatAsState(
        targetValue = if (isThresholdReached) 1.15f else 0.85f,
        animationSpec = SwipeToDismissDefaults.fastSpatialSpec(),
        label = "swipe_pill_icon_scale",
    )

    val pillShape = RoundedCornerShape(cornerRadius.coerceAtLeast(0.dp))

    Box(
        modifier = Modifier
            .fillMaxHeight()
            .layout { measurable, constraints ->
                val rawOffset = offsetProvider()
                val directionalPx = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> rawOffset.coerceAtLeast(0f)
                    SwipeToDismissBoxValue.EndToStart -> (-rawOffset).coerceAtLeast(0f)
                    SwipeToDismissBoxValue.Settled -> 0f
                }
                val pillWidthPx = (directionalPx - pillGapPx)
                    .roundToInt()
                    .coerceIn(0, constraints.maxWidth)
                val placeable = measurable.measure(
                    constraints.copy(
                        minWidth = pillWidthPx,
                        maxWidth = pillWidthPx,
                    )
                )
                layout(placeable.width, placeable.height) {
                    placeable.placeRelative(0, 0)
                }
            }
            .graphicsLayer {
                val rawOffset = offsetProvider()
                val directionalPx = when (direction) {
                    SwipeToDismissBoxValue.StartToEnd -> rawOffset.coerceAtLeast(0f)
                    SwipeToDismissBoxValue.EndToStart -> (-rawOffset).coerceAtLeast(0f)
                    SwipeToDismissBoxValue.Settled -> 0f
                }
                alpha = ((directionalPx - pillGapPx) / fadeDistancePx).coerceIn(0f, 1f)
            }
            .clip(pillShape)
            .background(containerColor),
    ) {
        // Place the icon (and optional label) centered while the pill is compact, then smoothly
        // anchor near the leading edge once the pill widens beyond 2 * IconAnchorCenter.
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .layout { measurable, constraints ->
                    val availableWidth = constraints.maxWidth
                    val placeable = measurable.measure(
                        constraints.copy(
                            minWidth = 0,
                            maxWidth = availableWidth.coerceAtLeast(0),
                        )
                    )
                    layout(availableWidth, constraints.maxHeight) {
                        val contentWidth = placeable.width
                        val anchorX = when (direction) {
                            SwipeToDismissBoxValue.StartToEnd -> {
                                val centeredX = ((availableWidth - contentWidth) / 2f)
                                    .coerceAtLeast(0f)
                                minOf(centeredX, edgePaddingPx)
                            }
                            SwipeToDismissBoxValue.EndToStart -> {
                                val edgeAlignedX = (availableWidth - edgePaddingPx - contentWidth)
                                    .coerceAtLeast(0f)
                                val centeredX = ((availableWidth - contentWidth) / 2f)
                                    .coerceAtLeast(0f)
                                maxOf(centeredX, edgeAlignedX)
                            }
                            SwipeToDismissBoxValue.Settled -> {
                                ((availableWidth - contentWidth) / 2f).coerceAtLeast(0f)
                            }
                        }
                        val y = ((constraints.maxHeight - placeable.height) / 2f)
                            .roundToInt()
                            .coerceAtLeast(0)
                        placeable.placeRelative(anchorX.roundToInt(), y)
                    }
                },
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = action.icon,
                contentDescription = action.contentDescription,
                modifier = Modifier
                    .size(SwipeToDismissDefaults.IconSize)
                    .graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
                tint = contentColor,
            )
            if (action.label != null) {
                Text(
                    text = action.label,
                    style = MaterialTheme.typography.labelLarge,
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Clip,
                    modifier = Modifier.graphicsLayer {
                        val rawOffset = offsetProvider()
                        val directionalPx = when (direction) {
                            SwipeToDismissBoxValue.StartToEnd -> rawOffset.coerceAtLeast(0f)
                            SwipeToDismissBoxValue.EndToStart -> (-rawOffset).coerceAtLeast(0f)
                            SwipeToDismissBoxValue.Settled -> 0f
                        }
                        val pillWidth = (directionalPx - pillGapPx).coerceAtLeast(0f)
                        alpha = ((pillWidth - labelMinWidthPx * 0.75f) / (labelMinWidthPx * 0.25f))
                            .coerceIn(0f, 1f)
                    },
                )
            }
        }
    }
}
