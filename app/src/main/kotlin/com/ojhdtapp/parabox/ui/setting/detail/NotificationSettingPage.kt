package com.ojhdtapp.parabox.ui.setting.detail

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.AdminPanelSettings
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.NotificationsActive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.isGranted
import com.google.accompanist.permissions.rememberPermissionState
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.core.util.launchNotificationSetting
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.SwipeDismissAction
import com.ojhdtapp.parabox.ui.common.SwipeToDismissBox
import com.ojhdtapp.parabox.ui.common.SwipeToDismissDefaults
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingExpressiveColors
import com.ojhdtapp.parabox.ui.setting.SettingGroupItemGap
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.parabox.ui.setting.settingCardShape
import com.ojhdtapp.parabox.ui.setting.settingGroupPosition

@Composable
fun NotificationSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    SettingDetailScaffold(
        modifier = modifier,
        title = stringResource(R.string.notification),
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
            onEvent = onEvent,
            onMainSharedEvent = onMainSharedEvent,
        )
    }
}

@OptIn(ExperimentalPermissionsApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun Content(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    val motionScheme = MaterialTheme.motionScheme
    val notificationPermissionState = rememberPermissionState(permission = Manifest.permission.POST_NOTIFICATIONS)
    val requestNotificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) {}
    val disabledChats = state.notificationState.chatList
    val deleteLabel = stringResource(R.string.setting_delete)
    val removedConnectionLabel = stringResource(R.string.chat_history_removed_connection)
    val unnamedChatLabel = stringResource(R.string.chat_history_unnamed_chat)
    val destructiveColors = SwipeToDismissDefaults.destructiveActionColors()
    val fadeSpec = motionScheme.fastEffectsSpec<Float>()
    val placementSpec = motionScheme.defaultSpatialSpec<IntOffset>()

    var searchQuery by rememberSaveable { mutableStateOf("") }
    var selectedConnectionKey by rememberSaveable { mutableStateOf<String?>(null) }

    val connById = remember(mainSharedState.accountPanel.connections) {
        mainSharedState.accountPanel.connections.associateBy { it.connectionId }
    }
    val connectionOptions = remember(disabledChats, connById, removedConnectionLabel) {
        val seen = LinkedHashMap<String, SettingChatConnectionOption>()
        disabledChats.forEach { chat ->
            val conn = chat.extensionId?.let { connById[it] }
            val key = if (conn != null) "conn_${conn.connectionId}" else "removed"
            if (key !in seen) {
                seen[key] = SettingChatConnectionOption(
                    key = key,
                    label = conn?.let { it.alias.ifBlank { it.extensionName } }
                        ?.takeIf { it.isNotBlank() }
                        ?: removedConnectionLabel,
                    isRemoved = conn == null,
                )
            }
        }
        seen.values.sortedWith(compareBy<SettingChatConnectionOption> { it.isRemoved }.thenBy { it.label.lowercase() })
    }
    val effectiveConnectionKey = selectedConnectionKey?.takeIf { key ->
        connectionOptions.any { it.key == key }
    }
    val filteredDisabledChats = remember(disabledChats, connById, searchQuery, effectiveConnectionKey, removedConnectionLabel) {
        val query = searchQuery.trim()
        disabledChats.filter { chat ->
            val conn = chat.extensionId?.let { connById[it] }
            val key = if (conn != null) "conn_${conn.connectionId}" else "removed"
            val connLabel = conn?.let { it.alias.ifBlank { it.extensionName } }
                ?.takeIf { it.isNotBlank() }
                ?: removedConnectionLabel
            val matchesConn = effectiveConnectionKey == null || key == effectiveConnectionKey
            val matchesQuery = query.isEmpty() ||
                (chat.name?.contains(query, ignoreCase = true) == true) ||
                connLabel.contains(query, ignoreCase = true)
            matchesConn && matchesQuery
        }
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        item(key = "header_behavior") {
            SettingHeader(
                text = stringResource(R.string.setting_notification_behavior_header),
                isFirst = true,
            )
        }
        item(key = "item_foreground_notification") {
            SettingItem(
                title = stringResource(R.string.setting_notification_foreground_title),
                subTitle = stringResource(R.string.setting_notification_foreground_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.SINGLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableForegroundNotification) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableForegroundNotification,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ALLOW_FOREGROUND_NOTIFICATION,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ALLOW_FOREGROUND_NOTIFICATION,
                        !mainSharedState.datastore.enableForegroundNotification,
                    )
                )
            }
        }
        item(key = "header_system") {
            SettingHeader(
                text = stringResource(R.string.setting_notification_system_header),
            )
        }
        item(key = "item_permission") {
            SettingItem(
                title = stringResource(R.string.request_notification_permission),
                subTitle = if (notificationPermissionState.status.isGranted) stringResource(R.string.notification_permission_granted)
                else stringResource(R.string.notification_permission_not_granted),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
                disabled = notificationPermissionState.status.isGranted,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.AdminPanelSettings,
                        contentDescription = "channel",
                        tint = if (notificationPermissionState.status.isGranted) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                    )
                },
            ) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    requestNotificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            }
        }
        item(key = "item_system_settings") {
            SettingItem(
                title = stringResource(R.string.system_notification_settings_title),
                subTitle = stringResource(R.string.system_notification_settings_subtitle),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.NotificationsActive,
                        contentDescription = "channel",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.BOTTOM,
            ) {
                context.launchNotificationSetting()
            }
        }
        item(key = "header_disabled_chats") {
            SettingHeader(
                text = stringResource(R.string.setting_notification_disabled_chats_header),
            )
        }
        item(key = "action_add_disabled_chat") {
            val addItemPosition = if (state.notificationState.loadState == LoadState.SUCCESS && disabledChats.isNotEmpty()) {
                SettingGroupPosition.SINGLE
            } else {
                SettingGroupPosition.TOP
            }
            SettingItem(
                title = stringResource(R.string.setting_add_chat),
                selected = false,
                layoutType = layoutType,
                position = addItemPosition,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.AddComment,
                        contentDescription = stringResource(R.string.setting_add_chat),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.PickChat(
                        onDone = { chat ->
                            chat?.let {
                                onEvent(SettingPageEvent.UpdateChatNotificationEnabled(chat.chatId, false))
                            }
                        },
                    )
                )
            }
        }
        when (state.notificationState.loadState) {
            LoadState.LOADING -> {
                item(key = "status_loading") {
                    NotificationStatusCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = fadeSpec,
                            placementSpec = placementSpec,
                            fadeOutSpec = fadeSpec,
                        ),
                        position = SettingGroupPosition.BOTTOM,
                    ) {
                        CircularProgressIndicator()
                    }
                }
            }

            LoadState.ERROR -> {
                item(key = "status_error") {
                    NotificationStatusCard(
                        modifier = Modifier.animateItem(
                            fadeInSpec = fadeSpec,
                            placementSpec = placementSpec,
                            fadeOutSpec = fadeSpec,
                        ),
                        position = SettingGroupPosition.BOTTOM,
                    ) {
                        Text(
                            text = stringResource(R.string.setting_load_error),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LoadState.SUCCESS -> {
                if (disabledChats.isEmpty()) {
                    item(key = "status_empty") {
                        NotificationStatusCard(
                            modifier = Modifier.animateItem(
                                fadeInSpec = fadeSpec,
                                placementSpec = placementSpec,
                                fadeOutSpec = fadeSpec,
                            ),
                            position = SettingGroupPosition.BOTTOM,
                        ) {
                            Text(
                                text = stringResource(R.string.setting_no_chats),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    item(key = "disabled_chats_filter") {
                        SettingChatSearchFilterBar(
                            modifier = Modifier
                                .animateItem(
                                    fadeInSpec = fadeSpec,
                                    placementSpec = placementSpec,
                                    fadeOutSpec = fadeSpec,
                                )
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            searchQuery = searchQuery,
                            onSearchQueryChange = { searchQuery = it },
                            connectionOptions = connectionOptions,
                            selectedConnectionKey = effectiveConnectionKey,
                            onSelectConnectionKey = { selectedConnectionKey = it },
                        )
                    }
                    if (filteredDisabledChats.isEmpty()) {
                        item(key = "status_empty_filtered") {
                            NotificationStatusCard(
                                modifier = Modifier.animateItem(
                                    fadeInSpec = fadeSpec,
                                    placementSpec = placementSpec,
                                    fadeOutSpec = fadeSpec,
                                ),
                                position = SettingGroupPosition.SINGLE,
                            ) {
                                Text(
                                    text = stringResource(R.string.chat_history_empty_filtered),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    } else {
                        itemsIndexed(
                            items = filteredDisabledChats,
                            key = { _, chat -> "disabled_chat_${chat.chatId}" },
                        ) { index, chat ->
                            val position = settingGroupPosition(index, filteredDisabledChats.size)
                            val restingTopRadius = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp
                            val restingBottomRadius = if (position == SettingGroupPosition.BOTTOM || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp
                            val bottomGap = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.MIDDLE) SettingGroupItemGap else 0.dp
                            val conn = chat.extensionId?.let { connById[it] }
                            val connLabel = conn?.let { it.alias.ifBlank { it.extensionName } }
                                ?.takeIf { it.isNotBlank() }
                                ?: removedConnectionLabel
                            val deleteAction = SwipeDismissAction(
                                icon = Icons.Outlined.Delete,
                                contentDescription = deleteLabel,
                                colors = destructiveColors,
                                onDismiss = {
                                    onEvent(SettingPageEvent.UpdateChatNotificationEnabled(chat.chatId, true))
                                },
                            )
                            SwipeToDismissBox(
                                modifier = Modifier
                                    .animateItem(
                                        fadeInSpec = fadeSpec,
                                        placementSpec = placementSpec,
                                        fadeOutSpec = fadeSpec,
                                    )
                                    .padding(horizontal = 16.dp)
                                    .padding(bottom = bottomGap),
                                startToEndAction = deleteAction,
                                endToStartAction = deleteAction,
                                restingTopCornerRadius = restingTopRadius,
                                restingBottomCornerRadius = restingBottomRadius,
                            ) {
                                SettingChatGroupRow(
                                    name = chat.name?.takeIf { it.isNotBlank() } ?: unnamedChatLabel,
                                    avatarModel = chat.avatar.getModel(),
                                    connectionLabel = connLabel,
                                    isRemovedConnection = conn == null,
                                    position = position,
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
private fun NotificationStatusCard(
    position: SettingGroupPosition,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = settingCardShape(position),
        color = SettingExpressiveColors.cardContainerColor(),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(112.dp),
            contentAlignment = Alignment.Center,
        ) {
            content()
        }
    }
}
