package com.ojhdtapp.parabox.ui.message.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.util.Log
import android.widget.Toast
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.OpenInNew
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Key
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material.icons.outlined.NotificationsOff
import androidx.compose.material.icons.outlined.Numbers
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.CircularWavyProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.WavyProgressIndicatorDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRowDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.fastJoinToString
import androidx.core.graphics.toRect
import androidx.paging.LoadState as PagingLoadState
import androidx.paging.PagingData
import androidx.paging.compose.collectAsLazyPagingItems
import androidx.paging.compose.itemKey
import coil.compose.AsyncImage
import coil.compose.rememberAsyncImagePainter
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.AnimatedMediaKind
import com.ojhdtapp.parabox.core.util.ExtensionMediaLoader
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.FormUtil
import com.ojhdtapp.parabox.core.util.toTimeUntilNow
import com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil
import com.ojhdtapp.parabox.data.local.entity.ChatTagsUpdate
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.domain.service.transfer.TransferManager
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.placeholder
import com.ojhdtapp.parabox.ui.common.rememberExpressiveImageErrorPainter
import com.ojhdtapp.parabox.ui.contact.ContactFastScroller
import com.ojhdtapp.parabox.ui.contact.ContactListData
import com.ojhdtapp.parabox.ui.contact.ContactListEntry
import com.ojhdtapp.parabox.ui.contact.ContactSectionHeader
import com.ojhdtapp.parabox.ui.file.fileIconForExtension
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ExpressiveShapeLoadingIndicator
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.TgsStickerLayout
import com.ojhdtapp.parabox.ui.message.chat.video.VideoPlayerActivity
import com.ojhdtapp.parabox.ui.setting.SettingExpressiveColors
import com.ojhdtapp.parabox.ui.setting.SettingGroupItemGap
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.settingCardShape
import com.ojhdtapp.parabox.ui.setting.settingGroupPosition
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.origeek.imageViewer.previewer.ImagePreviewerState
import com.origeek.imageViewer.previewer.TransformImageView
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun InfoArea(
    modifier: Modifier = Modifier,
    memberListData: ContactListData,
    infoAreaState: MessagePageState.InfoAreaState,
    transferTasksByResourceKey: Map<String, TransferTaskEntity> = emptyMap(),
    chatFavoriteCount: Int = 0,
    previewerState: ImagePreviewerState,
    imageSnapshotList: List<MessagePageState.ImagePreviewerState.ImagePreviewerItem>,
    onImageClick: (indexOfSnapshot: Int, elementId: Long) -> Unit,
    onLazyGridEndReached: () -> Unit,
    onShowContactDetail: (contactWithExtensionInfo: ContactWithExtensionInfo) -> Unit,
    onOpenChatFavorites: (chatId: Long) -> Unit = { },
    onClose: () -> Unit = { },
    onEvent: (MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit = { },
) {
    val coroutineScope = rememberCoroutineScope()
    var showEditChatInfoSheet by remember { mutableStateOf(false) }

    Box(modifier = modifier) {
        Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            modifier = Modifier.statusBarsPadding(),
            title = {
                Text(
                    text = stringResource(R.string.msg_chat_info_title),
                    style = MaterialTheme.typography.titleLarge,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            actions = {
                TooltipBox(
                    positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                    tooltip = {
                        PlainTooltip {
                            Text(stringResource(R.string.msg_edit_chat_info))
                        }
                    },
                    state = rememberTooltipState(),
                ) {
                    IconButton(
                        enabled = infoAreaState.realTimeChat != null,
                        onClick = {
                            showEditChatInfoSheet = true
                        },
                    ) {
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
                    state = rememberTooltipState(),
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
                containerColor = Color.Transparent,
            ),
        )
        val tabList = listOf(
            stringResource(R.string.settings),
            stringResource(R.string.msg_info_tab_media),
            stringResource(R.string.file),
            stringResource(R.string.msg_info_tab_members),
        )
        val pagerState = rememberPagerState { tabList.size }
        PrimaryTabRow(
            selectedTabIndex = pagerState.currentPage,
            containerColor = Color.Transparent,
            contentColor = MaterialTheme.colorScheme.primary,
            indicator = {
                TabRowDefaults.PrimaryIndicator(
                    modifier = Modifier.tabIndicatorOffset(pagerState.currentPage, matchContentSize = true),
                    width = 36.dp,
                    height = 3.dp,
                    shape = RoundedCornerShape(topStart = 3.dp, topEnd = 3.dp),
                )
            },
            divider = {
                HorizontalDivider(
                    color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                )
            },
        ) {
            tabList.forEachIndexed { index, title ->
                val selected = index == pagerState.currentPage
                Tab(
                    selected = selected,
                    onClick = {
                        coroutineScope.launch {
                            pagerState.animateScrollToPage(index)
                        }
                    },
                    selectedContentColor = MaterialTheme.colorScheme.primary,
                    unselectedContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    text = {
                        Text(
                            text = title,
                            style = MaterialTheme.typography.titleSmall.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                )
            }
        }
        HorizontalPager(modifier = Modifier.weight(1f), state = pagerState) { page ->
            when (page) {
                0 -> {
                    InfoSettingArea(
                        infoAreaState = infoAreaState,
                        chatFavoriteCount = chatFavoriteCount,
                        onOpenChatFavorites = onOpenChatFavorites,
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
                        onEvent = onEvent,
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
                        memberListData = memberListData,
                        onShowContactDetail = onShowContactDetail,
                    )
                }
            }
        }
        }

        EditChatInfoDialog(
            openDialog = showEditChatInfoSheet,
            chat = infoAreaState.realTimeChat,
            onDismiss = { showEditChatInfoSheet = false },
            onConfirm = { newName, newAvatar, customAvatarSourceUri ->
                val editingChat = infoAreaState.realTimeChat
                showEditChatInfoSheet = false
                if (editingChat != null) {
                    onEvent(
                        MessagePageEvent.UpdateChatBasicInfo(
                            chatId = editingChat.chatId,
                            name = newName,
                            avatar = newAvatar,
                            oldName = editingChat.name,
                            oldAvatar = editingChat.avatar,
                            customAvatarSourceUri = customAvatarSourceUri,
                        )
                    )
                }
            },
        )
    }
}

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InfoSettingArea(
    modifier: Modifier = Modifier,
    infoAreaState: MessagePageState.InfoAreaState,
    chatFavoriteCount: Int = 0,
    onOpenChatFavorites: (chatId: Long) -> Unit = { },
    onEvent: (MessagePageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit = { },
) {
    val context = LocalContext.current
    val chat = infoAreaState.realTimeChat
    val cardColor = SettingExpressiveColors.cardContainerColor()

    fun copyToClipboard(label: String, value: String) {
        if (value.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText(label, value))
        Toast.makeText(context, context.getString(R.string.msg_copied_to_clipboard), Toast.LENGTH_SHORT).show()
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(bottom = 24.dp),
    ) {
        if (chat != null) {
            Spacer(modifier = Modifier.height(14.dp))
            InfoChatHeroCard(
                chat = chat,
                containerColor = cardColor,
            )
            Spacer(modifier = Modifier.height(12.dp))
            SettingItem(
                title = stringResource(R.string.favorite_chat_saved_entry),
                subTitle = stringResource(R.string.favorite_chat_saved_count, chatFavoriteCount),
                leadingIcon = {
                    InfoSettingIconBadge(
                        icon = Icons.Outlined.Bookmarks,
                        active = chatFavoriteCount > 0,
                    )
                },
                selected = false,
                layoutType = LayoutType.NORMAL,
                position = SettingGroupPosition.SINGLE,
                containerColor = cardColor,
            ) {
                onOpenChatFavorites(chat.chatId)
            }
        }

        // Notification section
        SettingHeader(
            text = stringResource(R.string.notification),
            isFirst = chat == null,
        )
        val notificationEnabled = chat?.isNotificationEnabled ?: false
        SettingItem(
            title = stringResource(R.string.msg_allow_notifications),
            subTitle = stringResource(R.string.msg_allow_notifications_desc),
            leadingIcon = {
                InfoSettingIconBadge(
                    icon = if (notificationEnabled) Icons.Outlined.NotificationsActive else Icons.Outlined.NotificationsOff,
                    active = notificationEnabled,
                )
            },
            selected = false,
            layoutType = LayoutType.NORMAL,
            disabled = chat == null,
            position = SettingGroupPosition.SINGLE,
            containerColor = cardColor,
            trailingIcon = {
                InfoExpressiveSwitch(
                    enabled = chat != null,
                    checked = notificationEnabled,
                    onCheckedChange = { checked ->
                        chat?.let {
                            onEvent(
                                MessagePageEvent.UpdateChatNotificationEnabled(
                                    it.chatId,
                                    checked,
                                    it.isNotificationEnabled,
                                ),
                            )
                        }
                    },
                )
            },
        ) {
            chat?.let {
                onEvent(
                    MessagePageEvent.UpdateChatNotificationEnabled(
                        it.chatId,
                        !it.isNotificationEnabled,
                        it.isNotificationEnabled,
                    ),
                )
            }
        }

        // Quick actions segmented group
        SettingHeader(text = stringResource(R.string.msg_quick_actions))
        val isArchived = chat?.isArchived ?: false
        SettingItem(
            title = stringResource(R.string.archive_title),
            subTitle = stringResource(R.string.msg_archive_chat_desc),
            leadingIcon = {
                InfoSettingIconBadge(
                    icon = Icons.Outlined.Archive,
                    active = isArchived,
                )
            },
            selected = false,
            layoutType = LayoutType.NORMAL,
            disabled = chat == null,
            position = SettingGroupPosition.TOP,
            containerColor = cardColor,
            trailingIcon = {
                InfoExpressiveSwitch(
                    enabled = chat != null,
                    checked = isArchived,
                    onCheckedChange = { checked ->
                        chat?.let {
                            onEvent(
                                MessagePageEvent.UpdateChatArchive(
                                    it.chatId,
                                    checked,
                                    it.isArchived,
                                ),
                            )
                        }
                    },
                )
            },
        ) {
            chat?.let {
                onEvent(
                    MessagePageEvent.UpdateChatArchive(
                        it.chatId,
                        !it.isArchived,
                        it.isArchived,
                    ),
                )
            }
        }
        val isPinned = chat?.isPinned ?: false
        SettingItem(
            title = stringResource(R.string.dropdown_menu_pin),
            subTitle = stringResource(R.string.msg_pin_chat_desc),
            leadingIcon = {
                InfoSettingIconBadge(
                    icon = Icons.Outlined.PushPin,
                    active = isPinned,
                )
            },
            selected = false,
            layoutType = LayoutType.NORMAL,
            disabled = chat == null,
            position = SettingGroupPosition.MIDDLE,
            containerColor = cardColor,
            trailingIcon = {
                InfoExpressiveSwitch(
                    enabled = chat != null,
                    checked = isPinned,
                    onCheckedChange = { checked ->
                        chat?.let {
                            onEvent(
                                MessagePageEvent.UpdateChatPin(
                                    it.chatId,
                                    checked,
                                    it.isPinned,
                                ),
                            )
                        }
                    },
                )
            },
        ) {
            chat?.let {
                onEvent(
                    MessagePageEvent.UpdateChatPin(
                        it.chatId,
                        !it.isPinned,
                        it.isPinned,
                    ),
                )
            }
        }
        val isHidden = chat?.isHidden ?: false
        SettingItem(
            title = stringResource(R.string.msg_temporarily_hide),
            subTitle = stringResource(R.string.msg_temporarily_hide_desc),
            leadingIcon = {
                InfoSettingIconBadge(
                    icon = Icons.Outlined.VisibilityOff,
                    active = isHidden,
                )
            },
            selected = false,
            layoutType = LayoutType.NORMAL,
            disabled = chat == null,
            position = SettingGroupPosition.BOTTOM,
            containerColor = cardColor,
            trailingIcon = {
                InfoExpressiveSwitch(
                    enabled = chat != null,
                    checked = isHidden,
                    onCheckedChange = { checked ->
                        chat?.let {
                            onEvent(
                                MessagePageEvent.UpdateChatHide(
                                    it.chatId,
                                    checked,
                                    it.isHidden,
                                ),
                            )
                        }
                    },
                )
            },
        ) {
            chat?.let {
                onEvent(
                    MessagePageEvent.UpdateChatHide(
                        it.chatId,
                        !it.isHidden,
                        it.isHidden,
                    ),
                )
            }
        }

        // Tags segmented group
        SettingHeader(text = stringResource(R.string.msg_tags_section))
        val tags = chat?.tags.orEmpty()
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = SettingGroupItemGap),
            shape = settingCardShape(SettingGroupPosition.TOP),
            color = cardColor,
        ) {
            if (tags.isNotEmpty()) {
                FlowRow(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    tags.forEach { tag ->
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Tag,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = tag,
                                    style = MaterialTheme.typography.labelLarge,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Tag,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.msg_no_tags_hint),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
        SettingItem(
            title = stringResource(R.string.msg_edit_tags),
            leadingIcon = {
                InfoSettingIconBadge(
                    icon = Icons.Outlined.NewLabel,
                    active = false,
                )
            },
            trailingIcon = {
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            selected = false,
            layoutType = LayoutType.NORMAL,
            disabled = chat == null,
            position = SettingGroupPosition.BOTTOM,
            containerColor = cardColor,
        ) {
            chat?.let {
                onEvent(
                    MessagePageEvent.UpdateEditingChatTags(
                        ChatTagsUpdate(
                            it.chatId,
                            it.tags,
                        ),
                    ),
                )
            }
        }

        // Basic info segmented group
        SettingHeader(text = stringResource(R.string.msg_basic_info))
        val emptyValue = stringResource(R.string.msg_empty_value)
        val subChatIdsLabel = stringResource(R.string.msg_sub_chat_ids)
        val pkgLabel = stringResource(R.string.msg_extension_package_name)
        val metadataItems = buildList {
            chat?.chatId?.let {
                add(InfoMetadataEntry(Icons.Outlined.Numbers, "ID", it.toString(), copyable = true))
            }
            chat?.uid?.let {
                add(InfoMetadataEntry(Icons.Outlined.Key, "UID", it, copyable = true))
            }
            val subChatValue = (chat?.subChatIds?.takeIf { it.isNotEmpty() } ?: listOf(emptyValue))
                .fastJoinToString(", ")
            add(
                InfoMetadataEntry(
                    icon = Icons.Outlined.Forum,
                    key = subChatIdsLabel,
                    value = subChatValue,
                    copyable = chat?.subChatIds?.isNotEmpty() == true,
                ),
            )
            chat?.pkg?.let {
                add(InfoMetadataEntry(Icons.Outlined.Extension, pkgLabel, it, copyable = true))
            }
        }
        metadataItems.forEachIndexed { index, entry ->
            val position = settingGroupPosition(index, metadataItems.size)
            InfoBlank(
                key = entry.key,
                value = entry.value,
                icon = entry.icon,
                position = position,
                containerColor = cardColor,
                copyable = entry.copyable,
                onClick = if (entry.copyable) {
                    { copyToClipboard(entry.key, entry.value) }
                } else {
                    null
                },
            )
        }

        if (chat?.subChatIds?.isNotEmpty() == true) {
            var showDeleteCompiledConfirm by remember(chat.chatId) { mutableStateOf(false) }
            if (showDeleteCompiledConfirm) {
                com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog(
                    onDismissRequest = { showDeleteCompiledConfirm = false },
                    icon = {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                        )
                    },
                    title = {
                        Text(text = stringResource(R.string.msg_delete_compiled_chat_confirm_title))
                    },
                    text = {
                        Text(text = stringResource(R.string.msg_delete_compiled_chat_confirm_desc))
                    },
                    confirmButton = {
                        TextButton(
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = MaterialTheme.colorScheme.error,
                            ),
                            onClick = {
                                showDeleteCompiledConfirm = false
                                onEvent(
                                    MessagePageEvent.DeleteCompiledChat(
                                        chatId = chat.chatId,
                                        onSuccess = {
                                            onMainSharedEvent(
                                                MainSharedEvent.MenuNavigate(
                                                    com.ojhdtapp.parabox.ui.MenuNavigateTarget.Message
                                                )
                                            )
                                        },
                                    )
                                )
                            },
                        ) {
                            Text(text = stringResource(R.string.delete_confirm))
                        }
                    },
                    dismissButton = {
                        TextButton(onClick = { showDeleteCompiledConfirm = false }) {
                            Text(text = stringResource(R.string.cancel))
                        }
                    },
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            FilledTonalButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(48.dp),
                shape = CircleShape,
                onClick = {
                    onMainSharedEvent(
                        MainSharedEvent.OpenNewChatSheet(
                            initialTab = MainSharedState.NewChatSheetTab.COMPILE_CHAT,
                            editingChat = chat,
                        ),
                    )
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.Edit,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.msg_recompile_chat),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
            Spacer(modifier = Modifier.height(10.dp))
            FilledTonalButton(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .height(48.dp),
                shape = CircleShape,
                colors = ButtonDefaults.filledTonalButtonColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer,
                    contentColor = MaterialTheme.colorScheme.onErrorContainer,
                ),
                onClick = {
                    showDeleteCompiledConfirm = true
                },
            ) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.msg_delete_compiled_chat),
                    style = MaterialTheme.typography.labelLarge,
                )
            }
        }

        Spacer(modifier = Modifier.navigationBarsPadding())
    }
}

private data class InfoMetadataEntry(
    val icon: ImageVector,
    val key: String,
    val value: String,
    val copyable: Boolean,
)

@Composable
private fun InfoChatHeroCard(
    chat: Chat,
    containerColor: Color,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CommonAvatar(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                model = CommonAvatarModel(
                    model = chat.avatar.getModel(),
                    name = chat.name,
                ),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = chat.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                if (chat.uid.isNotBlank()) {
                    Text(
                        text = chat.uid,
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InfoSettingIconBadge(
    icon: ImageVector,
    active: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHigh
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "infoSettingIconBg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (active) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
        label = "infoSettingIconFg",
    )
    Surface(
        modifier = modifier.size(40.dp),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun InfoExpressiveSwitch(
    checked: Boolean,
    enabled: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    Switch(
        modifier = modifier,
        enabled = enabled,
        checked = checked,
        onCheckedChange = onCheckedChange,
        thumbContent = {
            if (checked) {
                Icon(
                    imageVector = Icons.Outlined.Check,
                    contentDescription = null,
                    modifier = Modifier.size(SwitchDefaults.IconSize),
                )
            }
        },
    )
}

private enum class InfoMediaFilter {
    ALL,
    IMAGE,
    VIDEO,
}

@Composable
fun InfoGalleryArea(
    modifier: Modifier = Modifier,
    mediaSnapshotList: List<MessagePageState.InfoAreaState.InfoMediaItem>,
    previewerState: ImagePreviewerState,
    onImageClick: (indexOfSnapshot: Int, elementId: Long) -> Unit,
    onLazyGridEndReached: () -> Unit,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val context = LocalContext.current
    val view = LocalView.current
    val state = rememberLazyGridState()
    var selectedFilter by rememberSaveable { mutableStateOf(InfoMediaFilter.ALL) }

    val imageCount = remember(mediaSnapshotList) {
        mediaSnapshotList.count { it is MessagePageState.InfoAreaState.InfoMediaItem.Image }
    }
    val videoCount = remember(mediaSnapshotList) {
        mediaSnapshotList.count { it is MessagePageState.InfoAreaState.InfoMediaItem.Video }
    }
    val filteredItems = remember(mediaSnapshotList, selectedFilter) {
        when (selectedFilter) {
            InfoMediaFilter.ALL -> mediaSnapshotList.mapIndexed { idx, item -> idx to item }
            InfoMediaFilter.IMAGE -> mediaSnapshotList.mapIndexedNotNull { idx, item ->
                if (item is MessagePageState.InfoAreaState.InfoMediaItem.Image) idx to item else null
            }
            InfoMediaFilter.VIDEO -> mediaSnapshotList.mapIndexedNotNull { idx, item ->
                if (item is MessagePageState.InfoAreaState.InfoMediaItem.Video) idx to item else null
            }
        }
    }

    LaunchedEffect(state.canScrollForward) {
        if (!state.canScrollForward) {
            Log.d("parabox", "onLazyGridEndReached")
            onLazyGridEndReached()
        }
    }

    if (mediaSnapshotList.isEmpty()) {
        InfoExpressiveEmptyState(
            modifier = modifier.fillMaxSize(),
            icon = Icons.Outlined.PhotoLibrary,
            title = stringResource(R.string.msg_no_media),
            subtitle = stringResource(R.string.msg_no_media_desc),
        )
        return
    }

    Column(modifier = modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            InfoMediaFilterChip(
                selected = selectedFilter == InfoMediaFilter.ALL,
                label = "${stringResource(R.string.all)} · ${mediaSnapshotList.size}",
                onClick = { selectedFilter = InfoMediaFilter.ALL },
            )
            if (imageCount > 0) {
                InfoMediaFilterChip(
                    selected = selectedFilter == InfoMediaFilter.IMAGE,
                    label = "${stringResource(R.string.msg_type_image)} · $imageCount",
                    onClick = { selectedFilter = InfoMediaFilter.IMAGE },
                )
            }
            if (videoCount > 0) {
                InfoMediaFilterChip(
                    selected = selectedFilter == InfoMediaFilter.VIDEO,
                    label = "${stringResource(R.string.video)} · $videoCount",
                    onClick = { selectedFilter = InfoMediaFilter.VIDEO },
                )
            }
        }

        if (filteredItems.isEmpty()) {
            InfoExpressiveEmptyState(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                icon = Icons.Outlined.PhotoLibrary,
                title = stringResource(R.string.msg_no_media),
                subtitle = stringResource(R.string.msg_no_media_desc),
            )
        } else {
            val tileShape = RoundedCornerShape(16.dp)
            val placeholderBg = MaterialTheme.colorScheme.surfaceContainerHigh
            val mediaErrorPainter = rememberExpressiveImageErrorPainter()
            LazyVerticalGrid(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                state = state,
                columns = GridCells.Fixed(3),
                contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 2.dp, bottom = 24.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                itemsIndexed(
                    items = filteredItems,
                    key = { _, (_, item) -> item.elementId },
                ) { _, (originalIndex, item) ->
                    when (item) {
                        is MessagePageState.InfoAreaState.InfoMediaItem.Image -> {
                            val mediaKind = ExtensionMediaLoader.detectAnimatedMediaKind(item.image.fileName)
                            when (mediaKind) {
                                AnimatedMediaKind.TGS_LOTTIE -> {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(tileShape)
                                            .background(placeholderBg)
                                            .padding(6.dp)
                                            .animateItem(),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        TgsStickerLayout(
                                            modifier = Modifier.fillMaxSize(),
                                            model = item.image.resourceInfo.getModel(),
                                            widthPx = item.image.width,
                                            heightPx = item.image.height,
                                            elementId = item.elementId,
                                            previewerState = previewerState,
                                            transformKey = "info_area_${item.elementId}",
                                            onClick = { onImageClick(originalIndex, item.elementId) },
                                        )
                                    }
                                }

                                AnimatedMediaKind.LOOPING_VIDEO -> {
                                    val painter = rememberAsyncImagePainter(
                                        model = ImageRequest.Builder(context)
                                            .data(item.image.resourceInfo.getModel())
                                            .size(coil.size.Size.ORIGINAL)
                                            .crossfade(true)
                                            .memoryCacheKey("${item.elementId}")
                                            .build(),
                                        error = mediaErrorPainter,
                                        fallback = mediaErrorPainter,
                                        contentScale = ContentScale.Crop,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(tileShape)
                                            .background(placeholderBg)
                                            .animateItem(),
                                    ) {
                                        TransformImageView(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .pointerInput(item.elementId) {
                                                    detectTapGestures {
                                                        onImageClick(originalIndex, item.elementId)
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
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.scrim.copy(alpha = 0.65f),
                                        ) {
                                            Text(
                                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                                text = "GIF",
                                                style = MaterialTheme.typography.labelSmall.copy(
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                                color = Color.White,
                                            )
                                        }
                                    }
                                }

                                AnimatedMediaKind.IMAGE -> {
                                    val painter = rememberAsyncImagePainter(
                                        model = ImageRequest.Builder(context)
                                            .data(item.image.resourceInfo.getModel())
                                            .size(coil.size.Size.ORIGINAL)
                                            .crossfade(true)
                                            .memoryCacheKey("${item.elementId}")
                                            .build(),
                                        error = mediaErrorPainter,
                                        fallback = mediaErrorPainter,
                                        contentScale = ContentScale.Crop,
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .aspectRatio(1f)
                                            .clip(tileShape)
                                            .background(placeholderBg)
                                            .animateItem(),
                                    ) {
                                        TransformImageView(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .pointerInput(item.elementId) {
                                                    detectTapGestures {
                                                        onImageClick(originalIndex, item.elementId)
                                                    }
                                                },
                                            key = "info_area_${item.elementId}",
                                            painter = painter,
                                            previewerState = previewerState,
                                        )
                                    }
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
                                    .clip(tileShape)
                                    .background(
                                        Brush.verticalGradient(
                                            colors = listOf(Color(0xFF23272F), Color(0xFF14171C)),
                                        ),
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
                                // Subtle bottom gradient scrim for duration badge legibility
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(40.dp)
                                        .align(Alignment.BottomCenter)
                                        .background(
                                            Brush.verticalGradient(
                                                colors = listOf(Color.Transparent, Color.Black.copy(alpha = 0.55f)),
                                            ),
                                        ),
                                )
                                Surface(
                                    modifier = Modifier
                                        .size(38.dp)
                                        .align(Alignment.Center),
                                    shape = CircleShape,
                                    color = Color.Black.copy(alpha = 0.54f),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(
                                            imageVector = Icons.Outlined.PlayArrow,
                                            contentDescription = stringResource(R.string.msg_play_video),
                                            tint = Color.White,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                                if (video.length > 0L) {
                                    Surface(
                                        modifier = Modifier
                                            .align(Alignment.BottomEnd)
                                            .padding(6.dp),
                                        shape = CircleShape,
                                        color = Color.Black.copy(alpha = 0.62f),
                                    ) {
                                        Text(
                                            text = VideoMetadataUtil.formatDuration(video.length),
                                            color = Color.White,
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontFeatureSettings = "tnum",
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item(span = { GridItemSpan(maxLineSpan) }) {
                    Spacer(modifier = Modifier.navigationBarsPadding())
                }
            }
        }
    }
}

@Composable
private fun InfoMediaFilterChip(
    selected: Boolean,
    label: String,
    onClick: () -> Unit,
) {
    FilterChip(
        selected = selected,
        onClick = onClick,
        shape = CircleShape,
        label = {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontFeatureSettings = "tnum",
                ),
            )
        },
        colors = FilterChipDefaults.filterChipColors(
            containerColor = SettingExpressiveColors.cardContainerColor(),
            selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            selectedLabelColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        border = FilterChipDefaults.filterChipBorder(
            enabled = true,
            selected = selected,
            borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
            selectedBorderColor = Color.Transparent,
        ),
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InfoFileArea(
    modifier: Modifier = Modifier,
    fileSnapshotList: List<MessagePageState.InfoAreaState.InfoFileItem>,
    transferTasksByResourceKey: Map<String, TransferTaskEntity>,
    onLazyListEndReached: () -> Unit,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    val cardColor = SettingExpressiveColors.cardContainerColor()

    LaunchedEffect(listState.canScrollForward) {
        if (!listState.canScrollForward) {
            onLazyListEndReached()
        }
    }

    if (fileSnapshotList.isEmpty()) {
        InfoExpressiveEmptyState(
            modifier = modifier.fillMaxSize(),
            icon = Icons.Outlined.FolderOpen,
            title = stringResource(R.string.msg_no_files),
            subtitle = stringResource(R.string.msg_no_files_desc),
        )
        return
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        state = listState,
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(SettingGroupItemGap),
    ) {
        items(
            count = fileSnapshotList.size,
            key = { fileSnapshotList[it].elementId },
        ) { idx ->
            val item = fileSnapshotList[idx]
            val file = item.file
            val ext = file.extension.ifBlank { file.name.substringAfterLast('.', "") }
            val key = remember(file.resourceInfo, file.name) {
                TransferManager.buildResourceKey(
                    file.resourceInfo,
                    TransferDestination.LOCAL,
                    file.name,
                )
            }
            val task = transferTasksByResourceKey[key]
            val cardShape = settingCardShape(idx, fileSnapshotList.size)

            val isActive = task != null && TransferStatus.isActive(task.status)
            val isPaused = task?.status == TransferStatus.PAUSED
            val isCompleted = task?.status == TransferStatus.COMPLETED && !task.localUri.isNullOrBlank()
            val isFailed = task?.status == TransferStatus.FAILED

            val rawProgress = if ((isActive || isPaused) && task.totalBytes > 0L) {
                (task.transferredBytes.toFloat() / task.totalBytes.toFloat()).coerceIn(0f, 1f)
            } else {
                null
            }
            val animatedProgress by animateFloatAsState(
                targetValue = rawProgress ?: 0f,
                animationSpec = MaterialTheme.motionScheme.fastEffectsSpec(),
                label = "infoFileProgress",
            )

            val iconContainerColor = when {
                isFailed -> MaterialTheme.colorScheme.errorContainer
                isCompleted -> MaterialTheme.colorScheme.tertiaryContainer
                isActive -> MaterialTheme.colorScheme.primaryContainer
                else -> MaterialTheme.colorScheme.secondaryContainer
            }
            val iconContentColor = when {
                isFailed -> MaterialTheme.colorScheme.onErrorContainer
                isCompleted -> MaterialTheme.colorScheme.onTertiaryContainer
                isActive -> MaterialTheme.colorScheme.onPrimaryContainer
                else -> MaterialTheme.colorScheme.onSecondaryContainer
            }

            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(),
                shape = cardShape,
                color = cardColor,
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
                                onEvent(MessagePageEvent.DownloadFile(file))
                            }
                        }
                        else -> onEvent(MessagePageEvent.DownloadFile(file))
                    }
                },
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .defaultMinSize(minHeight = 72.dp)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    // Leading icon with animated transfer ring when active/paused
                    Box(
                        modifier = Modifier.size(48.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isActive || isPaused) {
                            val ringStroke = with(LocalDensity.current) {
                                Stroke(width = 3.dp.toPx(), cap = StrokeCap.Round)
                            }
                            if (rawProgress != null) {
                                CircularWavyProgressIndicator(
                                    progress = { animatedProgress },
                                    modifier = Modifier.fillMaxSize(),
                                    color = if (isPaused) {
                                        MaterialTheme.colorScheme.outline
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    stroke = ringStroke,
                                    trackStroke = ringStroke,
                                    amplitude = { value ->
                                        if (isActive) WavyProgressIndicatorDefaults.indicatorAmplitude(value) else 0f
                                    },
                                )
                            } else if (isActive) {
                                CircularWavyProgressIndicator(
                                    modifier = Modifier.fillMaxSize(),
                                    color = MaterialTheme.colorScheme.primary,
                                    trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    stroke = ringStroke,
                                    trackStroke = ringStroke,
                                )
                            }
                            Surface(
                                modifier = Modifier.size(38.dp),
                                shape = CircleShape,
                                color = iconContainerColor,
                                contentColor = iconContentColor,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = fileIconForExtension(ext),
                                        contentDescription = null,
                                        modifier = Modifier.size(20.dp),
                                    )
                                }
                            }
                        } else {
                            Surface(
                                modifier = Modifier.size(44.dp),
                                shape = RoundedCornerShape(14.dp),
                                color = iconContainerColor,
                                contentColor = iconContentColor,
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = fileIconForExtension(ext),
                                        contentDescription = null,
                                        modifier = Modifier.size(22.dp),
                                    )
                                }
                            }
                        }
                    }

                    // File details column
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(3.dp),
                    ) {
                        Text(
                            text = file.name.ifBlank { stringResource(R.string.msg_unknown_file) },
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontSize = 15.sp,
                                lineHeight = 20.sp,
                            ),
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val metaText = remember(file.size, item.senderName, item.timestamp) {
                            buildString {
                                if (file.size > 0L) append(FileUtil.formatFileSize(file.size))
                                if (item.senderName.isNotBlank()) {
                                    if (isNotEmpty()) append(" · ")
                                    append(item.senderName)
                                }
                                if (item.timestamp > 0L) {
                                    if (isNotEmpty()) append(" · ")
                                    append(item.timestamp.toTimeUntilNow(context))
                                }
                            }
                        }
                        if (metaText.isNotBlank() || ext.isNotBlank()) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                if (ext.isNotBlank()) {
                                    Surface(
                                        shape = RoundedCornerShape(6.dp),
                                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                    ) {
                                        Text(
                                            text = ext.uppercase().take(6),
                                            style = MaterialTheme.typography.labelSmall.copy(
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                            maxLines = 1,
                                        )
                                    }
                                }
                                if (metaText.isNotBlank()) {
                                    Text(
                                        text = metaText,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                        val statusLabel: Pair<String, Color>? = when {
                            isActive -> {
                                val text = if (task.totalBytes > 0L) {
                                    stringResource(
                                        R.string.file_status_downloading_bytes,
                                        "${FileUtil.formatFileSize(task.transferredBytes)} / ${FileUtil.formatFileSize(task.totalBytes)}",
                                    )
                                } else {
                                    stringResource(R.string.file_status_downloading)
                                }
                                text to MaterialTheme.colorScheme.primary
                            }
                            isPaused -> {
                                val text = if (task.totalBytes > 0L) {
                                    stringResource(
                                        R.string.file_status_paused_bytes,
                                        "${FileUtil.formatFileSize(task.transferredBytes)} / ${FileUtil.formatFileSize(task.totalBytes)}",
                                    )
                                } else {
                                    stringResource(R.string.file_status_paused)
                                }
                                text to MaterialTheme.colorScheme.onSurfaceVariant
                            }
                            isCompleted -> stringResource(R.string.file_status_downloaded) to MaterialTheme.colorScheme.tertiary
                            isFailed -> stringResource(R.string.file_transfer_tab_failed) to MaterialTheme.colorScheme.error
                            else -> null
                        }
                        if (statusLabel != null) {
                            Text(
                                text = statusLabel.first,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontFeatureSettings = "tnum",
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = statusLabel.second,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    // Trailing expressive action indicator
                    val (actionIcon, actionBg, actionFg) = when {
                        isActive -> Triple(
                            Icons.Outlined.Pause,
                            MaterialTheme.colorScheme.primaryContainer,
                            MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                        isPaused -> Triple(
                            Icons.Outlined.PlayArrow,
                            MaterialTheme.colorScheme.secondaryContainer,
                            MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                        isCompleted -> Triple(
                            Icons.AutoMirrored.Outlined.OpenInNew,
                            MaterialTheme.colorScheme.tertiaryContainer,
                            MaterialTheme.colorScheme.onTertiaryContainer,
                        )
                        isFailed -> Triple(
                            Icons.Outlined.Refresh,
                            MaterialTheme.colorScheme.errorContainer,
                            MaterialTheme.colorScheme.onErrorContainer,
                        )
                        else -> Triple(
                            Icons.Outlined.Download,
                            MaterialTheme.colorScheme.surfaceContainerHigh,
                            MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Surface(
                        modifier = Modifier.size(36.dp),
                        shape = CircleShape,
                        color = actionBg,
                        contentColor = actionFg,
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = actionIcon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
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

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun InfoContactArea(
    modifier: Modifier = Modifier,
    memberListData: ContactListData,
    onShowContactDetail: (contactWithExtensionInfo: ContactWithExtensionInfo) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val cardColor = SettingExpressiveColors.cardContainerColor()

    if (!memberListData.isLoaded) {
        Box(
            modifier = modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            ContainedLoadingIndicator()
        }
        return
    }

    if (memberListData.entries.isEmpty()) {
        InfoExpressiveEmptyState(
            modifier = modifier.fillMaxSize(),
            icon = Icons.Outlined.Groups,
            title = stringResource(R.string.msg_no_members),
            subtitle = stringResource(R.string.msg_no_members_desc),
        )
        return
    }

    val listState = rememberLazyListState()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val listContentPadding = PaddingValues(
        start = 16.dp,
        end = 16.dp,
        top = 12.dp,
        bottom = 24.dp + navBarBottom,
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            state = listState,
            contentPadding = listContentPadding,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            item(
                key = "members_count_header",
                contentType = "header",
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 4.dp, top = 4.dp, bottom = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Groups,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.size(18.dp),
                    )
                    Text(
                        text = stringResource(R.string.msg_info_tab_members),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    AnimatedVisibility(
                        visible = memberListData.displayedCount > 0,
                        enter = scaleIn(
                            initialScale = 0.7f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                        exit = scaleOut(
                            targetScale = 0.7f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                    ) {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        ) {
                            AnimatedContent(
                                targetState = memberListData.displayedCount.toString(),
                                transitionSpec = {
                                    fadeIn(animationSpec = motionScheme.fastEffectsSpec()) togetherWith
                                        fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                                },
                                label = "info_members_count_badge",
                            ) { countText ->
                                Text(
                                    text = countText,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontFeatureSettings = "tnum",
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                )
                            }
                        }
                    }
                }
            }

            items(
                items = memberListData.entries,
                key = { it.stableKey },
                contentType = { entry ->
                    when (entry) {
                        is ContactListEntry.SectionHeader -> "section_header"
                        is ContactListEntry.ContactRow -> "member_row"
                    }
                },
            ) { entry ->
                when (entry) {
                    is ContactListEntry.SectionHeader -> {
                        ContactSectionHeader(
                            letter = entry.letter,
                            modifier = Modifier.animateItem(
                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                placementSpec = motionScheme.defaultSpatialSpec(),
                            ),
                        )
                    }

                    is ContactListEntry.ContactRow -> {
                        InfoMemberCard(
                            item = entry.item,
                            isFirstInSection = entry.isFirstInSection,
                            isLastInSection = entry.isLastInSection,
                            containerColor = cardColor,
                            onClick = { onShowContactDetail(entry.item) },
                            modifier = Modifier.animateItem(
                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                placementSpec = motionScheme.defaultSpatialSpec(),
                            ),
                        )
                    }
                }
            }
        }

        ContactFastScroller(
            listState = listState,
            entryIndexToLetter = memberListData.entryIndexToLetter,
            headerItemCount = 1,
            contentPadding = PaddingValues(top = 12.dp, bottom = 24.dp + navBarBottom),
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun InfoMemberCard(
    item: ContactWithExtensionInfo,
    isFirstInSection: Boolean,
    isLastInSection: Boolean,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "info_member_press_scale",
    )

    val topRadius = if (isFirstInSection) 24.dp else 4.dp
    val bottomRadius = if (isLastInSection) 24.dp else 4.dp
    val shape = RoundedCornerShape(
        topStart = topRadius,
        topEnd = topRadius,
        bottomStart = bottomRadius,
        bottomEnd = bottomRadius,
    )

    val contact = item.contact
    val connectionLabel = item.connectionInfo
        ?.let { it.alias.ifBlank { it.name } }
        .orEmpty()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CommonAvatar(
                modifier = Modifier
                    .clip(LocalAvatarShape.current)
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                model = CommonAvatarModel(
                    model = contact.avatar.getModel(),
                    name = contact.name,
                ),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (contact.isFriend) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                    shape = CircleShape,
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        text = stringResource(R.string.msg_friend_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
            }
            if (connectionLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    shape = CircleShape,
                ) {
                    Text(
                        modifier = Modifier
                            .widthIn(max = 104.dp)
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        text = connectionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(4.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                modifier = Modifier.size(20.dp),
            )
        }
    }
}

@Composable
private fun InfoExpressiveEmptyState(
    icon: ImageVector,
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(horizontal = 32.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.size(72.dp),
                shape = RoundedCornerShape(24.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = icon,
                        contentDescription = null,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
        }
    }
}

@Composable
fun InfoBlank(
    modifier: Modifier = Modifier,
    key: String,
    value: String,
    icon: ImageVector? = null,
    position: SettingGroupPosition = SettingGroupPosition.SINGLE,
    containerColor: Color = SettingExpressiveColors.cardContainerColor(),
    copyable: Boolean = false,
    onClick: (() -> Unit)? = null,
) {
    val bottomGap = when (position) {
        SettingGroupPosition.TOP, SettingGroupPosition.MIDDLE -> SettingGroupItemGap
        SettingGroupPosition.SINGLE, SettingGroupPosition.BOTTOM -> 0.dp
    }
    val shape = settingCardShape(position)
    val content: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 60.dp)
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            if (icon != null) {
                Surface(
                    modifier = Modifier.size(36.dp),
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = key,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = value,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontFeatureSettings = "tnum",
                    ),
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (copyable && onClick != null) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
    if (onClick != null) {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomGap),
            shape = shape,
            color = containerColor,
            onClick = onClick,
            content = content,
        )
    } else {
        Surface(
            modifier = modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = bottomGap),
            shape = shape,
            color = containerColor,
            content = content,
        )
    }
}
