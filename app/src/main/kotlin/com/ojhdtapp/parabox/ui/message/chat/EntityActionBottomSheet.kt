package com.ojhdtapp.parabox.ui.message.chat

import androidx.compose.ui.res.stringResource
import com.ojhdtapp.parabox.R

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
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import com.ojhdtapp.parabox.ui.common.ExpressiveAdaptiveBottomSheet
import com.ojhdtapp.parabox.ui.common.ExpressiveSheetStyle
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

@Composable
fun EntityActionBottomSheet(
    entity: ExtractedEntity?,
    messageContextText: String,
    onDismiss: () -> Unit,
    onCopyText: (String) -> Unit,
    onOpenContact: ((Long) -> Unit)? = null,
    onSearchInApp: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()

    var activeEntity by remember { mutableStateOf(entity) }
    var activeMessageText by remember { mutableStateOf(messageContextText) }
    if (entity != null) {
        activeEntity = entity
        activeMessageText = messageContextText
    }
    val isVisible = entity != null && activeEntity != null

    ExpressiveAdaptiveBottomSheet(
        visible = isVisible,
        onDismiss = onDismiss,
        style = ExpressiveSheetStyle.WrapContent,
        maxDialogWidth = 440.dp,
    ) { isLargeOrLandscape ->
        val currentEntity = activeEntity ?: return@ExpressiveAdaptiveBottomSheet
        val entity = currentEntity
        val messageContextText = activeMessageText

        val (headerIcon, typeLabel, subtitle) = when (val meta = entity.metadata) {
            is EntityMetadata.Url -> Triple(Icons.Outlined.Link, stringResource(R.string.msg_entity_url), meta.normalizedUrl)
            is EntityMetadata.Phone -> Triple(Icons.Outlined.Call, stringResource(R.string.msg_entity_phone), meta.displayFormatted)
            is EntityMetadata.Email -> Triple(Icons.Outlined.Email, stringResource(R.string.msg_entity_email), meta.address)
            is EntityMetadata.DateTime -> Triple(Icons.Outlined.Event, stringResource(R.string.msg_entity_datetime), meta.formattedSummary)
            is EntityMetadata.Person -> Triple(
                Icons.Outlined.Person,
                stringResource(if (meta.matchedContactId != null) R.string.msg_entity_local_contact else R.string.msg_entity_person),
                meta.name,
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = if (isLargeOrLandscape) 16.dp else 0.dp, bottom = 16.dp),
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
                        title = stringResource(R.string.msg_entity_open_web),
                        onClick = {
                            onDismiss()
                            coroutineScope.launch {
                                EntityActionHelper.openUrl(context, meta.normalizedUrl)
                            }
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = stringResource(R.string.msg_entity_copy_link),
                        onClick = {
                            onCopyText(meta.normalizedUrl)
                            onDismiss()
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.Share,
                        title = stringResource(R.string.msg_entity_share_link),
                        onClick = {
                            onDismiss()
                            EntityActionHelper.shareText(context, meta.normalizedUrl)
                        },
                    )
                }

                is EntityMetadata.Phone -> {
                    EntityActionRow(
                        icon = Icons.Outlined.Call,
                        title = stringResource(R.string.msg_entity_call_phone),
                        onClick = {
                            onDismiss()
                            EntityActionHelper.dialPhone(context, meta.dialNumber)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.Sms,
                        title = stringResource(R.string.msg_entity_send_sms),
                        onClick = {
                            onDismiss()
                            EntityActionHelper.sendSms(context, meta.dialNumber)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.PersonAdd,
                        title = stringResource(R.string.msg_entity_save_contact),
                        onClick = {
                            onDismiss()
                            EntityActionHelper.insertContactPhone(context, meta.dialNumber)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = stringResource(R.string.msg_entity_copy_number),
                        onClick = {
                            onCopyText(meta.dialNumber)
                            onDismiss()
                        },
                    )
                }

                is EntityMetadata.Email -> {
                    EntityActionRow(
                        icon = Icons.Outlined.Email,
                        title = stringResource(R.string.msg_entity_send_email),
                        onClick = {
                            onDismiss()
                            EntityActionHelper.sendEmail(context, meta.address)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = stringResource(R.string.msg_entity_copy_email),
                        onClick = {
                            onCopyText(meta.address)
                            onDismiss()
                        },
                    )
                }

                is EntityMetadata.DateTime -> {
                    EntityActionRow(
                        icon = Icons.Outlined.Event,
                        title = stringResource(R.string.msg_entity_add_calendar),
                        subtitle = meta.formattedSummary,
                        onClick = {
                            onDismiss()
                            EntityActionHelper.addCalendarEvent(context, meta, messageContextText)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = stringResource(R.string.msg_entity_copy_standard_time),
                        subtitle = meta.formattedSummary,
                        onClick = {
                            onCopyText(meta.formattedSummary)
                            onDismiss()
                        },
                    )
                    if (entity.rawText != meta.formattedSummary) {
                        EntityActionRow(
                            icon = Icons.Outlined.ContentCopy,
                            title = stringResource(R.string.msg_entity_copy_original),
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
                            title = stringResource(R.string.msg_entity_view_contact),
                            onClick = {
                                onDismiss()
                                onOpenContact(meta.matchedContactId)
                            },
                        )
                    }
                    if (onSearchInApp != null) {
                        EntityActionRow(
                            icon = Icons.Outlined.Search,
                            title = stringResource(R.string.msg_entity_search_in_messages, meta.name),
                            onClick = {
                                onDismiss()
                                onSearchInApp(meta.name)
                            },
                        )
                    }
                    EntityActionRow(
                        icon = Icons.Outlined.PersonAdd,
                        title = stringResource(R.string.msg_entity_save_contact),
                        onClick = {
                            onDismiss()
                            EntityActionHelper.insertContactName(context, meta.name)
                        },
                    )
                    EntityActionRow(
                        icon = Icons.Outlined.ContentCopy,
                        title = stringResource(R.string.msg_entity_copy_name),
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
