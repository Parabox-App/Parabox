package com.ojhdtapp.parabox.ui.message.chat.video

import androidx.compose.ui.res.stringResource
import com.ojhdtapp.parabox.R

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.DownloadDone
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Forward10
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Replay
import androidx.compose.material.icons.rounded.Replay10
import androidx.compose.material.icons.rounded.ScreenRotation
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.media3.common.Player
import com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil
import kotlin.math.PI
import kotlin.math.roundToInt
import kotlin.math.sin

internal val M3_PLAYBACK_SPEEDS = listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)

@Composable
internal fun VideoPlayerTopBar(
    title: String,
    supportsPip: Boolean,
    downloadStatus: Int? = null,
    downloadProgress: Float = -1f,
    onDownloadClick: (() -> Unit)? = null,
    onBack: () -> Unit,
    onEnterPip: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val tonalColors = IconButtonDefaults.filledTonalIconButtonColors(
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.78f),
        contentColor = MaterialTheme.colorScheme.onSurface,
    )
    Row(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Black.copy(alpha = 0.68f), Color.Transparent),
                )
            )
            .statusBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        FilledTonalIconButton(
            onClick = onBack,
            colors = tonalColors,
            modifier = Modifier.size(40.dp),
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = stringResource(R.string.back),
                modifier = Modifier.size(22.dp),
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Text(
            text = title.ifBlank { stringResource(R.string.video) },
            color = MaterialTheme.colorScheme.onSurface,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        if (onDownloadClick != null) {
            Spacer(modifier = Modifier.width(8.dp))
            val isCompleted = downloadStatus == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED
            val isActive = downloadStatus == com.ojhdtapp.parabox.data.local.entity.TransferStatus.RUNNING ||
                downloadStatus == com.ojhdtapp.parabox.data.local.entity.TransferStatus.PENDING
            FilledTonalIconButton(
                onClick = onDownloadClick,
                colors = if (isCompleted) {
                    IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.9f),
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                } else {
                    tonalColors
                },
                modifier = Modifier.size(40.dp),
            ) {
                when {
                    isActive -> {
                        val animatedDownloadProgress by animateFloatAsState(
                            targetValue = downloadProgress.coerceIn(0f, 1f),
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            label = "video_top_download_progress",
                        )
                        CircularProgressIndicator(
                            progress = { animatedDownloadProgress },
                            modifier = Modifier.size(20.dp),
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                            strokeWidth = 2.5.dp,
                            strokeCap = StrokeCap.Round,
                        )
                    }
                    isCompleted -> Icon(
                        imageVector = Icons.Rounded.DownloadDone,
                        contentDescription = stringResource(R.string.msg_downloaded),
                        modifier = Modifier.size(20.dp),
                    )
                    else -> Icon(
                        imageVector = Icons.Rounded.Download,
                        contentDescription = stringResource(R.string.msg_download_video),
                        modifier = Modifier.size(20.dp),
                    )
                }
            }
        }
        if (supportsPip) {
            Spacer(modifier = Modifier.width(8.dp))
            FilledTonalIconButton(
                onClick = onEnterPip,
                colors = tonalColors,
                modifier = Modifier.size(40.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.PictureInPictureAlt,
                    contentDescription = stringResource(R.string.msg_pip),
                    modifier = Modifier.size(20.dp),
                )
            }
        }
    }
}

@Composable
internal fun VideoCenterControls(
    isPlaying: Boolean,
    playbackState: Int,
    onRewind: () -> Unit,
    onPlayPause: () -> Unit,
    onForward: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(24.dp),
    ) {
        SkipTonalButton(
            icon = Icons.Rounded.Replay10,
            contentDescription = stringResource(R.string.msg_rewind_10s),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onRewind()
            },
        )

        if (playbackState != Player.STATE_BUFFERING) {
            MorphingPlayPauseButton(
                isPlaying = isPlaying,
                isEnded = playbackState == Player.STATE_ENDED,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onPlayPause()
                },
            )
        } else {
            Spacer(modifier = Modifier.size(72.dp))
        }

        SkipTonalButton(
            icon = Icons.Rounded.Forward10,
            contentDescription = stringResource(R.string.msg_forward_10s),
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onForward()
            },
        )
    }
}

