package com.ojhdtapp.parabox.ui.message.chat

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Person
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.core.util.AnimatedMediaKind
import com.ojhdtapp.parabox.core.util.ExtensionMediaLoader
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.toFormattedTime
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.domain.service.transfer.TransferManager
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.AudioLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.FileLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ForwardLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ImageLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.LocationLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.LoopingVideoLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.PlainTextLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.QuoteReplyLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.TgsStickerLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.UnsupportedLayout
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.VideoLayout
import com.ojhdtapp.parabox.ui.message.chat.video.VideoPlayerActivity
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxUnsupported
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.origeek.imageViewer.previewer.ImagePreviewerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ForwardViewerDialog(
    state: MessagePageState.ChatDetail,
    previewerState: ImagePreviewerState,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val viewer = state.forwardViewerState
    val currentForward = viewer.stack.lastOrNull()
    if (!viewer.visible || currentForward == null) return

    val depth = viewer.stack.size
    val title = currentForward.title?.takeIf { it.isNotBlank() } ?: "聊天记录"
    var previewImageModel by remember(viewer.visible) { mutableStateOf<Any?>(null) }

    Dialog(
        onDismissRequest = {
            if (previewImageModel != null) {
                previewImageModel = null
            } else {
                onEvent(MessagePageEvent.PopForwardViewer)
            }
        },
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
        ),
    ) {
        BackHandler {
            if (previewImageModel != null) {
                previewImageModel = null
            } else {
                onEvent(MessagePageEvent.PopForwardViewer)
            }
        }

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
        Surface(
            modifier = Modifier
                .fillMaxWidth(0.94f)
                .widthIn(max = 600.dp)
                .fillMaxHeight(0.86f),
            shape = RoundedCornerShape(28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 3.dp,
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    ),
                    navigationIcon = {
                        if (depth > 1) {
                            IconButton(onClick = { onEvent(MessagePageEvent.PopForwardViewer) }) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = "返回上一层",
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
                            val subtitle = buildString {
                                append("共 ${currentForward.list.size} 条消息")
                                if (depth > 1) {
                                    append(" · 第 $depth 层")
                                }
                            }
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
                                contentDescription = "关闭",
                            )
                        }
                    },
                )
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                if (currentForward.list.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "暂无可展示的转发内容",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        itemsIndexed(
                            items = currentForward.list,
                            key = { idx, node -> "${depth}_${idx}_${node.id.orEmpty()}" },
                        ) { index, node ->
                            ForwardNodeItem(
                                node = node,
                                nodeIndex = index,
                                depth = depth,
                                state = state,
                                previewerState = previewerState,
                                onEvent = onEvent,
                                onPreviewImage = { model -> previewImageModel = model },
                            )
                        }
                    }
                }
            }
        }

        previewImageModel?.let { imgModel ->
            val ctx = LocalContext.current
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.92f))
                    .clickable { previewImageModel = null },
                contentAlignment = Alignment.Center,
            ) {
                AsyncImage(
                    model = ImageRequest.Builder(ctx)
                        .data(imgModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = "图片预览",
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                )
                IconButton(
                    onClick = { previewImageModel = null },
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(16.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = "关闭预览",
                        tint = Color.White,
                    )
                }
            }
        }
        }
    }
}

