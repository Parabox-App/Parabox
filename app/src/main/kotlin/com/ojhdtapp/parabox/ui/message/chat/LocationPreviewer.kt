package com.ojhdtapp.parabox.ui.message.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Layers
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.CameraPosition
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapType
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import com.google.maps.android.compose.rememberCameraPositionState
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.MapExternalLauncher
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun LocationPreviewer(
    modifier: Modifier = Modifier,
    state: MessagePageState.ChatDetail,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val previewState = state.locationPreviewerState
    val liveLocation = previewState.location

    // Retain last non-null location during exit transition so closing never flashes blank.
    var retainedLocation by remember { mutableStateOf(liveLocation) }
    if (previewState.visible && liveLocation != null) {
        retainedLocation = liveLocation
    }
    val visible = previewState.visible && liveLocation != null

    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    // Reset backProgress only when opening; keep committed progress during exit animation.
    LaunchedEffect(visible) {
        if (visible) {
            backProgress.snapTo(0f)
        }
    }

    if (visible) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                onEvent(MessagePageEvent.CloseLocationPreviewer)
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
        enter = EnterTransition.None,
        exit = ExitTransition.None,
        modifier = modifier.fillMaxSize(),
    ) {
        val location = (if (visible) liveLocation else retainedLocation) ?: return@AnimatedVisibility
        val targetLatLng = remember(location.latitude, location.longitude) {
            LatLng(location.latitude, location.longitude)
        }
        val cameraState = rememberCameraPositionState {
            position = CameraPosition.fromLatLngZoom(targetLatLng, 16f)
        }
        val markerState = remember(targetLatLng) { MarkerState(position = targetLatLng) }
        var isSatellite by remember(targetLatLng) { mutableStateOf(false) }

        LaunchedEffect(targetLatLng) {
            cameraState.move(CameraUpdateFactory.newLatLngZoom(targetLatLng, 16f))
        }

        val titleText = location.name?.trim()?.takeIf { it.isNotEmpty() }
            ?: stringResource(R.string.msg_location_details)
        val coordText = remember(location.latitude, location.longitude) {
            String.format(Locale.US, "%.6f, %.6f", location.latitude, location.longitude)
        }
        val descriptionText = location.description?.trim()?.takeIf { it.isNotEmpty() && it != titleText }

        val copyLocationInfo: () -> Unit = {
            val copyText = buildString {
                if (!location.name.isNullOrBlank()) append(location.name)
                if (!descriptionText.isNullOrBlank()) {
                    if (isNotEmpty()) append("\n")
                    append(descriptionText)
                }
                if (isNotEmpty()) append("\n")
                append(coordText)
            }
            val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
            cm?.setPrimaryClip(ClipData.newPlainText("location", copyText))
            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            Toast.makeText(context, context.getString(R.string.msg_location_info_copied), Toast.LENGTH_SHORT).show()
        }

        val openExternalMap: () -> Unit = {
            MapExternalLauncher.openInExternalMaps(
                context = context,
                latitude = location.latitude,
                longitude = location.longitude,
                label = location.name ?: location.description,
            )
        }

        val currentProgress = backProgress.value
        val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

        val barContainer = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.90f)
        val barContent = MaterialTheme.colorScheme.onSurface
        val primaryActionContainer = MaterialTheme.colorScheme.primaryContainer
        val primaryActionContent = MaterialTheme.colorScheme.onPrimaryContainer
        val subtleBorder = BorderStroke(0.5.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.36f))

        Box(
            modifier = Modifier
                .fillMaxSize()
                .animateEnterExit(
                    enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + scaleIn(
                        initialScale = 0.95f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ),
                    exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + scaleOut(
                        targetScale = 0.95f,
                        animationSpec = motionScheme.fastEffectsSpec(),
                    ),
                )
                .graphicsLayer {
                    if (currentProgress > 0f) {
                        val scale = lerp(1f, PredictiveBackDefaults.MediaMinScale, currentProgress)
                        scaleX = scale
                        scaleY = scale
                        translationX = direction * 24.dp.toPx() * currentProgress
                        val cornerPx = lerp(0f, PredictiveBackDefaults.MediaMaxCornerRadius.toPx(), currentProgress)
                        shape = RoundedCornerShape(cornerPx)
                        clip = true
                        alpha = lerp(1f, 0.55f, currentProgress)
                    }
                }
                .background(MaterialTheme.colorScheme.surface),
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraState,
                properties = MapProperties(
                    isBuildingEnabled = true,
                    isIndoorEnabled = true,
                    mapType = if (isSatellite) MapType.HYBRID else MapType.NORMAL,
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = false,
                    compassEnabled = true,
                    mapToolbarEnabled = false,
                ),
            ) {
                Marker(
                    state = markerState,
                    title = titleText,
                    snippet = descriptionText ?: coordText,
                )
            }

            // MD3 Expressive floating top bar (aligned with MyImagePreviewer)
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .animateEnterExit(
                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + slideInVertically(
                            animationSpec = motionScheme.fastSpatialSpec(),
                            initialOffsetY = { -it / 2 },
                        ),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + slideOutVertically(
                            animationSpec = motionScheme.fastEffectsSpec(),
                            targetOffsetY = { -it / 2 },
                        ),
                    )
                    .background(
                        Brush.verticalGradient(
                            colorStops = arrayOf(
                                0.0f to Color.Black.copy(alpha = 0.42f),
                                0.65f to Color.Black.copy(alpha = 0.14f),
                                1.0f to Color.Transparent,
                            ),
                        ),
                    )
                    .statusBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            ) {
                // Left: Expressive circular back button
                FilledTonalIconButton(
                    onClick = { onEvent(MessagePageEvent.CloseLocationPreviewer) },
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
                        contentDescription = stringResource(R.string.back),
                        modifier = Modifier.size(22.dp),
                    )
                }

                // Right: Floating pill toolbar with layer switch, copy, and emphasized open-in-map
                Surface(
                    modifier = Modifier.align(Alignment.CenterEnd),
                    shape = CircleShape,
                    color = barContainer,
                    contentColor = barContent,
                    border = subtleBorder,
                    tonalElevation = 2.dp,
                    shadowElevation = 4.dp,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        FilledTonalIconButton(
                            onClick = {
                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                isSatellite = !isSatellite
                            },
                            shapes = IconButtonDefaults.shapes(
                                shape = CircleShape,
                                pressedShape = RoundedCornerShape(12.dp),
                            ),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isSatellite) {
                                    MaterialTheme.colorScheme.secondaryContainer
                                } else {
                                    Color.Transparent
                                },
                                contentColor = if (isSatellite) {
                                    MaterialTheme.colorScheme.onSecondaryContainer
                                } else {
                                    barContent
                                },
                            ),
                            modifier = Modifier.size(38.dp),
                        ) {
                            Icon(
                                imageVector = if (isSatellite) Icons.Filled.Layers else Icons.Outlined.Layers,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = copyLocationInfo,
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
                                contentDescription = stringResource(R.string.msg_copy_location_info),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        FilledIconButton(
                            onClick = openExternalMap,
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
                                imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                contentDescription = stringResource(R.string.msg_open_in_external_map),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }
            }

            // MD3 Expressive floating bottom location card (large-screen capped width)
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .animateEnterExit(
                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + slideInVertically(
                            animationSpec = motionScheme.fastSpatialSpec(),
                            initialOffsetY = { it / 2 },
                        ),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + slideOutVertically(
                            animationSpec = motionScheme.fastEffectsSpec(),
                            targetOffsetY = { it / 2 },
                        ),
                    )
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 16.dp)
                    .widthIn(max = 520.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.95f),
                border = subtleBorder,
                tonalElevation = 4.dp,
                shadowElevation = 8.dp,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    // Expressive Clover4Leaf location emblem
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(MaterialShapes.Clover4Leaf.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.LocationOn,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = titleText,
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (descriptionText != null) {
                            Text(
                                text = descriptionText,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.72f),
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.clickable(onClick = copyLocationInfo),
                        ) {
                            Text(
                                text = coordText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    // Recenter camera button with Expressive shape morph
                    FilledTonalIconButton(
                        onClick = {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            coroutineScope.launch {
                                cameraState.animate(
                                    update = CameraUpdateFactory.newLatLngZoom(targetLatLng, 16f),
                                    durationMs = 550,
                                )
                            }
                        },
                        shapes = IconButtonDefaults.shapes(
                            shape = CircleShape,
                            pressedShape = RoundedCornerShape(14.dp),
                        ),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ),
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MyLocation,
                            contentDescription = stringResource(R.string.msg_center_on_marker),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }
    }
}