@Composable
private fun SkipTonalButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
) {
    FilledTonalIconButton(
        onClick = onClick,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.78f),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
        modifier = Modifier.size(52.dp),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            modifier = Modifier.size(26.dp),
        )
    }
}

@Composable
private fun MorphingPlayPauseButton(
    isPlaying: Boolean,
    isEnded: Boolean,
    onClick: () -> Unit,
) {
    val cornerRadius by animateDpAsState(
        targetValue = if (isPlaying && !isEnded) 22.dp else 36.dp,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
        label = "play_pause_corner",
    )
    val containerColor by animateColorAsState(
        targetValue = if (isPlaying && !isEnded) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.primary
        },
        animationSpec = tween(220),
        label = "play_pause_container",
    )
    val contentColor by animateColorAsState(
        targetValue = if (isPlaying && !isEnded) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onPrimary
        },
        animationSpec = tween(220),
        label = "play_pause_content",
    )

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(cornerRadius),
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 4.dp,
        modifier = Modifier.size(72.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            val iconState = when {
                isEnded -> 2
                isPlaying -> 1
                else -> 0
            }
            AnimatedContent(
                targetState = iconState,
                transitionSpec = {
                    (scaleIn(initialScale = 0.75f) + fadeIn(tween(150))) togetherWith
                        (scaleOut(targetScale = 0.75f) + fadeOut(tween(120)))
                },
                label = "play_pause_icon",
            ) { state ->
                Icon(
                    imageVector = when (state) {
                        2 -> Icons.Rounded.Replay
                        1 -> Icons.Rounded.Pause
                        else -> Icons.Rounded.PlayArrow
                    },
                    contentDescription = when (state) {
                        2 -> stringResource(R.string.msg_replay)
                        1 -> stringResource(R.string.msg_pause)
                        else -> stringResource(R.string.msg_play)
                    },
                    modifier = Modifier.size(38.dp),
                )
            }
        }
    }
}

