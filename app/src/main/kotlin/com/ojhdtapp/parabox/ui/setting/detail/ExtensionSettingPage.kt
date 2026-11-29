package com.ojhdtapp.parabox.ui.setting.detail

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.GppMaybe
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material.icons.outlined.Sync
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VerifiedUser
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.model.Extension
import com.ojhdtapp.parabox.domain.service.extension.SignatureVerifier
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import com.ojhdtapp.parabox.ui.common.RoundedCornerDropdownMenu
import com.ojhdtapp.parabox.ui.navigation.SettingRoute
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxConnectionStatus
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onNavigateTo: (SettingRoute) -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val coroutineScope = rememberCoroutineScope()
    val refreshRotation = remember { Animatable(0f) }
    val triggerRefresh: () -> Unit = {
        onEvent(SettingPageEvent.ReloadExtension)
        coroutineScope.launch {
            refreshRotation.snapTo(0f)
            refreshRotation.animateTo(
                targetValue = 360f,
                animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
            )
            refreshRotation.snapTo(0f)
        }
    }

    if (layoutType == LayoutType.SPLIT) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .systemBarsPadding(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp),
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 24.dp, end = 20.dp, top = 28.dp, bottom = 16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        modifier = Modifier.weight(1f),
                        color = MaterialTheme.colorScheme.onSurface,
                        text = "连接与扩展",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    FilledTonalButton(
                        onClick = triggerRefresh,
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            modifier = Modifier
                                .size(18.dp)
                                .rotate(refreshRotation.value),
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = "刷新扩展",
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(text = "刷新")
                    }
                }
                ExtensionSettingContent(
                    modifier = Modifier.weight(1f),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 4.dp, bottom = 28.dp),
                    state = state,
                    onRefresh = triggerRefresh,
                    onNavigateTo = onNavigateTo,
                    onEvent = onEvent,
                )
            }
        }
    } else {
        val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = MaterialTheme.colorScheme.surface,
            topBar = {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = "连接与扩展",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "返回",
                            )
                        }
                    },
                    actions = {
                        FilledTonalIconButton(
                            modifier = Modifier.padding(end = 8.dp),
                            onClick = triggerRefresh,
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                            ),
                        ) {
                            Icon(
                                modifier = Modifier.rotate(refreshRotation.value),
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = "刷新扩展",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { innerPadding ->
            ExtensionSettingContent(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = innerPadding.calculateTopPadding() + 8.dp,
                    bottom = innerPadding.calculateBottomPadding() + 28.dp,
                ),
                state = state,
                onRefresh = triggerRefresh,
                onNavigateTo = onNavigateTo,
                onEvent = onEvent,
            )
        }
    }
}

private enum class ConnectionStatusTone {
    ACTIVE,
    STANDBY,
    CONNECTING,
    ERROR,
}

private data class ConnectionDisplayStatus(
    val label: String,
    val detail: String?,
    val tone: ConnectionStatusTone,
)

private fun ParaboxConnectionStatus.toDisplayStatus(): ConnectionDisplayStatus = when (this) {
    is ParaboxConnectionStatus.Active -> ConnectionDisplayStatus(
        label = "运行中",
        detail = null,
        tone = ConnectionStatusTone.ACTIVE,
    )
    is ParaboxConnectionStatus.Standby -> ConnectionDisplayStatus(
        label = "低功耗休眠",
        detail = message.takeIf { it.isNotBlank() },
        tone = ConnectionStatusTone.STANDBY,
    )
    is ParaboxConnectionStatus.Initializing -> ConnectionDisplayStatus(
        label = "初始化中",
        detail = null,
        tone = ConnectionStatusTone.CONNECTING,
    )
    is ParaboxConnectionStatus.Pending -> ConnectionDisplayStatus(
        label = "等待初始化",
        detail = null,
        tone = ConnectionStatusTone.CONNECTING,
    )
    is ParaboxConnectionStatus.Reconnecting -> ConnectionDisplayStatus(
        label = "重连中",
        detail = "第 $attempt 次尝试",
        tone = ConnectionStatusTone.CONNECTING,
    )
    is ParaboxConnectionStatus.Error -> ConnectionDisplayStatus(
        label = "连接异常",
        detail = message.takeIf { it.isNotBlank() },
        tone = ConnectionStatusTone.ERROR,
    )
}

