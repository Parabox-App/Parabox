package com.ojhdtapp.parabox.ui.contact

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.PeopleOutline
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.theme.Theme

@OptIn(ExperimentalLayoutApi::class)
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
    val context = LocalContext.current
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .animateContentSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BoxWithConstraints {
            if (maxHeight > 320.dp) {
                val imageHeight = if (maxHeight > 460.dp) 260.dp else 196.dp
                AsyncImage(
                    model = ImageRequest.Builder(context)
                        .data(
                            when {
                                mainSharedState.datastore.enableDynamicColor -> R.drawable.empty_dynamic
                                mainSharedState.datastore.theme == Theme.WILLOW -> R.drawable.empty_willow
                                mainSharedState.datastore.theme == Theme.PURPLE -> R.drawable.empty_purple
                                mainSharedState.datastore.theme == Theme.SAKURA -> R.drawable.empty_sakura
                                mainSharedState.datastore.theme == Theme.GARDENIA -> R.drawable.empty_gardenia
                                mainSharedState.datastore.theme == Theme.WATER -> R.drawable.empty_water
                                else -> R.drawable.empty_willow
                            }
                        )
                        .crossfade(true)
                        .build(),
                    contentDescription = null,
                    contentScale = ContentScale.FillHeight,
                    modifier = Modifier
                        .height(imageHeight)
                        .padding(bottom = 16.dp),
                )
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.titleMedium,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            modifier = Modifier.widthIn(max = 320.dp),
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
        )
        Spacer(modifier = Modifier.height(20.dp))

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            when {
                !hasConnections -> {
                    FilledTonalButton(onClick = onAddConnection) {
                        Icon(
                            imageVector = Icons.Outlined.Add,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.msg_add_connection))
                    }
                }

                friendOnly && totalContactsCount > 0 -> {
                    FilledTonalButton(onClick = onShowAllContacts) {
                        Icon(
                            imageVector = Icons.Outlined.PeopleOutline,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(R.string.msg_view_all_contacts))
                    }
                    TextButton(
                        enabled = !isRefreshing,
                        onClick = onRefreshContacts,
                    ) {
                        Text(text = stringResource(if (isRefreshing) R.string.msg_syncing else R.string.msg_sync_contacts))
                    }
                }

                hasConnectionFilter -> {
                    FilledTonalButton(onClick = onClearConnectionFilter) {
                        Text(text = stringResource(R.string.msg_view_all_connections))
                    }
                    TextButton(
                        enabled = !isRefreshing,
                        onClick = onRefreshContacts,
                    ) {
                        Text(text = stringResource(if (isRefreshing) R.string.msg_syncing else R.string.msg_sync_contacts))
                    }
                }

                else -> {
                    FilledTonalButton(
                        enabled = !isRefreshing,
                        onClick = onRefreshContacts,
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
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = stringResource(if (isRefreshing) R.string.msg_syncing else R.string.msg_sync_contacts))
                    }
                    TextButton(onClick = onAddConnection) {
                        Text(text = stringResource(R.string.msg_add_connection))
                    }
                }
            }
        }
    }
}
