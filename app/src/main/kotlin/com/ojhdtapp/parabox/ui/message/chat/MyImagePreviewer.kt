package com.ojhdtapp.parabox.ui.message.chat

import android.util.Log
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.wrapContentSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults.topAppBarColors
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.PopupProperties
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import coil.size.Size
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
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.origeek.imageViewer.previewer.ImagePreviewer
import com.origeek.imageViewer.previewer.ImagePreviewerState
import com.origeek.imageViewer.viewer.ComposeModel
import kotlin.math.abs
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.saket.cascade.CascadeDropdownMenu

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MyImagePreviewer(
    modifier: Modifier = Modifier,
    state: MessagePageState.ChatDetail,
    layoutType: LayoutType,
    previewerState: ImagePreviewerState,
    onEvent: (e: MessagePageEvent) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val context = LocalContext.current
    val systemUiController = LocalSystemUiController.current
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    // Work around imageViewer.aar's viewerContainerShrinkDown() bug: when a vertical drag
    // dismisses a page that has no mounted TransformImageView, viewerContainerShrinkDown()
    // hides AnimatedVisibility (cancelling ViewerContainerState's composition scope) before
    // calling viewerContainerState.reset(), throwing CancellationException and skipping
    // stateCloseEnd() so previewerState stays stuck with canOpen == false.
    LaunchedEffect(previewerState.visible, previewerState.animating, previewerState.visibleTarget) {
        if (previewerState.visible && previewerState.animating && previewerState.visibleTarget == false) {
            delay(650)
            if (previewerState.visible && previewerState.animating && previewerState.visibleTarget == false) {
                previewerState.closeTransform()
                systemUiController.reset()
            }
        }
    }

    PredictiveBackHandler(enabled = previewerState.canClose) { backEvents ->
        try {
            backEvents.collect { event ->
                swipeEdge = event.swipeEdge
                backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
            }
            previewerState.closeTransform()
            if (layoutType == LayoutType.NORMAL) {
                systemUiController.reset()
            }
            backProgress.snapTo(0f)
        } catch (e: CancellationException) {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    val currentProgress = backProgress.value
    val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

    Box(
        modifier = modifier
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
            },
    ) {
        ImagePreviewer(modifier = Modifier.fillMaxSize(),
        state = previewerState,
        imageLoader = { index ->
            if (index < state.imagePreviewerState.imageSnapshotList.size) {
                val imageItem = state.imagePreviewerState.imageSnapshotList[index]
                val mediaKind = ExtensionMediaLoader.detectAnimatedMediaKind(imageItem.image.fileName)
                when (mediaKind) {
                    AnimatedMediaKind.LOOPING_VIDEO -> {
                        remember(imageItem.elementId) {
                            ComposeModel {
                                val isActive = previewerState.visible && abs(previewerState.currentPage - index) <= 1
                                PreviewerLoopingVideoContent(
                                    model = imageItem.image.resourceInfo.getModel(),
                                    widthPx = imageItem.image.width,
                                    heightPx = imageItem.image.height,
                                    active = isActive,
                                )
                            }
                        }
                    }

                    AnimatedMediaKind.TGS_LOTTIE -> {
                        remember(imageItem.elementId) {
                            ComposeModel {
                                val isActive = previewerState.visible && abs(previewerState.currentPage - index) <= 1
                                PreviewerTgsStickerContent(
                                    model = imageItem.image.resourceInfo.getModel(),
                                    widthPx = imageItem.image.width,
                                    heightPx = imageItem.image.height,
                                    active = isActive,
                                )
                            }
                        }
                    }

                    AnimatedMediaKind.IMAGE -> {
                        val previewerErrorPainter = rememberExpressiveImageErrorPainter(onDarkSurface = true)
                        rememberAsyncImagePainter(
                            model = ImageRequest.Builder(context)
                                .data(imageItem.image.resourceInfo.getModel())
                                .size(Size.ORIGINAL)
                                .build(),
                            error = previewerErrorPainter,
                            fallback = previewerErrorPainter,
                        )
                    }
                }
            } else {
                rememberExpressiveImageErrorPainter(onDarkSurface = true)
            }
        },
        previewerLayer = {
            foreground = { current ->
                AnimatedVisibility(
                    state.imagePreviewerState.showToolbar,
                    enter = expandVertically(),
                    exit = shrinkVertically()
                ) {
                    TopAppBar(
                        modifier = Modifier
                            .background(Color.Black.copy(alpha = 0.5f))
                            .statusBarsPadding(),
                        title = {},
                        navigationIcon = {
                            IconButton(onClick = {
                                coroutineScope.launch {
                                    previewerState.closeTransform()
                                    systemUiController.reset()
//                                    onEvent(MessagePageEvent.UpdateImagePreviewerSnapshotList(emptyList(), -1))
                                }
                            }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "back"
                                )
                            }
                        },
                        actions = {
                            val currentMediaKind = state.imagePreviewerState.imageSnapshotList
                                .getOrNull(current)
                                ?.image
                                ?.fileName
                                ?.let(ExtensionMediaLoader::detectAnimatedMediaKind)
                                ?: AnimatedMediaKind.IMAGE
                            if (currentMediaKind != AnimatedMediaKind.TGS_LOTTIE) {
                                Box(
                                    modifier = Modifier
                                        .wrapContentSize(Alignment.TopStart)
                                ) {
                                    IconButton(onClick = {
                                        onEvent(MessagePageEvent.ExpandImagePreviewerMenu(!state.imagePreviewerState.expandMenu))
                                    }) {
                                        Icon(
                                            imageVector = Icons.Outlined.MoreVert,
                                            contentDescription = "more"
                                        )
                                    }
                                    CascadeDropdownMenu(
                                        expanded = state.imagePreviewerState.expandMenu,
                                        onDismissRequest = {
                                            onEvent(MessagePageEvent.ExpandImagePreviewerMenu(false))
                                        },
                                        properties = PopupProperties(
                                            dismissOnBackPress = true,
                                            dismissOnClickOutside = true,
                                            focusable = true
                                        ),
                                        shape = MaterialTheme.shapes.medium
                                    ) {
                                        if (currentMediaKind == AnimatedMediaKind.IMAGE) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(stringResource(R.string.add_meme))
                                                },
                                                onClick = {
                                                    onEvent(MessagePageEvent.ExpandImagePreviewerMenu(false))
                                                    try {
                                                        val image =
                                                            state.imagePreviewerState.imageSnapshotList.getOrNull(current)?.image
                                                                ?: throw NoSuchElementException("id lost")
                                                        onEvent(MessagePageEvent.AddImagesToMeme(listOf(image)))
                                                    } catch (e: NoSuchElementException) {
                                                        Toast.makeText(
                                                            context,
                                                            context.getString(R.string.cannot_locate_img),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.FavoriteBorder,
                                                        contentDescription = "favorite"
                                                    )
                                                })
                                        }
                                        DropdownMenuItem(
                                            text = {
                                                Text(stringResource(R.string.save_to_local))
                                            },
                                            onClick = {
                                                onEvent(MessagePageEvent.ExpandImagePreviewerMenu(false))
                                                try {
                                                    val image =
                                                        state.imagePreviewerState.imageSnapshotList.getOrNull(current)?.image
                                                            ?: throw NoSuchElementException("id lost")
                                                    onEvent(MessagePageEvent.SaveImageToLocal(image))
                                                } catch (e: NoSuchElementException) {
                                                    Toast.makeText(
                                                        context,
                                                        context.getString(R.string.cannot_locate_img),
                                                        Toast.LENGTH_SHORT
                                                    ).show()
                                                }
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Outlined.FileDownload,
                                                    contentDescription = "download"
                                                )
                                            })
                                        if (currentMediaKind == AnimatedMediaKind.IMAGE) {
                                            DropdownMenuItem(
                                                text = {
                                                    Text(stringResource(R.string.msg_copy_image))
                                                },
                                                onClick = {
                                                    onEvent(MessagePageEvent.ExpandImagePreviewerMenu(false))
                                                    try {
                                                        val image =
                                                            state.imagePreviewerState.imageSnapshotList.getOrNull(current)?.image
                                                                ?: throw NoSuchElementException("id lost")
                                                        onEvent(MessagePageEvent.CopyImageToClipboard(image))
                                                    } catch (e: NoSuchElementException) {
                                                        Toast.makeText(
                                                            context,
                                                            context.getString(R.string.cannot_locate_img),
                                                            Toast.LENGTH_SHORT
                                                        ).show()
                                                    }
                                                },
                                                leadingIcon = {
                                                    Icon(
                                                        imageVector = Icons.Outlined.ContentCopy,
                                                        contentDescription = "copy"
                                                    )
                                                })
                                        }
                                    }
                                }
                            }
                        },
                        colors = topAppBarColors(
                            containerColor = Color.Transparent,
                            scrolledContainerColor = Color.Transparent,
                            navigationIconContentColor = Color(red = 230, green = 225, blue = 229),
                            titleContentColor = Color(red = 230, green = 225, blue = 229),
                            actionIconContentColor = Color(red = 230, green = 225, blue = 229),
                        )
                    )
                }
            }
        },
        detectGesture = {
            onTap = {
                onEvent(MessagePageEvent.ExpandImagePreviewerToolbar(!state.imagePreviewerState.showToolbar))
            }
        },
        onCloseWithDrag = {
            systemUiController.reset()
        },
        reverseLayout = !state.infoAreaState.expanded
    )
    }
}