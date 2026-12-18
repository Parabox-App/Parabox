package com.ojhdtapp.parabox.ui.message.chat

import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.gestures.snapping.SnapPosition
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.interaction.DragInteraction
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp as lerpColor
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp as lerpDp
import androidx.compose.ui.util.lerp
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Size
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.rememberLottieComposition
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.AnimatedMediaKind
import com.ojhdtapp.parabox.core.util.ExtensionMediaLoader
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.LocalSystemUiController
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.common.rememberExpressiveImageErrorPainter
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.PreviewerLoopingVideoContent
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.PreviewerTgsStickerContent
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import me.saket.telephoto.zoomable.DoubleClickToZoomListener
import me.saket.telephoto.zoomable.ZoomSpec
import me.saket.telephoto.zoomable.coil.ZoomableAsyncImage
import me.saket.telephoto.zoomable.rememberZoomableImageState
import me.saket.telephoto.zoomable.rememberZoomableState
import me.saket.telephoto.zoomable.zoomable

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MyImagePreviewer(
    modifier: Modifier = Modifier,
    state: MessagePageState.ChatDetail,
    layoutType: LayoutType,
    previewerState: ImagePreviewerState,
    onEvent: (e: MessagePageEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val systemUiController = LocalSystemUiController.current

    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    // Retain last non-empty snapshot list so exit transform never flashes empty.
    val liveList = state.imagePreviewerState.imageSnapshotList
    var retainedList by remember { mutableStateOf(liveList) }
    if (previewerState.visible && liveList.isNotEmpty()) {
        retainedList = liveList
    }
    val displayList = if (previewerState.visible) liveList else retainedList

    // Shared-bounds open/close transition state (0f = thumbnail rect, 1f = fullscreen)
    var isMounted by remember { mutableStateOf(previewerState.visible) }
    val openProgress = remember { Animatable(if (previewerState.visible) 1f else 0f) }
    val verticalDragY = remember { Animatable(0f) }
    var activeAnchorRect by remember { mutableStateOf<Rect?>(null) }
    var containerBounds by remember { mutableStateOf(Rect.Zero) }

    LaunchedEffect(previewerState.visible) {
        if (previewerState.visible) {
            isMounted = true
            backProgress.snapTo(0f)
            verticalDragY.snapTo(0f)
            activeAnchorRect = previewerState.boundsForPage(previewerState.targetPage)
            openProgress.snapTo(0f)
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = motionScheme.defaultSpatialSpec(),
            )
        } else if (isMounted) {
            activeAnchorRect = previewerState.boundsForPage(previewerState.currentPage)
            coroutineScope {
                launch {
                    openProgress.animateTo(
                        targetValue = 0f,
                        animationSpec = motionScheme.fastEffectsSpec(),
                    )
                }
                launch {
                    verticalDragY.animateTo(
                        targetValue = 0f,
                        animationSpec = motionScheme.fastEffectsSpec(),
                    )
                }
            }
            isMounted = false
        }
    }

    fun dismissPreviewer() {
        scope.launch {
            previewerState.closeTransform()
            if (layoutType == LayoutType.NORMAL) {
                systemUiController.reset()
            }
        }
    }

    if (previewerState.canClose) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                previewerState.closeTransform()
                if (layoutType == LayoutType.NORMAL) {
                    systemUiController.reset()
                }
            } catch (e: CancellationException) {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    if (!isMounted || displayList.isEmpty()) return

    val pageCount = displayList.size.coerceAtLeast(1)
    val initialPage = previewerState.targetPage.coerceIn(0, pageCount - 1)
    val pagerState = rememberPagerState(
        initialPage = initialPage,
        pageCount = { pageCount },
    )
    val reverseLayout = !state.infoAreaState.expanded

    // Sync pending programmatic page scroll
    val pendingScroll = previewerState.pendingScrollPage
    LaunchedEffect(pendingScroll, pageCount) {
        if (pendingScroll != null && pendingScroll in 0 until pageCount) {
            if (pagerState.currentPage != pendingScroll) {
                pagerState.scrollToPage(pendingScroll)
            }
            previewerState.pendingScrollPage = null
        }
    }

    // Report current page back to previewerState
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page ->
                previewerState.currentPage = page
            }
    }

    val dismissThresholdPx = with(density) { 140.dp.toPx() }
    val maxDragForAlphaPx = with(density) { 320.dp.toPx() }
    var isCurrentPageZoomed by remember { mutableStateOf(false) }

    val p = openProgress.value.coerceIn(0f, 1f)
    val currentBackProgress = backProgress.value
    val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
    val dragFraction = (abs(verticalDragY.value) / maxDragForAlphaPx).coerceIn(0f, 1f)
    val scrimAlpha = (p * (1f - dragFraction * 0.72f) * lerp(1f, 0.4f, currentBackProgress)).coerceIn(0f, 1f)

    val verticalDragState = rememberDraggableState { delta ->
        scope.launch {
            verticalDragY.snapTo(verticalDragY.value + delta)
        }
    }

    val latestShowToolbar by rememberUpdatedState(state.imagePreviewerState.showToolbar)
    val latestOnEvent by rememberUpdatedState(onEvent)
    val toggleToolbar: () -> Unit = remember {
        { latestOnEvent(MessagePageEvent.ExpandImagePreviewerToolbar(!latestShowToolbar)) }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                if (coords.isAttached) {
                    containerBounds = coords.boundsInWindow()
                }
            },
    ) {
        // 1. Full-screen pure black backdrop (fades smoothly with openProgress, never scaled)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = scrimAlpha))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = toggleToolbar,
                ),
        )

        // 2. Main zoomable media pager stage with origin-rect shared-bounds transform
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val anchor = activeAnchorRect
                    val hasValidAnchor = anchor != null && !anchor.isEmpty && !containerBounds.isEmpty
                    val openScale: Float
                    val openTx: Float
                    val openTy: Float
                    val openCornerPx: Float
                    val openAlpha: Float

                    if (hasValidAnchor && anchor != null) {
                        val containerW = containerBounds.width.coerceAtLeast(1f)
                        val containerH = containerBounds.height.coerceAtLeast(1f)
                        val containerCenterX = containerW / 2f
                        val containerCenterY = containerH / 2f
                        val anchorCenterX = (anchor.left - containerBounds.left) + anchor.width / 2f
                        val anchorCenterY = (anchor.top - containerBounds.top) + anchor.height / 2f
                        val startScale = maxOf(anchor.width / containerW, anchor.height / containerH)
                            .coerceIn(0.14f, 1f)
                        openScale = lerp(startScale, 1f, p)
                        openTx = lerp(anchorCenterX - containerCenterX, 0f, p)
                        openTy = lerp(anchorCenterY - containerCenterY, 0f, p)
                        openCornerPx = lerp(20.dp.toPx(), 0f, p)
                        openAlpha = (p * 4.5f).coerceIn(0f, 1f)
                    } else {
                        openScale = lerp(0.88f, 1f, p)
                        openTx = 0f
                        openTy = 0f
                        openCornerPx = lerp(24.dp.toPx(), 0f, p)
                        openAlpha = p
                    }

                    val backScale = lerp(1f, PredictiveBackDefaults.MediaMinScale, currentBackProgress)
                    val dragScale = lerp(1f, 0.82f, dragFraction)
                    val combinedScale = openScale * backScale * dragScale
                    scaleX = combinedScale
                    scaleY = combinedScale
                    translationX = openTx + direction * 24.dp.toPx() * currentBackProgress * p
                    translationY = openTy + verticalDragY.value
                    alpha = openAlpha

                    val cornerPx = maxOf(
                        openCornerPx,
                        lerp(0f, PredictiveBackDefaults.MediaMaxCornerRadius.toPx(), currentBackProgress),
                        lerp(0f, 28.dp.toPx(), dragFraction),
                    )
                    if (cornerPx > 0.5f) {
                        shape = RoundedCornerShape(cornerPx)
                        clip = true
                    }
                }
                .draggable(
                    state = verticalDragState,
                    orientation = Orientation.Vertical,
                    enabled = previewerState.visible && !isCurrentPageZoomed,
                    onDragStopped = { velocity ->
                        if (abs(verticalDragY.value) > dismissThresholdPx || abs(velocity) > 900f) {
                            dismissPreviewer()
                        } else {
                            scope.launch {
                                verticalDragY.animateTo(
                                    targetValue = 0f,
                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                )
                            }
                        }
                    },
                ),
        ) {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxSize(),
                reverseLayout = reverseLayout,
                beyondViewportPageCount = 1,
                pageSpacing = 16.dp,
                userScrollEnabled = previewerState.visible,
                key = { index -> displayList.getOrNull(index)?.elementId ?: index },
            ) { page ->
                val imageItem = displayList.getOrNull(page)
                if (imageItem != null) {
                    val mediaKind = remember(imageItem.image.fileName) {
                        ExtensionMediaLoader.detectAnimatedMediaKind(imageItem.image.fileName)
                    }
                    val zoomableState = rememberZoomableState(
                        zoomSpec = ZoomSpec(maxZoomFactor = 5f),
                    )

                    LaunchedEffect(pagerState.currentPage, page, zoomableState.zoomFraction) {
                        if (pagerState.currentPage == page) {
                            isCurrentPageZoomed = (zoomableState.zoomFraction ?: 0f) > 0.02f
                        }
                    }
                    LaunchedEffect(pagerState.settledPage) {
                        if (pagerState.settledPage != page && (zoomableState.zoomFraction ?: 0f) > 0.01f) {
                            zoomableState.resetZoom(animationSpec = spring(stiffness = Spring.StiffnessMediumLow))
                        }
                    }

                    when (mediaKind) {
                        AnimatedMediaKind.IMAGE -> {
                            val zoomableImageState = rememberZoomableImageState(zoomableState)
                            val errorPainter = rememberExpressiveImageErrorPainter(onDarkSurface = true)
                            val imageRequest = remember(imageItem.elementId, imageItem.image.resourceInfo) {
                                ImageRequest.Builder(context)
                                    .data(imageItem.image.resourceInfo.getModel())
                                    .size(Size.ORIGINAL)
                                    .error(android.graphics.drawable.ColorDrawable(android.graphics.Color.TRANSPARENT))
                                    .build()
                            }
                            Box(
                                modifier = Modifier.fillMaxSize(),
                                contentAlignment = Alignment.Center,
                            ) {
                                ZoomableAsyncImage(
                                    model = imageRequest,
                                    contentDescription = imageItem.image.fileName,
                                    modifier = Modifier.fillMaxSize(),
                                    state = zoomableImageState,
                                    contentScale = ContentScale.Fit,
                                    onClick = { toggleToolbar() },
                                    onDoubleClick = DoubleClickToZoomListener.cycle(maxZoomFactor = 2.8f),
                                )
                                if (!zoomableImageState.isImageDisplayed &&
                                    !zoomableImageState.isPlaceholderDisplayed &&
                                    imageItem.image.resourceInfo.getModel() == null
                                ) {
                                    Image(
                                        painter = errorPainter,
                                        contentDescription = null,
                                        modifier = Modifier.size(160.dp),
                                    )
                                }
                            }
                        }

                        AnimatedMediaKind.LOOPING_VIDEO -> {
                            val isActive = previewerState.visible && abs(pagerState.currentPage - page) <= 1
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zoomable(
                                        state = zoomableState,
                                        onClick = { toggleToolbar() },
                                        onDoubleClick = DoubleClickToZoomListener.cycle(maxZoomFactor = 2.5f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                PreviewerLoopingVideoContent(
                                    model = imageItem.image.resourceInfo.getModel(),
                                    widthPx = imageItem.image.width,
                                    heightPx = imageItem.image.height,
                                    active = isActive,
                                )
                            }
                        }

                        AnimatedMediaKind.TGS_LOTTIE -> {
                            val isActive = previewerState.visible && abs(pagerState.currentPage - page) <= 1
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .zoomable(
                                        state = zoomableState,
                                        onClick = { toggleToolbar() },
                                        onDoubleClick = DoubleClickToZoomListener.cycle(maxZoomFactor = 2.5f),
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                PreviewerTgsStickerContent(
                                    model = imageItem.image.resourceInfo.getModel(),
                                    widthPx = imageItem.image.width,
                                    heightPx = imageItem.image.height,
                                    active = isActive,
                                )
                            }
                        }
                    }
                }
            }
        }

        // 3. MD3 Expressive floating top bar
        val currentItem = displayList.getOrNull(pagerState.currentPage)
        val currentMediaKind = remember(currentItem?.image?.fileName) {
            currentItem?.image?.fileName
                ?.let(ExtensionMediaLoader::detectAnimatedMediaKind)
                ?: AnimatedMediaKind.IMAGE
        }
        val chromeVisible = previewerState.visible &&
            p > 0.6f &&
            state.imagePreviewerState.showToolbar &&
            dragFraction < 0.15f &&
            currentBackProgress < 0.1f

        AnimatedVisibility(
            visible = chromeVisible,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .fillMaxWidth(),
            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + slideInVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                initialOffsetY = { -it / 2 },
            ),
            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + slideOutVertically(
                animationSpec = motionScheme.fastEffectsSpec(),
                targetOffsetY = { -it / 2 },
            ),
        ) {
            ExpressivePreviewerTopBar(
                currentIndex = pagerState.currentPage,
                totalCount = displayList.size,
                mediaKind = currentMediaKind,
                onBack = ::dismissPreviewer,
                onAddMeme = {
                    val image = currentItem?.image
                    if (image != null) {
                        onEvent(MessagePageEvent.AddImagesToMeme(listOf(image)))
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.cannot_locate_img),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onSave = {
                    val image = currentItem?.image
                    if (image != null) {
                        onEvent(MessagePageEvent.SaveImageToLocal(image))
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.cannot_locate_img),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
                onCopy = {
                    val image = currentItem?.image
                    if (image != null) {
                        onEvent(MessagePageEvent.CopyImageToClipboard(image))
                    } else {
                        Toast.makeText(
                            context,
                            context.getString(R.string.cannot_locate_img),
                            Toast.LENGTH_SHORT,
                        ).show()
                    }
                },
            )
        }

        // 4. Center-snapping MD3 Expressive thumbnail filmstrip
        AnimatedVisibility(
            visible = chromeVisible && displayList.size > 1,
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .fillMaxWidth(),
            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + slideInVertically(
                animationSpec = motionScheme.fastSpatialSpec(),
                initialOffsetY = { it / 2 },
            ),
            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + slideOutVertically(
                animationSpec = motionScheme.fastEffectsSpec(),
                targetOffsetY = { it / 2 },
            ),
        ) {
            ExpressivePreviewerThumbnailStrip(
                items = displayList,
                currentIndex = pagerState.currentPage,
                reverseLayout = reverseLayout,
                onSelectIndex = { targetIdx ->
                    if (targetIdx != pagerState.currentPage && targetIdx in displayList.indices) {
                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        scope.launch {
                            if (abs(targetIdx - pagerState.currentPage) > 3) {
                                pagerState.scrollToPage(targetIdx)
                            } else {
                                pagerState.animateScrollToPage(targetIdx)
                            }
                        }
                    }
                },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressivePreviewerTopBar(
    currentIndex: Int,
    totalCount: Int,
    mediaKind: AnimatedMediaKind,
    onBack: () -> Unit,
    onAddMeme: () -> Unit,
    onSave: () -> Unit,
    onCopy: () -> Unit,
) {
    // Expressive dark-media tonal roles derived from current dynamic MaterialTheme colorScheme
    val tonalContainer = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.88f)
    val tonalContent = MaterialTheme.colorScheme.onSecondaryContainer
    val barContainer = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.86f)
    val barContent = MaterialTheme.colorScheme.onSurface
    val primaryActionContainer = MaterialTheme.colorScheme.primaryContainer
    val primaryActionContent = MaterialTheme.colorScheme.onPrimaryContainer
    val subtleBorder = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.32f))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Black.copy(alpha = 0.62f),
                        0.68f to Color.Black.copy(alpha = 0.22f),
                        1.0f to Color.Transparent,
                    ),
                ),
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        // Left: Expressive tonal back button with tactile shape morph
        FilledTonalIconButton(
            onClick = onBack,
            shapes = IconButtonDefaults.shapes(
                shape = CircleShape,
                pressedShape = RoundedCornerShape(14.dp),
            ),
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = barContainer,
                contentColor = barContent,
            ),
            modifier = Modifier
                .align(Alignment.CenterStart)
                .size(46.dp)
                .border(subtleBorder, CircleShape),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                contentDescription = "back",
                modifier = Modifier.size(22.dp),
            )
        }

        // Center: Expressive tonal pill counter
        if (totalCount > 1) {
            Surface(
                modifier = Modifier.align(Alignment.Center),
                shape = CircleShape,
                color = tonalContainer,
                contentColor = tonalContent,
                tonalElevation = 2.dp,
            ) {
                Text(
                    text = "${(currentIndex + 1).coerceIn(1, totalCount)} / $totalCount",
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.Bold,
                        fontFeatureSettings = "tnum",
                    ),
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }

        // Right: Expressive floating toolbar pill with emphasized primary Save button
        Surface(
            modifier = Modifier.align(Alignment.CenterEnd),
            shape = CircleShape,
            color = barContainer,
            contentColor = barContent,
            border = subtleBorder,
            tonalElevation = 2.dp,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                if (mediaKind == AnimatedMediaKind.IMAGE) {
                    FilledTonalIconButton(
                        onClick = onAddMeme,
                        shapes = IconButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = barContent,
                        ),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.FavoriteBorder,
                            contentDescription = stringResource(R.string.add_meme),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    FilledTonalIconButton(
                        onClick = onCopy,
                        shapes = IconButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = RoundedCornerShape(12.dp),
                        ),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = Color.Transparent,
                            contentColor = barContent,
                        ),
                        modifier = Modifier.size(38.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.ContentCopy,
                            contentDescription = stringResource(R.string.msg_copy_image),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
                FilledIconButton(
                    onClick = onSave,
                    shapes = IconButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = RoundedCornerShape(12.dp),
                    ),
                    colors = IconButtonDefaults.filledIconButtonColors(
                        containerColor = primaryActionContainer,
                        contentColor = primaryActionContent,
                    ),
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FileDownload,
                        contentDescription = stringResource(R.string.save_to_local),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressivePreviewerThumbnailStrip(
    items: List<MessagePageState.ImagePreviewerState.ImagePreviewerItem>,
    currentIndex: Int,
    reverseLayout: Boolean,
    onSelectIndex: (Int) -> Unit,
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val hapticFeedback = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val maxThumbWidth = 64.dp
    val minThumbWidth = 40.dp
    val maxThumbHeight = 68.dp
    val minThumbHeight = 54.dp
    val maxSideMargin = 6.dp
    val itemSpacing = 5.dp
    val centeredSlotWidth = maxThumbWidth + maxSideMargin * 2
    val focusRadiusPx = with(density) { 58.dp.toPx() }
    val stepPx = with(density) { (minThumbWidth + itemSpacing).toPx() }
    val activeBorderColor = MaterialTheme.colorScheme.primaryContainer
    val motionScheme = MaterialTheme.motionScheme

    val latestItems by rememberUpdatedState(items)
    val latestCurrentIndex by rememberUpdatedState(currentIndex)
    val latestOnSelectIndex by rememberUpdatedState(onSelectIndex)

    val safeInitial = currentIndex.coerceIn(0, (items.size - 1).coerceAtLeast(0))
    val listState = rememberLazyListState(initialFirstVisibleItemIndex = safeInitial)
    val snapFlingBehavior = rememberSnapFlingBehavior(
        lazyListState = listState,
        snapPosition = SnapPosition.Center,
    )

    // Continuously compute the item currently closest to the viewport center
    val centeredIndex by remember(listState) {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val visibleItems = layoutInfo.visibleItemsInfo
            if (visibleItems.isEmpty()) return@derivedStateOf latestCurrentIndex
            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
            visibleItems.minByOrNull { item ->
                abs((item.offset + item.size / 2f) - viewportCenter)
            }?.index ?: latestCurrentIndex
        }
    }

    // Track explicit user drag interactions so interrupting a programmatic scroll still settles cleanly
    var isProgrammaticScroll by remember { mutableStateOf(false) }
    var hasUserDragged by remember { mutableStateOf(false) }
    var lastHapticIndex by remember { mutableIntStateOf(safeInitial) }

    LaunchedEffect(listState.interactionSource) {
        listState.interactionSource.interactions.collect { interaction ->
            if (interaction is DragInteraction.Start) {
                isProgrammaticScroll = false
                hasUserDragged = true
            }
        }
    }

    // Subtle haptic tick as items glide past center during user scrub
    LaunchedEffect(centeredIndex, listState.isScrollInProgress) {
        if (listState.isScrollInProgress && hasUserDragged && centeredIndex != lastHapticIndex) {
            lastHapticIndex = centeredIndex
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        }
    }

    // When user drag/fling + snap animation settles, auto-select the centered item and jump the pager
    LaunchedEffect(listState) {
        snapshotFlow { listState.isScrollInProgress }
            .distinctUntilChanged()
            .collect { scrolling ->
                if (!scrolling && hasUserDragged) {
                    hasUserDragged = false
                    val settled = centeredIndex
                    if (settled in latestItems.indices && settled != latestCurrentIndex) {
                        latestOnSelectIndex(settled)
                    }
                }
            }
    }

    // Scroll strip smoothly to center targetIndex using exact invariant step distance
    // (minThumbWidth + itemSpacing) so dynamic widening/shrinking of adjacent items
    // never causes LazyRow.animateScrollToItem to overshoot by one item and bounce back.
    suspend fun smoothCenterOn(targetIndex: Int) {
        if (targetIndex !in latestItems.indices) return
        isProgrammaticScroll = true
        try {
            val currentFirst = listState.firstVisibleItemIndex
            val currentOffset = listState.firstVisibleItemScrollOffset
            val pageDiff = targetIndex - currentFirst
            if (abs(pageDiff) > 6) {
                listState.scrollToItem(index = targetIndex, scrollOffset = 0)
            } else {
                val deltaPx = pageDiff * stepPx - currentOffset.toFloat()
                if (abs(deltaPx) > 1f) {
                    listState.animateScrollBy(
                        value = deltaPx,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    )
                }
                if (listState.firstVisibleItemIndex != targetIndex || listState.firstVisibleItemScrollOffset != 0) {
                    listState.scrollToItem(index = targetIndex, scrollOffset = 0)
                }
            }
            lastHapticIndex = targetIndex
        } finally {
            isProgrammaticScroll = false
        }
    }

    // When main pager page changes externally, keep the selected thumbnail centered
    LaunchedEffect(currentIndex, items.size) {
        if (currentIndex in items.indices && !hasUserDragged && !listState.isScrollInProgress && centeredIndex != currentIndex) {
            smoothCenterOn(currentIndex)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color.Transparent,
                        0.36f to Color.Black.copy(alpha = 0.34f),
                        1.0f to Color.Black.copy(alpha = 0.76f),
                    ),
                ),
            )
            .navigationBarsPadding()
            .padding(top = 18.dp, bottom = 14.dp),
    ) {
        val horizontalCenterPadding = ((maxWidth - centeredSlotWidth) / 2f).coerceAtLeast(0.dp)

        LazyRow(
            state = listState,
            reverseLayout = reverseLayout,
            flingBehavior = snapFlingBehavior,
            modifier = Modifier
                .fillMaxWidth()
                .height(74.dp),
            contentPadding = PaddingValues(horizontal = horizontalCenterPadding),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(itemSpacing),
        ) {
            itemsIndexed(
                items = items,
                key = { index, item -> "${item.elementId}_$index" },
            ) { index, item ->
                // Continuous center-proximity focus in [0f, 1f] during scroll
                val focus by remember(listState, index) {
                    derivedStateOf {
                        val layoutInfo = listState.layoutInfo
                        val itemInfo = layoutInfo.visibleItemsInfo.firstOrNull { it.index == index }
                        if (itemInfo == null) {
                            if (index == currentIndex) 1f else 0f
                        } else {
                            val viewportCenter = (layoutInfo.viewportStartOffset + layoutInfo.viewportEndOffset) / 2f
                            val itemCenter = itemInfo.offset + itemInfo.size / 2f
                            val dist = abs(itemCenter - viewportCenter)
                            val raw = (1f - (dist / focusRadiusPx)).coerceIn(0f, 1f)
                            // Smoothstep curve for fluid widening / narrowing as items cross center
                            raw * raw * (3f - 2f * raw)
                        }
                    }
                }

                val itemWidth = lerpDp(minThumbWidth, maxThumbWidth, focus).coerceAtLeast(minThumbWidth)
                val itemHeight = lerpDp(minThumbHeight, maxThumbHeight, focus).coerceAtLeast(minThumbHeight)
                val sideMargin = lerpDp(0.dp, 6.dp, focus).coerceAtLeast(0.dp)
                val cornerRadius = lerpDp(7.dp, 14.dp, focus).coerceAtLeast(0.dp)
                val borderWidth = lerpDp(0.5.dp, 2.5.dp, focus).coerceAtLeast(0.5.dp)
                val borderColor = lerpColor(
                    Color.White.copy(alpha = 0.16f),
                    activeBorderColor,
                    focus,
                )
                val itemAlpha = lerp(0.62f, 1f, focus)
                val shape = RoundedCornerShape(cornerRadius)

                val thumbMediaKind = remember(item.image.fileName) {
                    ExtensionMediaLoader.detectAnimatedMediaKind(item.image.fileName)
                }

                Box(
                    modifier = Modifier
                        .padding(horizontal = sideMargin)
                        .size(width = itemWidth, height = itemHeight)
                        .graphicsLayer { alpha = itemAlpha }
                        .clip(shape)
                        .background(Color(0xFF232428))
                        .border(borderWidth, borderColor, shape)
                        .clickable {
                            scope.launch {
                                smoothCenterOn(index)
                            }
                            onSelectIndex(index)
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    when (thumbMediaKind) {
                        AnimatedMediaKind.TGS_LOTTIE -> {
                            TgsThumbnailImage(
                                model = item.image.resourceInfo.getModel(),
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(3.dp),
                            )
                        }
                        AnimatedMediaKind.LOOPING_VIDEO -> {
                            LoopingVideoThumbnailImage(
                                model = item.image.resourceInfo.getModel(),
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        AnimatedMediaKind.IMAGE -> {
                            val thumbErrorPainter = rememberExpressiveImageErrorPainter(onDarkSurface = true)
                            val thumbPainter = rememberAsyncImagePainter(
                                model = ImageRequest.Builder(context)
                                    .data(item.image.resourceInfo.getModel())
                                    .size(Size(200, 200))
                                    .build(),
                                error = thumbErrorPainter,
                                fallback = thumbErrorPainter,
                            )
                            Image(
                                painter = thumbPainter,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TgsThumbnailImage(
    model: Any?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var lottieJson by remember(model) { mutableStateOf<String?>(null) }

    LaunchedEffect(model) {
        lottieJson = ExtensionMediaLoader.loadTgsJson(context, model)
    }

    val composition by rememberLottieComposition(
        spec = LottieCompositionSpec.JsonString(lottieJson ?: ""),
        cacheKey = if (lottieJson != null) model?.toString() else null,
    )

    if (composition != null) {
        LottieAnimation(
            composition = composition,
            progress = { 0f },
            contentScale = ContentScale.Fit,
            modifier = modifier,
        )
    }
}

@Composable
private fun LoopingVideoThumbnailImage(
    model: Any?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var frameBitmap by remember(model) { mutableStateOf<androidx.compose.ui.graphics.ImageBitmap?>(null) }

    LaunchedEffect(model) {
        frameBitmap = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
            ExtensionMediaLoader.openCachedMedia(context, model)?.use { handle ->
                com.ojhdtapp.parabox.core.util.TgsToGifConverter
                    .extractVideoThumbnail(handle.file, maxDimension = 200)
                    ?.asImageBitmap()
            }
        }
    }

    val bmp = frameBitmap
    if (bmp != null) {
        Image(
            bitmap = bmp,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}
