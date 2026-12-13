package com.ojhdtapp.parabox.ui.setting.detail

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
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingExpressiveColors
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.parabox.ui.setting.settingCardShape
import com.ojhdtapp.parabox.ui.setting.settingGroupPosition

@Composable
fun LabelDetailSettingPage(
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
        title = state.labelDetailState.selected?.label ?: stringResource(R.string.setting_category_labels),
        layoutType = layoutType,
        showBackInSplit = true,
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
            onNavigateBack = onNavigateBack,
            onEvent = onEvent,
            onMainSharedEvent = onMainSharedEvent,
        )
    }
}

@Composable
private fun Content(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val chatList = state.labelDetailState.chatList
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        item {
            SettingHeader(
                text = stringResource(R.string.setting_label_included_chats_header),
                isFirst = true,
            )
        }
        when (state.labelDetailState.loadState) {
            LoadState.LOADING -> {
                item {
                    LabelDetailStatusCard {
                        CircularProgressIndicator()
                    }
                }
            }

            LoadState.ERROR -> {
                item {
                    LabelDetailStatusCard {
                        Text(
                            text = stringResource(R.string.setting_load_error),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            LoadState.SUCCESS -> {
                if (chatList.isEmpty()) {
                    item {
                        LabelDetailStatusCard {
                            Text(
                                text = stringResource(R.string.setting_no_chats),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                } else {
                    itemsIndexed(items = chatList) { index, chat ->
                        SettingItem(
                            title = chat.name,
                            selected = false,
                            layoutType = layoutType,
                            position = settingGroupPosition(index, chatList.size),
                            leadingIcon = {
                                CommonAvatar(
                                    modifier = Modifier
                                        .size(28.dp)
                                        .clip(CircleShape),
                                    model = CommonAvatarModel(chat.avatar.getModel(), chat.name),
                                )
                            },
                        ) {}
                    }
                }
            }
        }
        item {
            SettingHeader(text = stringResource(R.string.setting_header_actions))
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_add_chat),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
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
                                if (chat.tags.contains(state.labelDetailState.selected?.label ?: "")) return@PickChat
                                else {
                                    onEvent(
                                        SettingPageEvent.UpdateChatTags(
                                            chat.chatId,
                                            chat.tags.toMutableList().apply {
                                                add(state.labelDetailState.selected?.label ?: "")
                                            },
                                        )
                                    )
                                }
                            }
                        },
                    )
                )
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_label_remove),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.BOTTOM,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Delete,
                        contentDescription = stringResource(R.string.setting_label_remove),
                        tint = MaterialTheme.colorScheme.error,
                    )
                },
            ) {
                if (state.labelDetailState.selected != null) {
                    onMainSharedEvent(MainSharedEvent.OnChatFilterRemoved(state.labelDetailState.selected))
                    onNavigateBack()
                }
            }
        }
    }
}

@Composable
private fun LabelDetailStatusCard(
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp),
        shape = settingCardShape(SettingGroupPosition.SINGLE),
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
