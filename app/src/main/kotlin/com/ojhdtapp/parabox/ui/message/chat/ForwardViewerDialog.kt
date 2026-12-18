package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.ui.res.stringResource
import com.ojhdtapp.parabox.R

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.origeek.imageViewer.previewer.ImagePreviewerState
import kotlinx.coroutines.CancellationException

/**
 * In-window overlay for browsing merged forward messages ([ParaboxForward]), mounted in the
 * root overlay stack below [MyImagePreviewer] and [LocationPreviewer] so that:
 * 1. Native Material 3 Predictive Back gestures smoothly scale/shift and pop nested layers or dismiss.
 * 2. Message bubbles reuse [MessageItem] (`readOnly = true`) for 100% visual & behavioral parity.
 * 3. Tapping images/locations seamlessly launches [MyImagePreviewer] (with shared-element zoom)
 *    and [LocationPreviewer] directly above this overlay.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardViewerOverlay(
    modifier: Modifier = Modifier,
    state: MessagePageState.ChatDetail,
    layoutType: LayoutType,
    previewerState: ImagePreviewerState,
    displayVideoFileAsVideo: Boolean = true,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val viewer = state.forwardViewerState
    val isVisible = viewer.visible && viewer.stack.isNotEmpty()
    // Preserve last non-empty stack during exit animation so the card fades out cleanly with the scrim
    var lastStack by remember { mutableStateOf(viewer.stack) }
    if (isVisible) {
        lastStack = viewer.stack
    }
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    // Reset backProgress only when opening or switching stack depth while staying visible;
    // never snap back to 0f when closing, otherwise AnimatedVisibility flashes back to full scale/alpha.
    LaunchedEffect(isVisible, viewer.stack.size) {
        if (isVisible) {
            backProgress.snapTo(0f)
        }
    }

    // Only intercept predictive back when no higher-priority media/location previewer is open
    val canInterceptBack = isVisible && !previewerState.canClose && !state.locationPreviewerState.visible
    if (canInterceptBack) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                onEvent(MessagePageEvent.PopForwardViewer)
            } catch (e: CancellationException) {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier.fillMaxSize(),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val currentProgress = backProgress.value
        val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val scrimAlpha = lerp(0.52f, 0.16f, currentProgress)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150)),
                    )
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { onEvent(MessagePageEvent.PopForwardViewer) },
                    ),
            )
            val activeStack = if (isVisible) viewer.stack else lastStack
            val depth = activeStack.size
            val currentForward = activeStack.lastOrNull() ?: return@Box
            val title = currentForward.title?.takeIf { it.isNotBlank() } ?: stringResource(R.string.msg_chat_history_title)

            Surface(
                modifier = Modifier
                    .animateEnterExit(
                        enter = fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.94f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                        exit = fadeOut(tween(150)) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = tween(150),
                        ),
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .padding(horizontal = if (layoutType == LayoutType.SPLIT) 32.dp else 12.dp, vertical = 16.dp)
                    .widthIn(max = 620.dp)
                    .fillMaxWidth()
                    .fillMaxHeight(if (layoutType == LayoutType.SPLIT) 0.9f else 0.86f)
                    .graphicsLayer {
                        val scale = lerp(1f, PredictiveBackDefaults.DialogMinScale, currentProgress)
                        scaleX = scale
                        scaleY = scale
                        translationX = direction * PredictiveBackDefaults.DialogMaxShift.toPx() * currentProgress
                        alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentProgress)
                    }
                    // Consume clicks inside the sheet so tapping background doesn't dismiss it
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainer,
                tonalElevation = 3.dp,
                shadowElevation = 8.dp,
            ) {
                Column(modifier = Modifier.fillMaxSize()) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                        navigationIcon = {
                            if (depth > 1) {
                                IconButton(onClick = { onEvent(MessagePageEvent.PopForwardViewer) }) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                        contentDescription = stringResource(R.string.msg_navigate_up_layer),
                                    )
                                }
                            }
                        },
                        title = {
                            Column {
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.titleMedium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val totalText = stringResource(R.string.msg_forward_total_messages, currentForward.list.size)
                                val depthSuffix = if (depth > 1) stringResource(R.string.msg_forward_depth_suffix, depth) else ""
                                val subtitle = totalText + depthSuffix
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        },
                        actions = {
                            IconButton(onClick = { onEvent(MessagePageEvent.CloseForwardViewer) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = stringResource(R.string.msg_close),
                                )
                            }
                        },
                    )
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                    AnimatedContent(
                        targetState = depth to currentForward,
                        transitionSpec = {
                            if (targetState.first >= initialState.first) {
                                (slideInHorizontally { it / 6 } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally { -it / 8 } + fadeOut(tween(140)))
                            } else {
                                (slideInHorizontally { -it / 6 } + fadeIn(tween(180))) togetherWith
                                    (slideOutHorizontally { it / 8 } + fadeOut(tween(140)))
                            }
                        },
                        label = "forward_layer_transition",
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                    ) { (layerDepth, layerForward) ->
                        ForwardLayerMessageList(
                            forward = layerForward,
                            depth = layerDepth,
                            state = state,
                            previewerState = previewerState,
                            displayVideoFileAsVideo = displayVideoFileAsVideo,
                            onEvent = onEvent,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForwardLayerMessageList(
    forward: ParaboxForward,
    depth: Int,
    state: MessagePageState.ChatDetail,
    previewerState: ImagePreviewerState,
    displayVideoFileAsVideo: Boolean = true,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val viewer = state.forwardViewerState
    val chatPkg = state.chat?.pkg.orEmpty()
    val chatId = state.chat?.chatId ?: -1L

    if (forward.list.isEmpty()) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.msg_forward_empty),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        return
    }

    val unknownUserLabel = stringResource(R.string.msg_unknown_user)
    val messageItems = remember(forward, depth, chatPkg, chatId, viewer.extensionId, unknownUserLabel) {
        forward.list.mapIndexed { index, node ->
            val senderUid = node.sender?.uid?.takeIf { it.isNotBlank() }
                ?: node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
                ?: "forward_sender_$index"
            val senderName = node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
                ?: node.sender?.uid?.takeIf { it.isNotBlank() }
                ?: unknownUserLabel
            val senderAvatar = node.sender?.basicInfo?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo
            val contact = Contact(
                name = senderName,
                avatar = senderAvatar,
                pkg = chatPkg,
                uid = senderUid,
                connectionId = viewer.extensionId,
                isFriend = false,
                contactId = -(depth * 100_000L + index + 1L),
            )
            // Positive synthetic messageId kept well away from real Room auto-increment IDs
            // so Message.contentsId ("${messageId}${elemIndex}".toLong()) stays unique & valid.
            val syntheticMessageId = 900_000_000L + depth * 100_000L + index
            val message = Message(
                contents = node.messages,
                contentTypes = 0,
                contentString = node.messages.joinToString(" ") { it.contentToString() },
                senderId = contact.contactId,
                chatId = chatId,
                timestamp = node.timestamp ?: 0L,
                sentByMe = false,
                verified = true,
                pkg = chatPkg,
                uid = node.id ?: "fwd_${depth}_$index",
                extensionId = viewer.extensionId,
                messageId = syntheticMessageId,
            )
            ChatPageUiModel.MessageWithSender(
                message = message,
                sender = contact,
            )
        }
    }

    val layerImageSnapshots = remember(messageItems) {
        buildList {
            messageItems.forEachIndexed { nodeIdx, item ->
                item.message.contents.forEachIndexed { elemIdx, elem ->
                    if (elem is ParaboxImage) {
                        add(
                            MessagePageState.ImagePreviewerState.ImagePreviewerItem(
                                image = elem,
                                elementId = item.message.contentsId[elemIdx],
                                indexInPaging = nodeIdx,
                            )
                        )
                    }
                }
            }
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        itemsIndexed(
            items = messageItems,
            key = { idx, item -> "${depth}_${idx}_${item.message.uid}" },
        ) { index, item ->
            val prev = messageItems.getOrNull(index - 1)
            val next = messageItems.getOrNull(index + 1)
            val isFirst = !isSameForwardSender(prev?.sender, item.sender)
            val isLast = !isSameForwardSender(next?.sender, item.sender)

            MessageItem(
                state = state,
                messageWithSender = item,
                previewerState = previewerState,
                isFirst = isFirst,
                isLast = isLast,
                shouldDisplayTime = item.message.timestamp > 0L,
                displayVideoFileAsVideo = displayVideoFileAsVideo,
                onImageClick = { clickedElementId ->
                    val targetIdx = layerImageSnapshots.indexOfFirst { it.elementId == clickedElementId }
                    if (targetIdx >= 0) {
                        onEvent(
                            MessagePageEvent.UpdateImagePreviewerSnapshotList(
                                list = layerImageSnapshots,
                                targetElementIndex = targetIdx,
                            )
                        )
                    }
                },
                onAvatarClick = {},
                onAvatarLongClick = {},
                readOnly = true,
                forwardOwnerMessageId = viewer.rootMessageId,
                forwardOwnerExtensionId = viewer.extensionId,
                onEvent = onEvent,
            )
        }
    }
}

/**
 * Determines whether two adjacent nodes inside a merged forward belong to the same sender.
 * In addition to [Contact.platformEqual] (`pkg` + `uid`), also requires matching display `name`,
 * because some platforms (e.g. QQ MultiMsg privacy masking with UIN `1094950020`) assign the
 * same placeholder UID to distinct senders while preserving their display names.
 */
internal fun isSameForwardSender(a: Contact?, b: Contact?): Boolean {
    if (a == null || b == null) return false
    return a.platformEqual(b) && a.name == b.name
}
