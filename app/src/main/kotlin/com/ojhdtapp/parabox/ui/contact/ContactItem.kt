package com.ojhdtapp.parabox.ui.contact

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape

@Composable
fun ContactSectionHeader(
    letter: String,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(top = 14.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.75f),
            contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        ) {
            Text(
                text = letter,
                style = MaterialTheme.typography.titleSmall.copy(
                    fontWeight = FontWeight.Bold,
                ),
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp),
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ContactListItemRow(
    contactWithExtensionInfo: ContactWithExtensionInfo,
    isFirstInSection: Boolean,
    isLastInSection: Boolean,
    isSelected: Boolean,
    isExpanded: Boolean,
    showFriendBadge: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val highlighted = isSelected && isExpanded

    val containerColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.secondaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "contact_item_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.onSecondaryContainer
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "contact_item_fg",
    )
    val friendBadgeBg by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.72f)
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "contact_friend_badge_bg",
    )
    val friendBadgeFg by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.onSurface
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "contact_friend_badge_fg",
    )
    val connectionBadgeBg by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.secondaryContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "contact_conn_badge_bg",
    )
    val connectionBadgeFg by animateColorAsState(
        targetValue = if (highlighted) {
            MaterialTheme.colorScheme.onPrimary
        } else {
            MaterialTheme.colorScheme.onSecondaryContainer
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "contact_conn_badge_fg",
    )

    val baseTopRadius = if (isFirstInSection) 24.dp else 4.dp
    val baseBottomRadius = if (isLastInSection) 24.dp else 4.dp
    val rawTopRadius by animateDpAsState(
        targetValue = if (highlighted) 22.dp else baseTopRadius,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "contact_item_top_radius",
    )
    val rawBottomRadius by animateDpAsState(
        targetValue = if (highlighted) 22.dp else baseBottomRadius,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "contact_item_bottom_radius",
    )
    val shape = RoundedCornerShape(
        topStart = rawTopRadius.coerceAtLeast(0.dp),
        topEnd = rawTopRadius.coerceAtLeast(0.dp),
        bottomStart = rawBottomRadius.coerceAtLeast(0.dp),
        bottomEnd = rawBottomRadius.coerceAtLeast(0.dp),
    )

    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "contact_item_press_scale",
    )

    val contact = contactWithExtensionInfo.contact
    val connectionLabel = contactWithExtensionInfo.connectionInfo
        ?.let { it.alias.ifBlank { it.name } }.orEmpty()

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .clip(shape)
            .clickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = onClick,
            ),
        shape = shape,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            CommonAvatar(
                modifier = Modifier
                    .clip(LocalAvatarShape.current)
                    .size(44.dp)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                model = CommonAvatarModel(
                    model = contact.avatar.getModel(),
                    name = contact.name,
                ),
            )
            Spacer(modifier = Modifier.width(14.dp))
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = contact.name,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontWeight = if (highlighted) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    color = contentColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            if (showFriendBadge && contact.isFriend) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = friendBadgeBg,
                    contentColor = friendBadgeFg,
                    shape = CircleShape,
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
                        text = stringResource(R.string.msg_friend_badge),
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
            }
            if (connectionLabel.isNotBlank()) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    color = connectionBadgeBg,
                    contentColor = connectionBadgeFg,
                    shape = CircleShape,
                ) {
                    Text(
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                        text = connectionLabel,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
