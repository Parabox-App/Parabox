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
            title = "暂无可显示的联系人"
            subtitle = "新增扩展连接后，即可自动同步好友与联系人"
        }

        friendOnly && totalContactsCount > 0 -> {
            title = "暂无已添加的好友"
            subtitle = "当前仅展示已明确添加为好友的联系人，另发现 $totalContactsCount 位其他联系人"
        }

        hasConnectionFilter -> {
            title = "该连接暂无可显示的联系人"
            subtitle = "可尝试刷新同步，或切换查看全部连接"
        }

        else -> {
            title = "暂无可显示的联系人"
            subtitle = "连接就绪后会自动同步好友列表，你也可以手动刷新"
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
                        Text(text = "新增连接")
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
                        Text(text = "查看所有联系人")
                    }
                    TextButton(
                        enabled = !isRefreshing,
                        onClick = onRefreshContacts,
                    ) {
                        Text(text = if (isRefreshing) "同步中…" else "同步联系人")
                    }
                }

                hasConnectionFilter -> {
                    FilledTonalButton(onClick = onClearConnectionFilter) {
                        Text(text = "查看全部连接")
                    }
                    TextButton(
                        enabled = !isRefreshing,
                        onClick = onRefreshContacts,
                    ) {
                        Text(text = if (isRefreshing) "同步中…" else "同步联系人")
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
                        Text(text = if (isRefreshing) "同步中…" else "同步联系人")
                    }
                    TextButton(onClick = onAddConnection) {
                        Text(text = "新增连接")
                    }
                }
            }
        }
    }
}
