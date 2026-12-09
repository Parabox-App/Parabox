package com.ojhdtapp.parabox.ui.cloud

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudOff
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.toFormattedTime
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.CloudFileCategory
import com.ojhdtapp.parabox.domain.cloud.CloudFileItem
import com.ojhdtapp.parabox.domain.cloud.CloudFileSortOrder
import com.ojhdtapp.parabox.domain.cloud.CloudProviderType
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudServiceDetailPage(
    modifier: Modifier = Modifier,
    provider: CloudProviderType,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    viewModel: CloudServiceDetailViewModel = hiltViewModel(),
) {
    val uiState by viewModel.uiState.collectAsState()
    val googleDriveState by viewModel.googleDriveState.collectAsState()
    val oneDriveState by viewModel.oneDriveState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }
    var pendingDeleteItem by remember { mutableStateOf<CloudFileItem?>(null) }

    LaunchedEffect(provider) {
        viewModel.bindProvider(provider)
    }

    LaunchedEffect(Unit) {
        viewModel.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val accountName: String?
    val accountEmail: String?
    val avatarUrl: String?
    val totalSpace: Long
    val usedSpace: Long
    val remainingSpace: Long
    val appUsedSpace: Long
    val isRefreshingQuota: Boolean
    when (provider) {
        CloudProviderType.GOOGLE_DRIVE -> {
            accountName = googleDriveState.displayName
            accountEmail = googleDriveState.email
            avatarUrl = googleDriveState.avatarUrl
            totalSpace = googleDriveState.totalSpace
            usedSpace = googleDriveState.usedSpace
            remainingSpace = googleDriveState.remainingSpace
            appUsedSpace = googleDriveState.appUsedSpace
            isRefreshingQuota = googleDriveState.isRefreshing
        }
        CloudProviderType.ONEDRIVE -> {
            accountName = oneDriveState.displayName
            accountEmail = oneDriveState.email
            avatarUrl = null
            totalSpace = oneDriveState.totalSpace
            usedSpace = oneDriveState.usedSpace
            remainingSpace = oneDriveState.remainingSpace
            appUsedSpace = oneDriveState.appUsedSpace
            isRefreshingQuota = oneDriveState.isRefreshing
        }
    }

    pendingDeleteItem?.let { item ->
        ParaboxAlertDialog(
            onDismissRequest = { pendingDeleteItem = null },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error,
                )
            },
            title = { Text(text = stringResource(R.string.file_cloud_delete_title)) },
            text = {
                Text(
                    text = stringResource(R.string.file_cloud_delete_confirm_message, provider.displayName, item.name),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            },
            confirmButton = {
                FilledTonalButton(
                    onClick = {
                        pendingDeleteItem = null
                        viewModel.deleteFile(item)
                    },
                    colors = ButtonDefaults.filledTonalButtonColors(
                        containerColor = MaterialTheme.colorScheme.errorContainer,
                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                    ),
                ) {
                    Text(text = stringResource(R.string.file_action_delete))
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingDeleteItem = null }) {
                    Text(text = stringResource(R.string.file_action_cancel))
                }
            },
        )
    }

    val contentBody: @Composable (Modifier) -> Unit = { contentModifier ->
        PullToRefreshBox(
            isRefreshing = uiState.isRefreshing,
            onRefresh = { viewModel.refreshFiles(isPullToRefresh = true) },
            modifier = contentModifier,
        ) {
            CloudServiceDetailBody(
                provider = provider,
                uiState = uiState,
                accountName = accountName,
                accountEmail = accountEmail,
                avatarUrl = avatarUrl,
                totalSpace = totalSpace,
                usedSpace = usedSpace,
                remainingSpace = remainingSpace,
                appUsedSpace = appUsedSpace,
                isRefreshingQuota = isRefreshingQuota,
                onSearchQueryChange = viewModel::updateSearchQuery,
                onSelectCategory = viewModel::selectCategory,
                onToggleSortOrder = viewModel::toggleSortOrder,
                onRetry = { viewModel.refreshFiles(isPullToRefresh = false) },
                onDownloadOrOpen = viewModel::downloadOrOpenFile,
                onRequestDelete = { pendingDeleteItem = it },
            )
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
            Scaffold(
                containerColor = MaterialTheme.colorScheme.surface,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 20.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.file_cd_back),
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = provider.displayName,
                            style = MaterialTheme.typography.headlineSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        IconButton(
                            onClick = { viewModel.refreshFiles(isPullToRefresh = true) },
                            enabled = !uiState.isLoading && !uiState.isRefreshing,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.file_cd_refresh),
                            )
                        }
                    }
                    contentBody(Modifier.weight(1f).fillMaxWidth())
                }
            }
        }
    } else {
        Scaffold(
            modifier = modifier,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            modifier = Modifier.padding(start = 4.dp),
                            text = provider.displayName,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = stringResource(R.string.file_cd_back),
                            )
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = { viewModel.refreshFiles(isPullToRefresh = true) },
                            enabled = !uiState.isLoading && !uiState.isRefreshing,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.file_cd_refresh),
                            )
                        }
                    },
                )
            },
        ) { innerPadding ->
            contentBody(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            )
        }
    }
}

