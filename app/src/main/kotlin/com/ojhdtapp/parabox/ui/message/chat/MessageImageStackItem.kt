package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.DisableSelection
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.automirrored.outlined.Reply
import androidx.compose.material.icons.outlined.Checklist
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.FileDownload
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.toFormattedTime
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ImageStackLayout
import com.origeek.imageViewer.previewer.ImagePreviewerState
import me.saket.cascade.CascadeDropdownMenu

/**
 * Renders a burst of consecutive pure static-image messages (>3 images total) from the same sender
 * as a single Material Design You bubble row containing an interactive [ImageStackLayout].
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageImageStackItem(
    modifier: Modifier = Modifier,
    state: MessagePageState.ChatDetail,
    head: ImageStackSlot.Head,
    previewerState: ImagePreviewerState,
    isFirst: Boolean = true,
    isLast: Boolean = true,
    isHighlighted: Boolean = false,
    shouldDisplayTime: Boolean = false,
    onImageClick: (elementId: Long) -> Unit,
    onAvatarClick: () -> Unit,
    onAvatarLongClick: () -> Unit,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val leadEntry = head.messages.first()
    val newestEntry = head.messages.last()
    val isSentByMe = leadEntry.message.sentByMe
    val constituentMessages = remember(head.messages) { head.messages.map { it.message } }
    val allImages = remember(head.images) { head.images.map { it.image } }

    val isSelected by remember(state.selectedMessageList.size, constituentMessages) {
        derivedStateOf {
            constituentMessages.any { msg -> state.selectedMessageList.any { it.messageId == msg.messageId } }
        }
    }

    var menuVisible by rememberSaveable("stack_menu_${leadEntry.message.messageId}") { mutableStateOf(false) }
    var activeEntryForMenu by remember { mutableStateOf(head.images.first()) }

    val highlightBg = when {
        isHighlighted -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f)
        isSelected -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
        else -> Color.Transparent
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(highlightBg)
            .padding(vertical = 2.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = if (isSentByMe) Arrangement.End else Arrangement.Start,
        ) {
            if (!isSentByMe) {
                if (isFirst) {
                    CommonAvatar(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(LocalAvatarShape.current)
                            .combinedClickable(
                                onClick = onAvatarClick,
                                onLongClick = onAvatarLongClick,
                            ),
                        model = CommonAvatarModel(
                            model = leadEntry.sender.avatar.getModel(),
                            name = leadEntry.sender.name,
                        ),
                    )
                } else {
                    Spacer(modifier = Modifier.width(42.dp))
                }
                Spacer(modifier = Modifier.width(8.dp))
            }

            Column(
                modifier = Modifier.weight(1f),
                horizontalAlignment = if (isSentByMe) Alignment.End else Alignment.Start,
            ) {
                if (isFirst && (!isSentByMe || shouldDisplayTime)) {
                    DisableSelection {
                        Row(verticalAlignment = Alignment.Bottom) {
                            if (!isSentByMe) {
                                Text(
                                    text = leadEntry.sender.name,
                                    style = MaterialTheme.typography.labelLarge,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                            if (shouldDisplayTime) {
                                if (!isSentByMe) Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = newestEntry.message.timestamp.toFormattedTime(context),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                }

                Box {
                    DisableSelection {
                        CascadeDropdownMenu(
                            expanded = menuVisible,
                            onDismissRequest = { menuVisible = false },
                            offset = DpOffset(0.dp, 0.dp),
                            properties = PopupProperties(
                                dismissOnBackPress = true,
                                dismissOnClickOutside = true,
                                focusable = true,
                            ),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.reply)) },
                                onClick = {
                                    val target = head.messages.firstOrNull { it.message.messageId == activeEntryForMenu.message.messageId }
                                        ?: newestEntry
                                    onEvent(MessagePageEvent.ChooseQuoteReply(target))
                                    menuVisible = false
                                },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Outlined.Reply, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.msg_forward_all_count, constituentMessages.size)) },
                                onClick = {
                                    onEvent(MessagePageEvent.StartForwardMessages(constituentMessages, askModeIfMultiple = true))
                                    menuVisible = false
                                },
                                leadingIcon = {
                                    Icon(Icons.AutoMirrored.Outlined.Forward, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.multiple_select)) },
                                onClick = {
                                    constituentMessages.forEach { msg ->
                                        onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(msg))
                                    }
                                    menuVisible = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.Checklist, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.msg_save_all_images_count, allImages.size)) },
                                onClick = {
                                    onEvent(MessagePageEvent.SaveImagesToLocal(allImages))
                                    menuVisible = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.FileDownload, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.msg_copy_current_image)) },
                                onClick = {
                                    onEvent(MessagePageEvent.CopyImageToClipboard(activeEntryForMenu.image))
                                    menuVisible = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.ContentCopy, contentDescription = null)
                                },
                            )
                            DropdownMenuItem(
                                text = { Text(text = stringResource(R.string.add_meme)) },
                                onClick = {
                                    onEvent(MessagePageEvent.AddImagesToMeme(listOf(activeEntryForMenu.image)))
                                    menuVisible = false
                                },
                                leadingIcon = {
                                    Icon(Icons.Outlined.FavoriteBorder, contentDescription = null)
                                },
                            )
                        }
                    }

                    ImageStackLayout(
                        stackKey = "cross_stack_${leadEntry.message.messageId}_${newestEntry.message.messageId}",
                        images = head.images,
                        isSentByMe = isSentByMe,
                        previewerState = previewerState,
                        onImageClick = { elementId ->
                            if (state.selectedMessageList.isNotEmpty()) {
                                constituentMessages.forEach { msg ->
                                    onEvent(MessagePageEvent.AddOrRemoveSelectedMessage(msg))
                                }
                            } else {
                                onImageClick(elementId)
                            }
                        },
                        onLongClick = { currentEntry ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeEntryForMenu = currentEntry
                            menuVisible = true
                        },
                    )
                }

                Spacer(modifier = Modifier.height(2.dp))
                AnimatedVisibility(
                    visible = isLast,
                    enter = expandVertically(),
                    exit = shrinkVertically(),
                ) {
                    Spacer(modifier = Modifier.height(16.dp))
                }
            }
        }
    }
}