@Composable
internal fun VideoPlayerBottomDock(
    currentPositionMs: Long,
    bufferedPositionMs: Long,
    durationMs: Long,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    scrubPositionMs: Long,
    playbackSpeed: Float,
    speedBarExpanded: Boolean,
    onScrubStart: (Long) -> Unit,
    onScrubChange: (Long) -> Unit,
    onScrubFinish: (Long) -> Unit,
    onToggleSpeedBar: () -> Unit,
    onSelectSpeed: (Float) -> Unit,
    onToggleOrientation: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val effectiveDuration = durationMs.coerceAtLeast(1L)
    val displayedPos = if (isScrubbing) scrubPositionMs else currentPositionMs
    val progress = (displayedPos.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)
    val bufferedFraction = (bufferedPositionMs.toFloat() / effectiveDuration.toFloat()).coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(
                Brush.verticalGradient(
                    colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.64f)),
                )
            )
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 680.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            // Expandable Material You segmented speed pill bar
            AnimatedVisibility(
                visible = speedBarExpanded,
                enter = expandVertically(expandFrom = Alignment.Bottom) + fadeIn(tween(180)),
                exit = shrinkVertically(shrinkTowards = Alignment.Bottom) + fadeOut(tween(140)),
            ) {
                Surface(
                    shape = RoundedCornerShape(22.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.94f),
                    border = BorderStroke(
                        1.dp,
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                    ),
                    tonalElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .horizontalScroll(rememberScrollState())
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        M3_PLAYBACK_SPEEDS.forEach { speed ->
                            val selected = speed == playbackSpeed
                            val pillColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    Color.Transparent
                                },
                                animationSpec = tween(160),
                                label = "speed_pill_bg",
                            )
                            val pillContentColor by animateColorAsState(
                                targetValue = if (selected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                animationSpec = tween(160),
                                label = "speed_pill_fg",
                            )
                            Surface(
                                onClick = { onSelectSpeed(speed) },
                                shape = CircleShape,
                                color = pillColor,
                                contentColor = pillContentColor,
                            ) {
                                Text(
                                    text = formatSpeedLabel(speed),
                                    style = MaterialTheme.typography.labelLarge.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }

            // Floating Material You Control Capsule
            Surface(
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer.copy(alpha = 0.88f),
                border = BorderStroke(
                    1.dp,
                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.24f),
                ),
                tonalElevation = 3.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                ) {
                    MaterialYouMediaSlider(
                        progress = progress,
                        bufferedFraction = bufferedFraction,
                        durationMs = durationMs,
                        isPlaying = isPlaying,
                        isScrubbing = isScrubbing,
                        onScrubStart = onScrubStart,
                        onScrubChange = onScrubChange,
                        onScrubFinish = onScrubFinish,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Spacer(modifier = Modifier.height(2.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Text(
                                text = VideoMetadataUtil.formatDuration(displayedPos),
                                color = MaterialTheme.colorScheme.onSurface,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                fontWeight = FontWeight.Medium,
                            )
                            Text(
                                text = " / ${VideoMetadataUtil.formatDuration(durationMs)}",
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                            )
                        }

                        Spacer(modifier = Modifier.weight(1f))

                        // Speed toggle pill
                        val speedActive = speedBarExpanded || playbackSpeed != 1.0f
                        val speedBg by animateColorAsState(
                            targetValue = if (speedActive) {
                                MaterialTheme.colorScheme.secondaryContainer
                            } else {
                                MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f)
                            },
                            animationSpec = tween(180),
                            label = "speed_btn_bg",
                        )
                        val speedFg by animateColorAsState(
                            targetValue = if (speedActive) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurface
                            },
                            animationSpec = tween(180),
                            label = "speed_btn_fg",
                        )
                        Surface(
                            onClick = onToggleSpeedBar,
                            shape = CircleShape,
                            color = speedBg,
                            contentColor = speedFg,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Speed,
                                    contentDescription = stringResource(R.string.msg_playback_speed),
                                    modifier = Modifier.size(16.dp),
                                )
                                Text(
                                    text = formatSpeedLabel(playbackSpeed),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        fontFeatureSettings = "tnum",
                                    ),
                                    fontWeight = FontWeight.SemiBold,
                                )
                            }
                        }

                        Spacer(modifier = Modifier.width(8.dp))

                        FilledTonalIconButton(
                            onClick = onToggleOrientation,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.8f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ScreenRotation,
                                contentDescription = stringResource(R.string.msg_toggle_orientation),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * Material You squiggly media progress slider:
 * - Animated sine-wave active track while playing (smoothly flattens when paused or scrubbing)
 * - Buffered track + subtle inactive track with M3 track gap around thumb
 * - Vertical M3 pill thumb that expands with a soft halo while dragging
 * - Floating timestamp preview pill above the thumb while dragging
 */
@Composable
internal fun MaterialYouMediaSlider(
    progress: Float,
    bufferedFraction: Float,
    durationMs: Long,
    isPlaying: Boolean,
    isScrubbing: Boolean,
    onScrubStart: (Long) -> Unit,
    onScrubChange: (Long) -> Unit,
    onScrubFinish: (Long) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val density = LocalDensity.current

    val primaryColor = MaterialTheme.colorScheme.primary
    val bufferedColor = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.32f)
    val inactiveColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.24f)

    var trackWidthPx by remember { mutableIntStateOf(1) }
    var dragFraction by remember { mutableFloatStateOf(progress.coerceIn(0f, 1f)) }
    val effectiveDuration = durationMs.coerceAtLeast(1L)
    val animatedProgress = remember { Animatable(progress.coerceIn(0f, 1f)) }

    LaunchedEffect(progress, isScrubbing, dragFraction, isPlaying, effectiveDuration) {
        val target = (if (isScrubbing) dragFraction else progress).coerceIn(0f, 1f)
        if (isScrubbing) {
            animatedProgress.snapTo(target)
        } else {
            val delta = target - animatedProgress.value
            val maxContinuousTickDelta = (650f / effectiveDuration.toFloat()).coerceIn(0.003f, 0.35f)
            when {
                kotlin.math.abs(delta) < 0.0005f -> {
                    animatedProgress.snapTo(target)
                }
                isPlaying && delta > 0f && delta <= maxContinuousTickDelta -> {
                    animatedProgress.animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 120, easing = LinearEasing),
                    )
                }
                else -> {
                    animatedProgress.animateTo(
                        targetValue = target,
                        animationSpec = tween(durationMillis = 260, easing = FastOutSlowInEasing),
                    )
                }
            }
        }
    }

    val activeFraction = animatedProgress.value
    val animatedBufferedFraction by animateFloatAsState(
        targetValue = bufferedFraction.coerceIn(0f, 1f),
        animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing),
        label = "buffered_fraction",
    )
    val haloAlpha by animateFloatAsState(
        targetValue = if (isScrubbing) 0.22f else 0f,
        animationSpec = tween(durationMillis = 180, easing = FastOutSlowInEasing),
        label = "thumb_halo_alpha",
    )

    val waveAmplitudeScale by animateFloatAsState(
        targetValue = if (isPlaying && !isScrubbing) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "wave_amplitude",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wave_phase_transition")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wave_phase",
    )

    val thumbWidth by animateDpAsState(
        targetValue = if (isScrubbing) 6.dp else 4.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "thumb_width",
    )
    val thumbHeight by animateDpAsState(
        targetValue = if (isScrubbing) 24.dp else 18.dp,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = 500f),
        label = "thumb_height",
    )

    Box(
        modifier = modifier
            .height(40.dp)
            .onSizeChanged { size -> trackWidthPx = size.width.coerceAtLeast(1) }
            .pointerInput(effectiveDuration) {
                detectTapGestures { offset ->
                    val frac = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                    val targetMs = (frac * effectiveDuration).toLong()
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onScrubFinish(targetMs)
                }
            }
            .pointerInput(effectiveDuration) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        val frac = (offset.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                        dragFraction = frac
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onScrubStart((frac * effectiveDuration).toLong())
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / trackWidthPx.toFloat()).coerceIn(0f, 1f)
                        dragFraction = frac
                        onScrubChange((frac * effectiveDuration).toLong())
                    },
                    onDragEnd = {
                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onScrubFinish((dragFraction * effectiveDuration).toLong())
                    },
                    onDragCancel = {
                        onScrubFinish((dragFraction * effectiveDuration).toLong())
                    },
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(32.dp),
        ) {
            val centerY = size.height / 2f
            val trackStrokePx = 4.dp.toPx()
            val thumbWidthPx = thumbWidth.toPx()
            val thumbHeightPx = thumbHeight.toPx()
            val thumbGapPx = 6.dp.toPx()
            val horizontalPad = thumbWidthPx / 2f + 2.dp.toPx()
            val usableWidth = (size.width - horizontalPad * 2f).coerceAtLeast(1f)
            val thumbX = horizontalPad + usableWidth * activeFraction.coerceIn(0f, 1f)
            val bufferedX = horizontalPad + usableWidth * animatedBufferedFraction.coerceIn(0f, 1f)

            // 1. Inactive track (right of thumb gap)
            val inactiveStart = (thumbX + thumbWidthPx / 2f + thumbGapPx).coerceAtMost(size.width - horizontalPad)
            if (inactiveStart < size.width - horizontalPad) {
                drawLine(
                    color = inactiveColor,
                    start = Offset(inactiveStart, centerY),
                    end = Offset(size.width - horizontalPad, centerY),
                    strokeWidth = trackStrokePx,
                    cap = StrokeCap.Round,
                )
            }

            // 2. Buffered track (between inactiveStart and bufferedX)
            if (bufferedX > inactiveStart) {
                drawLine(
                    color = bufferedColor,
                    start = Offset(inactiveStart, centerY),
                    end = Offset(bufferedX.coerceAtMost(size.width - horizontalPad), centerY),
                    strokeWidth = trackStrokePx,
                    cap = StrokeCap.Round,
                )
            }

            // 3. Active track (left of thumb gap) — Material You wavy line when playing
            val activeEnd = (thumbX - thumbWidthPx / 2f - thumbGapPx).coerceAtLeast(horizontalPad)
            if (activeEnd > horizontalPad) {
                val maxAmpPx = 2.6.dp.toPx() * waveAmplitudeScale
                if (maxAmpPx < 0.25f) {
                    drawLine(
                        color = primaryColor,
                        start = Offset(horizontalPad, centerY),
                        end = Offset(activeEnd, centerY),
                        strokeWidth = trackStrokePx,
                        cap = StrokeCap.Round,
                    )
                } else {
                    val wavelengthPx = 24.dp.toPx()
                    val stepPx = 3.dp.toPx()
                    val path = Path()
                    var x = horizontalPad
                    var first = true
                    while (x <= activeEnd) {
                        // Taper amplitude smoothly near both ends so caps look clean
                        val distFromEnd = minOf(x - horizontalPad, activeEnd - x)
                        val taper = (distFromEnd / 12.dp.toPx()).coerceIn(0f, 1f)
                        val angle = ((x - horizontalPad) / wavelengthPx) * (2.0 * PI).toFloat() - wavePhase
                        val y = centerY + sin(angle) * maxAmpPx * taper
                        if (first) {
                            path.moveTo(x, y)
                            first = false
                        } else {
                            path.lineTo(x, y)
                        }
                        if (x == activeEnd) break
                        x = (x + stepPx).coerceAtMost(activeEnd)
                    }
                    drawPath(
                        path = path,
                        color = primaryColor,
                        style = Stroke(
                            width = trackStrokePx,
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                        ),
                    )
                }
            }

            // 4. Soft halo while dragging
            if (haloAlpha > 0.005f) {
                drawRoundRect(
                    color = primaryColor.copy(alpha = haloAlpha),
                    topLeft = Offset(thumbX - thumbWidthPx * 1.5f, centerY - thumbHeightPx * 0.65f),
                    size = Size(thumbWidthPx * 3f, thumbHeightPx * 1.3f),
                    cornerRadius = CornerRadius(thumbWidthPx * 1.5f, thumbWidthPx * 1.5f),
                )
            }

            // 5. M3 vertical pill thumb
            drawRoundRect(
                color = primaryColor,
                topLeft = Offset(thumbX - thumbWidthPx / 2f, centerY - thumbHeightPx / 2f),
                size = Size(thumbWidthPx, thumbHeightPx),
                cornerRadius = CornerRadius(thumbWidthPx / 2f, thumbWidthPx / 2f),
            )
        }

        // Floating scrub timestamp pill above thumb
        AnimatedVisibility(
            visible = isScrubbing,
            enter = fadeIn(tween(120)) + scaleIn(initialScale = 0.85f),
            exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f),
            modifier = Modifier.offset {
                val pillHalfWidthPx = with(density) { 30.dp.roundToPx() }
                val rawX = (trackWidthPx * activeFraction).roundToInt() - pillHalfWidthPx
                val clampedX = rawX.coerceIn(0, (trackWidthPx - pillHalfWidthPx * 2).coerceAtLeast(0))
                val yOffset = with(density) { (-38).dp.roundToPx() }
                IntOffset(clampedX, yOffset)
            },
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                contentColor = MaterialTheme.colorScheme.onSurface,
                shadowElevation = 4.dp,
            ) {
                Text(
                    text = VideoMetadataUtil.formatDuration((activeFraction * effectiveDuration).toLong()),
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                )
            }
        }
    }
}

@Composable
internal fun VideoBufferingIndicator(modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier.size(64.dp),
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.8f),
        tonalElevation = 4.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(
                modifier = Modifier.size(34.dp),
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                strokeWidth = 3.5.dp,
                strokeCap = StrokeCap.Round,
            )
        }
    }
}

@Composable
internal fun VideoErrorCard(
    message: String,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .padding(horizontal = 32.dp)
            .widthIn(max = 360.dp),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.94f),
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        tonalElevation = 4.dp,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 24.dp, vertical = 20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                modifier = Modifier.size(32.dp),
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodyMedium,
            )
            FilledTonalButton(onClick = onRetry) {
                Icon(
                    imageVector = Icons.Rounded.Replay,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.msg_retry))
            }
        }
    }
}

@Composable
internal fun DoubleTapSeekBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = CircleShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.84f),
        contentColor = MaterialTheme.colorScheme.onSurface,
        tonalElevation = 3.dp,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge.copy(fontFeatureSettings = "tnum"),
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
        )
    }
}

private fun formatSpeedLabel(speed: Float): String {
    return if (speed % 1f == 0f) {
        "${speed.toInt()}.0x"
    } else {
        "${speed}x"
    }
}
