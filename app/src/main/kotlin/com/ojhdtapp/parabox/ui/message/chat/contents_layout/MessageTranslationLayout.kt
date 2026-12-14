package com.ojhdtapp.parabox.ui.message.chat.contents_layout

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CloudDownload
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.ExpandLess
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.service.translation.MessageTextPreprocessor
import com.ojhdtapp.parabox.domain.service.translation.MessageTranslationUiState
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Material Design 3 Expressive organic shape-morphing loading indicator.
 * Morphs smoothly between a rounded clover, squircle, and star polygon while rotating.
 */
@Composable
fun ExpressiveShapeLoadingIndicator(
    modifier: Modifier = Modifier,
    color: Color = MaterialTheme.colorScheme.primary,
) {
    val transition = rememberInfiniteTransition(label = "expressive_morph_loading")
    val morphPhase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "morph_phase",
    )
    val rotation by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2800, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "morph_rotation",
    )

    Canvas(modifier = modifier.size(18.dp)) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val baseRadius = size.minDimension * 0.42f
        val lobes = 4
        val amplitude = baseRadius * (0.12f + 0.16f * morphPhase)
        val steps = 48
        val path = Path()
        for (i in 0..steps) {
            val angle = (2.0 * PI * i / steps).toFloat()
            val r = baseRadius + amplitude * cos(lobes * angle)
            val x = cx + r * cos(angle)
            val y = cy + r * sin(angle)
            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
        }
        path.close()
        rotate(degrees = rotation) {
            drawPath(path = path, color = color)
        }
    }
}

/**
 * Mode 1: Material Design 3 Expressive inline bilingual translation card nested inside the bubble.
 * Uses concentric corners (18.dp inside 24.dp), tonal container hierarchy, expressive spring motion,
 * and an organic morphing loading indicator.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveInlineTranslationBlock(
    uiState: MessageTranslationUiState,
    isSentByMe: Boolean,
    onToggleCollapse: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val isVisible = uiState is MessageTranslationUiState.Translating ||
        uiState is MessageTranslationUiState.DownloadingModel ||
        uiState is MessageTranslationUiState.Success ||
        uiState is MessageTranslationUiState.Failed

    val containerColor = if (isSentByMe) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.62f)
    }
    val contentColor = if (isSentByMe) {
        MaterialTheme.colorScheme.onPrimary
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val accentColor = if (isSentByMe) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f)
    } else {
        MaterialTheme.colorScheme.primary
    }
    val mutedColor = if (isSentByMe) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.78f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    AnimatedVisibility(
        visible = isVisible,
        enter = expandVertically(animationSpec = spatialSpec) + fadeIn(animationSpec = effectsSpec),
        exit = shrinkVertically(animationSpec = spatialSpec) + fadeOut(animationSpec = effectsSpec),
    ) {
        Surface(
            modifier = modifier
                .padding(start = 6.dp, end = 6.dp, bottom = 6.dp, top = 2.dp)
                .animateContentSize(animationSpec = spatialSpec),
            shape = RoundedCornerShape(18.dp),
            color = containerColor,
            contentColor = contentColor,
        ) {
            Row(
                modifier = Modifier
                    .height(IntrinsicSize.Min)
                    .padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .width(3.dp)
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(accentColor)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column(
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    when (uiState) {
                        is MessageTranslationUiState.Translating -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                ExpressiveShapeLoadingIndicator(color = accentColor)
                                Text(
                                    text = stringResource(R.string.msg_translation_in_progress),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mutedColor,
                                )
                            }
                        }

                        is MessageTranslationUiState.DownloadingModel -> {
                            val langNames = uiState.missingLangs.joinToString(" / ") {
                                MessageTextPreprocessor.displayLanguageName(it)
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDownload,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = accentColor,
                                )
                                Text(
                                    text = stringResource(R.string.msg_translation_downloading_model, langNames),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mutedColor,
                                )
                            }
                            LinearProgressIndicator(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(4.dp)
                                    .clip(CircleShape),
                                color = accentColor,
                                trackColor = accentColor.copy(alpha = 0.2f),
                                strokeCap = StrokeCap.Round,
                            )
                        }

                        is MessageTranslationUiState.Success -> {
                            val sourceName = MessageTextPreprocessor.displayLanguageName(uiState.sourceLang)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Translate,
                                    contentDescription = null,
                                    modifier = Modifier.size(13.dp),
                                    tint = accentColor,
                                )
                                Text(
                                    text = stringResource(R.string.msg_translation_meta_inline, sourceName),
                                    style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                    color = mutedColor,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(
                                    imageVector = Icons.Outlined.ExpandLess,
                                    contentDescription = stringResource(R.string.msg_translation_hide),
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clip(CircleShape)
                                        .clickable(onClick = onToggleCollapse),
                                    tint = mutedColor,
                                )
                            }
                            Text(
                                text = uiState.translatedText,
                                style = MaterialTheme.typography.bodyLarge,
                                color = contentColor,
                            )
                        }

                        is MessageTranslationUiState.Failed -> {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Text(
                                    text = stringResource(R.string.msg_translation_failed),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = mutedColor,
                                )
                                Surface(
                                    shape = CircleShape,
                                    color = accentColor.copy(alpha = 0.16f),
                                    contentColor = accentColor,
                                    onClick = onRetry,
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Refresh,
                                            contentDescription = null,
                                            modifier = Modifier.size(12.dp),
                                        )
                                        Text(
                                            text = stringResource(R.string.msg_retry),
                                            style = MaterialTheme.typography.labelSmall,
                                        )
                                    }
                                }
                            }
                        }

                        else -> Unit
                    }
                }
            }
        }
    }
}

/**
 * Mode 2: Material Design 3 Expressive Replace-in-Place container with a compact micro-badge
 * allowing single-tap peeking back at the original text.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveReplacedTranslationContent(
    uiState: MessageTranslationUiState.Success,
    showingOriginal: Boolean,
    isSentByMe: Boolean,
    textColor: Color,
    onToggleOriginal: () -> Unit,
    originalContent: @Composable () -> Unit,
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()
    val sourceName = MessageTextPreprocessor.displayLanguageName(uiState.sourceLang)
    val badgeBg = if (isSentByMe) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.16f)
    } else {
        MaterialTheme.colorScheme.surfaceContainerLowest.copy(alpha = 0.8f)
    }
    val badgeFg = if (isSentByMe) {
        MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.9f)
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Column {
        AnimatedContent(
            targetState = showingOriginal,
            transitionSpec = {
                (fadeIn(animationSpec = effectsSpec) togetherWith fadeOut(animationSpec = effectsSpec))
                    .using(SizeTransform(clip = true) { _, _ -> spatialSpec })
            },
            label = "replace_translation_content",
        ) { peekOriginal ->
            if (peekOriginal) {
                originalContent()
            } else {
                Text(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 9.dp),
                    text = uiState.translatedText,
                    color = textColor,
                )
            }
        }
        Surface(
            modifier = Modifier
                .padding(start = 8.dp, end = 8.dp, bottom = 6.dp),
            shape = CircleShape,
            color = badgeBg,
            contentColor = badgeFg,
            onClick = onToggleOriginal,
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Translate,
                    contentDescription = null,
                    modifier = Modifier.size(12.dp),
                )
                Text(
                    text = if (showingOriginal) {
                        stringResource(R.string.msg_translation_badge_show_translated)
                    } else {
                        stringResource(R.string.msg_translation_badge_show_original, sourceName)
                    },
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
