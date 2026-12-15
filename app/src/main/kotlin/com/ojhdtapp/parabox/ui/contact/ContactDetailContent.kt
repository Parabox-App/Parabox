package com.ojhdtapp.parabox.ui.contact

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.drawable.BitmapDrawable
import android.widget.Toast
import androidx.compose.foundation.ScrollState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.Tag
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.ImageUtil
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.ui.common.BlurTransformation
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.common.placeholder

enum class ContactDetailPresentation {
    PAGE_NORMAL,
    PAGE_SPLIT,
    DIALOG,
}

/**
 * Unified Material Design 3 Expressive contact detail body shared by
 * [ContactDetailPage] (phone & large-screen split pane) and [ContactDetailDialog].
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ContactDetailExpressiveBody(
    contactWithExtensionInfo: ContactWithExtensionInfo,
    relativeChatList: List<Chat>,
    relativeChatLoadState: LoadState,
    presentation: ContactDetailPresentation,
    onStartChat: () -> Unit,
    onOpenRelativeChat: (Chat) -> Unit,
    modifier: Modifier = Modifier,
    scrollState: ScrollState = rememberScrollState(),
    onBannerLuminanceResolved: ((isLight: Boolean) -> Unit)? = null,
) {
    val context = LocalContext.current
    val contact = contactWithExtensionInfo.contact
    val connectionInfo = contactWithExtensionInfo.connectionInfo

    val isDialog = presentation == ContactDetailPresentation.DIALOG
    val isSplit = presentation == ContactDetailPresentation.PAGE_SPLIT

    val sheetSurfaceColor = when (presentation) {
        ContactDetailPresentation.PAGE_NORMAL -> MaterialTheme.colorScheme.surface
        ContactDetailPresentation.PAGE_SPLIT -> MaterialTheme.colorScheme.surfaceContainer
        ContactDetailPresentation.DIALOG -> MaterialTheme.colorScheme.surfaceContainerLow
    }
    val cardContainerColor = when (presentation) {
        ContactDetailPresentation.PAGE_NORMAL -> MaterialTheme.colorScheme.surfaceContainer
        ContactDetailPresentation.PAGE_SPLIT -> MaterialTheme.colorScheme.surfaceContainerHigh
        ContactDetailPresentation.DIALOG -> MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val bannerHeight: Dp = if (isDialog) 128.dp else 184.dp
    val avatarSize: Dp = if (isDialog) 80.dp else 96.dp
    val avatarOverlap: Dp = avatarSize / 2
    val horizontalPadding: Dp = if (isDialog) 16.dp else 20.dp

    fun copyUidToClipboard() {
        val uid = contact.uid
        if (uid.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
        clipboard?.setPrimaryClip(ClipData.newPlainText("UID", uid))
        Toast.makeText(context, "已复制 ID: $uid", Toast.LENGTH_SHORT).show()
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(sheetSurfaceColor),
    ) {
        // Parallax blurred avatar backdrop blended smoothly into sheetSurfaceColor
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(bannerHeight + 24.dp)
                .graphicsLayer {
                    translationY = -(scrollState.value * 0.35f)
                },
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            colors = listOf(
                                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.7f),
                                sheetSurfaceColor,
                            ),
                        ),
                    ),
            )
            val avatarModel = contact.avatar.getModel()
            if (avatarModel != null) {
                AsyncImage(
                    modifier = Modifier.fillMaxSize(),
                    model = ImageRequest.Builder(context)
                        .data(avatarModel)
                        .transformations(BlurTransformation(context))
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    onSuccess = { result ->
                        if (onBannerLuminanceResolved != null) {
                            (result.result.drawable as? BitmapDrawable)?.bitmap?.let { bmp ->
                                onBannerLuminanceResolved(ImageUtil.checkBitmapLight(bmp))
                            }
                        }
                    },
                )
            }
            // Soft vertical scrim so avatar & surface transition seamlessly without a hard seam
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to sheetSurfaceColor.copy(alpha = 0.12f),
                            0.55f to sheetSurfaceColor.copy(alpha = 0.52f),
                            1.0f to sheetSurfaceColor,
                        ),
                    ),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(scrollState),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Spacer(modifier = Modifier.height(bannerHeight - avatarOverlap))

            // Centered max-width column for comfortable reading on large tablets / split panes
            Column(
                modifier = Modifier
                    .widthIn(max = if (isSplit) 560.dp else Dp.Unspecified)
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // Hero Avatar with clean surface halo
                val avatarShape = LocalAvatarShape.current
                Surface(
                    modifier = Modifier.size(avatarSize + 8.dp),
                    shape = avatarShape,
                    color = sheetSurfaceColor,
                    shadowElevation = 3.dp,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(4.dp)
                            .clip(avatarShape)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f),
                                shape = avatarShape,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        CommonAvatar(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(MaterialTheme.colorScheme.primaryContainer),
                            backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                            textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                            model = CommonAvatarModel(
                                model = contact.avatar.getModel(),
                                name = contact.name,
                            ),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                // Contact Display Name
                Text(
                    text = contact.name,
                    style = if (isDialog) {
                        MaterialTheme.typography.titleLarge
                    } else {
                        MaterialTheme.typography.headlineSmall
                    },
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(10.dp))

                // Expressive metadata pills (Connection Alias + Friend badge)
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    val aliasLabel = connectionInfo?.let { info ->
                        info.alias.ifBlank { info.name }
                    }.orEmpty()
                    if (aliasLabel.isNotBlank()) {
                        Surface(
                            modifier = Modifier.height(28.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            shape = CircleShape,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Extension,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = aliasLabel,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    if (contact.isFriend) {
                        Surface(
                            modifier = Modifier.height(28.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                            shape = CircleShape,
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CheckCircle,
                                    contentDescription = null,
                                    modifier = Modifier.size(14.dp),
                                )
                                Text(
                                    text = "好友",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Medium,
                                    maxLines = 1,
                                )
                            }
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                // Expressive Action Row: Primary pill CTA + Secondary Copy ID action
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Button(
                        onClick = onStartChat,
                        shape = CircleShape,
                        contentPadding = ButtonDefaults.ButtonWithIconContentPadding,
                        modifier = Modifier.height(46.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.Message,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(R.string.new_contact),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }

                    if (contact.uid.isNotBlank()) {
                        FilledTonalIconButton(
                            onClick = ::copyUidToClipboard,
                            modifier = Modifier.size(46.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                            ),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "复制 ID",
                                modifier = Modifier.size(20.dp),
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(24.dp))

                // Section 1: Source Info (Segmented M3 Expressive Card Group)
                val hasConnectionInfo = connectionInfo != null
                val hasUid = contact.uid.isNotBlank()
                if (hasConnectionInfo || hasUid) {
                    ContactDetailSectionLabel(
                        text = stringResource(R.string.msg_source_info),
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        if (connectionInfo != null) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = segmentedCardShape(isFirst = true, isLast = !hasUid),
                                color = cardContainerColor,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Extension,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = connectionInfo.name.ifBlank { connectionInfo.alias },
                                            style = MaterialTheme.typography.bodyLarge,
                                            fontWeight = FontWeight.Medium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        if (connectionInfo.pkg.isNotBlank()) {
                                            Spacer(modifier = Modifier.height(2.dp))
                                            Text(
                                                text = connectionInfo.pkg,
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        if (hasUid) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = segmentedCardShape(isFirst = !hasConnectionInfo, isLast = true),
                                color = cardContainerColor,
                                onClick = ::copyUidToClipboard,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Surface(
                                        modifier = Modifier.size(40.dp),
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.tertiaryContainer,
                                        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Outlined.Tag,
                                                contentDescription = null,
                                                modifier = Modifier.size(20.dp),
                                            )
                                        }
                                    }
                                    Spacer(modifier = Modifier.width(14.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = "ID",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        )
                                        Spacer(modifier = Modifier.height(2.dp))
                                        Text(
                                            text = contact.uid,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Icon(
                                        imageVector = Icons.Outlined.ContentCopy,
                                        contentDescription = "复制 ID",
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                }

                // Section 2: Shared Groups / Related Chats
                ContactDetailSectionLabel(text = stringResource(R.string.msg_joined_groups))

                when (relativeChatLoadState) {
                    LoadState.LOADING -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            repeat(2) { idx ->
                                EmptyRelativeChatItem(
                                    containerColor = cardContainerColor,
                                    shape = segmentedCardShape(isFirst = idx == 0, isLast = idx == 1),
                                )
                            }
                        }
                    }

                    LoadState.ERROR -> {
                        Surface(
                            modifier = Modifier.fillMaxWidth(),
                            shape = RoundedCornerShape(24.dp),
                            color = cardContainerColor,
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 18.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.ErrorOutline,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                    tint = MaterialTheme.colorScheme.error,
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(R.string.msg_load_error_retry),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    LoadState.SUCCESS -> {
                        if (relativeChatList.isEmpty()) {
                            Surface(
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(24.dp),
                                color = cardContainerColor,
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 16.dp, vertical = 18.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.Center,
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Groups,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "暂无关联群组",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        } else {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                relativeChatList.forEachIndexed { index, chat ->
                                    RelativeChatItem(
                                        chat = chat,
                                        containerColor = cardContainerColor,
                                        shape = segmentedCardShape(
                                            isFirst = index == 0,
                                            isLast = index == relativeChatList.lastIndex,
                                        ),
                                        onClick = { onOpenRelativeChat(chat) },
                                    )
                                }
                            }
                        }
                    }
                }

                Spacer(
                    modifier = Modifier
                        .then(if (isDialog) Modifier else Modifier.navigationBarsPadding())
                        .height(if (isDialog) 20.dp else 32.dp),
                )
            }
        }
    }
}

@Composable
private fun ContactDetailSectionLabel(
    text: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 12.dp, end = 12.dp, bottom = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

private fun segmentedCardShape(isFirst: Boolean, isLast: Boolean): RoundedCornerShape {
    val top = if (isFirst) 24.dp else 4.dp
    val bottom = if (isLast) 24.dp else 4.dp
    return RoundedCornerShape(
        topStart = top,
        topEnd = top,
        bottomStart = bottom,
        bottomEnd = bottom,
    )
}

@Composable
fun EmptyRelativeChatItem(
    modifier: Modifier = Modifier,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .clip(LocalAvatarShape.current)
                    .size(36.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                modifier = Modifier.placeholder(isLoading = true),
                text = "chat_name_placeholder",
                style = MaterialTheme.typography.bodyLarge,
                maxLines = 1,
            )
        }
    }
}

@Composable
fun RelativeChatItem(
    modifier: Modifier = Modifier,
    chat: Chat,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainerHigh,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    onClick: () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = containerColor,
        onClick = onClick,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CommonAvatar(
                modifier = Modifier
                    .clip(LocalAvatarShape.current)
                    .size(36.dp),
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                model = CommonAvatarModel(
                    model = chat.avatar.getModel(),
                    name = chat.name,
                ),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Text(
                modifier = Modifier.weight(1f),
                text = chat.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.width(8.dp))
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
