package com.ojhdtapp.parabox.ui.message

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Flag
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MarkChatRead
import androidx.compose.material.icons.outlined.MarkChatUnread
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.data.local.entity.ChatTagsUpdate
import com.ojhdtapp.parabox.domain.model.Chat
import me.saket.cascade.CascadeDropdownMenu

@Composable
fun ChatDropdownMenu(
    modifier: Modifier = Modifier,
    chat: Chat,
    isMenuVisible: Boolean,
    onEvent: (event: MessagePageEvent) -> Unit,
    onDismiss: () -> Unit,
) {
    CascadeDropdownMenu(
        expanded = isMenuVisible,
        onDismissRequest = onDismiss,
        offset = DpOffset(16.dp, 0.dp),
        properties = PopupProperties(
            dismissOnBackPress = true,
            dismissOnClickOutside = true,
            focusable = true,
        ),
        shape = RoundedCornerShape(22.dp),
    ) {
        // M3 Expressive quick-action capsule row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 10.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            QuickMenuActionTile(
                modifier = Modifier.weight(1f),
                icon = Icons.Outlined.Flag,
                label = stringResource(
                    if (chat.isPinned) R.string.dropdown_menu_not_pin else R.string.dropdown_menu_pin
                ),
                highlighted = chat.isPinned,
                onClick = {
                    onEvent(
                        MessagePageEvent.UpdateChatPin(
                            chat.chatId,
                            !chat.isPinned,
                            chat.isPinned,
                        )
                    )
                    onDismiss()
                },
            )
            QuickMenuActionTile(
                modifier = Modifier.weight(1f),
                icon = if (chat.unreadMessageNum > 0) {
                    Icons.Outlined.MarkChatRead
                } else {
                    Icons.Outlined.MarkChatUnread
                },
                label = stringResource(
                    if (chat.unreadMessageNum > 0) {
                        R.string.dropdown_menu_mark_as_read
                    } else {
                        R.string.dropdown_menu_mark_as_unread
                    }
                ),
                highlighted = chat.unreadMessageNum > 0,
                onClick = {
                    onEvent(
                        MessagePageEvent.UpdateChatUnreadMessagesNum(
                            chat.chatId,
                            if (chat.unreadMessageNum > 0) 0 else 1,
                            chat.unreadMessageNum,
                        )
                    )
                    onDismiss()
                },
            )
            QuickMenuActionTile(
                modifier = Modifier.weight(1f),
                icon = if (chat.isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                label = stringResource(
                    if (chat.isArchived) {
                        R.string.dropdown_menu_unarchive
                    } else {
                        R.string.dropdown_menu_archive
                    }
                ),
                highlighted = chat.isArchived,
                onClick = {
                    onEvent(
                        MessagePageEvent.UpdateChatArchive(
                            chat.chatId,
                            !chat.isArchived,
                            chat.isArchived,
                        )
                    )
                    onDismiss()
                },
            )
        }

        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
        )

        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.msg_mark_as_done)) },
            onClick = {
                onEvent(
                    MessagePageEvent.UpdateChatHide(
                        chat.chatId,
                        true,
                        chat.isHidden,
                    )
                )
                onDismiss()
            },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Done,
                    contentDescription = null,
                )
            },
        )
        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.dropdown_menu_new_tag)) },
            onClick = {
                onEvent(
                    MessagePageEvent.UpdateEditingChatTags(
                        ChatTagsUpdate(
                            chat.chatId,
                            chat.tags,
                        )
                    )
                )
                onDismiss()
            },
            leadingIcon = {
                Icon(
                    Icons.Outlined.NewLabel,
                    contentDescription = null,
                )
            },
        )
        DropdownMenuItem(
            text = { Text(text = stringResource(R.string.dropdown_menu_info)) },
            onClick = {
                onEvent(
                    MessagePageEvent.ShowChatDetail(
                        chat.chatId,
                        chat,
                    )
                )
                onDismiss()
            },
            leadingIcon = {
                Icon(
                    Icons.Outlined.Info,
                    contentDescription = null,
                )
            },
        )
    }
}

@Composable
private fun QuickMenuActionTile(
    icon: ImageVector,
    label: String,
    highlighted: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        },
        contentColor = if (highlighted) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 12.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(20.dp),
            )
        }
    }
}
