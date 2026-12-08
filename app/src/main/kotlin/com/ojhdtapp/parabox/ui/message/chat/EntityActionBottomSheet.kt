package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.Email
import androidx.compose.material.icons.outlined.Event
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.OpenInBrowser
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.PersonAdd
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Sms
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.core.util.EntityActionHelper
import com.ojhdtapp.parabox.domain.service.entity_extraction.EntityMetadata
import com.ojhdtapp.parabox.domain.service.entity_extraction.EntityType
import com.ojhdtapp.parabox.domain.service.entity_extraction.ExtractedEntity
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun EntityActionBottomSheet(
    entity: ExtractedEntity,
    messageContextText: String,
    onDismiss: () -> Unit,
    onCopyText: (String) -> Unit,
    onOpenContact: ((Long) -> Unit)? = null,
    onSearchInApp: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    val (headerIcon, typeLabel, subtitle) = when (val meta = entity.metadata) {
        is EntityMetadata.Url -> Triple(Icons.Outlined.Link, "网页链接", meta.normalizedUrl)
        is EntityMetadata.Phone -> Triple(Icons.Outlined.Call, "电话号码", meta.displayFormatted)
        is EntityMetadata.Email -> Triple(Icons.Outlined.Email, "电子邮箱", meta.address)
        is EntityMetadata.DateTime -> Triple(Icons.Outlined.Event, "日期与时间", meta.formattedSummary)
        is EntityMetadata.Person -> Triple(
            Icons.Outlined.Person,
            if (meta.matchedContactId != null) "本地联系人" else "人名",
            meta.name,
        )
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        imageVector = headerIcon,
                        contentDescription = typeLabel,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.padding(10.dp),
                    )
                }
                Spacer(modifier = Modifier.width(14.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = typeLabel,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                    )
                    Text(
                        text = entity.rawText,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (subtitle != entity.rawText) {
                        Text(
                            text = subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp))
            Spacer(modifier = Modifier.height(4.dp))

            when (val meta = entity.metadata) {
                is EntityMetadata.Url -> {
                    EntityActionRow(
                        icon = Icons.Outlined.OpenInBrowser,
                        title = "打开网页",
                        onClick = {
                            onDismiss()
                            coroutineScope.launch {
                                EntityActionHelper.openUrl(context, meta.normalizedUrl)
                            }
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = "复制链接",
                        onClick = {
                            onCopyText(meta.normalizedUrl)
                            onDismiss()
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.Share,
                        title = "分享链接",
                        onClick = {
                            onDismiss()
                            EntityActionHelper.shareText(context, meta.normalizedUrl)
                        },
                    )
                }

                is EntityMetadata.Phone -> {
                    EntityActionRow(
                        icon = Icons.Outlined.Call,
                        title = "拨打电话",
                        onClick = {
                            onDismiss()
                            EntityActionHelper.dialPhone(context, meta.dialNumber)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.Sms,
                        title = "发送短信",
                        onClick = {
                            onDismiss()
                            EntityActionHelper.sendSms(context, meta.dialNumber)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.PersonAdd,
                        title = "存入系统通讯录",
                        onClick = {
                            onDismiss()
                            EntityActionHelper.insertContactPhone(context, meta.dialNumber)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = "复制号码",
                        onClick = {
                            onCopyText(meta.dialNumber)
                            onDismiss()
                        },
                    )
                }

                is EntityMetadata.Email -> {
                    EntityActionRow(
                        icon = Icons.Outlined.Email,
                        title = "发送邮件",
                        onClick = {
                            onDismiss()
                            EntityActionHelper.sendEmail(context, meta.address)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = "复制邮箱",
                        onClick = {
                            onCopyText(meta.address)
                            onDismiss()
                        },
                    )
                }

                is EntityMetadata.DateTime -> {
                    EntityActionRow(
                        icon = Icons.Outlined.Event,
                        title = "添加到系统日历",
                        subtitle = meta.formattedSummary,
                        onClick = {
                            onDismiss()
                            EntityActionHelper.addCalendarEvent(context, meta, messageContextText)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = "复制标准时间",
                        subtitle = meta.formattedSummary,
                        onClick = {
                            onCopyText(meta.formattedSummary)
                            onDismiss()
                        },
                    )
                    if (entity.rawText != meta.formattedSummary) {
                        EntityActionRow(
                            icon = Icons.Outlined.ContentCopy,
                            title = "复制原文",
                            subtitle = entity.rawText,
                            onClick = {
                                onCopyText(entity.rawText)
                                onDismiss()
                            },
                        )
                    }
                }

                is EntityMetadata.Person -> {
                    if (meta.matchedContactId != null && onOpenContact != null) {
                        EntityActionRow(
                            icon = Icons.Outlined.Person,
                            title = "查看联系人详情",
                            onClick = {
                                onDismiss()
                                onOpenContact(meta.matchedContactId)
                            },
                        )
                    }
                    if (onSearchInApp != null) {
                        EntityActionRow(
                            icon = Icons.Outlined.Search,
                            title = "在消息中搜索「${meta.name}」",
                            onClick = {
                                onDismiss()
                                onSearchInApp(meta.name)
                            },
                        )
                    }
                    EntityActionRow(
                        icon = Icons.Outlined.PersonAdd,
                        title = "存入系统通讯录",
                        onClick = {
                            onDismiss()
                            EntityActionHelper.insertContactName(context, meta.name)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = "复制人名",
                        onClick = {
                            onCopyText(meta.name)
                            onDismiss()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun EntityActionRow(
    icon: ImageVector,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    ListItem(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        },
        headlineContent = {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
            )
        },
        supportingContent = subtitle?.let {
            {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    )
}
