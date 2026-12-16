package com.ojhdtapp.parabox.ui.message

import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import com.google.accompanist.placeholder.PlaceholderHighlight
import com.google.accompanist.placeholder.material3.fade
import com.google.accompanist.placeholder.placeholder
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.core.util.toTimeUntilNow
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.ChatDraftHelper
import com.ojhdtapp.parabox.domain.model.ChatWithLatestMessage
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.common.placeholder

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun ChatItem(
    modifier: Modifier = Modifier,
    chatWithLatestMessage: ChatWithLatestMessage,
    contact: Resource<Contact>,
    icon: @Composable() (() -> Unit)? = null,
    isSelected: Boolean = false,
    isEditing: Boolean = false,
    isExpanded: Boolean = false,
    enableMarqueeEffectOnChatName: Boolean = false,
    username: String = "",
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
    onAvatarClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val backgroundColor by
    animateColorAsState(
        targetValue = if (isEditing && isExpanded) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val draftColor = MaterialTheme.colorScheme.error
    val textColor by animateColorAsState(
        targetValue = if (isEditing && isExpanded) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        }
    )
    val avatarBackgroundColor by animateColorAsState(
        targetValue = MaterialTheme.colorScheme.primary
    )
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .combinedClickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = LocalIndication.current,
                enabled = true,
                onLongClick = onLongClick,
                onClick = onClick
            ),

        color = backgroundColor
    ) {
        Row(
            modifier = Modifier
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val avatarShape = LocalAvatarShape.current
            Box(
                modifier = Modifier
                    .clip(avatarShape)
                    .size(48.dp)
                    .background(avatarBackgroundColor)
                    .clickable {
                        onAvatarClick()
                    },
                contentAlignment = Alignment.Center
            ) {
                Crossfade(targetState = isSelected) {
                    if (it) {
                        Icon(
                            imageVector = Icons.Outlined.Done,
                            contentDescription = "selected",
                            tint = MaterialTheme.colorScheme.onPrimary
                        )
                    } else {
                        if (icon != null) {
                            icon()
                        } else {
                            CommonAvatar(
                                modifier = Modifier
                                    .clip(avatarShape)
                                    .fillMaxSize(),
                                model = CommonAvatarModel(
                                    model = chatWithLatestMessage.chat.avatar.getModel(),
                                    name = chatWithLatestMessage.chat.name,
                                )
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier
                    .weight(1f), verticalArrangement = Arrangement.Center
            ) {
                Text(
                    modifier = if (enableMarqueeEffectOnChatName) {
                        Modifier.basicMarquee(
                            iterations = 2,
                            repeatDelayMillis = 3000,
                            initialDelayMillis = 1500,
                        )
                    } else {
                        Modifier
                    },
                    text = chatWithLatestMessage.chat.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = if (enableMarqueeEffectOnChatName) {
                        TextOverflow.Clip
                    } else {
                        TextOverflow.Ellipsis
                    },
                )
                Spacer(modifier = Modifier.height(4.dp))
                val draft = chatWithLatestMessage.draft?.takeUnless { it.isEmpty }
                Text(
                    modifier = Modifier.placeholder(
                        isLoading = draft == null && contact is Resource.Loading,
                        backgroundColor = MaterialTheme.colorScheme.secondaryContainer
                    ),
                    text = buildAnnotatedString {
                        if (draft != null) {
                            withStyle(style = SpanStyle(color = draftColor)) {
                                append(context.getString(R.string.msg_draft_prefix))
                                append(" ")
                            }
                            withStyle(style = SpanStyle(color = textColor)) {
                                val textPreview = ChatDraftHelper.formatPreviewText(draft.text)
                                if (textPreview.isNotEmpty()) {
                                    append(textPreview)
                                } else if (draft.quoteReplyMessageId != null) {
                                    val quotePrefix = if (!draft.quoteReplySenderName.isNullOrBlank()) {
                                        context.getString(
                                            R.string.msg_draft_quote_sender_prefix,
                                            draft.quoteReplySenderName
                                        )
                                    } else {
                                        context.getString(R.string.msg_draft_quote_prefix)
                                    }
                                    append(quotePrefix)
                                    val quotePreview = draft.quoteReplyPreview.orEmpty()
                                    if (quotePreview.isNotBlank()) {
                                        append(" ")
                                        append(quotePreview)
                                    }
                                }
                            }
                            return@buildAnnotatedString
                        }
                        val message = chatWithLatestMessage.message ?: return@buildAnnotatedString
                        val senderName = if (message.sentByMe) username else contact.data?.name
                        if (!senderName.isNullOrBlank()) {
                            withStyle(style = SpanStyle(color = primaryColor)) {
                                append(senderName)
                                append(": ")
                            }
                        }
                        withStyle(style = SpanStyle(color = textColor)) {
                            val summary = if (message.contents.size > 1) {
                                message.contents.joinToString(" ") { it.contentToString() }
                            } else {
                                message.contentString
                            }
                            append(summary)
                        }
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.align(Alignment.Top),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Top
            ) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = (chatWithLatestMessage.message?.timestamp)?.toTimeUntilNow(
                        context
                    ) ?: "",
                    style = MaterialTheme.typography.labelMedium
                )
                Spacer(modifier = Modifier.height(8.dp))
                if (chatWithLatestMessage.chat.unreadMessageNum > 0) {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ) { Text(text = "${chatWithLatestMessage.chat.unreadMessageNum}") }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun PinnedChatItems(
    modifier: Modifier = Modifier,
    chat: Chat,
    icon: @Composable (() -> Unit)? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    val backgroundColor = Color.Transparent
    val textColor = MaterialTheme.colorScheme.onSurface
    val avatarBackgroundColor = MaterialTheme.colorScheme.primary
    Surface(
        modifier = modifier
            .clip(RoundedCornerShape(16.dp))
            .combinedClickable(
                interactionSource = remember {
                    MutableInteractionSource()
                },
                indication = LocalIndication.current,
                enabled = true,
                onLongClick = onLongClick,
                onClick = onClick
            ),
        color = backgroundColor,
        tonalElevation = 3.dp
    ) {
        Box() {
            Column(
                modifier = Modifier
                    .width(width = 72.dp)
                    .padding(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center
            ) {
                val avatarShape = LocalAvatarShape.current
                Box(
                    modifier = Modifier
                        .size(40.dp),
                    contentAlignment = Alignment.Center
                ) {
                    icon?.invoke() ?: CommonAvatar(
                        modifier = Modifier.clip(avatarShape)
                            .background(avatarBackgroundColor)
                            .fillMaxSize(),
                        model = CommonAvatarModel(
                            model = chat.avatar.getModel(),
                            name = chat.name
                        )
                    )
                }
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = chat.name,
                    style = MaterialTheme.typography.labelMedium,
                    color = textColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            if (chat.unreadMessageNum > 0) {
                Badge(
                    modifier = Modifier
                        .padding(8.dp)
                        .align(Alignment.TopEnd),
                    containerColor = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary
                ) { Text(text = "${chat.unreadMessageNum}") }
            }
        }
    }
}

@Composable
fun EmptyChatItem(
    modifier: Modifier = Modifier,
    icon: @Composable() (() -> Unit)? = null,
) {
    val context = LocalContext.current
    Surface(
        modifier = modifier
            .fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp
    ) {
        Row(
            modifier = Modifier
//            .background(backgroundColor)
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            val avatarShape = LocalAvatarShape.current
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(avatarShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                    .placeholder(
                        true, MaterialTheme.colorScheme.surfaceContainerHigh
                    ),
                contentAlignment = Alignment.Center
            ) {
                icon?.invoke()
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier
                    .weight(1f), verticalArrangement = Arrangement.Center
            ) {
                Text(
                    modifier = Modifier.placeholder(
                        visible = true,
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        highlight = PlaceholderHighlight.fade(),
                    ),
                    text = context.getString(R.string.contact_name),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    modifier = Modifier.placeholder(
                        visible = true,
                        MaterialTheme.colorScheme.surfaceContainerHigh,
                        highlight = PlaceholderHighlight.fade(),
                    ),
                    text = context.getString(R.string.contact_name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1
                )
            }
        }
    }
}
