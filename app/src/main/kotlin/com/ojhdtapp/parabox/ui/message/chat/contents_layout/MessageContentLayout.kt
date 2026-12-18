package com.ojhdtapp.parabox.ui.message.chat.contents_layout

import androidx.compose.ui.res.stringResource

import android.graphics.BitmapFactory
import android.graphics.SurfaceTexture
import android.media.MediaPlayer
import android.view.Surface
import android.view.TextureView
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Subject
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.times
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.graphics.drawable.toBitmap
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.airbnb.lottie.compose.LottieAnimation
import com.airbnb.lottie.compose.LottieCompositionSpec
import com.airbnb.lottie.compose.LottieConstants
import com.airbnb.lottie.compose.rememberLottieComposition
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.common.ExpressiveImageErrorPlaceholder
import com.ojhdtapp.parabox.ui.common.rememberExpressiveImageErrorPainter
import com.ojhdtapp.parabox.core.util.CachedMediaHandle
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.core.graphics.toRect
import coil.compose.AsyncImage
import com.ojhdtapp.parabox.core.util.ExtensionMediaLoader
import com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.parabox.core.util.LocalFileUtil
import com.ojhdtapp.parabox.core.util.audio.AudioPlayer
import com.ojhdtapp.parabox.core.util.audio.AudioRecorder
import com.ojhdtapp.parabox.core.util.audio.AudioWaveformCache
import com.ojhdtapp.parabox.core.util.audio.LocalAudioPlayer
import com.ojhdtapp.parabox.core.util.audio.LocalAudioRecorder
import com.ojhdtapp.parabox.ui.message.chat.AudioRecorderState
import com.ojhdtapp.parabox.core.util.awaitUntilSuccess
import com.ojhdtapp.parabox.core.util.formatAudioTimeMs
import com.ojhdtapp.parabox.core.util.toMSString
import com.ojhdtapp.parabox.core.util.toMediaTimeString
import com.ojhdtapp.parabox.domain.cloud.LocalCloudService
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.ojhdtapp.parabox.ui.message.chat.ImagePreviewerState
import com.ojhdtapp.parabox.ui.message.chat.TransformImageView
import com.ojhdtapp.parabox.ui.message.chat.rememberTransformItemState
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.random.Random

@Composable
fun PlainTextLayout(
    modifier: Modifier = Modifier,
    text: AnnotatedString
) {
    Text(
        modifier = modifier.padding(horizontal = 9.dp, vertical = 9.dp),
        text = text
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ImageLayout(
    modifier: Modifier = Modifier,
    model: Any?,
    widthPx: Int = 0,
    heightPx: Int = 0,
    elementId: Long,
    previewerState: ImagePreviewerState,
    onClick: (elementId: Long) -> Unit,
    onLongClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val motionScheme = MaterialTheme.motionScheme
    val initialSize = remember(widthPx, heightPx, density) {
        if (widthPx > 0 && heightPx > 0) {
            val origW = with(density) { widthPx.toDp() }
            val origH = with(density) { heightPx.toDp() }
            val targetW = origW.coerceIn(128.dp, 300.dp)
            val targetH = (targetW / origW * origH).coerceIn(64.dp, 320.dp)
            targetW to targetH
        } else {
            160.dp to 160.dp
        }
    }
    var targetWidth by remember(model, initialSize) { mutableStateOf(initialSize.first) }
    var targetHeight by remember(model, initialSize) { mutableStateOf(initialSize.second) }

    val rawAnimatedWidth by animateDpAsState(
        targetValue = targetWidth,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "image_bubble_width",
    )
    val rawAnimatedHeight by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "image_bubble_height",
    )
    val boxWidth = rawAnimatedWidth.coerceAtLeast(32.dp)
    val boxHeight = rawAnimatedHeight.coerceAtLeast(32.dp)

    val errorPainter = rememberExpressiveImageErrorPainter()
    val painter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(model)
            .size(coil.size.Size.ORIGINAL)
            .crossfade(false)
            .memoryCacheKey("$elementId")
            .build(),
        error = errorPainter,
        fallback = errorPainter,
        contentScale = ContentScale.Crop,
        onSuccess = { success ->
            val drawable = success.result.drawable
            val iw = drawable.intrinsicWidth
            val ih = drawable.intrinsicHeight
            if (iw > 0 && ih > 0) {
                val origW = with(density) { iw.toDp() }
                val origH = with(density) { ih.toDp() }
                if (origW > 0.dp) {
                    targetWidth = origW.coerceIn(128.dp, 300.dp)
                    targetHeight = (targetWidth / origW * origH).coerceIn(48.dp, 320.dp)
                }
            }
        },
        onError = {
            targetWidth = 168.dp
            targetHeight = 126.dp
        },
    )

    val painterState = painter.state
    val isLoading = painterState is coil.compose.AsyncImagePainter.State.Loading ||
        painterState is coil.compose.AsyncImagePainter.State.Empty
    val isReady = painterState is coil.compose.AsyncImagePainter.State.Success ||
        painterState is coil.compose.AsyncImagePainter.State.Error

    val contentAlpha by animateFloatAsState(
        targetValue = if (isReady) 1f else 0f,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "image_reveal_alpha",
    )
    val contentScale by animateFloatAsState(
        targetValue = if (isReady) 1f else 0.95f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "image_reveal_scale",
    )

    Box(
        modifier = modifier
            .size(boxWidth, boxHeight)
            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
        contentAlignment = Alignment.Center,
    ) {
        TransformImageView(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = contentAlpha
                    scaleX = contentScale
                    scaleY = contentScale
                }
                .pointerInput(elementId, onClick, onLongClick) {
                    detectTapGestures(
                        onTap = { onClick(elementId) },
                        onLongPress = { onLongClick() },
                    )
                },
            key = elementId,
            painter = painter,
            previewerState = previewerState,
        )

        AnimatedVisibility(
            visible = isLoading,
            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                scaleOut(
                    targetScale = 0.78f,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ),
        ) {
            val pulseTransition = rememberInfiniteTransition(label = "image_loading_pulse")
            val pulseAlpha by pulseTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 0.75f,
                animationSpec = infiniteRepeatable(
                    animation = tween(durationMillis = 850),
                    repeatMode = RepeatMode.Reverse,
                ),
                label = "image_loading_pulse_alpha",
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = pulseAlpha)),
                contentAlignment = Alignment.Center,
            ) {
                ContainedLoadingIndicator(
                    modifier = Modifier.size(28.dp),
                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                    indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                )
            }
        }
    }
}

