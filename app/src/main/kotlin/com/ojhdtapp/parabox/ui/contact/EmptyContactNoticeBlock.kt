package com.ojhdtapp.parabox.ui.contact

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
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
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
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
    val context = LocalContext.current
    val motionScheme = MaterialTheme.motionScheme
    val infiniteTransition = rememberInfiniteTransition(label = "empty_contact_expressive_bg")
    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "empty_contact_shape_rotation",
    )
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "empty_contact_shape_breathe",
    )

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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp)
            .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        BoxWithConstraints {
            if (maxHeight > 320.dp) {
                val containerHeight = if (maxHeight > 460.dp) 276.dp else 212.dp
                val imageHeight = if (maxHeight > 460.dp) 256.dp else 196.dp
                val backdropSize = if (maxHeight > 460.dp) 216.dp else 168.dp
                val accentSize = if (maxHeight > 460.dp) 64.dp else 52.dp
                Box(
                    modifier = Modifier
                        .padding(bottom = 16.dp)
                        .height(containerHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    // Organic rotating M3 Expressive backdrop shapes
                    Box(
                        modifier = Modifier
                            .size(backdropSize)
                            .graphicsLayer {
                                rotationZ = slowRotation
                                scaleX = breatheScale
                                scaleY = breatheScale
                            }
                            .clip(MaterialShapes.SoftBurst.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(accentSize)
                            .align(Alignment.TopEnd)
                            .offset(x = (-10).dp, y = 20.dp)
                            .graphicsLayer {
                                rotationZ = -slowRotation * 1.4f
                            }
                            .clip(MaterialShapes.Clover4Leaf.toShape())
                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                    )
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
                        modifier = Modifier.height(imageHeight),
                    )
                }
            }
        }

        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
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
            horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            when {
                !hasConnections -> {
                    Button(
                        onClick = onAddConnection,
                        interactionSource = primaryInteractionSource,
                        shape = RoundedCornerShape(primaryCorner.coerceAtLeast(0.dp)),
                        contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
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
}