private fun Connection.currentDisplayStatus(): ConnectionDisplayStatus = when (this) {
    is Connection.ConnectionPending -> ConnectionDisplayStatus(
        label = "等待实例化",
        detail = null,
        tone = ConnectionStatusTone.CONNECTING,
    )
    is Connection.ConnectionFail -> ConnectionDisplayStatus(
        label = "启动失败",
        detail = reason.takeIf { it.isNotBlank() } ?: "扩展实例化失败",
        tone = ConnectionStatusTone.ERROR,
    )
    is Connection.ConnectionSuccess -> getStatus().value.toDisplayStatus()
}

private fun groupedCardShape(index: Int, count: Int): Shape = when {
    count <= 1 -> RoundedCornerShape(24.dp)
    index == 0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
    index == count - 1 -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(6.dp)
}

@Composable
private fun ExtensionSettingContent(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: SettingPageState,
    onRefresh: () -> Unit,
    onNavigateTo: (SettingRoute) -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
) {
    var pendingTrustExtension by remember { mutableStateOf<Extension.Untrusted?>(null) }
    var pendingDeleteConnection by remember { mutableStateOf<Connection?>(null) }

    val extensionByKey = remember(state.extensionList) {
        state.extensionList.associateBy { it.key }
    }

    val statusByConnectionId by produceState(
        initialValue = state.connectionList.associate { it.connectionId to it.currentDisplayStatus() },
        key1 = state.connectionList,
    ) {
        if (state.connectionList.isEmpty()) {
            value = emptyMap()
        } else {
            val flows = state.connectionList.map { conn ->
                when (conn) {
                    is Connection.ConnectionSuccess -> conn.getStatus().map { connStatus ->
                        conn.connectionId to connStatus.toDisplayStatus()
                    }
                    else -> flowOf(conn.connectionId to conn.currentDisplayStatus())
                }
            }
            combine(flows) { entries -> entries.toMap() }.collect { map ->
                value = map
            }
        }
    }

    pendingTrustExtension?.let { untrusted ->
        TrustExtensionDialog(
            untrusted = untrusted,
            onDismiss = { pendingTrustExtension = null },
            onConfirm = {
                onEvent(SettingPageEvent.TrustExtension(untrusted.pkg, untrusted.signatureSha256))
                pendingTrustExtension = null
            },
        )
    }

    pendingDeleteConnection?.let { connection ->
        DeleteConnectionDialog(
            connection = connection,
            onDismiss = { pendingDeleteConnection = null },
            onConfirm = {
                onEvent(SettingPageEvent.DeleteConnection(connection.connectionId))
                pendingDeleteConnection = null
            },
        )
    }

    val activeCount = statusByConnectionId.values.count { it.tone == ConnectionStatusTone.ACTIVE }
    val standbyCount = statusByConnectionId.values.count { it.tone == ConnectionStatusTone.STANDBY }
    val connectingCount = statusByConnectionId.values.count { it.tone == ConnectionStatusTone.CONNECTING }
    val errorCount = statusByConnectionId.values.count { it.tone == ConnectionStatusTone.ERROR }
    val readyExtensionCount = state.extensionList.count { it is Extension.Success }
    val untrustedExtensionCount = state.extensionList.count { it is Extension.Untrusted }

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        item(key = "overview_card") {
            ConnectionOverviewCard(
                totalConnections = state.connectionList.size,
                activeCount = activeCount,
                standbyCount = standbyCount,
                connectingCount = connectingCount,
                errorCount = errorCount,
                readyExtensionCount = readyExtensionCount,
                untrustedExtensionCount = untrustedExtensionCount,
            )
        }

        item(key = "connections_header") {
            ExpressiveSectionHeader(
                title = "已建立的连接",
                badgeText = null,
            )
        }

        if (state.connectionList.isEmpty()) {
            item(key = "connections_empty") {
                EmptyConnectionsCard()
            }
        } else {
            itemsIndexed(
                items = state.connectionList,
                key = { _, item -> "conn_${item.connectionId}#${item.alias}" },
            ) { index, connection ->
                val displayStatus = statusByConnectionId[connection.connectionId]
                    ?: connection.currentDisplayStatus()
                val matchedExtension = extensionByKey[connection.key]
                ConnectionListItem(
                    modifier = Modifier.padding(
                        bottom = if (index < state.connectionList.lastIndex) 2.dp else 0.dp,
                    ),
                    connection = connection,
                    extensionIcon = matchedExtension?.icon,
                    status = displayStatus,
                    shape = groupedCardShape(index, state.connectionList.size),
                    onOpenConfig = {
                        onEvent(SettingPageEvent.EditConnectionConfig(connection))
                        onNavigateTo(SettingRoute.ExtensionConfig)
                    },
                    onRestart = {
                        onEvent(SettingPageEvent.RestartExtensionConnection(connection.connectionId, false))
                    },
                    onRequestDelete = {
                        pendingDeleteConnection = connection
                    },
                )
            }
        }

        item(key = "extensions_header") {
            ExpressiveSectionHeader(
                title = "可用扩展",
                badgeText = null,
            )
        }

        if (state.extensionList.isEmpty()) {
            item(key = "extensions_empty") {
                EmptyExtensionsCard(onRefresh = onRefresh)
            }
        } else {
            itemsIndexed(
                items = state.extensionList,
                key = { _, item -> "ext_${item.key}" },
            ) { index, extension ->
                ExtensionListItem(
                    modifier = Modifier.padding(
                        bottom = if (index < state.extensionList.lastIndex) 2.dp else 0.dp,
                    ),
                    model = extension,
                    shape = groupedCardShape(index, state.extensionList.size),
                    onClick = {
                        when (extension) {
                            is Extension.Success -> {
                                onEvent(SettingPageEvent.InitNewConnection(extension))
                                onNavigateTo(SettingRoute.ExtensionAdd)
                            }
                            is Extension.Untrusted -> {
                                pendingTrustExtension = extension
                            }
                            is Extension.Error -> Unit
                        }
                    },
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ConnectionOverviewCard(
    totalConnections: Int,
    activeCount: Int,
    standbyCount: Int,
    connectingCount: Int,
    errorCount: Int,
    readyExtensionCount: Int,
    untrustedExtensionCount: Int,
) {
    val onlineCount = activeCount + standbyCount
    val targetContainerColor = when {
        totalConnections == 0 -> MaterialTheme.colorScheme.surfaceContainerHigh
        errorCount > 0 -> MaterialTheme.colorScheme.errorContainer
        onlineCount == 0 && connectingCount > 0 -> MaterialTheme.colorScheme.secondaryContainer
        else -> MaterialTheme.colorScheme.primaryContainer
    }
    val targetContentColor = when {
        totalConnections == 0 -> MaterialTheme.colorScheme.onSurface
        errorCount > 0 -> MaterialTheme.colorScheme.onErrorContainer
        onlineCount == 0 && connectingCount > 0 -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onPrimaryContainer
    }
    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(durationMillis = 300),
        label = "overviewContainerColor",
    )
    val contentColor by animateColorAsState(
        targetValue = targetContentColor,
        animationSpec = tween(durationMillis = 300),
        label = "overviewContentColor",
    )

    val heroIcon = when {
        totalConnections == 0 -> Icons.Outlined.Extension
        errorCount > 0 -> Icons.Outlined.ErrorOutline
        onlineCount == 0 && connectingCount > 0 -> Icons.Outlined.Sync
        else -> Icons.Outlined.CheckCircle
    }
    val headline = when {
        totalConnections == 0 -> "尚未建立连接"
        errorCount > 0 -> "$errorCount 个连接状态异常"
        onlineCount == totalConnections -> "全部连接在线"
        onlineCount > 0 -> "$onlineCount / $totalConnections 个连接在线"
        else -> "正在建立连接"
    }
    val subtitle = buildString {
        append("$readyExtensionCount 个可用扩展")
        if (untrustedExtensionCount > 0) {
            append(" · $untrustedExtensionCount 个待授权")
        }
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = containerColor,
        contentColor = contentColor,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(20.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                Surface(
                    modifier = Modifier.size(48.dp),
                    shape = CircleShape,
                    color = contentColor.copy(alpha = 0.14f),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            modifier = Modifier.size(24.dp),
                            imageVector = heroIcon,
                            contentDescription = null,
                            tint = contentColor,
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = headline,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = contentColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = contentColor.copy(alpha = 0.82f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            if (totalConnections > 0 || untrustedExtensionCount > 0) {
                Spacer(modifier = Modifier.height(14.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (activeCount > 0) {
                        OverviewMetricChip(
                            icon = Icons.Outlined.CheckCircle,
                            text = "运行中 $activeCount",
                            contentColor = contentColor,
                        )
                    }
                    if (standbyCount > 0) {
                        OverviewMetricChip(
                            icon = Icons.Outlined.Bedtime,
                            text = "休眠 $standbyCount",
                            contentColor = contentColor,
                        )
                    }
                    if (connectingCount > 0) {
                        OverviewMetricChip(
                            icon = Icons.Outlined.Sync,
                            text = "连接中 $connectingCount",
                            contentColor = contentColor,
                        )
                    }
                    if (errorCount > 0) {
                        OverviewMetricChip(
                            icon = Icons.Outlined.ErrorOutline,
                            text = "异常 $errorCount",
                            contentColor = contentColor,
                        )
                    }
                    if (untrustedExtensionCount > 0) {
                        OverviewMetricChip(
                            icon = Icons.Outlined.GppMaybe,
                            text = "待授权 $untrustedExtensionCount",
                            contentColor = contentColor,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun OverviewMetricChip(
    icon: ImageVector,
    text: String,
    contentColor: Color,
) {
    Surface(
        shape = CircleShape,
        color = contentColor.copy(alpha = 0.12f),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                modifier = Modifier.size(14.dp),
                imageVector = icon,
                contentDescription = null,
                tint = contentColor,
            )
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium,
                color = contentColor,
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ExpressiveSectionHeader(
    title: String,
    badgeText: String? = null,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 8.dp, end = 8.dp, top = 22.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.primary,
        )
        if (!badgeText.isNullOrBlank()) {
            Text(
                text = badgeText,
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ConnectionListItem(
    modifier: Modifier = Modifier,
    connection: Connection,
    extensionIcon: ImageBitmap?,
    status: ConnectionDisplayStatus,
    shape: Shape,
    onOpenConfig: () -> Unit,
    onRestart: () -> Unit,
    onRequestDelete: () -> Unit,
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val (statusContainerColor, statusContentColor) = statusToneColors(status.tone)
    val animatedStatusContainer by animateColorAsState(
        targetValue = statusContainerColor,
        animationSpec = tween(250),
        label = "connStatusBg",
    )
    val animatedStatusContent by animateColorAsState(
        targetValue = statusContentColor,
        animationSpec = tween(250),
        label = "connStatusFg",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .combinedClickable(
                onClick = onOpenConfig,
                onLongClick = { menuExpanded = true },
            ),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 8.dp, top = 14.dp, bottom = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExtensionIconTile(
                icon = extensionIcon,
                contentDescription = connection.name,
                containerColor = animatedStatusContainer,
                contentColor = animatedStatusContent,
                fallbackIcon = Icons.Outlined.Extension,
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        modifier = Modifier.weight(1f, fill = false),
                        text = connection.alias,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            text = connection.name,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                val statusText = if (!status.detail.isNullOrBlank()) {
                    "${status.label} · ${status.detail}"
                } else {
                    status.label
                }
                Text(
                    text = statusText,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (status.tone == ConnectionStatusTone.ERROR) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(4.dp))

            Box {
                IconButton(onClick = { menuExpanded = true }) {
                    Icon(
                        imageVector = Icons.Outlined.MoreVert,
                        contentDescription = "更多操作",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                RoundedCornerDropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false },
                    roundedCorner = 16.dp,
                ) {
                    DropdownMenuItem(
                        text = { Text("配置连接") },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Tune,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onOpenConfig()
                        },
                    )
                    if (connection is Connection.ConnectionSuccess || connection is Connection.ConnectionFail) {
                        DropdownMenuItem(
                            text = { Text("重新启动") },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Outlined.RestartAlt,
                                    contentDescription = null,
                                )
                            },
                            onClick = {
                                menuExpanded = false
                                onRestart()
                            },
                        )
                    }
                    HorizontalDivider(
                        modifier = Modifier.padding(vertical = 4.dp),
                        color = MaterialTheme.colorScheme.outlineVariant,
                    )
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = "删除连接",
                                color = MaterialTheme.colorScheme.error,
                            )
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Delete,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                            )
                        },
                        onClick = {
                            menuExpanded = false
                            onRequestDelete()
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun ExtensionListItem(
    modifier: Modifier = Modifier,
    model: Extension,
    shape: Shape,
    onClick: () -> Unit,
) {
    val isEnabled = model is Extension.Success || model is Extension.Untrusted
    val (badgeLabel, badgeContainerColor, badgeContentColor) = when (model) {
        is Extension.Success.BuiltIn -> Triple(
            "内置",
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        is Extension.Success.External -> Triple(
            if (model.version.isNotBlank()) "v${model.version}" else "外部扩展",
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        is Extension.Untrusted -> if (model.signatureMismatch) {
            Triple(
                "签名变更",
                MaterialTheme.colorScheme.errorContainer,
                MaterialTheme.colorScheme.onErrorContainer,
            )
        } else {
            Triple(
                "待授权",
                MaterialTheme.colorScheme.tertiaryContainer,
                MaterialTheme.colorScheme.onTertiaryContainer,
            )
        }
        is Extension.Error -> Triple(
            "加载失败",
            MaterialTheme.colorScheme.errorContainer,
            MaterialTheme.colorScheme.onErrorContainer,
        )
    }

    val description = when (model) {
        is Extension.Success.BuiltIn -> model.des?.takeIf { it.isNotBlank() } ?: "内置消息协议扩展"
        is Extension.Success.External -> model.des?.takeIf { it.isNotBlank() } ?: model.pkg
        is Extension.Untrusted -> if (model.signatureMismatch) {
            "签名指纹已变化，点击核验并重新授权"
        } else {
            model.des?.takeIf { it.isNotBlank() } ?: "${model.pkg} · 点击授权后可用"
        }
        is Extension.Error -> model.errMsg.ifBlank { "扩展加载时发生未知错误" }
    }

    val actionIcon = when (model) {
        is Extension.Success -> Icons.Outlined.Add
        is Extension.Untrusted -> if (model.signatureMismatch) Icons.Outlined.GppMaybe else Icons.Outlined.VerifiedUser
        is Extension.Error -> Icons.Outlined.ErrorOutline
    }

    val (actionBg, actionFg) = when (model) {
        is Extension.Success -> MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
        is Extension.Untrusted -> if (model.signatureMismatch) {
            MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
        }
        is Extension.Error -> MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
    }

    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick,
        enabled = isEnabled,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExtensionIconTile(
                icon = model.icon,
                contentDescription = model.name,
                containerColor = badgeContainerColor,
                contentColor = badgeContentColor,
                fallbackIcon = when (model) {
                    is Extension.Error -> Icons.Outlined.ErrorOutline
                    is Extension.Untrusted -> Icons.Outlined.GppMaybe
                    else -> Icons.Outlined.Extension
                },
            )

            Spacer(modifier = Modifier.width(14.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        modifier = Modifier.weight(1f, fill = false),
                        text = model.name,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Medium,
                        color = if (model is Extension.Error) {
                            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.72f)
                        } else {
                            MaterialTheme.colorScheme.onSurface
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = badgeContainerColor,
                    ) {
                        Text(
                            modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                            text = badgeLabel,
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = badgeContentColor,
                            maxLines = 1,
                        )
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (model is Extension.Error) {
                        MaterialTheme.colorScheme.error
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    },
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Surface(
                modifier = Modifier.size(36.dp),
                shape = CircleShape,
                color = actionBg,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        modifier = Modifier.size(20.dp),
                        imageVector = actionIcon,
                        contentDescription = when (model) {
                            is Extension.Success -> "新建连接"
                            is Extension.Untrusted -> "授权扩展"
                            is Extension.Error -> "扩展错误"
                        },
                        tint = actionFg,
                    )
                }
            }
        }
    }
}

@Composable
private fun EmptyConnectionsCard() {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Surface(
                modifier = Modifier.size(44.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        modifier = Modifier.size(22.dp),
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    )
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "暂无已建立的连接",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Medium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = "从下方选择一个可用扩展来添加账号连接",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
    }
}

@Composable
private fun EmptyExtensionsCard(
    onRefresh: () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHighest,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        modifier = Modifier.size(24.dp),
                        imageVector = Icons.Outlined.Extension,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = "未发现可用扩展",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "安装扩展应用后点击重新扫描即可发现",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(14.dp))
            FilledTonalButton(onClick = onRefresh) {
                Icon(
                    modifier = Modifier.size(18.dp),
                    imageVector = Icons.Outlined.Refresh,
                    contentDescription = null,
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text("重新扫描")
            }
        }
    }
}

@Composable
private fun TrustExtensionDialog(
    untrusted: Extension.Untrusted,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    val isMismatch = untrusted.signatureMismatch
    ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = if (isMismatch) Icons.Outlined.GppMaybe else Icons.Outlined.VerifiedUser,
                contentDescription = null,
            )
        },
        iconContentColor = if (isMismatch) {
            MaterialTheme.colorScheme.error
        } else {
            MaterialTheme.colorScheme.primary
        },
        title = {
            Text(text = if (isMismatch) "扩展签名已变更" else "授权外部扩展")
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = if (isMismatch) {
                        "检测到扩展 ${untrusted.name}（${untrusted.pkg}）的签名指纹与之前不一致，请确认来源可信后再重新授权。"
                    } else {
                        "是否信任扩展 ${untrusted.name}（${untrusted.pkg}）？授权后 Parabox 将通过独立进程 Binder IPC 与该扩展通信。"
                    },
                    style = MaterialTheme.typography.bodyMedium,
                )
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(14.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                ) {
                    Column(
                        modifier = Modifier.padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = "SHA-256 签名指纹",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = SignatureVerifier.formatFingerprint(untrusted.signatureSha256),
                            style = MaterialTheme.typography.bodySmall,
                            fontFamily = FontFamily.Monospace,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = if (isMismatch) {
                    ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError,
                    )
                } else {
                    ButtonDefaults.buttonColors()
                },
            ) {
                Text(if (isMismatch) "仍要信任" else "信任并启用")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun DeleteConnectionDialog(
    connection: Connection,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit,
) {
    ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Delete,
                contentDescription = null,
            )
        },
        iconContentColor = MaterialTheme.colorScheme.error,
        title = {
            Text(text = "删除连接")
        },
        text = {
            Text(
                text = "确定要删除「${connection.alias}」（${connection.name}）吗？此操作将断开会话并移除该连接的本地配置。",
                style = MaterialTheme.typography.bodyMedium,
            )
        },
        confirmButton = {
            Button(
                onClick = onConfirm,
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.error,
                    contentColor = MaterialTheme.colorScheme.onError,
                ),
            ) {
                Text("删除")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("取消")
            }
        },
    )
}

@Composable
private fun ExtensionIconTile(
    icon: ImageBitmap?,
    contentDescription: String,
    containerColor: Color,
    contentColor: Color,
    fallbackIcon: ImageVector,
) {
    Surface(
        modifier = Modifier.size(44.dp),
        shape = RoundedCornerShape(14.dp),
        color = containerColor,
    ) {
        if (icon != null) {
            Image(
                modifier = Modifier.fillMaxSize(),
                bitmap = icon,
                contentDescription = contentDescription,
                contentScale = ContentScale.Crop,
            )
        } else {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    modifier = Modifier.size(22.dp),
                    imageVector = fallbackIcon,
                    contentDescription = contentDescription,
                    tint = contentColor,
                )
            }
        }
    }
}

@Composable
private fun statusToneColors(tone: ConnectionStatusTone): Pair<Color, Color> = when (tone) {
    ConnectionStatusTone.ACTIVE ->
        MaterialTheme.colorScheme.primaryContainer to MaterialTheme.colorScheme.onPrimaryContainer
    ConnectionStatusTone.STANDBY ->
        MaterialTheme.colorScheme.tertiaryContainer to MaterialTheme.colorScheme.onTertiaryContainer
    ConnectionStatusTone.CONNECTING ->
        MaterialTheme.colorScheme.secondaryContainer to MaterialTheme.colorScheme.onSecondaryContainer
    ConnectionStatusTone.ERROR ->
        MaterialTheme.colorScheme.errorContainer to MaterialTheme.colorScheme.onErrorContainer
}