private fun computeAnimatedMediaBoxSize(
    widthPx: Int,
    heightPx: Int,
    defaultDp: Dp,
    minDp: Dp,
    maxDp: Dp,
): Pair<Dp, Dp> {
    if (widthPx <= 0 || heightPx <= 0) return defaultDp to defaultDp
    val ratio = heightPx.toFloat() / widthPx.toFloat()
    val w = defaultDp.coerceIn(minDp, maxDp)
    val h = (w * ratio).coerceIn(minDp, maxDp)
    return w to h
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun TgsStickerLayout(
    modifier: Modifier = Modifier,
    model: Any?,
    widthPx: Int = 0,
    heightPx: Int = 0,
    elementId: Long = 0L,
    previewerState: ImagePreviewerState? = null,
    transformKey: Any = elementId,
    onClick: ((elementId: Long) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val (boxWidth, boxHeight) = remember(widthPx, heightPx) {
        computeAnimatedMediaBoxSize(
            widthPx = widthPx,
            heightPx = heightPx,
            defaultDp = 160.dp,
            minDp = 96.dp,
            maxDp = 220.dp,
        )
    }
    var lottieJson by remember(model) { mutableStateOf<String?>(null) }
    var loadFailed by remember(model) { mutableStateOf(false) }

    LaunchedEffect(model) {
        loadFailed = false
        lottieJson = null
        val json = ExtensionMediaLoader.loadTgsJson(context, model)
        if (json != null) {
            lottieJson = json
        } else {
            loadFailed = true
        }
    }

    val composition by rememberLottieComposition(
        spec = LottieCompositionSpec.JsonString(lottieJson ?: ""),
        cacheKey = if (lottieJson != null) model?.toString() else null,
    )

    val motionScheme = MaterialTheme.motionScheme
    val content: @Composable () -> Unit = {
        AnimatedContent(
            targetState = when {
                lottieJson != null -> 1
                loadFailed -> 2
                else -> 0
            },
            transitionSpec = {
                (fadeIn(animationSpec = motionScheme.defaultEffectsSpec()) +
                    scaleIn(initialScale = 0.92f, animationSpec = motionScheme.fastSpatialSpec())) togetherWith
                    fadeOut(animationSpec = motionScheme.fastEffectsSpec())
            },
            label = "tgs_sticker_state",
            modifier = Modifier.fillMaxSize(),
        ) { target ->
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                when (target) {
                    1 -> {
                        LottieAnimation(
                            composition = composition,
                            iterations = LottieConstants.IterateForever,
                            contentScale = ContentScale.Fit,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    2 -> {
                        ExpressiveImageErrorPlaceholder(
                            modifier = Modifier.fillMaxSize(),
                            compact = true,
                        )
                    }
                    else -> {
                        ContainedLoadingIndicator(
                            modifier = Modifier.size(28.dp),
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }
        }
    }

    val interactiveModifier = modifier
        .size(boxWidth, boxHeight)
        .then(
            if (onClick != null || onLongClick != null) {
                Modifier.pointerInput(elementId, onClick, onLongClick) {
                    detectTapGestures(
                        onTap = { onClick?.invoke(elementId) },
                        onLongPress = { onLongClick?.invoke() },
                    )
                }
            } else {
                Modifier
            }
        )

    if (previewerState != null && elementId != 0L) {
        val itemState = rememberTransformItemState()
        val resolvedW = composition?.bounds?.width()?.takeIf { it > 0 } ?: widthPx.takeIf { it > 0 } ?: 512
        val resolvedH = composition?.bounds?.height()?.takeIf { it > 0 } ?: heightPx.takeIf { it > 0 } ?: 512
        LaunchedEffect(resolvedW, resolvedH) {
            itemState.intrinsicSize = androidx.compose.ui.geometry.Size(resolvedW.toFloat(), resolvedH.toFloat())
        }
        TransformImageView(
            modifier = interactiveModifier,
            key = transformKey,
            itemState = itemState,
            previewerState = previewerState,
        ) {
            content()
        }
    } else {
        Box(
            modifier = interactiveModifier,
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
private fun LoopingVideoTextureView(
    file: java.io.File,
    active: Boolean,
    onVideoSizeChanged: (Int, Int) -> Unit,
    onError: () -> Unit,
) {
    val playerRef = remember(file.absolutePath) { arrayOfNulls<MediaPlayer>(1) }
    val surfaceRef = remember(file.absolutePath) { arrayOfNulls<Surface>(1) }
    val preparedRef = remember(file.absolutePath) { booleanArrayOf(false) }
    val activeState = rememberUpdatedState(active)

    LaunchedEffect(active) {
        val mp = playerRef[0] ?: return@LaunchedEffect
        if (!preparedRef[0]) return@LaunchedEffect
        runCatching {
            if (active && !mp.isPlaying) {
                mp.start()
            } else if (!active && mp.isPlaying) {
                mp.pause()
            }
        }
    }

    DisposableEffect(file.absolutePath) {
        onDispose {
            preparedRef[0] = false
            runCatching { playerRef[0]?.stop() }
            runCatching { playerRef[0]?.release() }
            playerRef[0] = null
            runCatching { surfaceRef[0]?.release() }
            surfaceRef[0] = null
        }
    }

    AndroidView(
        modifier = Modifier.fillMaxSize(),
        factory = { ctx ->
            TextureView(ctx).apply {
                isOpaque = false
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(
                        surfaceTexture: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) {
                        runCatching {
                            preparedRef[0] = false
                            playerRef[0]?.release()
                            surfaceRef[0]?.release()
                            val surface = Surface(surfaceTexture)
                            surfaceRef[0] = surface
                            val mp = MediaPlayer().apply {
                                setDataSource(file.absolutePath)
                                setSurface(surface)
                                setVolume(0f, 0f)
                                isLooping = true
                                setOnVideoSizeChangedListener { _, vw, vh ->
                                    if (vw > 0 && vh > 0) {
                                        onVideoSizeChanged(vw, vh)
                                    }
                                }
                                setOnPreparedListener { player ->
                                    preparedRef[0] = true
                                    if (activeState.value) {
                                        player.start()
                                    }
                                }
                                setOnErrorListener { _, _, _ ->
                                    onError()
                                    true
                                }
                                prepareAsync()
                            }
                            playerRef[0] = mp
                        }.onFailure {
                            onError()
                        }
                    }

                    override fun onSurfaceTextureSizeChanged(
                        surface: SurfaceTexture,
                        width: Int,
                        height: Int,
                    ) = Unit

                    override fun onSurfaceTextureDestroyed(surface: SurfaceTexture): Boolean {
                        preparedRef[0] = false
                        runCatching { playerRef[0]?.stop() }
                        runCatching { playerRef[0]?.release() }
                        playerRef[0] = null
                        runCatching { surfaceRef[0]?.release() }
                        surfaceRef[0] = null
                        return true
                    }

                    override fun onSurfaceTextureUpdated(surface: SurfaceTexture) = Unit
                }
            }
        },
    )
}

@Composable
fun LoopingVideoLayout(
    modifier: Modifier = Modifier,
    model: Any?,
    widthPx: Int = 0,
    heightPx: Int = 0,
    elementId: Long = 0L,
    previewerState: ImagePreviewerState? = null,
    transformKey: Any = elementId,
    onClick: ((elementId: Long) -> Unit)? = null,
    onLongClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    var resolvedWidthPx by remember(model, widthPx) { mutableStateOf(widthPx) }
    var resolvedHeightPx by remember(model, heightPx) { mutableStateOf(heightPx) }
    val (boxWidth, boxHeight) = remember(resolvedWidthPx, resolvedHeightPx) {
        computeAnimatedMediaBoxSize(
            widthPx = resolvedWidthPx,
            heightPx = resolvedHeightPx,
            defaultDp = 200.dp,
            minDp = 96.dp,
            maxDp = 280.dp,
        )
    }

    var cachedHandle by remember(model) { mutableStateOf<CachedMediaHandle?>(null) }
    var loadFailed by remember(model) { mutableStateOf(false) }

    LaunchedEffect(model) {
        loadFailed = false
        val handle = ExtensionMediaLoader.openCachedMedia(context, model)
        if (handle != null) {
            cachedHandle = handle
        } else {
            loadFailed = true
        }
    }

    DisposableEffect(cachedHandle) {
        val handle = cachedHandle
        onDispose {
            handle?.close()
        }
    }

    val posterPainter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(cachedHandle?.file ?: model)
            .crossfade(false)
            .build(),
        contentScale = ContentScale.Crop,
    )

    val isPreviewerCovering = previewerState?.let { it.visible || it.animating } == true

    val content: @Composable () -> Unit = {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp)),
            contentAlignment = Alignment.Center,
        ) {
            val file = cachedHandle?.file
            when {
                file != null -> {
                    Image(
                        painter = posterPainter,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (!isPreviewerCovering) {
                        LoopingVideoTextureView(
                            file = file,
                            active = true,
                            onVideoSizeChanged = { vw, vh ->
                                resolvedWidthPx = vw
                                resolvedHeightPx = vh
                            },
                            onError = { loadFailed = true },
                        )
                    }
                }
                loadFailed -> {
                    ExpressiveImageErrorPlaceholder(
                        modifier = Modifier.fillMaxSize(),
                        compact = true,
                    )
                }
                else -> {
                    CircularProgressIndicator(
                        modifier = Modifier.size(24.dp),
                        strokeWidth = 2.dp,
                    )
                }
            }
        }
    }

    val interactiveModifier = modifier
        .size(boxWidth, boxHeight)
        .then(
            if (onClick != null || onLongClick != null) {
                Modifier.pointerInput(elementId, onClick, onLongClick) {
                    detectTapGestures(
                        onTap = { onClick?.invoke(elementId) },
                        onLongPress = { onLongClick?.invoke() },
                    )
                }
            } else {
                Modifier
            }
        )

    if (previewerState != null && elementId != 0L) {
        val itemState = rememberTransformItemState()
        val intrinsicW = resolvedWidthPx.takeIf { it > 0 } ?: 512
        val intrinsicH = resolvedHeightPx.takeIf { it > 0 } ?: 512
        LaunchedEffect(intrinsicW, intrinsicH) {
            itemState.intrinsicSize = androidx.compose.ui.geometry.Size(intrinsicW.toFloat(), intrinsicH.toFloat())
        }
        TransformImageView(
            modifier = interactiveModifier,
            key = transformKey,
            itemState = itemState,
            previewerState = previewerState,
        ) {
            content()
        }
    } else {
        Box(
            modifier = interactiveModifier,
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}

@Composable
fun PreviewerLoopingVideoContent(
    model: Any?,
    widthPx: Int,
    heightPx: Int,
    active: Boolean,
) {
    val context = LocalContext.current
    var resolvedWidthPx by remember(model, widthPx) { mutableStateOf(widthPx.takeIf { it > 0 } ?: 512) }
    var resolvedHeightPx by remember(model, heightPx) { mutableStateOf(heightPx.takeIf { it > 0 } ?: 512) }

    var cachedHandle by remember(model) { mutableStateOf<CachedMediaHandle?>(null) }
    var loadFailed by remember(model) { mutableStateOf(false) }

    LaunchedEffect(model) {
        loadFailed = false
        val handle = ExtensionMediaLoader.openCachedMedia(context, model)
        if (handle != null) {
            cachedHandle = handle
        } else {
            loadFailed = true
        }
    }

    DisposableEffect(cachedHandle) {
        val handle = cachedHandle
        onDispose {
            handle?.close()
        }
    }

    val posterPainter = rememberAsyncImagePainter(
        model = ImageRequest.Builder(context)
            .data(cachedHandle?.file ?: model)
            .crossfade(false)
            .build(),
        contentScale = ContentScale.Fit,
    )

    val aspectRatio = remember(resolvedWidthPx, resolvedHeightPx) {
        if (resolvedWidthPx > 0 && resolvedHeightPx > 0) {
            (resolvedWidthPx.toFloat() / resolvedHeightPx.toFloat()).coerceIn(0.2f, 5f)
        } else {
            1f
        }
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val fitWidth = if (maxHeight > 0.dp && (maxWidth / maxHeight) > aspectRatio) {
            maxHeight * aspectRatio
        } else {
            maxWidth
        }
        val fitHeight = (fitWidth / aspectRatio).coerceAtMost(maxHeight)
        val file = cachedHandle?.file
        when {
            file != null -> {
                Box(
                    modifier = Modifier.size(width = fitWidth, height = fitHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Image(
                        painter = posterPainter,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        modifier = Modifier.fillMaxSize(),
                    )
                    if (active) {
                        LoopingVideoTextureView(
                            file = file,
                            active = true,
                            onVideoSizeChanged = { vw, vh ->
                                if (vw > 0 && vh > 0) {
                                    resolvedWidthPx = vw
                                    resolvedHeightPx = vh
                                }
                            },
                            onError = { loadFailed = true },
                        )
                    }
                }
            }
            loadFailed -> {
                ExpressiveImageErrorPlaceholder(
                    onDarkSurface = true,
                    showLabel = true,
                )
            }
            else -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    strokeWidth = 2.5.dp,
                )
            }
        }
    }
}

@Composable
fun PreviewerTgsStickerContent(
    model: Any?,
    widthPx: Int,
    heightPx: Int,
    active: Boolean,
) {
    val context = LocalContext.current
    var lottieJson by remember(model) { mutableStateOf<String?>(null) }
    var loadFailed by remember(model) { mutableStateOf(false) }

    LaunchedEffect(model) {
        loadFailed = false
        lottieJson = null
        val json = ExtensionMediaLoader.loadTgsJson(context, model)
        if (json != null) {
            lottieJson = json
        } else {
            loadFailed = true
        }
    }

    val composition by rememberLottieComposition(
        spec = LottieCompositionSpec.JsonString(lottieJson ?: ""),
        cacheKey = if (lottieJson != null) model?.toString() else null,
    )

    val compBounds = composition?.bounds
    val aspectRatio = remember(compBounds, widthPx, heightPx) {
        when {
            compBounds != null && compBounds.width() > 0 && compBounds.height() > 0 ->
                compBounds.width().toFloat() / compBounds.height().toFloat()
            widthPx > 0 && heightPx > 0 ->
                widthPx.toFloat() / heightPx.toFloat()
            else -> 1f
        }.coerceIn(0.2f, 5f)
    }

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val fitWidth = if (maxHeight > 0.dp && (maxWidth / maxHeight) > aspectRatio) {
            maxHeight * aspectRatio
        } else {
            maxWidth
        }
        val fitHeight = (fitWidth / aspectRatio).coerceAtMost(maxHeight)
        when {
            lottieJson != null -> {
                LottieAnimation(
                    composition = composition,
                    isPlaying = active,
                    iterations = LottieConstants.IterateForever,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier.size(width = fitWidth, height = fitHeight),
                )
            }
            loadFailed -> {
                ExpressiveImageErrorPlaceholder(
                    onDarkSurface = true,
                    showLabel = true,
                )
            }
            else -> {
                CircularProgressIndicator(
                    modifier = Modifier.size(32.dp),
                    strokeWidth = 2.5.dp,
                )
            }
        }
    }
}

@Composable
fun AudioLayout(
    modifier: Modifier = Modifier,
    elementId: Long,
    resourceInfo: ParaboxResourceInfo,
    lengthSeconds: Long,
    fileName: String? = null,
    textColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    isSentByMe: Boolean = false,
    animatePlayButtonEntrance: Boolean = false,
    onPlayButtonEntranceConsumed: () -> Unit = {},
) {
    val player = LocalAudioPlayer.current
    val hapticFeedback = LocalHapticFeedback.current
    val globalState by player.playbackState.collectAsState()

    val resourceModelKey = remember(resourceInfo) {
        resourceInfo.getModel()?.toString().orEmpty()
    }
    val itemKey = remember(elementId, resourceModelKey) {
        "$elementId:$resourceModelKey"
    }
    val isActive = globalState.activeKey == itemKey
    val status = if (isActive) globalState.status else AudioPlayer.PlayStatus.Idle
    val fallbackDurationMs = remember(lengthSeconds) {
        (lengthSeconds.coerceAtLeast(0L) * 1000L).coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
    val effectiveDurationMs = if (isActive && globalState.durationMs > 0) {
        globalState.durationMs
    } else {
        fallbackDurationMs
    }
    val currentPositionMs = if (isActive) globalState.positionMs else 0

    var isScrubbing by remember(itemKey) { mutableStateOf(false) }
    var scrubFraction by remember(itemKey) { mutableFloatStateOf(0f) }
    var bubbleWidthPx by remember { mutableIntStateOf(1) }

    var playButtonVisible by remember(itemKey) { mutableStateOf(!animatePlayButtonEntrance) }
    LaunchedEffect(itemKey, animatePlayButtonEntrance) {
        if (animatePlayButtonEntrance && !playButtonVisible) {
            playButtonVisible = true
            kotlinx.coroutines.delay(380L)
            onPlayButtonEntranceConsumed()
        } else if (!animatePlayButtonEntrance && !playButtonVisible) {
            playButtonVisible = true
        }
    }

    val baseFraction = if (effectiveDurationMs > 0) {
        (currentPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val displayedFraction = if (isScrubbing) scrubFraction else baseFraction
    val displayedPositionMs = if (isScrubbing && effectiveDurationMs > 0) {
        (scrubFraction * effectiveDurationMs).roundToInt().coerceIn(0, effectiveDurationMs)
    } else {
        currentPositionMs
    }

    val bubbleWidthDp = remember(lengthSeconds) {
        val ratio = (lengthSeconds.coerceIn(2L, 60L) - 2L) / 58f
        (196f + ratio * 60f).dp
    }
    val waveformBars = remember(elementId, resourceModelKey) {
        AudioWaveformCache.get(resourceModelKey) ?: run {
            val rng = Random(elementId xor 0x5A3C9E1BL)
            List(AudioRecorder.WAVEFORM_BAR_COUNT) { idx ->
                val envelope = 0.65f + 0.35f * kotlin.math.sin((idx + 1) * Math.PI / 29.0).toFloat()
                (0.24f + rng.nextFloat() * 0.76f) * envelope
            }
        }
    }

    val buttonContainerColor = if (isSentByMe) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val buttonContentColor = if (isSentByMe) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondary
    }
    val activeBarColor = if (isSentByMe) {
        MaterialTheme.colorScheme.primary
    } else {
        MaterialTheme.colorScheme.secondary
    }
    val inactiveBarColor = textColor.copy(alpha = 0.26f)

    Row(
        modifier = modifier
            .width(bubbleWidthDp)
            .onSizeChanged { size ->
                if (size.width > 0) bubbleWidthPx = size.width
            }
            .pointerInput(itemKey, effectiveDurationMs, resourceInfo) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        if (effectiveDurationMs > 0) {
                            isScrubbing = true
                            scrubFraction = baseFraction
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (effectiveDurationMs > 0) {
                            change.consume()
                            val delta = dragAmount / bubbleWidthPx.coerceAtLeast(1).toFloat()
                            scrubFraction = (scrubFraction + delta).coerceIn(0f, 1f)
                        }
                    },
                    onDragEnd = {
                        if (isScrubbing && effectiveDurationMs > 0) {
                            val targetMs = (scrubFraction * effectiveDurationMs).roundToInt()
                                .coerceIn(0, effectiveDurationMs)
                            isScrubbing = false
                            player.seekTo(
                                itemKey = itemKey,
                                positionMs = targetMs,
                                resourceInfo = resourceInfo,
                                fallbackDurationSec = lengthSeconds,
                                fileName = fileName,
                            )
                        } else {
                            isScrubbing = false
                        }
                    },
                    onDragCancel = {
                        isScrubbing = false
                    },
                )
            }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        AnimatedVisibility(
            visible = playButtonVisible,
            enter = expandHorizontally(
                expandFrom = Alignment.Start,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            ) + fadeIn(tween(220)) + scaleIn(
                initialScale = 0.72f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            ),
            exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(tween(150)),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Surface(
                    modifier = Modifier.size(40.dp),
                    shape = CircleShape,
                    color = buttonContainerColor,
                    contentColor = buttonContentColor,
                    onClick = {
                        player.togglePlayPause(
                            itemKey = itemKey,
                            resourceInfo = resourceInfo,
                            fallbackDurationSec = lengthSeconds,
                            fileName = fileName,
                        )
                    },
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Crossfade(targetState = status, label = "audio_play_status") { s ->
                            when (s) {
                                AudioPlayer.PlayStatus.Loading -> {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(20.dp),
                                        color = buttonContentColor,
                                        strokeWidth = 2.dp,
                                    )
                                }
                                AudioPlayer.PlayStatus.Playing -> {
                                    Icon(
                                        modifier = Modifier.size(22.dp),
                                        imageVector = Icons.Outlined.Pause,
                                        contentDescription = "pause",
                                    )
                                }
                                AudioPlayer.PlayStatus.Error -> {
                                    Icon(
                                        modifier = Modifier.size(22.dp),
                                        imageVector = Icons.Outlined.Replay,
                                        contentDescription = "retry",
                                    )
                                }
                                AudioPlayer.PlayStatus.Idle,
                                AudioPlayer.PlayStatus.Paused -> {
                                    Icon(
                                        modifier = Modifier.size(22.dp),
                                        imageVector = Icons.Outlined.PlayArrow,
                                        contentDescription = "play",
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.width(10.dp))
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            // Interactive M3 waveform progress track
            Canvas(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(26.dp)
                    .pointerInput(itemKey, effectiveDurationMs, resourceInfo) {
                        detectTapGestures { offset ->
                            if (effectiveDurationMs > 0 && size.width > 0) {
                                val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                val targetMs = (fraction * effectiveDurationMs).roundToInt()
                                    .coerceIn(0, effectiveDurationMs)
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                player.seekTo(
                                    itemKey = itemKey,
                                    positionMs = targetMs,
                                    resourceInfo = resourceInfo,
                                    fallbackDurationSec = lengthSeconds,
                                    fileName = fileName,
                                )
                            }
                        }
                    }
            ) {
                val count = waveformBars.size
                if (count == 0 || size.width <= 0f || size.height <= 0f) return@Canvas
                val slotWidth = size.width / count.toFloat()
                val barWidth = (slotWidth * 0.56f).coerceIn(2.dp.toPx(), 4.dp.toPx())
                val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
                val progressX = displayedFraction * size.width

                waveformBars.forEachIndexed { idx, amp ->
                    val centerX = idx * slotWidth + slotWidth / 2f
                    val isPlayed = centerX <= progressX && (displayedFraction > 0f)
                    val isHead = isScrubbing && abs(centerX - progressX) <= slotWidth * 0.7f
                    val barHeight = (size.height * amp).coerceAtLeast(4.dp.toPx())
                    val top = (size.height - barHeight) / 2f
                    drawRoundRect(
                        color = if (isPlayed || isHead) activeBarColor else inactiveBarColor,
                        topLeft = Offset(centerX - barWidth / 2f, top),
                        size = Size(if (isHead) barWidth * 1.25f else barWidth, barHeight),
                        cornerRadius = corner,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                val timeLabel = when {
                    status == AudioPlayer.PlayStatus.Error ->
                        globalState.errorMessage ?: stringResource(R.string.msg_audio_play_failed_retry)
                    status == AudioPlayer.PlayStatus.Loading && effectiveDurationMs <= 0 ->
                        stringResource(R.string.msg_loading)
                    isScrubbing || status == AudioPlayer.PlayStatus.Playing || status == AudioPlayer.PlayStatus.Paused -> {
                        if (effectiveDurationMs > 0) {
                            "${displayedPositionMs.formatAudioTimeMs()} / ${effectiveDurationMs.formatAudioTimeMs()}"
                        } else {
                            displayedPositionMs.formatAudioTimeMs()
                        }
                    }
                    effectiveDurationMs > 0 -> effectiveDurationMs.formatAudioTimeMs()
                    else -> "0:00"
                }
                Text(
                    text = timeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = if (status == AudioPlayer.PlayStatus.Error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        textColor.copy(alpha = 0.78f)
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

/**
 * Live outgoing voice recording bubble shown at the bottom of the chat while the user
 * holds to record (`Recording` / `Confirmed`) and while previewing (`Done`).
 * Matches the outgoing [AudioLayout] bubble geometry and animates the Play/Pause button
 * into view on the left once recording finishes.
 */
@Composable
fun LiveRecordingAudioBubble(
    modifier: Modifier = Modifier,
    recorderState: AudioRecorderState,
    recordedAudioFile: java.io.File?,
    recordedDurationMs: Long,
) {
    val audioRecorder = LocalAudioRecorder.current
    val player = LocalAudioPlayer.current
    val hapticFeedback = LocalHapticFeedback.current
    val liveState by audioRecorder.recordingState.collectAsState()
    val globalPlayerState by player.playbackState.collectAsState()

    val isDone = recorderState is AudioRecorderState.Done && recordedAudioFile != null
    val isConfirmed = recorderState is AudioRecorderState.Confirmed
    val elapsedMs = if (isDone) recordedDurationMs.coerceAtLeast(liveState.elapsedMs) else liveState.elapsedMs
    val elapsedSec = ((elapsedMs + 500L) / 1000L).coerceAtLeast(0L)

    val targetWidthDp = remember(elapsedSec) {
        val ratio = (elapsedSec.coerceIn(2L, 60L) - 2L) / 58f
        (196f + ratio * 60f).dp
    }
    val bubbleWidthDp by animateDpAsState(
        targetValue = targetWidthDp,
        animationSpec = spring(stiffness = Spring.StiffnessLow),
        label = "live_recording_bubble_width",
    )

    val previewResourceInfo = remember(recordedAudioFile) {
        recordedAudioFile?.let {
            ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(android.net.Uri.fromFile(it))
        }
    }
    val previewItemKey = remember(recordedAudioFile) {
        "recording_preview:${recordedAudioFile?.absolutePath.orEmpty()}"
    }
    val isPreviewActive = isDone && globalPlayerState.activeKey == previewItemKey
    val playStatus = if (isPreviewActive) globalPlayerState.status else AudioPlayer.PlayStatus.Idle
    val effectiveDurationMs = if (isPreviewActive && globalPlayerState.durationMs > 0) {
        globalPlayerState.durationMs
    } else {
        elapsedMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt()
    }
    val currentPositionMs = if (isPreviewActive) globalPlayerState.positionMs else 0
    val playedFraction = if (isDone && effectiveDurationMs > 0) {
        (currentPositionMs.toFloat() / effectiveDurationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val bubbleBg = MaterialTheme.colorScheme.primaryContainer
    val borderColor = if (isConfirmed) MaterialTheme.colorScheme.primary else bubbleBg
    val textColor = MaterialTheme.colorScheme.onPrimaryContainer
    val activeBarColor = MaterialTheme.colorScheme.primary
    val inactiveBarColor = textColor.copy(alpha = 0.26f)

    val pulseTransition = rememberInfiniteTransition(label = "recording_dot_pulse")
    val pulseAlpha by pulseTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 650),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "recording_dot_alpha",
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(bottom = 16.dp),
        horizontalArrangement = Arrangement.End,
        verticalAlignment = Alignment.Bottom,
    ) {
        Surface(
            shape = RoundedCornerShape(24.dp),
            border = BorderStroke(if (isConfirmed) 2.dp else 3.dp, borderColor),
            color = bubbleBg,
        ) {
            Row(
                modifier = Modifier
                    .width(bubbleWidthDp)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                AnimatedVisibility(
                    visible = isDone && previewResourceInfo != null,
                    enter = expandHorizontally(
                        expandFrom = Alignment.Start,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ) + fadeIn(tween(220)) + scaleIn(
                        initialScale = 0.72f,
                        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                    ),
                    exit = shrinkHorizontally(shrinkTowards = Alignment.Start) + fadeOut(tween(150)),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            modifier = Modifier.size(40.dp),
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                            onClick = {
                                previewResourceInfo?.let { res ->
                                    player.togglePlayPause(
                                        itemKey = previewItemKey,
                                        resourceInfo = res,
                                        fallbackDurationSec = elapsedSec.coerceAtLeast(1L),
                                        fileName = recordedAudioFile?.name,
                                    )
                                }
                            },
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Crossfade(targetState = playStatus, label = "recording_preview_play_status") { s ->
                                    when (s) {
                                        AudioPlayer.PlayStatus.Loading -> {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(20.dp),
                                                color = MaterialTheme.colorScheme.onPrimary,
                                                strokeWidth = 2.dp,
                                            )
                                        }
                                        AudioPlayer.PlayStatus.Playing -> {
                                            Icon(
                                                modifier = Modifier.size(22.dp),
                                                imageVector = Icons.Outlined.Pause,
                                                contentDescription = "pause",
                                            )
                                        }
                                        AudioPlayer.PlayStatus.Error -> {
                                            Icon(
                                                modifier = Modifier.size(22.dp),
                                                imageVector = Icons.Outlined.Replay,
                                                contentDescription = "retry",
                                            )
                                        }
                                        AudioPlayer.PlayStatus.Idle,
                                        AudioPlayer.PlayStatus.Paused -> {
                                            Icon(
                                                modifier = Modifier.size(22.dp),
                                                imageVector = Icons.Outlined.PlayArrow,
                                                contentDescription = "play",
                                            )
                                        }
                                    }
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(10.dp))
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    val bars = liveState.liveBars
                    val totalSlots = AudioRecorder.WAVEFORM_BAR_COUNT
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .pointerInput(isDone, previewItemKey, effectiveDurationMs, previewResourceInfo) {
                                if (!isDone || previewResourceInfo == null) return@pointerInput
                                detectTapGestures { offset ->
                                    if (effectiveDurationMs > 0 && size.width > 0) {
                                        val fraction = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                        val targetMs = (fraction * effectiveDurationMs).roundToInt()
                                            .coerceIn(0, effectiveDurationMs)
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        player.seekTo(
                                            itemKey = previewItemKey,
                                            positionMs = targetMs,
                                            resourceInfo = previewResourceInfo,
                                            fallbackDurationSec = elapsedSec.coerceAtLeast(1L),
                                            fileName = recordedAudioFile?.name,
                                        )
                                    }
                                }
                            },
                    ) {
                        if (size.width <= 0f || size.height <= 0f) return@Canvas
                        val slotWidth = size.width / totalSlots.toFloat()
                        val barWidth = (slotWidth * 0.56f).coerceIn(2.dp.toPx(), 4.dp.toPx())
                        val corner = CornerRadius(barWidth / 2f, barWidth / 2f)
                        val progressX = playedFraction * size.width

                        for (idx in 0 until totalSlots) {
                            val centerX = idx * slotWidth + slotWidth / 2f
                            val hasSample = idx < bars.size
                            val amp = if (hasSample) bars[idx] else 0.14f
                            val barHeight = (size.height * amp).coerceAtLeast(4.dp.toPx())
                            val top = (size.height - barHeight) / 2f
                            val color = if (isDone) {
                                val isPlayed = centerX <= progressX && playedFraction > 0f
                                if (isPlayed) activeBarColor else inactiveBarColor
                            } else {
                                if (hasSample) activeBarColor else inactiveBarColor
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(centerX - barWidth / 2f, top),
                                size = Size(barWidth, barHeight),
                                cornerRadius = corner,
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            if (!isDone) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(
                                            (if (isConfirmed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.error)
                                                .copy(alpha = pulseAlpha)
                                        ),
                                )
                            }
                            val timeLabel = if (isDone && (playStatus == AudioPlayer.PlayStatus.Playing || playStatus == AudioPlayer.PlayStatus.Paused)) {
                                "${currentPositionMs.formatAudioTimeMs()} / ${effectiveDurationMs.formatAudioTimeMs()}"
                            } else {
                                elapsedMs.coerceAtMost(Int.MAX_VALUE.toLong()).toInt().formatAudioTimeMs()
                            }
                            Text(
                                text = timeLabel,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = textColor.copy(alpha = 0.78f),
                                maxLines = 1,
                            )
                        }
                        if (isConfirmed) {
                            Text(
                                text = stringResource(R.string.msg_release_to_send),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary,
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FileLayout(
    modifier: Modifier = Modifier,
    file: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile,
    transferTask: com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity? = null,
    textColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    val safeName = file.name.ifBlank { stringResource(R.string.msg_unknown_file) }
    val ext = file.extension.ifBlank { safeName.substringAfterLast('.', "") }
    val status = transferTask?.status
    val isActive = status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.RUNNING ||
        status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.PENDING
    val isPaused = status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.PAUSED
    val isCompleted = status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED &&
        !transferTask?.localUri.isNullOrBlank()
    val progress = if (transferTask != null && transferTask.totalBytes > 0L) {
        (transferTask.transferredBytes.toFloat() / transferTask.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        -1f
    }

    Column(
        modifier = modifier
            .width(240.dp)
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(file, transferTask?.status) {
                detectTapGestures(
                    onTap = { onClick() },
                    onLongPress = { onLongClick() },
                )
            }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.65f),
                modifier = Modifier.size(42.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = com.ojhdtapp.parabox.ui.file.fileIconForExtension(ext),
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = safeName,
                    color = textColor,
                    style = MaterialTheme.typography.titleSmall,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                val statusText = buildString {
                    if (file.size > 0L) {
                        append(com.ojhdtapp.parabox.core.util.FileUtil.formatFileSize(file.size))
                    }
                    val suffix = when {
                        isActive && progress >= 0f -> stringResource(R.string.msg_downloading_percent, (progress * 100).toInt())
                        isActive -> stringResource(R.string.msg_downloading_dots)
                        isPaused -> stringResource(R.string.msg_paused_tap_resume)
                        isCompleted -> stringResource(R.string.msg_downloaded_tap_open)
                        status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.FAILED -> stringResource(R.string.msg_download_failed_tap_retry)
                        else -> stringResource(R.string.msg_tap_to_download)
                    }
                    if (isNotEmpty()) append(" · ")
                    append(suffix)
                }
                Text(
                    text = statusText,
                    color = textColor.copy(alpha = 0.78f),
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        if (isActive || isPaused) {
            com.ojhdtapp.parabox.ui.file.MaterialYouWavyProgressIndicator(
                progress = if (progress >= 0f) progress else 0f,
                isRunning = isActive,
                activeColor = textColor,
                trackColor = textColor.copy(alpha = 0.22f),
                modifier = Modifier.fillMaxWidth(),
            )
        }
    }
}

@Composable
fun VideoLayout(
    modifier: Modifier = Modifier,
    video: ParaboxVideo,
    elementId: Long = 0L,
    onClick: (android.graphics.Rect?) -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val explicitThumbModel: Any? = remember(video.thumbnailResourceInfo) {
        video.thumbnailResourceInfo?.getModel()
    }
    val localVideoUri: android.net.Uri? = remember(video.resourceInfo) {
        when (val res = video.resourceInfo) {
            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> res.uri
            is ParaboxResourceInfo.ParaboxSyncedInfo ->
                (res.local as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
            else -> null
        }
    }
    val localPreview by produceState(
        initialValue = if (explicitThumbModel == null && localVideoUri != null) {
            VideoMetadataUtil.getCachedLocalVideoPreview(localVideoUri)
        } else {
            null
        },
        key1 = explicitThumbModel,
        key2 = localVideoUri,
    ) {
        value = if (explicitThumbModel == null && localVideoUri != null) {
            VideoMetadataUtil.getCachedLocalVideoPreview(localVideoUri)
                ?: kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.IO) {
                    VideoMetadataUtil.extractLocalVideoPreview(context, localVideoUri)
                }
        } else {
            null
        }
    }

    val effectiveWidth = video.width.takeIf { it > 0 } ?: localPreview?.width ?: 0
    val effectiveHeight = video.height.takeIf { it > 0 } ?: localPreview?.height ?: 0
    val effectiveDurationMs = video.length.takeIf { it > 0L } ?: localPreview?.durationMs ?: 0L

    val boxSize = remember(effectiveWidth, effectiveHeight) {
        if (effectiveWidth > 0 && effectiveHeight > 0) {
            val ratio = effectiveWidth.toFloat() / effectiveHeight.toFloat()
            if (ratio >= 1f) {
                val w = 240.dp
                val h = (240f / ratio).dp.coerceIn(112.dp, 240.dp)
                w to h
            } else {
                val h = 260.dp
                val w = (260f * ratio).dp.coerceIn(140.dp, 240.dp)
                w to h
            }
        } else {
            220.dp to 132.dp
        }
    }

    val thumbnailModel: Any? = remember(explicitThumbModel, localVideoUri, video.resourceInfo) {
        if (explicitThumbModel != null) {
            explicitThumbModel
        } else if (localVideoUri != null) {
            localVideoUri
        } else {
            when (val res = video.resourceInfo) {
                is ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo -> {
                    if (res.url.contains("/media/qq_video_")) {
                        res.url.replace("/media/qq_video_", "/media/qq_video_thumb_")
                    } else {
                        null
                    }
                }
                else -> null
            }
        }
    }
    val hasThumbnail = localPreview?.thumbnail != null || thumbnailModel != null

    var boundsRect by remember { mutableStateOf<android.graphics.Rect?>(null) }

    Box(
        modifier = modifier
            .size(width = boxSize.first, height = boxSize.second)
            .clip(RoundedCornerShape(16.dp))
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color(0xFF23272F), Color(0xFF14171C))
                )
            )
            .onGloballyPositioned { coords ->
                boundsRect = coords.boundsInWindow().toAndroidRectF().toRect()
            }
            .pointerInput(video, elementId) {
                detectTapGestures(
                    onTap = { onClick(boundsRect) },
                    onLongPress = { onLongClick() },
                )
            },
    ) {
        val extractedBitmap = localPreview?.thumbnail
        if (extractedBitmap != null) {
            androidx.compose.foundation.Image(
                bitmap = extractedBitmap.asImageBitmap(),
                contentDescription = video.fileName ?: stringResource(R.string.msg_video_thumbnail),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        } else if (thumbnailModel != null) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(thumbnailModel)
                    .crossfade(true)
                    .memoryCacheKey("video_thumb_${elementId}_${thumbnailModel.hashCode()}")
                    .apply {
                        if (explicitThumbModel == null && localVideoUri != null) {
                            decoderFactory { result, options, _ ->
                                coil.decode.VideoFrameDecoder(result.source, options)
                            }
                        }
                    }
                    .build(),
                contentDescription = video.fileName ?: stringResource(R.string.msg_video_thumbnail),
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        // Subtle bottom scrim for duration legibility
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .align(Alignment.BottomCenter)
                .background(
                    Brush.verticalGradient(
                        colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f))
                    )
                ),
        )

        // Center translucent play button
        Box(
            modifier = Modifier
                .size(48.dp)
                .align(Alignment.Center)
                .clip(CircleShape)
                .background(Color.Black.copy(alpha = 0.52f)),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Icons.Outlined.PlayArrow,
                contentDescription = stringResource(R.string.msg_play_video),
                tint = Color.White,
                modifier = Modifier.size(30.dp),
            )
        }

        // Subtle bottom-start filename label when no thumbnail is available (e.g. remote video file)
        if (!hasThumbnail && !video.fileName.isNullOrBlank()) {
            Text(
                text = video.fileName.orEmpty(),
                color = Color.White.copy(alpha = 0.85f),
                style = MaterialTheme.typography.labelSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(
                        start = 10.dp,
                        end = if (effectiveDurationMs > 0L) 60.dp else 10.dp,
                        bottom = 8.dp,
                    ),
            )
        }

        // Bottom-end duration badge
        if (effectiveDurationMs > 0L) {
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(8.dp),
                shape = RoundedCornerShape(8.dp),
                color = Color.Black.copy(alpha = 0.62f),
            ) {
                Text(
                    text = VideoMetadataUtil.formatDuration(effectiveDurationMs),
                    color = Color.White,
                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                )
            }
        }
    }
}

@Composable
fun LocationLayout(
    modifier: Modifier = Modifier,
    name: String? = null,
    description: String? = null,
    latitude: Double = 0.0,
    longitude: Double = 0.0,
    textColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    onClick: (() -> Unit)? = null,
) {
    val context = LocalContext.current
    val apiKey = remember(context) {
        com.ojhdtapp.parabox.core.util.MapExternalLauncher.readMapsStaticApiKey(context)
    }
    val staticMapUrl = remember(latitude, longitude, apiKey) {
        com.ojhdtapp.parabox.core.util.MapExternalLauncher.buildStaticMapUrl(
            latitude = latitude,
            longitude = longitude,
            apiKey = apiKey,
        )
    }
    var mapLoadFailed by remember(staticMapUrl) { mutableStateOf(false) }

    val titleText = name?.trim()?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.msg_location_info)
    val coordText = remember(latitude, longitude) {
        String.format(java.util.Locale.US, "%.5f, %.5f", latitude, longitude)
    }
    val subtitleText = description?.trim()?.takeIf { it.isNotEmpty() && it != titleText } ?: coordText
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }

    Column(
        modifier = modifier
            .width(240.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(clickModifier),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(130.dp)
                .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            contentAlignment = Alignment.Center,
        ) {
            if (staticMapUrl != null && !mapLoadFailed) {
                coil.compose.AsyncImage(
                    model = coil.request.ImageRequest.Builder(context)
                        .data(staticMapUrl)
                        .crossfade(true)
                        .build(),
                    contentDescription = titleText,
                    contentScale = androidx.compose.ui.layout.ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                    onError = { mapLoadFailed = true },
                )
            } else {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                    modifier = Modifier.padding(12.dp),
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Outlined.LocationOn,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = coordText,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    )
                }
            }
        }
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = titleText,
                style = MaterialTheme.typography.titleSmall,
                color = textColor,
                maxLines = 1,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
            Text(
                text = subtitleText,
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun QuoteReplyLayout(
    modifier: Modifier = Modifier,
    senderName: String? = null,
    summary: String = "",
    textColor: Color = MaterialTheme.colorScheme.onSecondaryContainer,
    onClick: (() -> Unit)? = null,
) {
    val cleanSender = senderName?.trim().orEmpty()
    val cleanSummary = summary.trim()
    val clickModifier = if (onClick != null) {
        Modifier.clickable(onClick = onClick)
    } else {
        Modifier
    }
    Row(
        modifier = modifier
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(textColor.copy(alpha = 0.08f))
            .then(clickModifier)
            .height(IntrinsicSize.Min)
            .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Box(
            modifier = Modifier
                .width(3.dp)
                .fillMaxHeight()
                .clip(RoundedCornerShape(2.dp))
                .background(textColor.copy(alpha = 0.55f))
        )
        Spacer(modifier = Modifier.width(8.dp))
        Column {
            if (cleanSender.isNotEmpty()) {
                Text(
                    text = cleanSender,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor.copy(alpha = 0.9f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Text(
                text = when {
                    cleanSummary.isNotEmpty() -> cleanSummary
                    cleanSender.isNotEmpty() -> stringResource(R.string.msg_message_placeholder)
                    else -> stringResource(R.string.msg_replied_to_message)
                },
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.78f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
fun ForwardLayout(
    modifier: Modifier = Modifier,
    forward: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward,
    textColor: Color,
    isLoading: Boolean = false,
    errorMessage: String? = null,
    onLoadClick: (() -> Unit)? = null,
    onOpenClick: (() -> Unit)? = null,
) {
    val isLoaded = forward.hasLoadedNodes()
    val forwardId = forward.resolveForwardId()
    val title = forward.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.msg_chat_history_title)
    val previewLines = remember(forward) {
        when {
            !isLoaded -> emptyList()
            forward.preview.isNotEmpty() -> forward.preview.take(4)
            else -> com.ojhdtapp.parabox.domain.util.ForwardTreeUpdater.buildPreviewLines(forward.list, maxLines = 4)
        }
    }
    val footerText = if (isLoaded) {
        val count = forward.list.size
        if (count > 0) stringResource(R.string.msg_forwarded_count_tap_view, count) else stringResource(R.string.msg_tap_to_view_forward)
    } else {
        forward.summary?.takeIf { it.isNotBlank() } ?: stringResource(R.string.msg_merged_forward_message)
    }

    Surface(
        modifier = modifier
            .widthIn(min = 216.dp, max = 280.dp)
            .padding(horizontal = 4.dp, vertical = 4.dp)
            .clip(RoundedCornerShape(16.dp))
            .then(
                if (isLoaded && onOpenClick != null) {
                    Modifier.clickable(onClick = onOpenClick)
                } else {
                    Modifier
                }
            ),
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.6f),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Subject,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
            }

            if (isLoaded) {
                if (previewLines.isNotEmpty()) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        previewLines.forEach { line ->
                            Text(
                                text = line,
                                style = MaterialTheme.typography.bodySmall,
                                color = textColor.copy(alpha = 0.78f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
                androidx.compose.material3.HorizontalDivider(
                    color = textColor.copy(alpha = 0.12f),
                    thickness = 0.5.dp,
                )
                Text(
                    text = footerText,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                Text(
                    text = errorMessage ?: footerText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (errorMessage != null) {
                        MaterialTheme.colorScheme.error
                    } else {
                        textColor.copy(alpha = 0.72f)
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (forwardId != null && onLoadClick != null) {
                    androidx.compose.material3.FilledTonalButton(
                        onClick = onLoadClick,
                        enabled = !isLoading,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(36.dp),
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                    ) {
                        if (isLoading) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(16.dp),
                                strokeWidth = 2.dp,
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(
                                text = stringResource(R.string.msg_loading_now),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Outlined.Download,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(if (errorMessage != null) R.string.msg_retry_load else R.string.msg_load_forward_content),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun UnsupportedLayout(
    modifier: Modifier = Modifier
) {
    Text(
        modifier = modifier.padding(horizontal = 9.dp, vertical = 9.dp),
        text = stringResource(R.string.msg_unsupported_message_type),
        color = MaterialTheme.colorScheme.primary
    )
}