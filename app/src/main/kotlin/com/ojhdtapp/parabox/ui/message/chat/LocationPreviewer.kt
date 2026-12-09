package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.ui.res.stringResource
import com.ojhdtapp.parabox.R

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MyLocation
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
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
import com.ojhdtapp.parabox.core.util.MapExternalLauncher
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LocationPreviewer(
    modifier: Modifier = Modifier,
    state: MessagePageState.ChatDetail,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val previewState = state.locationPreviewerState
    val location = previewState.location
    val visible = previewState.visible && location != null

    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = visible) { backEvents ->
        try {
            backEvents.collect { event ->
                swipeEdge = event.swipeEdge
                backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
            }
            onEvent(MessagePageEvent.CloseLocationPreviewer)
            backProgress.snapTo(0f)
        } catch (e: CancellationException) {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(),
        exit = fadeOut(),
        modifier = modifier.fillMaxSize(),
    ) {
        if (location != null) {
            val targetLatLng = remember(location.latitude, location.longitude) {
                LatLng(location.latitude, location.longitude)
            }
            val cameraState = rememberCameraPositionState {
                position = CameraPosition.fromLatLngZoom(targetLatLng, 16f)
            }
            val markerState = remember(targetLatLng) { MarkerState(position = targetLatLng) }

            LaunchedEffect(targetLatLng) {
                cameraState.move(CameraUpdateFactory.newLatLngZoom(targetLatLng, 16f))
            }

            val titleText = location.name?.trim()?.takeIf { it.isNotEmpty() } ?: stringResource(R.string.msg_location_details)
            val coordText = remember(location.latitude, location.longitude) {
                String.format(Locale.US, "%.6f, %.6f", location.latitude, location.longitude)
            }
            val descriptionText = location.description?.trim()?.takeIf { it.isNotEmpty() && it != titleText }

            val currentProgress = backProgress.value
            val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

            Box(
                modifier = Modifier
                    .fillMaxSize()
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
                        mapType = MapType.NORMAL,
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

                TopAppBar(
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .background(Color.Black.copy(alpha = 0.5f))
                        .statusBarsPadding(),
                    title = {
                        Text(
                            text = titleText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            color = Color.White,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = { onEvent(MessagePageEvent.CloseLocationPreviewer) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.back),
                                tint = Color.White,
                            )
                        }
                    },
                    actions = {
                        Box {
                            IconButton(
                                onClick = {
                                    onEvent(MessagePageEvent.ExpandLocationPreviewerMenu(!previewState.expandMenu))
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = stringResource(R.string.msg_more_actions),
                                    tint = Color.White,
                                )
                            }
                            DropdownMenu(
                                expanded = previewState.expandMenu,
                                onDismissRequest = {
                                    onEvent(MessagePageEvent.ExpandLocationPreviewerMenu(false))
                                },
                            ) {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.msg_open_in_external_map)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Outlined.OpenInNew,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        onEvent(MessagePageEvent.ExpandLocationPreviewerMenu(false))
                                        MapExternalLauncher.openInExternalMaps(
                                            context = context,
                                            latitude = location.latitude,
                                            longitude = location.longitude,
                                            label = location.name ?: location.description,
                                        )
                                    },
                                )
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.msg_copy_location_info)) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = Icons.Outlined.ContentCopy,
                                            contentDescription = null,
                                        )
                                    },
                                    onClick = {
                                        onEvent(MessagePageEvent.ExpandLocationPreviewerMenu(false))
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
                                        Toast.makeText(context, context.getString(R.string.msg_location_info_copied), Toast.LENGTH_SHORT).show()
                                    },
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        navigationIconContentColor = Color.White,
                        actionIconContentColor = Color.White,
                    ),
                )

                Surface(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .padding(16.dp),
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = titleText,
                                style = MaterialTheme.typography.titleMedium,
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
                            Text(
                                text = coordText,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        FilledTonalIconButton(
                            onClick = {
                                coroutineScope.launch {
                                    cameraState.animate(
                                        update = CameraUpdateFactory.newLatLngZoom(targetLatLng, 16f),
                                        durationMs = 600,
                                    )
                                }
                            },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.MyLocation,
                                contentDescription = stringResource(R.string.msg_center_on_marker),
                                modifier = Modifier.size(20.dp),
                            )
                        }
                        FilledTonalIconButton(
                            onClick = {
                                MapExternalLauncher.openInExternalMaps(
                                    context = context,
                                    latitude = location.latitude,
                                    longitude = location.longitude,
                                    label = location.name ?: location.description,
                                )
                            },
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
        }
    }
}
