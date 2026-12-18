package com.ojhdtapp.parabox.ui.message.chat.contents_layout

import androidx.compose.ui.res.stringResource

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Size
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.common.rememberExpressiveImageErrorPainter
import com.ojhdtapp.parabox.ui.message.chat.StackedImageEntry
import com.ojhdtapp.parabox.ui.message.chat.ImagePreviewerState
import com.ojhdtapp.parabox.ui.message.chat.TransformImageView
import kotlinx.coroutines.launch
import kotlin.math.abs

private data class StackCardPose(
    val offsetXDp: Float,
    val offsetYDp: Float,
    val rotationDeg: Float,
    val scale: Float,
    val alpha: Float,
)

private fun cardPoseForDepth(depth: Int, isSentByMe: Boolean): StackCardPose {
    val dir = if (isSentByMe) -1f else 1f
    return when (depth) {
        0 -> StackCardPose(0f, 0f, 0f, 1f, 1f)
        1 -> StackCardPose(dir * 12f, 4f, dir * 5.0f, 0.94f, 0.96f)
        2 -> StackCardPose(-dir * 7f, 8f, -dir * 3.8f, 0.89f, 0.88f)
        else -> StackCardPose(dir * 16f, 11f, dir * 2.6f, 0.84f, 0.74f)
    }
}

