package com.ojhdtapp.parabox.ui.setting.detail

import android.text.format.DateUtils
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DeleteForever
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.DoneAll
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.LinkOff
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.SwapVert
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.toSizeString
import com.ojhdtapp.parabox.domain.service.storage.ChatHistoryItem
import com.ojhdtapp.parabox.domain.service.storage.ChatHistoryOverview
import com.ojhdtapp.parabox.domain.service.storage.ConnectionHistoryGroup
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import com.ojhdtapp.parabox.ui.common.SwipeDismissAction
import com.ojhdtapp.parabox.ui.common.SwipeToDismissBox
import com.ojhdtapp.parabox.ui.common.SwipeToDismissDefaults
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingExpressiveColors
import com.ojhdtapp.parabox.ui.setting.SettingGroupItemGap
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.settingGroupPosition
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ChatHistoryManagementPage(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    viewModel: ChatHistoryManagementViewModel = hiltViewModel(),
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val deleteLabel = stringResource(R.string.chat_history_delete_action)
    val destructiveColors = SwipeToDismissDefaults.destructiveActionColors()

    LaunchedEffect(Unit) {
        viewModel.uiEffect.collectLatest { effect ->
            when (effect) {
                is ChatHistoryManagementEffect.DeleteCompleted -> {
                    val res = effect.result
                    val msg = if (res.freedBytes > 0L) {
                        context.getString(
                            R.string.chat_history_delete_success_with_size,
                            res.deletedChatCount,
                            res.deletedMessageCount,
                            res.freedBytes.toSizeString(),
                        )
                    } else {
                        context.getString(
                            R.string.chat_history_delete_success,
                            res.deletedChatCount,
                            res.deletedMessageCount,
                        )
                    }
                    Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                }
                is ChatHistoryManagementEffect.DeleteFailed -> {
                    Toast.makeText(
                        context,
                        context.getString(R.string.chat_history_delete_failed),
                        Toast.LENGTH_LONG,
                    ).show()
                }
            }
        }
    }

    val connectionOptions = remember(state.overview.connectionGroups) {
        state.overview.connectionGroups.map { group ->
            SettingChatConnectionOption(
                key = group.groupKey,
                label = group.displayName,
                isRemoved = group.isRemovedConnection,
            )
        }
    }

    val visibleChats = remember(
        state.overview.chatItems,
        state.selectedConnectionFilterKey,
        state.searchQuery,
        state.sortMode,
    ) {
        val query = state.searchQuery.trim()
        state.overview.chatItems
            .asSequence()
            .filter { item ->
                state.selectedConnectionFilterKey == null ||
                    item.groupKey == state.selectedConnectionFilterKey
            }
            .filter { item ->
                query.isEmpty() ||
                    item.name.contains(query, ignoreCase = true) ||
                    item.connectionName.contains(query, ignoreCase = true)
            }
            .let { seq ->
                when (state.sortMode) {
                    ChatHistorySortMode.MESSAGE_COUNT -> seq.sortedWith(
                        compareByDescending<ChatHistoryItem> { it.messageCount }
                            .thenByDescending { it.latestTimestamp }
                            .thenBy { it.name.lowercase() }
                    )
                    ChatHistorySortMode.RECENT_ACTIVITY -> seq.sortedWith(
                        compareByDescending<ChatHistoryItem> { it.latestTimestamp }
                            .thenByDescending { it.messageCount }
                            .thenBy { it.name.lowercase() }
                    )
                }
            }
            .toList()
    }

    val selectedMessageCount = remember(state.selectedChatIds, state.overview.chatItems) {
        if (state.selectedChatIds.isEmpty()) 0
        else state.overview.chatItems
            .asSequence()
            .filter { it.chatId in state.selectedChatIds }
            .sumOf { it.messageCount }
    }

    val confirmation = state.pendingConfirmation
    if (confirmation != null) {
        DeleteHistoryConfirmationDialog(
            confirmation = confirmation,
            deleteLocalFilesChecked = state.deleteLocalFilesChecked,
            isDeleting = state.isDeleting,
            onToggleDeleteLocalFiles = viewModel::setDeleteLocalFilesChecked,
            onDismiss = viewModel::dismissDeleteConfirmation,
            onConfirm = viewModel::confirmDelete,
        )
    }

    SettingDetailScaffold(
        modifier = modifier,
        title = stringResource(R.string.chat_history_management_title),
        layoutType = layoutType,
        showBackInSplit = true,
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        val showFloatingBar = state.activeTab == ChatHistoryTab.BY_CHAT && state.selectedChatIds.isNotEmpty()
        Box(modifier = Modifier.fillMaxSize()) {
            if (state.isLoading && state.overview.totalChatCount == 0) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    ContainedLoadingIndicator()
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = innerPadding.calculateTopPadding() + 8.dp,
                        bottom = innerPadding.calculateBottomPadding() + if (showFloatingBar) 104.dp else 28.dp,
                    ),
                ) {
                    item(key = "overview_card") {
                        StorageOverviewCard(
                            modifier = Modifier.padding(bottom = 12.dp),
                            overview = state.overview,
                            isBusy = state.isDeleting,
                        )
                    }

                    item(key = "dimension_switcher") {
                        DimensionSegmentedSwitcher(
                            modifier = Modifier.padding(bottom = 12.dp),
                            activeTab = state.activeTab,
                            connectionCount = state.overview.connectionGroups.size,
                            chatCount = state.overview.totalChatCount,
                            onSelectTab = { tab ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.selectTab(tab)
                            },
                        )
                    }

                    if (state.overview.totalChatCount == 0) {
                        item(key = "empty_history") {
                            EmptyHistoryPlaceholder(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = motionScheme.fastEffectsSpec(),
                                    fadeOutSpec = motionScheme.fastEffectsSpec(),
                                    placementSpec = motionScheme.defaultSpatialSpec(),
                                ),
                            )
                        }
                    } else if (state.activeTab == ChatHistoryTab.BY_CONNECTION) {
                        val groups = state.overview.connectionGroups
                        itemsIndexed(
                            items = groups,
                            key = { _, group -> group.groupKey },
                        ) { index, group ->
                            val position = settingGroupPosition(index, groups.size)
                            val restingTopRadius = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp
                            val restingBottomRadius = if (position == SettingGroupPosition.BOTTOM || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp
                            val bottomGap = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.MIDDLE) SettingGroupItemGap else 0.dp
                            val swipeDeleteAction = SwipeDismissAction(
                                icon = Icons.Outlined.Delete,
                                contentDescription = deleteLabel,
                                colors = destructiveColors,
                                onDismiss = {
                                    viewModel.requestDeleteConnection(group.groupKey)
                                },
                            )
                            SwipeToDismissBox(
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = motionScheme.fastEffectsSpec(),
                                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                                        placementSpec = motionScheme.defaultSpatialSpec(),
                                    )
                                    .padding(bottom = bottomGap),
                                startToEndAction = swipeDeleteAction,
                                endToStartAction = swipeDeleteAction,
                                restingTopCornerRadius = restingTopRadius,
                                restingBottomCornerRadius = restingBottomRadius,
                            ) {
                                ConnectionHistoryCard(
                                    group = group,
                                    position = position,
                                    totalMessages = state.overview.totalMessageCount,
                                    onDrillDown = {
                                        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        viewModel.drillDownToConnection(group.groupKey)
                                    },
                                    onDeleteGroup = {
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        viewModel.requestDeleteConnection(group.groupKey)
                                    },
                                )
                            }
                        }
                    } else {
                        item(key = "chat_filter_controls") {
                            val allVisibleSelected = visibleChats.isNotEmpty() &&
                                visibleChats.all { it.chatId in state.selectedChatIds }
                            SettingChatSearchFilterBar(
                                modifier = Modifier.padding(bottom = 12.dp),
                                searchQuery = state.searchQuery,
                                onSearchQueryChange = viewModel::updateSearchQuery,
                                connectionOptions = connectionOptions,
                                selectedConnectionKey = state.selectedConnectionFilterKey,
                                onSelectConnectionKey = viewModel::selectConnectionFilter,
                                leadingChips = {
                                    item(key = "sort_toggle") {
                                        FilledTonalToggleButton(
                                            checked = false,
                                            onCheckedChange = {
                                                val next = if (state.sortMode == ChatHistorySortMode.MESSAGE_COUNT) {
                                                    ChatHistorySortMode.RECENT_ACTIVITY
                                                } else {
                                                    ChatHistorySortMode.MESSAGE_COUNT
                                                }
                                                viewModel.selectSortMode(next)
                                            },
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.SwapVert,
                                                contentDescription = null,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Spacer(modifier = Modifier.width(4.dp))
                                            Text(
                                                text = stringResource(
                                                    if (state.sortMode == ChatHistorySortMode.MESSAGE_COUNT) {
                                                        R.string.chat_history_sort_messages
                                                    } else {
                                                        R.string.chat_history_sort_recent
                                                    },
                                                ),
                                                style = MaterialTheme.typography.labelMedium,
                                            )
                                        }
                                    }
                                    if (visibleChats.isNotEmpty()) {
                                        item(key = "select_all_toggle") {
                                            FilledTonalToggleButton(
                                                checked = allVisibleSelected,
                                                onCheckedChange = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                    viewModel.selectAllVisible(visibleChats.map { it.chatId })
                                                },
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DoneAll,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text(
                                                    text = stringResource(
                                                        if (allVisibleSelected) R.string.chat_history_deselect_all
                                                        else R.string.chat_history_select_all,
                                                    ),
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            }
                                        }
                                    }
                                },
                            )
                        }

                        if (visibleChats.isEmpty()) {
                            item(key = "empty_filtered_chats") {
                                EmptyFilteredChatsPlaceholder(
                                    modifier = Modifier.animateItem(
                                        fadeInSpec = motionScheme.fastEffectsSpec(),
                                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                                        placementSpec = motionScheme.defaultSpatialSpec(),
                                    ),
                                )
                            }
                        } else {
                            itemsIndexed(
                                items = visibleChats,
                                key = { _, chatItem -> "chat_${chatItem.chatId}" },
                            ) { index, chatItem ->
                                val selected = chatItem.chatId in state.selectedChatIds
                                val position = settingGroupPosition(index, visibleChats.size)
                                val restingTopRadius = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp
                                val restingBottomRadius = if (position == SettingGroupPosition.BOTTOM || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp
                                val bottomGap = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.MIDDLE) SettingGroupItemGap else 0.dp
                                val relativeTime = remember(chatItem.latestTimestamp) {
                                    if (chatItem.latestTimestamp > 0L) {
                                        DateUtils.getRelativeTimeSpanString(
                                            chatItem.latestTimestamp,
                                            System.currentTimeMillis(),
                                            DateUtils.MINUTE_IN_MILLIS,
                                            DateUtils.FORMAT_ABBREV_RELATIVE,
                                        ).toString()
                                    } else {
                                        ""
                                    }
                                }
                                val swipeDeleteAction = SwipeDismissAction(
                                    icon = Icons.Outlined.Delete,
                                    contentDescription = deleteLabel,
                                    colors = destructiveColors,
                                    onDismiss = {
                                        viewModel.requestDeleteSingleChat(chatItem.chatId)
                                    },
                                )
                                SwipeToDismissBox(
                                    modifier = Modifier
                                        .animateItem(
                                            fadeInSpec = motionScheme.fastEffectsSpec(),
                                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                                            placementSpec = motionScheme.defaultSpatialSpec(),
                                        )
                                        .padding(bottom = bottomGap),
                                    startToEndAction = swipeDeleteAction,
                                    endToStartAction = swipeDeleteAction,
                                    restingTopCornerRadius = restingTopRadius,
                                    restingBottomCornerRadius = restingBottomRadius,
                                ) {
                                    SettingChatGroupRow(
                                        name = chatItem.name,
                                        avatarModel = chatItem.avatar.getModel(),
                                        connectionLabel = chatItem.connectionName,
                                        isRemovedConnection = chatItem.isRemovedConnection,
                                        position = position,
                                        secondaryMeta = relativeTime,
                                        selected = selected,
                                        trailingContent = {
                                            Surface(
                                                shape = CircleShape,
                                                color = if (selected) {
                                                    MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                                } else {
                                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                                },
                                            ) {
                                                Text(
                                                    text = stringResource(R.string.chat_history_message_count, chatItem.messageCount),
                                                    style = MaterialTheme.typography.labelSmall.copy(
                                                        fontWeight = FontWeight.Medium,
                                                        fontFeatureSettings = "tnum",
                                                    ),
                                                    color = if (selected) MaterialTheme.colorScheme.primary
                                                    else MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                                )
                                            }
                                        },
                                        onClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            viewModel.toggleChatSelection(chatItem.chatId)
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Floating MD3 Expressive multi-select delete action bar
            AnimatedVisibility(
                visible = showFloatingBar,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                enter = slideInVertically(
                    initialOffsetY = { it },
                    animationSpec = motionScheme.defaultSpatialSpec(),
                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                exit = slideOutVertically(
                    targetOffsetY = { it },
                    animationSpec = motionScheme.fastSpatialSpec(),
                ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
            ) {
                Surface(
                    modifier = Modifier.widthIn(max = 520.dp).fillMaxWidth(),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    tonalElevation = 6.dp,
                    shadowElevation = 6.dp,
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        IconButton(
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.clearSelection()
                            },
                            modifier = Modifier.size(36.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Close,
                                contentDescription = stringResource(R.string.cancel),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(
                                    R.string.chat_history_selected_summary,
                                    state.selectedChatIds.size,
                                ),
                                style = MaterialTheme.typography.titleSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = stringResource(
                                    R.string.chat_history_message_count,
                                    selectedMessageCount,
                                ),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontFeatureSettings = "tnum",
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                        Button(
                            enabled = !state.isDeleting,
                            onClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                viewModel.requestDeleteSelectedChats()
                            },
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.error,
                                contentColor = MaterialTheme.colorScheme.onError,
                            ),
                            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = stringResource(R.string.chat_history_delete_action),
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun StorageOverviewCard(
    overview: ChatHistoryOverview,
    isBusy: Boolean,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val segmentColors = listOf(
        MaterialTheme.colorScheme.primary,
        MaterialTheme.colorScheme.tertiary,
        MaterialTheme.colorScheme.secondary,
        MaterialTheme.colorScheme.primary.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.tertiary.copy(alpha = 0.65f),
        MaterialTheme.colorScheme.outlineVariant,
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = SettingExpressiveColors.cardContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(MaterialShapes.Clover4Leaf.toShape())
                        .background(MaterialTheme.colorScheme.primaryContainer),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Storage,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.chat_history_db_size_label),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    Text(
                        text = overview.dbSizeBytes.toSizeString(),
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }
                if (isBusy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(22.dp),
                        strokeWidth = 2.5.dp,
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                MetricPill(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.chat_history_total_chats),
                    value = overview.totalChatCount.toString(),
                )
                MetricPill(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.chat_history_total_messages),
                    value = overview.totalMessageCount.toString(),
                )
            }

            if (overview.connectionGroups.isNotEmpty() && overview.totalMessageCount > 0) {
                val topGroups = overview.connectionGroups.take(5)
                val otherMessages = overview.connectionGroups.drop(5).sumOf { it.messageCount }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(10.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    topGroups.forEachIndexed { idx, group ->
                        val ratio = (group.messageCount.toFloat() / overview.totalMessageCount.toFloat())
                            .coerceAtLeast(0.03f)
                        val animatedWeight by animateFloatAsState(
                            targetValue = ratio,
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            label = "segment_weight_$idx",
                        )
                        Box(
                            modifier = Modifier
                                .weight(animatedWeight.coerceAtLeast(0.01f))
                                .fillMaxHeight()
                                .background(segmentColors[idx % segmentColors.size]),
                        )
                    }
                    if (otherMessages > 0) {
                        val ratio = (otherMessages.toFloat() / overview.totalMessageCount.toFloat())
                            .coerceAtLeast(0.03f)
                        Box(
                            modifier = Modifier
                                .weight(ratio)
                                .fillMaxHeight()
                                .background(segmentColors.last()),
                        )
                    }
                }

                LazyRow(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(topGroups.size) { idx ->
                        val group = topGroups[idx]
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .clip(CircleShape)
                                    .background(segmentColors[idx % segmentColors.size]),
                            )
                            Text(
                                text = group.displayName,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun MetricPill(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    fontFeatureSettings = "tnum",
                ),
                color = MaterialTheme.colorScheme.onSurface,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun DimensionSegmentedSwitcher(
    activeTab: ChatHistoryTab,
    connectionCount: Int,
    chatCount: Int,
    onSelectTab: (ChatHistoryTab) -> Unit,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
    ) {
        FilledTonalToggleButton(
            checked = activeTab == ChatHistoryTab.BY_CONNECTION,
            onCheckedChange = { if (it) onSelectTab(ChatHistoryTab.BY_CONNECTION) },
            shapes = ButtonGroupDefaults.connectedLeadingButtonShapes(),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Outlined.Extension,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.chat_history_tab_by_connection, connectionCount),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        FilledTonalToggleButton(
            checked = activeTab == ChatHistoryTab.BY_CHAT,
            onCheckedChange = { if (it) onSelectTab(ChatHistoryTab.BY_CHAT) },
            shapes = ButtonGroupDefaults.connectedTrailingButtonShapes(),
            modifier = Modifier.weight(1f),
        ) {
            Icon(
                imageVector = Icons.Outlined.Forum,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = stringResource(R.string.chat_history_tab_by_chat, chatCount),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ConnectionHistoryCard(
    group: ConnectionHistoryGroup,
    position: SettingGroupPosition,
    totalMessages: Int,
    onDrillDown: () -> Unit,
    onDeleteGroup: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val topRadius by animateDpAsState(
        targetValue = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "conn_card_top_radius",
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (position == SettingGroupPosition.BOTTOM || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "conn_card_bottom_radius",
    )
    val share = if (totalMessages > 0) {
        (group.messageCount.toFloat() / totalMessages.toFloat()).coerceIn(0f, 1f)
    } else 0f
    val animatedShare by animateFloatAsState(
        targetValue = share,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "conn_share_${group.groupKey}",
    )

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(
            topStart = topRadius.coerceAtLeast(0.dp),
            topEnd = topRadius.coerceAtLeast(0.dp),
            bottomStart = bottomRadius.coerceAtLeast(0.dp),
            bottomEnd = bottomRadius.coerceAtLeast(0.dp),
        ),
        color = SettingExpressiveColors.cardContainerColor(),
        onClick = onDrillDown,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(
                            if (group.isRemovedConnection) RoundedCornerShape(14.dp)
                            else MaterialShapes.Clover4Leaf.toShape(),
                        )
                        .background(
                            if (group.isRemovedConnection) MaterialTheme.colorScheme.errorContainer
                            else MaterialTheme.colorScheme.secondaryContainer,
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = if (group.isRemovedConnection) Icons.Outlined.LinkOff else Icons.Outlined.Extension,
                        contentDescription = null,
                        tint = if (group.isRemovedConnection) MaterialTheme.colorScheme.onErrorContainer
                        else MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.size(20.dp),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = group.displayName,
                        style = MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = stringResource(
                            R.string.chat_history_connection_stats,
                            group.chatCount,
                            group.messageCount,
                        ),
                        style = MaterialTheme.typography.bodySmall.copy(
                            fontFeatureSettings = "tnum",
                        ),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                FilledTonalIconButton(
                    onClick = onDeleteGroup,
                    shapes = IconButtonDefaults.shapes(
                        shape = CircleShape,
                        pressedShape = RoundedCornerShape(12.dp),
                    ),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                    modifier = Modifier.size(38.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = stringResource(R.string.chat_history_delete_action),
                        modifier = Modifier.size(18.dp),
                    )
                }
                Icon(
                    imageVector = Icons.Outlined.ChevronRight,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(animatedShare.coerceAtLeast(if (group.messageCount > 0) 0.02f else 0f))
                        .fillMaxHeight()
                        .clip(CircleShape)
                        .background(
                            if (group.isRemovedConnection) MaterialTheme.colorScheme.error
                            else MaterialTheme.colorScheme.primary,
                        ),
                )
            }
        }
    }
}

@Composable
private fun DeleteHistoryConfirmationDialog(
    confirmation: PendingDeleteConfirmation,
    deleteLocalFilesChecked: Boolean,
    isDeleting: Boolean,
    onToggleDeleteLocalFiles: (Boolean) -> Unit,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.DeleteForever,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.error,
            )
        },
        title = {
            Text(
                text = if (confirmation.titleLabel != null) {
                    stringResource(R.string.chat_history_delete_dialog_title_named, confirmation.titleLabel)
                } else {
                    stringResource(R.string.chat_history_delete_dialog_title)
                },
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = stringResource(
                        R.string.chat_history_delete_dialog_body,
                        confirmation.targetChatIds.size,
                        confirmation.targetMessageCount,
                    ),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable(enabled = !isDeleting) {
                            onToggleDeleteLocalFiles(!deleteLocalFilesChecked)
                        },
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 10.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Checkbox(
                            checked = deleteLocalFilesChecked,
                            onCheckedChange = { if (!isDeleting) onToggleDeleteLocalFiles(it) },
                            enabled = !isDeleting,
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.chat_history_delete_local_files_title),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium,
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = stringResource(R.string.chat_history_delete_local_files_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                enabled = !isDeleting,
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                if (isDeleting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = MaterialTheme.colorScheme.onError,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = stringResource(if (isDeleting) R.string.chat_history_deleting else R.string.chat_history_delete_action))
            }
        },
        dismissButton = {
            TextButton(
                enabled = !isDeleting,
                onClick = onDismiss,
            ) {
                Text(text = stringResource(R.string.cancel))
            }
        },
    )
}

@Composable
private fun EmptyHistoryPlaceholder(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SettingExpressiveColors.cardContainerColor(),
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 40.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Icons.Outlined.Forum,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(36.dp),
            )
            Text(
                text = stringResource(R.string.chat_history_empty_title),
                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            Text(
                text = stringResource(R.string.chat_history_empty_subtitle),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun EmptyFilteredChatsPlaceholder(
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = SettingExpressiveColors.cardContainerColor(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 32.dp, horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = stringResource(R.string.chat_history_empty_filtered),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
