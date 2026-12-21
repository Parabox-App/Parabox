package com.ojhdtapp.parabox.ui.setting.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.setting.SettingExpressiveColors
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition

data class SettingChatConnectionOption(
    val key: String,
    val label: String,
    val isRemoved: Boolean = false,
)

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingChatSearchFilterBar(
    searchQuery: String,
    onSearchQueryChange: (String) -> Unit,
    connectionOptions: List<SettingChatConnectionOption>,
    selectedConnectionKey: String?,
    onSelectConnectionKey: (String?) -> Unit,
    modifier: Modifier = Modifier,
    chipContentPadding: PaddingValues = PaddingValues(0.dp),
    leadingChips: (LazyListScope.() -> Unit)? = null,
) {
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
                Box(modifier = Modifier.weight(1f)) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = stringResource(R.string.chat_history_search_placeholder),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = MaterialTheme.typography.bodyMedium.copy(
                            color = MaterialTheme.colorScheme.onSurface,
                        ),
                        cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.size(24.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = stringResource(R.string.cancel),
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }

        if (leadingChips != null || connectionOptions.size > 1) {
            LazyRow(
                contentPadding = chipContentPadding,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                leadingChips?.invoke(this)
                if (connectionOptions.size > 1) {
                    item(key = "filter_all") {
                        FilledTonalToggleButton(
                            checked = selectedConnectionKey == null,
                            onCheckedChange = { if (it) onSelectConnectionKey(null) },
                        ) {
                            Text(
                                text = stringResource(R.string.chat_history_filter_all),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                    items(
                        items = connectionOptions,
                        key = { "chip_${it.key}" },
                    ) { option ->
                        FilledTonalToggleButton(
                            checked = selectedConnectionKey == option.key,
                            onCheckedChange = { checked ->
                                onSelectConnectionKey(if (checked) option.key else null)
                            },
                        ) {
                            Text(
                                text = option.label,
                                style = MaterialTheme.typography.labelMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun SettingChatGroupRow(
    name: String,
    avatarModel: Any?,
    connectionLabel: String,
    isRemovedConnection: Boolean,
    position: SettingGroupPosition,
    modifier: Modifier = Modifier,
    secondaryMeta: String = "",
    selected: Boolean = false,
    trailingContent: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    val motionScheme = MaterialTheme.motionScheme
    val topRadius by animateDpAsState(
        targetValue = if (position == SettingGroupPosition.TOP || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "setting_chat_row_top_radius",
    )
    val bottomRadius by animateDpAsState(
        targetValue = if (position == SettingGroupPosition.BOTTOM || position == SettingGroupPosition.SINGLE) 24.dp else 4.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "setting_chat_row_bottom_radius",
    )
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            SettingExpressiveColors.cardContainerColor()
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "setting_chat_row_bg",
    )
    val shape = RoundedCornerShape(
        topStart = topRadius.coerceAtLeast(0.dp),
        topEnd = topRadius.coerceAtLeast(0.dp),
        bottomStart = bottomRadius.coerceAtLeast(0.dp),
        bottomEnd = bottomRadius.coerceAtLeast(0.dp),
    )

    val rowContent: @Composable () -> Unit = {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier.size(40.dp),
                contentAlignment = Alignment.Center,
            ) {
                CommonAvatar(
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(CircleShape),
                    model = CommonAvatarModel(
                        model = avatarModel,
                        name = name,
                    ),
                )
                androidx.compose.animation.AnimatedVisibility(
                    visible = selected,
                    enter = scaleIn(animationSpec = motionScheme.fastSpatialSpec()) +
                        fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                    exit = scaleOut(animationSpec = motionScheme.fastSpatialSpec()) +
                        fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(3.dp),
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.titleSmall.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                    color = if (selected) MaterialTheme.colorScheme.onSecondaryContainer
                    else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = when {
                            isRemovedConnection -> MaterialTheme.colorScheme.errorContainer
                            selected -> MaterialTheme.colorScheme.surface.copy(alpha = 0.55f)
                            else -> MaterialTheme.colorScheme.surfaceContainerHighest
                        },
                    ) {
                        Text(
                            text = connectionLabel,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isRemovedConnection) {
                                MaterialTheme.colorScheme.onErrorContainer
                            } else {
                                MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    if (secondaryMeta.isNotEmpty()) {
                        Text(
                            text = secondaryMeta,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            trailingContent?.invoke()
        }
    }

    if (onClick != null) {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            onClick = onClick,
            content = rowContent,
        )
    } else {
        Surface(
            modifier = modifier.fillMaxWidth(),
            shape = shape,
            color = containerColor,
            content = rowContent,
        )
    }
}