/**
 * iMessage-inspired Material Design You interactive photo stack for messages or bursts
 * containing >3 static images.
 *
 * - Collapsed (default): layered fan deck of up to 4 cards with horizontal drag-to-cycle
 *   spring physics, live `1 / N` M3 counter pill, and native [TransformImageView] integration
 *   for shared-element zoom into `MyImagePreviewer`.
 * - Expanded: smooth M3 rounded grid (2 columns for 4 photos, 3 columns for 5+) with every
 *   tile directly wired to `MyImagePreviewer` and a one-tap collapse pill.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ImageStackLayout(
    modifier: Modifier = Modifier,
    stackKey: String,
    images: List<StackedImageEntry>,
    isSentByMe: Boolean,
    previewerState: ImagePreviewerState,
    borderColor: Color = if (isSentByMe) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    },
    onImageClick: (elementId: Long) -> Unit,
    onLongClick: (currentEntry: StackedImageEntry) -> Unit,
    onExpandedChanged: (Boolean) -> Unit = {},
) {
    if (images.isEmpty()) return

    var topIndex by rememberSaveable(stackKey) { mutableIntStateOf(0) }
    var isExpanded by rememberSaveable(stackKey) { mutableStateOf(false) }
    val safeTopIndex = ((topIndex % images.size) + images.size) % images.size

    // Keep the collapsed stack's front card (which hosts TransformImageView) synced with
    // the currently viewed page in MyImagePreviewer so swipe-down / back dismiss always
    // finds a live TransformItemState and animates back to the matching card.
    LaunchedEffect(previewerState.visible, previewerState.currentPage, images) {
        if (!isExpanded && previewerState.visible) {
            val currentKey = previewerState.getKey?.invoke(previewerState.currentPage)
            val matchedIndex = images.indexOfFirst { it.elementId == currentKey }
            if (matchedIndex >= 0 && matchedIndex != safeTopIndex) {
                topIndex = matchedIndex
            }
        }
    }

    val motionScheme = MaterialTheme.motionScheme
    AnimatedContent(
        targetState = isExpanded,
        transitionSpec = {
            (fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                scaleIn(initialScale = 0.94f, animationSpec = motionScheme.defaultSpatialSpec())) togetherWith
                (fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                    scaleOut(targetScale = 0.94f, animationSpec = motionScheme.fastEffectsSpec()))
        },
        label = "image_stack_expand_transition",
        modifier = modifier,
    ) { expanded ->
        if (!expanded) {
            CollapsedPhotoDeck(
                images = images,
                topIndex = safeTopIndex,
                isSentByMe = isSentByMe,
                borderColor = borderColor,
                previewerState = previewerState,
                onCycleTopIndex = { nextIndex -> topIndex = nextIndex },
                onExpandClick = {
                    isExpanded = true
                    onExpandedChanged(true)
                },
                onImageClick = onImageClick,
                onLongClick = onLongClick,
            )
        } else {
            ExpandedPhotoGrid(
                images = images,
                previewerState = previewerState,
                onCollapseClick = {
                    isExpanded = false
                    onExpandedChanged(false)
                },
                onImageClick = onImageClick,
                onLongClick = onLongClick,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun CollapsedPhotoDeck(
    images: List<StackedImageEntry>,
    topIndex: Int,
    isSentByMe: Boolean,
    borderColor: Color,
    previewerState: ImagePreviewerState,
    onCycleTopIndex: (Int) -> Unit,
    onExpandClick: () -> Unit,
    onImageClick: (elementId: Long) -> Unit,
    onLongClick: (StackedImageEntry) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    val cardWidth = 224.dp
    val cardHeight = 264.dp
    val swipeThresholdPx = with(density) { 68.dp.toPx() }
    val flyOutDistancePx = with(density) { 260.dp.toPx() }
    val dragOffsetX = remember { Animatable(0f) }
    var isAnimatingFlyOut by remember { mutableStateOf(false) }

    val visibleDepth = minOf(4, images.size)
    val dragProgress = (abs(dragOffsetX.value) / swipeThresholdPx).coerceIn(0f, 1f)
    val cardBgColor = MaterialTheme.colorScheme.surfaceContainerHigh

    Box(
        modifier = Modifier
            .padding(
                start = if (isSentByMe) 22.dp else 10.dp,
                end = if (isSentByMe) 10.dp else 22.dp,
                top = 8.dp,
                bottom = 14.dp,
            )
            .size(cardWidth, cardHeight),
        contentAlignment = Alignment.Center,
    ) {
        // Draw back-to-front so depth 0 is on top
        for (depth in (visibleDepth - 1) downTo 0) {
            val imageIndex = (topIndex + depth) % images.size
            val entry = images[imageIndex]
            val restPose = cardPoseForDepth(depth, isSentByMe)
            val promotedPose = cardPoseForDepth((depth - 1).coerceAtLeast(0), isSentByMe)

            val currentOffsetXPx = if (depth == 0) {
                dragOffsetX.value
            } else {
                with(density) { lerp(restPose.offsetXDp, promotedPose.offsetXDp, dragProgress).dp.toPx() }
            }
            val currentOffsetYPx = if (depth == 0) {
                0f
            } else {
                with(density) { lerp(restPose.offsetYDp, promotedPose.offsetYDp, dragProgress).dp.toPx() }
            }
            val currentRotation = if (depth == 0) {
                (dragOffsetX.value / with(density) { 18.dp.toPx() }).coerceIn(-16f, 16f)
            } else {
                lerp(restPose.rotationDeg, promotedPose.rotationDeg, dragProgress)
            }
            val currentScale = if (depth == 0) {
                1f
            } else {
                lerp(restPose.scale, promotedPose.scale, dragProgress)
            }
            val currentAlpha = if (depth == 0) {
                (1f - (abs(dragOffsetX.value) / (flyOutDistancePx * 1.4f))).coerceIn(0.65f, 1f)
            } else {
                lerp(restPose.alpha, promotedPose.alpha, dragProgress)
            }

            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .zIndex((visibleDepth - depth).toFloat())
                    .graphicsLayer {
                        translationX = currentOffsetXPx
                        translationY = currentOffsetYPx
                        rotationZ = currentRotation
                        scaleX = currentScale
                        scaleY = currentScale
                        alpha = currentAlpha
                    },
                shape = RoundedCornerShape(22.dp),
                color = cardBgColor,
                border = BorderStroke(3.dp, borderColor),
            ) {
                if (depth == 0) {
                    key(entry.elementId) {
                        val errorPainter = rememberExpressiveImageErrorPainter()
                        val painter = rememberAsyncImagePainter(
                            model = ImageRequest.Builder(context)
                                .data(entry.image.resourceInfo.getModel())
                                .size(Size.ORIGINAL)
                                .crossfade(true)
                                .build(),
                            error = errorPainter,
                            fallback = errorPainter,
                            contentScale = ContentScale.Crop,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(entry.elementId, images.size, topIndex) {
                                    detectHorizontalDragGestures(
                                        onDragEnd = {
                                            if (isAnimatingFlyOut) return@detectHorizontalDragGestures
                                            val offset = dragOffsetX.value
                                            coroutineScope.launch {
                                                if (abs(offset) >= swipeThresholdPx) {
                                                    isAnimatingFlyOut = true
                                                    val swipeSign = if (offset < 0f) -1f else 1f
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    dragOffsetX.animateTo(
                                                        targetValue = swipeSign * flyOutDistancePx,
                                                        animationSpec = tween(durationMillis = 140),
                                                    )
                                                    val nextIndex = (topIndex + 1) % images.size
                                                    onCycleTopIndex(nextIndex)
                                                    dragOffsetX.snapTo(0f)
                                                    isAnimatingFlyOut = false
                                                } else {
                                                    dragOffsetX.animateTo(
                                                        targetValue = 0f,
                                                        animationSpec = spring(
                                                            dampingRatio = Spring.DampingRatioMediumBouncy,
                                                            stiffness = Spring.StiffnessMediumLow,
                                                        ),
                                                    )
                                                }
                                            }
                                        },
                                        onDragCancel = {
                                            if (isAnimatingFlyOut) return@detectHorizontalDragGestures
                                            coroutineScope.launch {
                                                dragOffsetX.animateTo(
                                                    targetValue = 0f,
                                                    animationSpec = spring(
                                                        dampingRatio = Spring.DampingRatioMediumBouncy,
                                                        stiffness = Spring.StiffnessMediumLow,
                                                    ),
                                                )
                                            }
                                        },
                                        onHorizontalDrag = { change, dragAmount ->
                                            if (isAnimatingFlyOut) return@detectHorizontalDragGestures
                                            change.consume()
                                            coroutineScope.launch {
                                                dragOffsetX.snapTo(dragOffsetX.value + dragAmount)
                                            }
                                        },
                                    )
                                }
                                .pointerInput(entry.elementId, onImageClick, onLongClick) {
                                    detectTapGestures(
                                        onTap = { onImageClick(entry.elementId) },
                                        onLongPress = { onLongClick(entry) },
                                    )
                                },
                        ) {
                            val deckMotionScheme = MaterialTheme.motionScheme
                            val isCardLoading = painter.state is coil.compose.AsyncImagePainter.State.Loading ||
                                painter.state is coil.compose.AsyncImagePainter.State.Empty
                            val isCardReady = painter.state is coil.compose.AsyncImagePainter.State.Success ||
                                painter.state is coil.compose.AsyncImagePainter.State.Error
                            val cardAlpha by animateFloatAsState(
                                targetValue = if (isCardReady) 1f else 0f,
                                animationSpec = deckMotionScheme.defaultEffectsSpec(),
                                label = "stack_card_alpha",
                            )
                            val cardScale by animateFloatAsState(
                                targetValue = if (isCardReady) 1f else 0.95f,
                                animationSpec = deckMotionScheme.defaultSpatialSpec(),
                                label = "stack_card_scale",
                            )
                            TransformImageView(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .graphicsLayer {
                                        alpha = cardAlpha
                                        scaleX = cardScale
                                        scaleY = cardScale
                                    },
                                key = entry.elementId,
                                painter = painter,
                                previewerState = previewerState,
                            )
                            AnimatedVisibility(
                                visible = isCardLoading,
                                modifier = Modifier.align(Alignment.Center),
                                enter = fadeIn(animationSpec = deckMotionScheme.fastEffectsSpec()),
                                exit = fadeOut(animationSpec = deckMotionScheme.fastEffectsSpec()) +
                                    scaleOut(
                                        targetScale = 0.78f,
                                        animationSpec = deckMotionScheme.fastSpatialSpec(),
                                    ),
                            ) {
                                ContainedLoadingIndicator(
                                    modifier = Modifier.size(30.dp),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }

                            // M3 counter & expand-to-grid pill badge
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(10.dp)
                                    .clip(CircleShape)
                                    .clickable(onClick = onExpandClick),
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.88f),
                                tonalElevation = 2.dp,
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.GridView,
                                        contentDescription = stringResource(R.string.msg_expand_grid),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "${topIndex + 1} / ${images.size}",
                                        style = MaterialTheme.typography.labelMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                }
                            }
                        }
                    }
                } else {
                    val errorPainter = rememberExpressiveImageErrorPainter()
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(entry.image.resourceInfo.getModel())
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        error = errorPainter,
                        fallback = errorPainter,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }
            }
        }
    }
}

@Composable
private fun ExpandedPhotoGrid(
    images: List<StackedImageEntry>,
    previewerState: ImagePreviewerState,
    onCollapseClick: () -> Unit,
    onImageClick: (elementId: Long) -> Unit,
    onLongClick: (StackedImageEntry) -> Unit,
) {
    val context = LocalContext.current
    val columns = if (images.size == 4) 2 else 3
    val rows = remember(images, columns) { images.chunked(columns) }

    Surface(
        modifier = Modifier
            .widthIn(min = 240.dp, max = 300.dp)
            .padding(vertical = 2.dp),
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        tonalElevation = 1.dp,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(8.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.msg_total_images_count, images.size),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .clickable(onClick = onCollapseClick),
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Outlined.Layers,
                            contentDescription = stringResource(R.string.msg_collapse_stack),
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                rows.forEach { rowEntries ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        rowEntries.forEach { entry ->
                            val errorPainter = rememberExpressiveImageErrorPainter()
                            val painter = rememberAsyncImagePainter(
                                model = ImageRequest.Builder(context)
                                    .data(entry.image.resourceInfo.getModel())
                                    .size(Size.ORIGINAL)
                                    .crossfade(true)
                                    .build(),
                                error = errorPainter,
                                fallback = errorPainter,
                                contentScale = ContentScale.Crop,
                            )
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(12.dp))
                                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                    .pointerInput(entry.elementId, onImageClick, onLongClick) {
                                        detectTapGestures(
                                            onTap = { onImageClick(entry.elementId) },
                                            onLongPress = { onLongClick(entry) },
                                        )
                                    },
                            ) {
                                TransformImageView(
                                    modifier = Modifier.fillMaxSize(),
                                    key = entry.elementId,
                                    painter = painter,
                                    previewerState = previewerState,
                                )
                            }
                        }
                        repeat(columns - rowEntries.size) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}
