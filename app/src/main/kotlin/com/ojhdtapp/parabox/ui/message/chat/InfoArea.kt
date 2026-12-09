package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.ui.res.stringResource

import android.util.Log
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.IconButton
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.fastJoinToString
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material3.Surface
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalView
import androidx.core.graphics.toRect
import coil.compose.AsyncImage
import com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil
import com.ojhdtapp.parabox.ui.message.chat.video.VideoPlayerActivity
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.AnimatedMediaKind
import com.ojhdtapp.parabox.core.util.ExtensionMediaLoader
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.TgsStickerLayout
import com.ojhdtapp.parabox.data.local.entity.ChatTagsUpdate
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.MyFilterChip
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.origeek.imageViewer.previewer.ImagePreviewerState
import com.origeek.imageViewer.previewer.TransformImageView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoArea(
    modifier: Modifier = Modifier,
    contactPagingDataFlow: Flow<PagingData<ContactWithExtensionInfo>>,
    infoAreaState: MessagePageState.InfoAreaState,
    transferTasksByResourceKey: Map<String, com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity> = emptyMap(),
    previewerState: ImagePreviewerState,
    imageSnapshotList: List<MessagePageState.ImagePreviewerState.ImagePreviewerItem>,
    onImageClick: (indexOfSnapshot: Int, elementId: Long) -> Unit,
    onLazyGridEndReached: () -> Unit,
    onShowContactDetail: (contactWithExtensionInfo: ContactWithExtensionInfo) -> Unit,
    onClose: () -> Unit = { },
    onEvent: (MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit = { },
) {
    val coroutineScope = rememberCoroutineScope()
    Column(modifier = modifier) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = { Text(text = stringResource(R.string.msg_chat_info_title)) },
            actions = {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = {
                        PlainTooltip {
                            Text(stringResource(R.string.msg_edit_chat_info))
                        }
                    },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {
                        onEvent(MessagePageEvent.OpenInfoArea(false))
                        onClose()
                    }) {
                        Icon(imageVector = Icons.Outlined.Edit, contentDescription = "edit")
                    }
                }
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = {
                        PlainTooltip {
                            Text(stringResource(R.string.msg_close))
                        }
                    },
                    state = rememberTooltipState()
                ) {
                    IconButton(onClick = {
                        onEvent(MessagePageEvent.OpenInfoArea(false))
                        onClose()
                    }) {
                        Icon(imageVector = Icons.Outlined.Close, contentDescription = "close")
                    }
                }
            },
            colors = TopAppBarDefaults.topAppBarColors(
                containerColor = Color.Transparent
            )
        )
        val tabList = listOf<String>(
            stringResource(R.string.settings),
            stringResource(R.string.msg_info_tab_media),
            stringResource(R.string.file),
            stringResource(R.string.msg_info_tab_members)
        )
        val pagerState = rememberPagerState() { tabList.size }
        androidx.compose.material3.PrimaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = Color.Transparent
        ) {
            tabList.forEachIndexed { index, s ->
                Tab(selected = index == pagerState.currentPage, onClick = {
                    coroutineScope.launch {
                        pagerState.animateScrollToPage(index)
                    }
                }, text = { Text(text = s) })
            }
        }
        HorizontalPager(modifier = Modifier.weight(1f), state = pagerState) {
            when (it) {
                0 -> {
                    InfoSettingArea(
                        infoAreaState = infoAreaState,
                        onEvent = onEvent,
                        onMainSharedEvent = onMainSharedEvent,
                    )
                }

                1 -> {
                    InfoGalleryArea(
                        mediaSnapshotList = infoAreaState.mediaSnapshotList,
                        previewerState = previewerState,
                        onImageClick = onImageClick,
                        onLazyGridEndReached = onLazyGridEndReached,
                        onEvent = onEvent
                    )
                }

                2 -> {
                    InfoFileArea(
                        fileSnapshotList = infoAreaState.fileSnapshotList,
                        transferTasksByResourceKey = transferTasksByResourceKey,
                        onLazyListEndReached = onLazyGridEndReached,
                        onEvent = onEvent,
                    )
                }

                3 -> {
                    InfoContactArea(
                        contactPagingDataFlow = contactPagingDataFlow,
                        onShowContactDetail = onShowContactDetail,
                        onEvent = onEvent
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun InfoSettingArea(
    modifier: Modifier = Modifier,
    infoAreaState: MessagePageState.InfoAreaState,
    onEvent: (MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit = { },
) {
    Column(
        modifier = modifier
            .fillMaxHeight()
            .verticalScroll(rememberScrollState())
    ) {
        SettingHeader(text = stringResource(R.string.notification))
        SettingItem(
            title = stringResource(R.string.msg_allow_notifications),
            subTitle = stringResource(R.string.msg_allow_notifications_desc),
            selected = false,
            layoutType = LayoutType.NORMAL,
            trailingIcon = {
                Switch(
                    enabled = infoAreaState.realTimeChat != null,
                    checked = infoAreaState.realTimeChat?.isNotificationEnabled ?: false,
                    onCheckedChange = {
                        if (infoAreaState.realTimeChat != null) {
                            onEvent(
                                MessagePageEvent.UpdateChatNotificationEnabled(
                                    infoAreaState.realTimeChat.chatId,
                                    it,
                                    infoAreaState.realTimeChat.isNotificationEnabled
                                )
                            )
                        }
                    })
            }) {
            if (infoAreaState.realTimeChat != null) {
                onEvent(
                    MessagePageEvent.UpdateChatNotificationEnabled(
                        infoAreaState.realTimeChat.chatId,
                        !infoAreaState.realTimeChat.isNotificationEnabled,
                        infoAreaState.realTimeChat.isNotificationEnabled
                    )
                )
            }
        }
        SettingHeader(text = stringResource(R.string.msg_quick_actions))
        SettingItem(
            title = stringResource(R.string.archive_title),
            subTitle = stringResource(R.string.msg_archive_chat_desc),
            selected = false,
            layoutType = LayoutType.NORMAL,
            trailingIcon = {
                Switch(
                    enabled = infoAreaState.realTimeChat != null,
                    checked = infoAreaState.realTimeChat?.isArchived ?: false,
                    onCheckedChange = {
                        if (infoAreaState.realTimeChat != null) {
                            onEvent(
                                MessagePageEvent.UpdateChatArchive(
                                    infoAreaState.realTimeChat.chatId,
                                    it,
                                    infoAreaState.realTimeChat.isArchived
                                )
                            )
                        }
                    })
            }) {
            if (infoAreaState.realTimeChat != null) {
                onEvent(
                    MessagePageEvent.UpdateChatArchive(
                        infoAreaState.realTimeChat.chatId,
                        !infoAreaState.realTimeChat.isArchived,
                        infoAreaState.realTimeChat.isArchived
                    )
                )
            }
        }
        SettingItem(
            title = stringResource(R.string.dropdown_menu_pin),
            subTitle = stringResource(R.string.msg_pin_chat_desc),
            selected = false,
            layoutType = LayoutType.NORMAL,
            trailingIcon = {
                Switch(
                    enabled = infoAreaState.realTimeChat != null,
                    checked = infoAreaState.realTimeChat?.isPinned ?: false,
                    onCheckedChange = {
                        if (infoAreaState.realTimeChat != null) {
                            onEvent(
                                MessagePageEvent.UpdateChatPin(
                                    infoAreaState.realTimeChat.chatId,
                                    it,
                                    infoAreaState.realTimeChat.isPinned
                                )
                            )
                        }
                    })
            }) {
            if (infoAreaState.realTimeChat != null) {
                onEvent(
                    MessagePageEvent.UpdateChatPin(
                        infoAreaState.realTimeChat.chatId,
                        !infoAreaState.realTimeChat.isPinned,
                        infoAreaState.realTimeChat.isPinned
                    )
                )
            }
        }
        SettingItem(
            title = stringResource(R.string.msg_temporarily_hide),
            subTitle = stringResource(R.string.msg_temporarily_hide_desc),
            selected = false,
            layoutType = LayoutType.NORMAL,
            trailingIcon = {
                Switch(
                    enabled = infoAreaState.realTimeChat != null,
                    checked = infoAreaState.realTimeChat?.isHidden ?: false,
                    onCheckedChange = {
                        if (infoAreaState.realTimeChat != null) {
                            onEvent(
                                MessagePageEvent.UpdateChatHide(
                                    infoAreaState.realTimeChat.chatId,
                                    it,
                                    infoAreaState.realTimeChat.isHidden
                                )
                            )
                        }
                    })
            }) {
            if (infoAreaState.realTimeChat != null) {
                onEvent(
                    MessagePageEvent.UpdateChatHide(
                        infoAreaState.realTimeChat.chatId,
                        !infoAreaState.realTimeChat.isHidden,
                        infoAreaState.realTimeChat.isHidden
                    )
                )
            }
        }
        SettingHeader(text = stringResource(R.string.msg_tags_section))
        if (infoAreaState.realTimeChat?.tags?.isNotEmpty() == true) {
            FlowRow(
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                infoAreaState.realTimeChat?.tags?.forEach {
                    MyFilterChip(
                        selected = false,
                        label = { Text(text = it) }
                    ) {}
                }
            }
        }
        SettingItem(
            title = stringResource(R.string.msg_edit_tags),
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.NewLabel,
                    contentDescription = "new label",
                    tint = MaterialTheme.colorScheme.onSurface
                )
            },
            selected = false,
            layoutType = LayoutType.NORMAL,
        ) {
            if (infoAreaState.realTimeChat != null) {
                onEvent(
                    MessagePageEvent.UpdateEditingChatTags(
                        ChatTagsUpdate(
                            infoAreaState.realTimeChat.chatId,
                            infoAreaState.realTimeChat.tags
                        )

                    )
                )
            }
        }
        Spacer(modifier = Modifier.height(16.dp))
        HorizontalDivider()
        SettingHeader(text = stringResource(R.string.msg_basic_info))
        Spacer(modifier = Modifier.height(16.dp))
        infoAreaState.realTimeChat?.chatId?.let {
            InfoBlank(key = "ID", value = it.toString())
        }
        infoAreaState.realTimeChat?.uid?.let {
            InfoBlank(key = "UID", value = it)
        }
        InfoBlank(
            key = stringResource(R.string.msg_sub_chat_ids),
            value = (infoAreaState.realTimeChat?.subChatIds?.takeIf { it.isNotEmpty() }
                ?: listOf(stringResource(R.string.msg_empty_value))).fastJoinToString(",")
        )
        if (infoAreaState.realTimeChat?.subChatIds?.isNotEmpty() == true) {
            Spacer(modifier = Modifier.height(8.dp))
            androidx.compose.material3.FilledTonalButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                onClick = {
                    onMainSharedEvent(
                        MainSharedEvent.OpenNewChatSheet(
                            initialTab = com.ojhdtapp.parabox.ui.MainSharedState.NewChatSheetTab.COMPILE_CHAT,
                            editingChat = infoAreaState.realTimeChat,
                        )
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(text = stringResource(R.string.msg_recompile_chat))
            }
            Spacer(modifier = Modifier.height(8.dp))
        }
        infoAreaState.realTimeChat?.pkg?.let {
            InfoBlank(key = stringResource(R.string.msg_extension_package_name), value = it)
        }
        Spacer(modifier = Modifier.height(32.dp))
    }
}

@Composable
fun InfoGalleryArea(
    modifier: Modifier = Modifier,
    mediaSnapshotList: List<MessagePageState.InfoAreaState.InfoMediaItem>,
    previewerState: ImagePreviewerState,
    onImageClick: (indexOfSnapshot: Int, elementId: Long) -> Unit,
    onLazyGridEndReached: () -> Unit,
    onEvent: (MessagePageEvent) -> Unit
) {
    val context = LocalContext.current
    val view = LocalView.current
    val state = rememberLazyGridState()
    LaunchedEffect(state.canScrollForward) {
        if (!state.canScrollForward) {
            Log.d("parabox", "onLazyGridEndReached")
            onLazyGridEndReached()
        }
    }
    LazyVerticalGrid(
        modifier = modifier.fillMaxSize(),
        state = state,
        columns = GridCells.Fixed(3),
        verticalArrangement = Arrangement.spacedBy(3.dp),
        horizontalArrangement = Arrangement.spacedBy(3.dp)
    ) {
        itemsIndexed(items = mediaSnapshotList, key = { _, item -> item.elementId }) { index, item ->
            when (item) {
                is MessagePageState.InfoAreaState.InfoMediaItem.Image -> {
                    val mediaKind = ExtensionMediaLoader.detectAnimatedMediaKind(item.image.fileName)
                    when (mediaKind) {
                        AnimatedMediaKind.TGS_LOTTIE -> {
                            TgsStickerLayout(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .animateItem(),
                                model = item.image.resourceInfo.getModel(),
                                widthPx = item.image.width,
                                heightPx = item.image.height,
                                elementId = item.elementId,
                                previewerState = previewerState,
                                transformKey = "info_area_${item.elementId}",
                                onClick = { onImageClick(index, item.elementId) },
                            )
                        }

                        AnimatedMediaKind.LOOPING_VIDEO -> {
                            val painter = coil.compose.rememberAsyncImagePainter(
                                model = ImageRequest.Builder(context)
                                    .data(item.image.resourceInfo.getModel())
                                    .size(coil.size.Size.ORIGINAL)
                                    .crossfade(true)
                                    .memoryCacheKey("${item.elementId}")
                                    .build(),
                                error = painterResource(id = R.drawable.image_lost),
                                fallback = painterResource(id = R.drawable.image_lost),
                                contentScale = ContentScale.Crop,
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1f)
                                    .animateItem(),
                            ) {
                                TransformImageView(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .pointerInput(item.elementId) {
                                            detectTapGestures {
                                                onImageClick(index, item.elementId)
                                            }
                                        },
                                    key = "info_area_${item.elementId}",
                                    painter = painter,
                                    previewerState = previewerState,
                                )
                                Surface(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(6.dp),
                                    shape = RoundedCornerShape(6.dp),
                                    color = Color.Black.copy(alpha = 0.6f),
                                ) {
                                    Text(
                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 2.dp),
                                        text = "GIF",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = Color.White,
                                    )
                                }
                            }
                        }

                        AnimatedMediaKind.IMAGE -> {
                            val painter = coil.compose.rememberAsyncImagePainter(
                                model = ImageRequest.Builder(context)
                                    .data(item.image.resourceInfo.getModel())
                                    .size(coil.size.Size.ORIGINAL)
                                    .crossfade(true)
                                    .memoryCacheKey("${item.elementId}")
                                    .build(),
                                error = painterResource(id = R.drawable.image_lost),
                                fallback = painterResource(id = R.drawable.image_lost),
                                contentScale = ContentScale.Fit,
                            )
                            TransformImageView(
                                modifier = modifier
                                    .fillMaxWidth()
                                    .aspectRatio(1F)
                                    .pointerInput(item.elementId) {
                                        detectTapGestures {
                                            onImageClick(index, item.elementId)
                                        }
                                    }
                                    .animateItem(),
                                key = "info_area_${item.elementId}",
                                painter = painter,
                                previewerState = previewerState,
                            )
                        }
                    }
                }

                is MessagePageState.InfoAreaState.InfoMediaItem.Video -> {
                    val video = item.video
                    val thumbModel: Any? = remember(video.thumbnailResourceInfo, video.resourceInfo) {
                        video.thumbnailResourceInfo?.getModel() ?: when (val res = video.resourceInfo) {
                            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> res.uri
                            is ParaboxResourceInfo.ParaboxSyncedInfo ->
                                (res.local as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                            else -> null
                        }
                    }
                    var boundsRect by remember { mutableStateOf<android.graphics.Rect?>(null) }
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(1f)
                            .background(
                                Brush.verticalGradient(
                                    colors = listOf(Color(0xFF23272F), Color(0xFF14171C))
                                )
                            )
                            .onGloballyPositioned { coords ->
                                boundsRect = coords.boundsInWindow().toAndroidRectF().toRect()
                            }
                            .pointerInput(item.elementId, video) {
                                detectTapGestures {
                                    VideoPlayerActivity.launch(
                                        context = context,
                                        video = video,
                                        sourceView = view,
                                        sourceBounds = boundsRect,
                                    )
                                }
                            }
                            .animateItem(),
                    ) {
                        if (thumbModel != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(thumbModel)
                                    .crossfade(true)
                                    .memoryCacheKey("video_thumb_${item.elementId}")
                                    .build(),
                                contentDescription = video.fileName ?: stringResource(R.string.video),
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .align(Alignment.Center)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = stringResource(R.string.msg_play_video),
                                tint = Color.White,
                                modifier = Modifier.size(22.dp),
                            )
                        }
                        if (video.length > 0L) {
                            Surface(
                                modifier = Modifier
                                    .align(Alignment.BottomEnd)
                                    .padding(4.dp),
                                shape = RoundedCornerShape(6.dp),
                                color = Color.Black.copy(alpha = 0.62f),
                            ) {
                                Text(
                                    text = VideoMetadataUtil.formatDuration(video.length),
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                                    modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

    }
}

@Composable
fun InfoFileArea(
    modifier: Modifier = Modifier,
    fileSnapshotList: List<MessagePageState.InfoAreaState.InfoFileItem>,
    transferTasksByResourceKey: Map<String, com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity>,
    onLazyListEndReached: () -> Unit,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val listState = androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(listState.canScrollForward) {
        if (!listState.canScrollForward) {
            onLazyListEndReached()
        }
    }
    if (fileSnapshotList.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.msg_no_files),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
            state = listState,
            contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            items(
                count = fileSnapshotList.size,
                key = { fileSnapshotList[it].elementId },
            ) { idx ->
                val item = fileSnapshotList[idx]
                val file = item.file
                val ext = file.extension.ifBlank { file.name.substringAfterLast('.', "") }
                val key = com.ojhdtapp.parabox.domain.service.transfer.TransferManager.buildResourceKey(
                    file.resourceInfo,
                    com.ojhdtapp.parabox.data.local.entity.TransferDestination.LOCAL,
                    file.name,
                )
                val task = transferTasksByResourceKey[key]
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    onClick = {
                        when (task?.status) {
                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.RUNNING,
                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.PENDING ->
                                onEvent(MessagePageEvent.PauseTransfer(task.taskId))
                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.PAUSED ->
                                onEvent(MessagePageEvent.ResumeTransfer(task.taskId))
                            com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED -> {
                                val uri = task.localUri
                                if (!uri.isNullOrBlank()) {
                                    onEvent(MessagePageEvent.OpenDownloadedFile(uri, task.mimeType))
                                } else {
                                    onEvent(MessagePageEvent.DownloadFile(file))
                                }
                            }
                            else -> onEvent(MessagePageEvent.DownloadFile(file))
                        }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = com.ojhdtapp.parabox.ui.file.fileIconForExtension(ext),
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = file.name.ifBlank { stringResource(R.string.msg_unknown_file) },
                                style = MaterialTheme.typography.titleSmall,
                                maxLines = 1,
                                overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                            )
                            val subtitle = buildString {
                                if (file.size > 0L) append(com.ojhdtapp.parabox.core.util.FileUtil.formatFileSize(file.size))
                                if (item.senderName.isNotBlank()) {
                                    if (isNotEmpty()) append(" · ")
                                    append(item.senderName)
                                }
                            }
                            if (subtitle.isNotBlank()) {
                                Text(
                                    text = subtitle,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            }
            item {
                Spacer(modifier = Modifier.navigationBarsPadding())
            }
        }
    }
}

@Composable
fun InfoContactArea(
    modifier: Modifier = Modifier,
    contactPagingDataFlow: Flow<PagingData<ContactWithExtensionInfo>>,
    onShowContactDetail: (contactWithExtensionInfo: ContactWithExtensionInfo) -> Unit,
    onEvent: (MessagePageEvent) -> Unit
) {
    val contactLazyPagingItems = contactPagingDataFlow.collectAsLazyPagingItems()
    LazyColumn(
        modifier = modifier.fillMaxSize(),
    ) {
        items(
            count = contactLazyPagingItems.itemCount,
            key = contactLazyPagingItems.itemKey { it.contact.contactId }
        ) { index ->
            val item = contactLazyPagingItems[index]
            if (item == null) {
                EmptyPlainContactItem(
                    modifier = Modifier.animateItem()
                )
            } else {
                PlainContactItem(
                    modifier = Modifier.animateItem(),
                    name = item.contact.name,
                    lastName = (index - 1).takeIf { it >= 0 }
                        ?.let { contactLazyPagingItems.peek(it) }?.contact?.name,
                    avatarModel = item.contact.avatar.getModel(),
                    extName = item.connectionInfo?.alias.orEmpty(),
                ) {
                    onShowContactDetail(item)
                }
            }
        }
        item {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
fun InfoBlank(
    modifier: Modifier = Modifier,
    key: String,
    value: String
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp, vertical = 8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Text(
            modifier = Modifier.width(108.dp),
            text = key, maxLines = 1, color = MaterialTheme.colorScheme.primary
        )
        Text(modifier = Modifier.weight(1f), text = value, maxLines = 2, color = MaterialTheme.colorScheme.onSurface)
    }
}
