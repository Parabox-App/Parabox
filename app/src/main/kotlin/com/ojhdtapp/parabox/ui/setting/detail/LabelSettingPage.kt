package com.ojhdtapp.parabox.ui.setting.detail

import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.gestures.animateScrollBy
import androidx.compose.foundation.gestures.detectDragGesturesAfterLongPress
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.DragHandle
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.drag_drop.DraggableItem
import com.ojhdtapp.parabox.ui.common.drag_drop.rememberDragDropState
import com.ojhdtapp.parabox.ui.message.NewChatFilterDialog
import com.ojhdtapp.parabox.ui.navigation.SettingRoute
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.parabox.ui.setting.settingGroupPosition
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import me.saket.cascade.CascadeDropdownMenu

@Composable
fun LabelSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onNavigateTo: (SettingRoute) -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    SettingDetailScaffold(
        modifier = modifier,
        title = stringResource(R.string.setting_category_labels),
        layoutType = layoutType,
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Content(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            state = state,
            mainSharedState = mainSharedState,
            layoutType = layoutType,
            onNavigateTo = onNavigateTo,
            onEvent = onEvent,
            onMainSharedEvent = onMainSharedEvent,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun Content(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateTo: (SettingRoute) -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val hapticFeedback = LocalHapticFeedback.current
    var overscrollJob by remember { mutableStateOf<Job?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val enabledFilters = mainSharedState.datastore.enabledChatFilterList
    var justReordered by remember { mutableStateOf(false) }

    LaunchedEffect(enabledFilters) {
        if (justReordered) {
            delay(50)
            justReordered = false
        }
    }

    val dragDropState = rememberDragDropState(
        lazyListState = listState,
        itemsCountBeforeDrag = 1,
        dragItemCount = enabledFilters.size,
    ) { fromIndex, toIndex ->
        justReordered = true
        onMainSharedEvent(MainSharedEvent.OnChatFilterListReordered(fromIndex, toIndex))
    }

    var openCustomTagFilterDialog by remember {
        mutableStateOf(false)
    }
    val connectionChatFilters = remember(mainSharedState.accountPanel.connections) {
        mainSharedState.accountPanel.connections.map { conn ->
            ChatFilter.Connection(
                connectionId = conn.connectionId,
                label = conn.alias.ifBlank { conn.extensionName },
                extensionName = conn.extensionName,
            )
        }
    }
    val suggestChatLabelList by remember(
        enabledFilters,
        connectionChatFilters,
    ) {
        derivedStateOf {
            (ChatFilter.allFilterList + connectionChatFilters).filter {
                it !in enabledFilters
            }
        }
    }
    NewChatFilterDialog(
        openDialog = openCustomTagFilterDialog,
        onConfirm = {
            onMainSharedEvent(MainSharedEvent.OnChatFilterAdded(ChatFilter.Tag(it.trim())))
            openCustomTagFilterDialog = false
        },
        onDismiss = { openCustomTagFilterDialog = false },
    )

    val fadeSpec = remember { spring<Float>(stiffness = Spring.StiffnessMediumLow) }
    val placementSpec = remember {
        spring<IntOffset>(
            dampingRatio = 0.8f,
            stiffness = 380f,
        )
    }

    LazyColumn(
        modifier = modifier
            .pointerInput(dragDropState) {
                detectDragGesturesAfterLongPress(
                    onDrag = { change, offset ->
                        if (!dragDropState.isDragging) return@detectDragGesturesAfterLongPress
                        change.consume()
                        val targetChanged = dragDropState.onDrag(offset = offset)
                        if (targetChanged) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        }

                        if (overscrollJob?.isActive == true) {
                            return@detectDragGesturesAfterLongPress
                        }

                        dragDropState
                            .checkForOverScroll()
                            .takeIf { it != 0f }
                            ?.let {
                                overscrollJob = scope.launch {
                                    dragDropState.state.animateScrollBy(
                                        it,
                                        tween(easing = FastOutLinearInEasing),
                                    )
                                }
                            }
                            ?: run { overscrollJob?.cancel() }
                    },
                    onDragStart = { offset ->
                        if (dragDropState.onDragStart(offset)) {
                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDragEnd = {
                        dragDropState.onDragInterrupted()
                        overscrollJob?.cancel()
                    },
                    onDragCancel = {
                        dragDropState.onDragInterrupted()
                        overscrollJob?.cancel()
                    },
                )
            },
        state = listState,
        contentPadding = contentPadding,
    ) {
        item(key = "header_added") {
            SettingHeader(
                text = stringResource(R.string.setting_label_added_header),
                isFirst = true,
            )
        }
        itemsIndexed(
            items = enabledFilters,
            key = { _, item -> "enabled_${item.key}" },
        ) { index: Int, item: ChatFilter ->
            DraggableItem(
                modifier = Modifier.animateItem(
                    fadeInSpec = fadeSpec,
                    placementSpec = if (justReordered || dragDropState.isDragging) null else placementSpec,
                    fadeOutSpec = fadeSpec,
                ),
                dragDropState = dragDropState,
                index = index + 1,
            ) { isDragging ->
                SettingItem(
                    title = item.label ?: stringResource(id = item.labelResId),
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Outlined.DragHandle,
                            contentDescription = "drag",
                            tint = if (isDragging) {
                                MaterialTheme.colorScheme.onSecondaryContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                        )
                    },
                    trailingIcon = {
                        Box {
                            var isMenuVisible by remember {
                                mutableStateOf(false)
                            }
                            CascadeDropdownMenu(
                                expanded = isMenuVisible,
                                onDismissRequest = { isMenuVisible = false },
                                offset = DpOffset(16.dp, 0.dp),
                                properties = PopupProperties(
                                    dismissOnBackPress = true,
                                    dismissOnClickOutside = true,
                                    focusable = true,
                                ),
                                shape = MaterialTheme.shapes.medium,
                            ) {
                                androidx.compose.material3.DropdownMenuItem(
                                    text = { Text(stringResource(R.string.setting_delete)) },
                                    onClick = {
                                        onMainSharedEvent(MainSharedEvent.OnChatFilterRemoved(item))
                                        isMenuVisible = false
                                    },
                                    leadingIcon = {
                                        Icon(imageVector = Icons.Outlined.Delete, contentDescription = "delete label")
                                    },
                                )
                            }
                            IconButton(onClick = {
                                isMenuVisible = true
                            }) {
                                Icon(
                                    imageVector = Icons.Outlined.MoreVert,
                                    contentDescription = "more",
                                    tint = if (isDragging) {
                                        MaterialTheme.colorScheme.onSecondaryContainer
                                    } else {
                                        MaterialTheme.colorScheme.onSurfaceVariant
                                    },
                                )
                            }
                        }
                    },
                    selected = isDragging,
                    layoutType = layoutType,
                    position = settingGroupPosition(index, enabledFilters.size + 1),
                    clickableOnly = true,
                ) {
                    if (item is ChatFilter.Tag) {
                        onEvent(SettingPageEvent.UpdateSelectedTagLabel(item))
                        onNavigateTo(SettingRoute.LabelDetail)
                    }
                }
            }
        }
        item(key = "action_new_label") {
            SettingItem(
                modifier = Modifier.animateItem(
                    fadeInSpec = fadeSpec,
                    placementSpec = placementSpec,
                    fadeOutSpec = fadeSpec,
                ),
                title = stringResource(R.string.setting_label_new),
                selected = false,
                layoutType = layoutType,
                position = if (enabledFilters.isEmpty()) SettingGroupPosition.SINGLE else SettingGroupPosition.BOTTOM,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.NewLabel,
                        contentDescription = "add label",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            ) {
                openCustomTagFilterDialog = true
            }
        }
        if (suggestChatLabelList.isNotEmpty()) {
            item(key = "header_suggested") {
                SettingHeader(
                    modifier = Modifier.animateItem(
                        fadeInSpec = fadeSpec,
                        placementSpec = placementSpec,
                        fadeOutSpec = fadeSpec,
                    ),
                    text = stringResource(R.string.setting_label_suggested_header),
                )
            }
        }
        itemsIndexed(
            items = suggestChatLabelList,
            key = { _, item -> "suggest_${item.key}" },
        ) { index, item ->
            val itemTitle = item.label ?: stringResource(id = item.labelResId)
            val itemSubTitle = if (item is ChatFilter.Connection) {
                stringResource(
                    id = item.descriptionResId,
                    item.extensionName.ifBlank { item.label },
                )
            } else {
                stringResource(id = item.descriptionResId)
            }
            SettingItem(
                modifier = Modifier.animateItem(
                    fadeInSpec = fadeSpec,
                    placementSpec = placementSpec,
                    fadeOutSpec = fadeSpec,
                ),
                title = itemTitle,
                subTitle = itemSubTitle,
                selected = false,
                layoutType = layoutType,
                position = settingGroupPosition(index, suggestChatLabelList.size),
            ) {
                onMainSharedEvent(MainSharedEvent.OnChatFilterAdded(item))
            }
        }
    }
}
