package com.ojhdtapp.parabox.ui.favorite

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ExpandMore
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.FavoriteChatGroup
import com.ojhdtapp.parabox.domain.model.FavoriteItem
import com.ojhdtapp.parabox.domain.model.FavoriteTag
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun FavoriteChatGroupList(
    groups: List<FavoriteChatGroup>,
    itemsByGroupKey: Map<String, List<FavoriteItem>>,
    expandedKeys: Set<String>,
    onToggleGroup: (String) -> Unit,
    onJumpToOriginal: (FavoriteItem) -> Unit,
    onTagClick: (FavoriteTag) -> Unit,
    onRemoveTag: (FavoriteItem, FavoriteTag) -> Unit,
    onManageTags: (FavoriteItem) -> Unit,
    onEditNote: (FavoriteItem) -> Unit,
    onTogglePin: (FavoriteItem) -> Unit,
    onRemove: (FavoriteItem) -> Unit,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 12.dp,
) {
    val spatialSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntSize>()
    val placementSpec = MaterialTheme.motionScheme.defaultSpatialSpec<IntOffset>()
    val effectsSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = 12.dp,
            bottom = bottomContentPadding,
        ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        items(
            items = groups,
            key = { g -> favoriteChatGroupKey(g.chatId, g.pkg, g.extensionId, g.chatName) },
        ) { group ->
            val groupKey = favoriteChatGroupKey(group.chatId, group.pkg, group.extensionId, group.chatName)
            val isExpanded = groupKey in expandedKeys
            val groupItems = itemsByGroupKey[groupKey].orEmpty()
            val chevronRotation by animateFloatAsState(
                targetValue = if (isExpanded) 180f else 0f,
                animationSpec = effectsSpec,
                label = "chat_group_chevron",
            )
            val containerColor by animateColorAsState(
                targetValue = if (isExpanded) {
                    MaterialTheme.colorScheme.surfaceContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerLow
                },
                label = "chat_group_container",
            )
            val indicatorBg by animateColorAsState(
                targetValue = if (isExpanded) {
                    MaterialTheme.colorScheme.primaryContainer
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHighest
                },
                label = "chat_group_indicator_bg",
            )
            val indicatorFg by animateColorAsState(
                targetValue = if (isExpanded) {
                    MaterialTheme.colorScheme.onPrimaryContainer
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                label = "chat_group_indicator_fg",
            )

            Surface(
                shape = RoundedCornerShape(24.dp),
                color = containerColor,
                modifier = Modifier
                    .fillMaxWidth()
                    .animateItem(
                        fadeInSpec = effectsSpec,
                        placementSpec = placementSpec,
                        fadeOutSpec = effectsSpec,
                    ),
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    // M3 Expressive clean collapsed header: Avatar + Chat Name + Platform & Count + Circular Expand Indicator
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(24.dp))
                            .clickable { onToggleGroup(groupKey) }
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        CommonAvatar(
                            modifier = Modifier
                                .size(44.dp)
                                .clip(LocalAvatarShape.current),
                            model = CommonAvatarModel(
                                model = group.chatAvatar.getModel(),
                                name = group.chatName,
                            ),
                        )
                        Spacer(modifier = Modifier.width(14.dp))
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = group.chatName,
                                style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Surface(
                                    shape = CircleShape,
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                ) {
                                    Text(
                                        text = group.platformName,
                                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.Medium),
                                        color = MaterialTheme.colorScheme.onSecondaryContainer,
                                        maxLines = 1,
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                                    )
                                }
                                Text(
                                    text = "·",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.outline,
                                )
                                Text(
                                    text = stringResource(R.string.favorite_chat_saved_count, group.itemCount),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 1,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(indicatorBg),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.ExpandMore,
                                contentDescription = null,
                                tint = indicatorFg,
                                modifier = Modifier
                                    .size(20.dp)
                                    .rotate(chevronRotation),
                            )
                        }
                    }

                    // Expand in-place without switching back to Timeline
                    AnimatedVisibility(
                        visible = isExpanded && groupItems.isNotEmpty(),
                        enter = fadeIn(effectsSpec) + expandVertically(spatialSpec),
                        exit = fadeOut(effectsSpec) + shrinkVertically(spatialSpec),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 10.dp, end = 10.dp, bottom = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            groupItems.forEach { item ->
                                FavoriteItemCard(
                                    item = item,
                                    onJumpToOriginal = { onJumpToOriginal(item) },
                                    onTagClick = onTagClick,
                                    onRemoveTag = { tag -> onRemoveTag(item, tag) },
                                    onManageTags = { onManageTags(item) },
                                    onEditNote = { onEditNote(item) },
                                    onTogglePin = { onTogglePin(item) },
                                    onRemove = { onRemove(item) },
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
