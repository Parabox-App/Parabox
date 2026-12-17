package com.ojhdtapp.parabox.ui.message

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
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
import androidx.compose.material3.Badge
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.graphics.shapes.Morph
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.core.util.toTimeUntilNow
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.ChatDraftHelper
import com.ojhdtapp.parabox.domain.model.ChatWithLatestMessage
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.common.placeholder
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.theme.MorphPolygonShape

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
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
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val hasUnread = chatWithLatestMessage.chat.unreadMessageNum > 0
    val isHighlighted = (isEditing && isExpanded) || isSelected

    val backgroundColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "chat_item_bg",
    )
    val primaryColor = MaterialTheme.colorScheme.primary
    val titleColor by animateColorAsState(
        targetValue = if (isHighlighted) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "chat_item_title_color",
    )
    val subtitleColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.85f)
            hasUnread -> MaterialTheme.colorScheme.onSurface
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "chat_item_subtitle_color",
    )
    val timeColor by animateColorAsState(
        targetValue = when {
            isHighlighted -> MaterialTheme.colorScheme.onSecondaryContainer
            hasUnread -> MaterialTheme.colorScheme.primary
            else -> MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "chat_item_time_color",
    )
    val avatarBackgroundColor by animateColorAsState(
        targetValue = if (isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.primaryContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "chat_item_avatar_bg",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "chat_item_press_scale",
    )

    val selectionMorph = remember {
        Morph(MaterialShapes.Circle, MaterialShapes.Cookie9Sided)
    }
    val selectionMorphProgress by animateFloatAsState(
        targetValue = if (isSelected) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "chat_item_avatar_morph",
    )
    val avatarShape = if (selectionMorphProgress > 0.01f) {
        remember(selectionMorph, selectionMorphProgress) {
            MorphPolygonShape(selectionMorph, selectionMorphProgress)
        }
    } else {
        LocalAvatarShape.current
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = true,
                onLongClick = onLongClick,
                onClick = onClick
            ),
        color = backgroundColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(avatarShape)
                    .size(48.dp)
                    .background(avatarBackgroundColor)
                    .clickable {
                        onAvatarClick()
                    },
                contentAlignment = Alignment.Center,
            ) {
                AnimatedContent(
                    targetState = isSelected,
                    transitionSpec = {
                        (scaleIn(
                            initialScale = 0.72f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec())) togetherWith
                            (scaleOut(
                                targetScale = 0.72f,
                                animationSpec = motionScheme.fastSpatialSpec(),
                            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()))
                    },
                    label = "chat_item_avatar_selection",
                ) { selected ->
                    if (selected) {
                        Icon(
                            imageVector = Icons.Outlined.Done,
                            contentDescription = "selected",
                            tint = MaterialTheme.colorScheme.onPrimary,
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
                                ),
                            )
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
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
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = titleColor,
                    maxLines = 1,
                    overflow = if (enableMarqueeEffectOnChatName) {
                        TextOverflow.Clip
                    } else {
                        TextOverflow.Ellipsis
                    },
                )
                Spacer(modifier = Modifier.height(4.dp))
                val draft = chatWithLatestMessage.draft?.takeUnless { it.isEmpty }
                if (draft != null) {
                    val draftPreview = remember(draft, context) {
                        val textPreview = ChatDraftHelper.formatPreviewText(draft.text)
                        if (textPreview.isNotEmpty()) {
                            textPreview
                        } else if (draft.quoteReplyMessageId != null) {
                            val quotePrefix = if (!draft.quoteReplySenderName.isNullOrBlank()) {
                                context.getString(
                                    R.string.msg_draft_quote_sender_prefix,
                                    draft.quoteReplySenderName
                                )
                            } else {
                                context.getString(R.string.msg_draft_quote_prefix)
                            }
                            val quotePreview = draft.quoteReplyPreview.orEmpty()
                            if (quotePreview.isNotBlank()) "$quotePrefix $quotePreview" else quotePrefix
                        } else {
                            ""
                        }
                    }
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.errorContainer,
                            contentColor = MaterialTheme.colorScheme.onErrorContainer,
                        ) {
                            Text(
                                text = context.getString(R.string.msg_draft_prefix)
                                    .trim('[', ']', ' ', '【', '】'),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                                maxLines = 1,
                            )
                        }
                        Text(
                            text = draftPreview,
                            style = MaterialTheme.typography.bodyMedium,
                            color = subtitleColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                } else {
                    Text(
                        modifier = Modifier.placeholder(
                            isLoading = contact is Resource.Loading,
                            backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                        ),
                        text = buildAnnotatedString {
                            val message = chatWithLatestMessage.message ?: return@buildAnnotatedString
                            val senderName = if (message.sentByMe) username else contact.data?.name
                            if (!senderName.isNullOrBlank()) {
                                withStyle(
                                    style = SpanStyle(
                                        color = primaryColor,
                                        fontWeight = if (hasUnread) FontWeight.Medium else FontWeight.Normal,
                                    )
                                ) {
                                    append(senderName)
                                    append(": ")
                                }
                            }
                            withStyle(style = SpanStyle(color = subtitleColor)) {
                                val summary = if (message.contents.size > 1) {
                                    message.contents.joinToString(" ") { it.contentToString() }
                                } else {
                                    message.contentString
                                }
                                append(summary)
                            }
                        },
                        style = MaterialTheme.typography.bodyMedium,
                        color = subtitleColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
            Spacer(modifier = Modifier.width(12.dp))
            Column(
                modifier = Modifier.align(Alignment.Top),
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Top,
            ) {
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = (chatWithLatestMessage.message?.timestamp)?.toTimeUntilNow(
                        context
                    ) ?: "",
                    style = MaterialTheme.typography.labelMedium.copy(
                        fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Normal,
                    ),
                    color = timeColor,
                )
                Spacer(modifier = Modifier.height(8.dp))
                AnimatedVisibility(
                    visible = hasUnread,
                    enter = scaleIn(
                        initialScale = 0.6f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                    exit = scaleOut(
                        targetScale = 0.6f,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                ) {
                    val unreadCount = chatWithLatestMessage.chat.unreadMessageNum
                    val badgeText = if (unreadCount > 99) "99+" else "$unreadCount"
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        AnimatedContent(
                            targetState = badgeText,
                            transitionSpec = {
                                (fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                                    scaleIn(
                                        initialScale = 0.8f,
                                        animationSpec = motionScheme.fastSpatialSpec(),
                                    )) togetherWith
                                    fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                            },
                            label = "chat_item_unread_count",
                        ) { countText ->
                            Text(
                                text = countText,
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                modifier = Modifier.padding(horizontal = 3.dp),
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(
    ExperimentalFoundationApi::class,
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun PinnedChatItems(
    modifier: Modifier = Modifier,
    chat: Chat,
    icon: @Composable (() -> Unit)? = null,
    onClick: () -> Unit = {},
    onLongClick: () -> Unit = {},
) {
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val hasUnread = chat.unreadMessageNum > 0

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "pinned_card_scale",
    )
    val textColor by animateColorAsState(
        targetValue = if (hasUnread) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "pinned_card_text",
    )

    val avatarShape = LocalAvatarShape.current

    Box(
        modifier = modifier
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(RoundedCornerShape(18.dp))
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                enabled = true,
                onLongClick = onLongClick,
                onClick = onClick,
            ),
    ) {
        Column(
            modifier = Modifier
                .width(width = 76.dp)
                .padding(horizontal = 6.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Box(
                modifier = Modifier.size(48.dp),
                contentAlignment = Alignment.Center,
            ) {
                icon?.invoke() ?: CommonAvatar(
                    modifier = Modifier
                        .clip(avatarShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .fillMaxSize(),
                    model = CommonAvatarModel(
                        model = chat.avatar.getModel(),
                        name = chat.name,
                    ),
                )
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = chat.name,
                style = MaterialTheme.typography.labelMedium.copy(
                    fontWeight = if (hasUnread) FontWeight.SemiBold else FontWeight.Medium,
                ),
                color = textColor,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        AnimatedVisibility(
            visible = hasUnread,
            modifier = Modifier
                .padding(top = 4.dp, end = 6.dp)
                .align(Alignment.TopEnd),
            enter = scaleIn(
                initialScale = 0.6f,
                animationSpec = motionScheme.fastSpatialSpec(),
            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = scaleOut(
                targetScale = 0.6f,
                animationSpec = motionScheme.fastSpatialSpec(),
            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
        ) {
            Badge(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ) {
                Text(
                    text = if (chat.unreadMessageNum > 99) "99+" else "${chat.unreadMessageNum}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.padding(horizontal = 2.dp),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EmptyChatItem(
    modifier: Modifier = Modifier,
    icon: @Composable() (() -> Unit)? = null,
) {
    val transition = rememberInfiniteTransition(label = "expressive_skeleton_pulse")
    val pulseAlpha by transition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.9f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "skeleton_alpha",
    )
    val avatarShape = MaterialShapes.Cookie7Sided.toShape()
    val placeholderColor = MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = pulseAlpha)

    Surface(
        modifier = modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainer,
        tonalElevation = 0.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(avatarShape)
                    .background(placeholderColor),
                contentAlignment = Alignment.Center,
            ) {
                icon?.invoke()
            }
            Spacer(modifier = Modifier.width(16.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.45f)
                        .height(14.dp)
                        .clip(CircleShape)
                        .background(placeholderColor),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth(0.78f)
                        .height(12.dp)
                        .clip(CircleShape)
                        .background(placeholderColor.copy(alpha = pulseAlpha * 0.75f)),
                )
            }
        }
    }
}