@Composable
private fun CloudServiceDetailBody(
    provider: CloudProviderType,
    uiState: CloudServiceDetailUiState,
    accountName: String?,
    accountEmail: String?,
    avatarUrl: String?,
    totalSpace: Long,
    usedSpace: Long,
    remainingSpace: Long,
    appUsedSpace: Long,
    isRefreshingQuota: Boolean,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (CloudFileCategory) -> Unit,
    onToggleSortOrder: () -> Unit,
    onRetry: () -> Unit,
    onDownloadOrOpen: (CloudFileItem) -> Unit,
    onRequestDelete: (CloudFileItem) -> Unit,
) {
    val visibleFiles = uiState.visibleFiles
    val totalUploadedSize = remember(uiState.files) { uiState.files.sumOf { it.sizeBytes } }
    val effectiveAppUsed = if (appUsedSpace > 0L) appUsedSpace else totalUploadedSize

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        // 1. Account & Storage Hero Card (M3 Expressive 24.dp)
        item(key = "cloud_summary_card") {
            CloudAccountSummaryCard(
                provider = provider,
                accountName = accountName,
                accountEmail = accountEmail,
                avatarUrl = avatarUrl,
                totalSpace = totalSpace,
                usedSpace = usedSpace,
                remainingSpace = remainingSpace,
                appUsedSpace = effectiveAppUsed,
                fileCount = uiState.files.size,
                isRefreshing = isRefreshingQuota,
            )
            Spacer(modifier = Modifier.height(14.dp))
        }

        // 2. Search & Category Filter Bar
        item(key = "cloud_filter_bar") {
            CloudFilterHeader(
                searchQuery = uiState.searchQuery,
                selectedCategory = uiState.selectedCategory,
                sortOrder = uiState.sortOrder,
                onSearchQueryChange = onSearchQueryChange,
                onSelectCategory = onSelectCategory,
                onToggleSortOrder = onToggleSortOrder,
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        // 3. Content states
        when {
            uiState.isLoading && uiState.files.isEmpty() -> {
                item(key = "cloud_loading") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            CircularProgressIndicator(strokeWidth = 3.dp)
                            Text(
                                text = stringResource(R.string.file_cloud_loading),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            uiState.errorMessage != null && uiState.files.isEmpty() -> {
                item(key = "cloud_error") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.55f),
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CloudOff,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(32.dp),
                            )
                            Text(
                                text = uiState.errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                            )
                            FilledTonalButton(onClick = onRetry) {
                                Text(text = stringResource(R.string.file_action_retry))
                            }
                        }
                    }
                }
            }

            visibleFiles.isEmpty() -> {
                item(key = "cloud_empty") {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(24.dp),
                        color = MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 40.dp, horizontal = 24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(56.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.CloudDone,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                    modifier = Modifier.size(28.dp),
                                )
                            }
                            Text(
                                text = if (uiState.files.isEmpty()) {
                                    stringResource(R.string.file_cloud_empty_title)
                                } else {
                                    stringResource(R.string.file_cloud_search_empty_title)
                                },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = if (uiState.files.isEmpty()) {
                                    stringResource(R.string.file_cloud_empty_subtitle, provider.displayName)
                                } else {
                                    stringResource(R.string.file_cloud_search_empty_subtitle)
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }
            }

            else -> {
                itemsIndexed(
                    items = visibleFiles,
                    key = { _, item -> item.id },
                ) { index, item ->
                    val topRadius = if (index == 0) 24.dp else 3.dp
                    val bottomRadius = if (index == visibleFiles.lastIndex) 24.dp else 3.dp
                    val shape = RoundedCornerShape(
                        topStart = topRadius,
                        topEnd = topRadius,
                        bottomStart = bottomRadius,
                        bottomEnd = bottomRadius,
                    )
                    CloudFileRowCard(
                        item = item,
                        shape = shape,
                        downloadTask = uiState.downloadTaskFor(item),
                        isDeleting = uiState.deletingFileIds.contains(item.id),
                        onDownloadOrOpen = { onDownloadOrOpen(item) },
                        onDelete = { onRequestDelete(item) },
                    )
                }
            }
        }

        item(key = "bottom_nav_spacer") {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun CloudAccountSummaryCard(
    provider: CloudProviderType,
    accountName: String?,
    accountEmail: String?,
    avatarUrl: String?,
    totalSpace: Long,
    usedSpace: Long,
    remainingSpace: Long,
    appUsedSpace: Long,
    fileCount: Int,
    isRefreshing: Boolean,
) {
    val usedFraction = if (totalSpace > 0L) {
        (usedSpace.toFloat() / totalSpace.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = accountName ?: provider.displayName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = provider.displayName,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = accountName?.ifBlank { null } ?: provider.displayName,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (!accountEmail.isNullOrBlank()) {
                        Text(
                            text = accountEmail,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                Surface(
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.secondaryContainer,
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        if (isRefreshing) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(12.dp),
                                strokeWidth = 1.8.dp,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                            )
                        }
                        Text(
                            text = stringResource(R.string.file_cloud_connected),
                            style = MaterialTheme.typography.labelSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                        )
                    }
                }
            }

            if (totalSpace > 0L) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    LinearProgressIndicator(
                        progress = { usedFraction },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .clip(CircleShape),
                        strokeCap = StrokeCap.Round,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = stringResource(
                                R.string.file_cloud_storage_used_of_total,
                                FileUtil.formatFileSize(usedSpace),
                                FileUtil.formatFileSize(totalSpace),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Text(
                            text = stringResource(
                                R.string.file_cloud_storage_remaining,
                                FileUtil.formatFileSize(remainingSpace),
                            ),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ExpressiveStatChip(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.file_cloud_parabox_usage),
                    value = FileUtil.formatFileSize(appUsedSpace),
                )
                ExpressiveStatChip(
                    modifier = Modifier.weight(1f),
                    label = stringResource(R.string.file_cloud_uploaded_files),
                    value = stringResource(R.string.file_cloud_file_count, fileCount),
                )
            }
        }
    }
}

@Composable
private fun ExpressiveStatChip(
    modifier: Modifier = Modifier,
    label: String,
    value: String,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun CloudFilterHeader(
    searchQuery: String,
    selectedCategory: CloudFileCategory,
    sortOrder: CloudFileSortOrder,
    onSearchQueryChange: (String) -> Unit,
    onSelectCategory: (CloudFileCategory) -> Unit,
    onToggleSortOrder: () -> Unit,
) {
    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        OutlinedTextField(
            value = searchQuery,
            onValueChange = onSearchQueryChange,
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = CircleShape,
            placeholder = {
                Text(
                    text = stringResource(R.string.file_cloud_search_placeholder),
                    style = MaterialTheme.typography.bodyMedium,
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Outlined.Search,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier
                        .padding(start = 16.dp, end = 4.dp)
                        .size(20.dp),
                )
            },
            trailingIcon = {
                if (searchQuery.isNotEmpty()) {
                    IconButton(
                        onClick = { onSearchQueryChange("") },
                        modifier = Modifier.padding(end = 4.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Clear,
                            contentDescription = stringResource(R.string.file_cd_clear_search),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            },
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                focusedBorderColor = MaterialTheme.colorScheme.primary,
                unfocusedBorderColor = Color.Transparent,
            ),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                CloudFileCategory.entries.forEach { category ->
                    FilterChip(
                        selected = selectedCategory == category,
                        onClick = { onSelectCategory(category) },
                        label = { Text(text = stringResource(category.labelRes)) },
                        shape = CircleShape,
                    )
                }
            }
            Surface(
                onClick = onToggleSortOrder,
                shape = CircleShape,
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.Sort,
                        contentDescription = stringResource(R.string.file_cd_toggle_sort),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = stringResource(sortOrder.labelRes),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CloudFileRowCard(
    item: CloudFileItem,
    shape: RoundedCornerShape,
    downloadTask: TransferTaskEntity?,
    isDeleting: Boolean,
    onDownloadOrOpen: () -> Unit,
    onDelete: () -> Unit,
) {
    val context = LocalContext.current
    val status = downloadTask?.status
    val isDownloading = status == TransferStatus.RUNNING || status == TransferStatus.PENDING
    val isPaused = status == TransferStatus.PAUSED
    val isCompleted = status == TransferStatus.COMPLETED && !downloadTask?.localUri.isNullOrBlank()
    val progress = if (downloadTask != null && downloadTask.totalBytes > 0L) {
        (downloadTask.transferredBytes.toFloat() / downloadTask.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    val (iconVector, iconContainerColor, iconTint) = when (item.category) {
        CloudFileCategory.IMAGE -> Triple(
            Icons.Outlined.Image,
            MaterialTheme.colorScheme.primaryContainer,
            MaterialTheme.colorScheme.onPrimaryContainer,
        )
        CloudFileCategory.VIDEO -> Triple(
            Icons.Outlined.VideoFile,
            MaterialTheme.colorScheme.tertiaryContainer,
            MaterialTheme.colorScheme.onTertiaryContainer,
        )
        CloudFileCategory.AUDIO -> Triple(
            Icons.Outlined.AudioFile,
            MaterialTheme.colorScheme.secondaryContainer,
            MaterialTheme.colorScheme.onSecondaryContainer,
        )
        else -> Triple(
            Icons.AutoMirrored.Outlined.InsertDriveFile,
            MaterialTheme.colorScheme.surfaceContainerHighest,
            MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        onClick = { if (!isDeleting) onDownloadOrOpen() },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(iconContainerColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = iconVector,
                        contentDescription = stringResource(item.category.labelRes),
                        tint = iconTint,
                        modifier = Modifier.size(22.dp),
                    )
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = item.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        val timeText = if (item.modifiedTimeMillis > 0L) {
                            " · ${item.modifiedTimeMillis.toFormattedTime(context)}"
                        } else {
                            ""
                        }
                        Text(
                            text = "${FileUtil.formatFileSize(item.sizeBytes)}$timeText",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (isCompleted) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                            ) {
                                Text(
                                    text = stringResource(R.string.file_status_downloaded),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSecondaryContainer,
                                    modifier = Modifier.padding(horizontal = 7.dp, vertical = 1.dp),
                                )
                            }
                        }
                    }
                }

                FilledTonalIconButton(
                    onClick = onDownloadOrOpen,
                    enabled = !isDeleting,
                    modifier = Modifier.size(38.dp),
                    colors = IconButtonDefaults.filledTonalIconButtonColors(
                        containerColor = if (isCompleted) {
                            MaterialTheme.colorScheme.secondaryContainer
                        } else {
                            MaterialTheme.colorScheme.primaryContainer
                        },
                        contentColor = if (isCompleted) {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        } else {
                            MaterialTheme.colorScheme.onPrimaryContainer
                        },
                    ),
                ) {
                    Icon(
                        imageVector = when {
                            isDownloading -> Icons.Outlined.Pause
                            isPaused -> Icons.Outlined.PlayArrow
                            isCompleted -> Icons.Outlined.FileOpen
                            else -> Icons.Outlined.Download
                        },
                        contentDescription = when {
                            isDownloading -> stringResource(R.string.file_action_pause_download)
                            isPaused -> stringResource(R.string.file_action_resume_download)
                            isCompleted -> stringResource(R.string.file_action_open_file)
                            else -> stringResource(R.string.file_action_download_to_local)
                        },
                        modifier = Modifier.size(19.dp),
                    )
                }

                IconButton(
                    onClick = onDelete,
                    enabled = !isDeleting && !isDownloading,
                    modifier = Modifier.size(38.dp),
                ) {
                    if (isDeleting) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.error,
                        )
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = stringResource(R.string.file_cloud_delete_title),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(visible = isDownloading || isPaused) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (downloadTask != null && downloadTask.totalBytes > 0L) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            strokeCap = StrokeCap.Round,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                    } else {
                        LinearProgressIndicator(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(5.dp)
                                .clip(CircleShape),
                            strokeCap = StrokeCap.Round,
                            trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        )
                    }
                    val speedText = if (isDownloading && (downloadTask?.speedBytesPerSec ?: 0L) > 0L) {
                        " · ${FileUtil.formatFileSize(downloadTask?.speedBytesPerSec ?: 0L)}/s"
                    } else {
                        ""
                    }
                    val statusLabel = stringResource(
                        if (isPaused) R.string.file_status_paused else R.string.file_status_downloading
                    )
                    val transferred = FileUtil.formatFileSize(downloadTask?.transferredBytes ?: 0L)
                    val total = FileUtil.formatFileSize((downloadTask?.totalBytes ?: item.sizeBytes).coerceAtLeast(1L))
                    Text(
                        text = "$statusLabel $transferred / $total$speedText",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                    )
                }
            }
        }
    }
}