@Composable
private fun ForwardNodeItem(
    node: ParaboxForward.ForwardNode,
    nodeIndex: Int,
    depth: Int,
    state: MessagePageState.ChatDetail,
    previewerState: ImagePreviewerState,
    onEvent: (MessagePageEvent) -> Unit,
    onPreviewImage: (Any?) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val viewer = state.forwardViewerState
    val senderName = node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
        ?: node.sender?.uid?.takeIf { it.isNotBlank() }
        ?: "未知用户"
    val avatarModel = node.sender?.basicInfo?.avatar?.getModel()
    val timeLabel = node.timestamp?.takeIf { it > 0L }?.toFormattedTime(context)

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.secondaryContainer),
            contentAlignment = Alignment.Center,
        ) {
            if (avatarModel != null) {
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(avatarModel)
                        .crossfade(true)
                        .build(),
                    contentDescription = senderName,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
            } else {
                Icon(
                    imageVector = Icons.Outlined.Person,
                    contentDescription = senderName,
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier.size(20.dp),
                )
            }
        }

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = senderName,
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false),
                )
                if (!timeLabel.isNullOrBlank()) {
                    Text(
                        text = timeLabel,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.75f),
                        maxLines = 1,
                    )
                }
            }

            Surface(
                shape = RoundedCornerShape(
                    topStart = 6.dp,
                    topEnd = 18.dp,
                    bottomStart = 18.dp,
                    bottomEnd = 18.dp,
                ),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 4.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    node.messages.forEachIndexed { elemIndex, element ->
                        val syntheticElementId = ((depth.toLong() shl 32) or ((nodeIndex.toLong() and 0xFFFFL) shl 16) or (elemIndex.toLong() and 0xFFFFL))
                        ForwardNodeElement(
                            element = element,
                            elementId = syntheticElementId,
                            state = state,
                            previewerState = previewerState,
                            onEvent = onEvent,
                            onPreviewImage = onPreviewImage,
                            onLaunchVideo = { video, bounds ->
                                VideoPlayerActivity.launch(
                                    context = context,
                                    video = video,
                                    sourceView = view,
                                    sourceBounds = bounds,
                                )
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ForwardNodeElement(
    element: ParaboxMessageElement,
    elementId: Long,
    state: MessagePageState.ChatDetail,
    previewerState: ImagePreviewerState,
    onEvent: (MessagePageEvent) -> Unit,
    onPreviewImage: (Any?) -> Unit,
    onLaunchVideo: (ParaboxVideo, android.graphics.Rect?) -> Unit,
) {
    val textColor = MaterialTheme.colorScheme.onSurface
    val viewer = state.forwardViewerState

    when (element) {
        is ParaboxPlainText -> PlainTextLayout(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = textColor)) {
                    append(element.text)
                }
            }
        )
        is ParaboxAt, is ParaboxAtAll -> PlainTextLayout(
            text = buildAnnotatedString {
                withStyle(SpanStyle(color = MaterialTheme.colorScheme.primary)) {
                    append(element.contentToString())
                }
            }
        )
        is ParaboxAnnotatedText -> {
            val primary = MaterialTheme.colorScheme.primary
            PlainTextLayout(
                text = buildAnnotatedString {
                    element.forEach { part ->
                        when (part) {
                            is ParaboxAt, is ParaboxAtAll -> withStyle(SpanStyle(color = primary)) {
                                append(part.contentToString())
                            }
                            else -> withStyle(SpanStyle(color = textColor)) {
                                append(part.contentToString())
                            }
                        }
                    }
                }
            )
        }
        is ParaboxImage -> when (ExtensionMediaLoader.detectAnimatedMediaKind(element.fileName)) {
            AnimatedMediaKind.TGS_LOTTIE -> TgsStickerLayout(
                model = element.resourceInfo.getModel(),
                widthPx = element.width,
                heightPx = element.height,
            )
            AnimatedMediaKind.LOOPING_VIDEO -> LoopingVideoLayout(
                model = element.resourceInfo.getModel(),
                widthPx = element.width,
                heightPx = element.height,
            )
            AnimatedMediaKind.IMAGE -> ImageLayout(
                model = element.resourceInfo.getModel(),
                elementId = elementId,
                previewerState = previewerState,
                onClick = { onPreviewImage(element.resourceInfo.getModel()) },
                onLongClick = {},
            )
        }
        is ParaboxAudio -> AudioLayout(
            elementId = elementId,
            resourceInfo = element.resourceInfo,
            lengthSeconds = element.length,
            fileName = element.fileName,
            textColor = textColor,
            isSentByMe = false,
            animatePlayButtonEntrance = false,
            onPlayButtonEntranceConsumed = {},
        )
        is ParaboxVideo -> VideoLayout(
            video = element,
            elementId = elementId,
            onClick = { bounds -> onLaunchVideo(element, bounds) },
            onLongClick = {},
        )
        is ParaboxFile -> {
            val fileKey = TransferManager.buildResourceKey(
                resourceInfo = element.resourceInfo,
                destination = TransferDestination.LOCAL,
                fallbackName = element.name,
            )
            val task = state.transferTasksByResourceKey[fileKey]
            FileLayout(
                file = element,
                textColor = textColor,
                transferTask = task,
                onClick = {
                    when (task?.status) {
                        TransferStatus.RUNNING,
                        TransferStatus.PENDING -> onEvent(MessagePageEvent.PauseTransfer(task.taskId))
                        TransferStatus.PAUSED -> onEvent(MessagePageEvent.ResumeTransfer(task.taskId))
                        TransferStatus.COMPLETED -> {
                            val uri = task.localUri
                            if (!uri.isNullOrBlank()) {
                                onEvent(MessagePageEvent.OpenDownloadedFile(uri, task.mimeType))
                            } else {
                                onEvent(MessagePageEvent.DownloadFile(element, viewer.rootMessageId))
                            }
                        }
                        else -> onEvent(MessagePageEvent.DownloadFile(element, viewer.rootMessageId))
                    }
                },
                onLongClick = {},
            )
        }
        is ParaboxLocation -> LocationLayout(
            name = element.name,
            description = element.description,
            latitude = element.latitude,
            longitude = element.longitude,
            textColor = textColor,
            onClick = { onEvent(MessagePageEvent.OpenLocationPreviewer(element)) },
        )
        is ParaboxQuoteReply -> {
            val sender = element.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
            val summary = element.messages.joinToString(" ") { it.contentToString() }.trim()
            QuoteReplyLayout(
                senderName = sender,
                summary = summary,
                textColor = textColor,
                onClick = null,
            )
        }
        is ParaboxForward -> {
            val nestedForwardId = element.resolveForwardId()
            ForwardLayout(
                forward = element,
                textColor = textColor,
                isLoading = nestedForwardId != null && nestedForwardId in state.loadingForwardIds,
                errorMessage = nestedForwardId?.let { state.forwardErrors[it] },
                onLoadClick = nestedForwardId?.let { id ->
                    {
                        onEvent(
                            MessagePageEvent.LoadForwardMessage(
                                messageId = viewer.rootMessageId,
                                extensionId = viewer.extensionId,
                                forwardId = id,
                            )
                        )
                    }
                },
                onOpenClick = {
                    onEvent(
                        MessagePageEvent.OpenForwardViewer(
                            messageId = viewer.rootMessageId,
                            extensionId = viewer.extensionId,
                            forward = element,
                        )
                    )
                },
            )
        }
        is ParaboxUnsupported -> UnsupportedLayout()
    }
}
