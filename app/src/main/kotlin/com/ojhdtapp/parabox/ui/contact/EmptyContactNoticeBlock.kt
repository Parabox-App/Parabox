package com.ojhdtapp.parabox.ui.contact

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.ExpressiveEmptyStateBlock

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EmptyContactNoticeBlock(
    modifier: Modifier = Modifier,
    mainSharedState: MainSharedState,
    hasConnections: Boolean,
    friendOnly: Boolean,
    hasConnectionFilter: Boolean,
    totalContactsCount: Int,
    isRefreshing: Boolean,
    onAddConnection: () -> Unit,
    onShowAllContacts: () -> Unit,
    onClearConnectionFilter: () -> Unit,
    onRefreshContacts: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val primaryInteractionSource = remember { MutableInteractionSource() }
    val isPrimaryPressed by primaryInteractionSource.collectIsPressedAsState()
    val primaryCorner by animateDpAsState(
        targetValue = if (isPrimaryPressed) 14.dp else 28.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "empty_contact_primary_corner",
    )
    val secondaryInteractionSource = remember { MutableInteractionSource() }
    val isSecondaryPressed by secondaryInteractionSource.collectIsPressedAsState()
    val secondaryCorner by animateDpAsState(
        targetValue = if (isSecondaryPressed) 14.dp else 28.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "empty_contact_secondary_corner",
    )

    val title: String
    val subtitle: String
    when {
        !hasConnections -> {
            title = stringResource(R.string.msg_empty_contacts_title)
            subtitle = stringResource(R.string.msg_empty_contacts_no_conn_subtitle)
        }

        friendOnly && totalContactsCount > 0 -> {
            title = stringResource(R.string.msg_empty_friends_title)
            subtitle = stringResource(R.string.msg_empty_friends_subtitle, totalContactsCount)
        }

        hasConnectionFilter -> {
            title = stringResource(R.string.msg_empty_conn_contacts_title)
            subtitle = stringResource(R.string.msg_empty_conn_contacts_subtitle)
        }

        else -> {
            title = stringResource(R.string.msg_empty_contacts_title)
            subtitle = stringResource(R.string.msg_empty_contacts_sync_subtitle)
        }
    }

    ExpressiveEmptyStateBlock(
        modifier = modifier,
        mainSharedState = mainSharedState,
        title = title,
        subtitle = subtitle,
    ) {
        when {
            !hasConnections -> {
                Button(
                    onClick = onAddConnection,
                    interactionSource = primaryInteractionSource,
                    shape = RoundedCornerShape(primaryCorner.coerceAtLeast(0.dp)),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.msg_add_connection),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }

            friendOnly && totalContactsCount > 0 -> {
                Button(
                    onClick = onShowAllContacts,
                    interactionSource = primaryInteractionSource,
                    shape = RoundedCornerShape(primaryCorner.coerceAtLeast(0.dp)),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.PeopleOutline,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.msg_view_all_contacts),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
                FilledTonalButton(
                    enabled = !isRefreshing,
                    onClick = onRefreshContacts,
                    interactionSource = secondaryInteractionSource,
                    shape = RoundedCornerShape(secondaryCorner.coerceAtLeast(0.dp)),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(if (isRefreshing) R.string.msg_syncing else R.string.msg_sync_contacts),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            hasConnectionFilter -> {
                Button(
                    onClick = onClearConnectionFilter,
                    interactionSource = primaryInteractionSource,
                    shape = RoundedCornerShape(primaryCorner.coerceAtLeast(0.dp)),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.msg_view_all_connections),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
                FilledTonalButton(
                    enabled = !isRefreshing,
                    onClick = onRefreshContacts,
                    interactionSource = secondaryInteractionSource,
                    shape = RoundedCornerShape(secondaryCorner.coerceAtLeast(0.dp)),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                    }
                    Text(
                        text = stringResource(if (isRefreshing) R.string.msg_syncing else R.string.msg_sync_contacts),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            else -> {
                Button(
                    enabled = !isRefreshing,
                    onClick = onRefreshContacts,
                    interactionSource = primaryInteractionSource,
                    shape = RoundedCornerShape(primaryCorner.coerceAtLeast(0.dp)),
                    contentPadding = PaddingValues(horizontal = 22.dp, vertical = 12.dp),
                ) {
                    if (isRefreshing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(if (isRefreshing) R.string.msg_syncing else R.string.msg_sync_contacts),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
                FilledTonalButton(
                    onClick = onAddConnection,
                    interactionSource = secondaryInteractionSource,
                    shape = RoundedCornerShape(secondaryCorner.coerceAtLeast(0.dp)),
                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                ) {
                    Text(
                        text = stringResource(R.string.msg_add_connection),
                        style = MaterialTheme.typography.labelLarge.copy(
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}
