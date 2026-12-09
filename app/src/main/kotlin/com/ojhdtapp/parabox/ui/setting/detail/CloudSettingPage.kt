package com.ojhdtapp.parabox.ui.setting.detail

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import coil.compose.AsyncImage
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.domain.cloud.CloudProviderType
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.OneDriveAccountState
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import kotlinx.coroutines.flow.collectLatest

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CloudSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onOpenCloudDetail: (CloudProviderType) -> Unit = {},
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
    cloudViewModel: CloudSettingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val googleDriveState by cloudViewModel.googleDriveState.collectAsState()
    val oneDriveState by cloudViewModel.oneDriveState.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        cloudViewModel.snackbarMessage.collectLatest { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val parsed = com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager.parseSignInIntentResult(result.data)
        parsed.onSuccess { account ->
            cloudViewModel.onGoogleSignInResult(account)
        }.onFailure { err ->
            val msg = if (result.resultCode == Activity.RESULT_CANCELED && result.data == null) {
                context.getString(R.string.setting_cloud_gdrive_sign_in_cancelled)
            } else {
                com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager.formatSignInError(err)
            }
            cloudViewModel.onGoogleSignInResult(null, msg)
        }
    }

    val onGoogleSignIn: () -> Unit = {
        val activityContext = context.findActivity() ?: context
        val intent = cloudViewModel.buildGoogleSignInClient(activityContext).signInIntent
        googleSignInLauncher.launch(intent)
    }

    val onOneDriveSignIn: () -> Unit = {
        context.findActivity()?.let { activity ->
            cloudViewModel.signInOneDrive(activity)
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
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                            color = MaterialTheme.colorScheme.onSurface,
                            text = stringResource(R.string.cloud_service),
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    CloudSettingContent(
                        modifier = Modifier.weight(1f),
                        googleDriveState = googleDriveState,
                        oneDriveState = oneDriveState,
                        onGoogleSignIn = onGoogleSignIn,
                        onGoogleRefresh = cloudViewModel::refreshGoogleDrive,
                        onGoogleSignOut = { cloudViewModel.signOutGoogleDrive(context) },
                        onOneDriveSignIn = onOneDriveSignIn,
                        onOneDriveRefresh = cloudViewModel::refreshOneDrive,
                        onOneDriveSignOut = cloudViewModel::signOutOneDrive,
                        onOpenCloudDetail = onOpenCloudDetail,
                    )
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
                            modifier = Modifier.padding(start = 8.dp),
                            text = stringResource(R.string.cloud_service),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "back")
                        }
                    },
                )
            },
        ) { innerPadding ->
            CloudSettingContent(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
                googleDriveState = googleDriveState,
                oneDriveState = oneDriveState,
                onGoogleSignIn = onGoogleSignIn,
                onGoogleRefresh = cloudViewModel::refreshGoogleDrive,
                onGoogleSignOut = { cloudViewModel.signOutGoogleDrive(context) },
                onOneDriveSignIn = onOneDriveSignIn,
                onOneDriveRefresh = cloudViewModel::refreshOneDrive,
                onOneDriveSignOut = cloudViewModel::signOutOneDrive,
                onOpenCloudDetail = onOpenCloudDetail,
            )
        }
    }
}

@Composable
private fun CloudSettingContent(
    modifier: Modifier = Modifier,
    googleDriveState: GoogleDriveAccountState,
    oneDriveState: OneDriveAccountState,
    onGoogleSignIn: () -> Unit,
    onGoogleRefresh: () -> Unit,
    onGoogleSignOut: () -> Unit,
    onOneDriveSignIn: () -> Unit,
    onOneDriveRefresh: () -> Unit,
    onOneDriveSignOut: () -> Unit,
    onOpenCloudDetail: (CloudProviderType) -> Unit,
) {
    val hasConnected = googleDriveState.isSignedIn || oneDriveState.isSignedIn
    val hasDisconnected = !googleDriveState.isSignedIn || !oneDriveState.isSignedIn

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (hasConnected) {
            item(key = "header_connected") {
                SettingHeader(text = stringResource(R.string.setting_cloud_connected_header))
            }
            val connectedProviders = buildList {
                if (googleDriveState.isSignedIn) add("gdrive")
                if (oneDriveState.isSignedIn) add("onedrive")
            }
            connectedProviders.forEachIndexed { idx, provider ->
                val topRadius = if (idx == 0) 24.dp else 3.dp
                val bottomRadius = if (idx == connectedProviders.lastIndex) 24.dp else 3.dp
                val shape = RoundedCornerShape(
                    topStart = topRadius,
                    topEnd = topRadius,
                    bottomStart = bottomRadius,
                    bottomEnd = bottomRadius,
                )
                if (provider == "gdrive") {
                    item(key = "connected_gdrive") {
                        ConnectedCloudProviderCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            shape = shape,
                            serviceName = "Google Drive",
                            accountName = googleDriveState.displayName,
                            accountEmail = googleDriveState.email,
                            avatarUrl = googleDriveState.avatarUrl,
                            totalSpace = googleDriveState.totalSpace,
                            usedSpace = googleDriveState.usedSpace,
                            remainingSpace = googleDriveState.remainingSpace,
                            appUsedSpace = googleDriveState.appUsedSpace,
                            isRefreshing = googleDriveState.isRefreshing,
                            errorMessage = googleDriveState.errorMessage,
                            onRefresh = onGoogleRefresh,
                            onSignOut = onGoogleSignOut,
                            onClick = { onOpenCloudDetail(CloudProviderType.GOOGLE_DRIVE) },
                        )
                    }
                } else {
                    item(key = "connected_onedrive") {
                        ConnectedCloudProviderCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            shape = shape,
                            serviceName = "Microsoft OneDrive",
                            accountName = oneDriveState.displayName,
                            accountEmail = oneDriveState.email,
                            avatarUrl = null,
                            totalSpace = oneDriveState.totalSpace,
                            usedSpace = oneDriveState.usedSpace,
                            remainingSpace = oneDriveState.remainingSpace,
                            appUsedSpace = oneDriveState.appUsedSpace,
                            isRefreshing = oneDriveState.isRefreshing,
                            errorMessage = oneDriveState.errorMessage,
                            onRefresh = onOneDriveRefresh,
                            onSignOut = onOneDriveSignOut,
                            onClick = { onOpenCloudDetail(CloudProviderType.ONEDRIVE) },
                        )
                    }
                }
            }
        }

        if (hasDisconnected) {
            item(key = "header_available") {
                SettingHeader(text = stringResource(R.string.setting_cloud_available_header))
            }
            val availableProviders = buildList {
                if (!googleDriveState.isSignedIn) add("gdrive")
                if (!oneDriveState.isSignedIn) add("onedrive")
            }
            availableProviders.forEachIndexed { idx, provider ->
                val topRadius = if (idx == 0) 24.dp else 3.dp
                val bottomRadius = if (idx == availableProviders.lastIndex) 24.dp else 3.dp
                val shape = RoundedCornerShape(
                    topStart = topRadius,
                    topEnd = topRadius,
                    bottomStart = bottomRadius,
                    bottomEnd = bottomRadius,
                )
                if (provider == "gdrive") {
                    item(key = "available_gdrive") {
                        DisconnectedCloudProviderCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            shape = shape,
                            title = "Google Drive",
                            description = stringResource(R.string.setting_cloud_gdrive_description),
                            onSignIn = onGoogleSignIn,
                        )
                    }
                } else {
                    item(key = "available_onedrive") {
                        DisconnectedCloudProviderCard(
                            modifier = Modifier.padding(horizontal = 16.dp),
                            shape = shape,
                            title = "Microsoft OneDrive",
                            description = stringResource(R.string.setting_cloud_onedrive_description),
                            onSignIn = onOneDriveSignIn,
                        )
                    }
                }
            }
        }

        item(key = "bottom_spacer") {
            Spacer(modifier = Modifier.navigationBarsPadding())
        }
    }
}

@Composable
private fun DisconnectedCloudProviderCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape,
    title: String,
    description: String,
    onSignIn: () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Icons.Outlined.Cloud,
                    contentDescription = title,
                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.size(24.dp),
                )
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            FilledTonalButton(onClick = onSignIn) {
                Text(stringResource(R.string.setting_cloud_sign_in))
            }
        }
    }
}

@Composable
private fun ConnectedCloudProviderCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape,
    serviceName: String,
    accountName: String?,
    accountEmail: String?,
    avatarUrl: String?,
    totalSpace: Long,
    usedSpace: Long,
    remainingSpace: Long,
    appUsedSpace: Long,
    isRefreshing: Boolean,
    errorMessage: String?,
    onRefresh: () -> Unit,
    onSignOut: () -> Unit,
    onClick: () -> Unit = {},
) {
    val usedFraction = if (totalSpace > 0L) {
        (usedSpace.toFloat() / totalSpace.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainer,
        onClick = onClick,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = serviceName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = serviceName,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = serviceName,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val identity = listOfNotNull(
                        accountName?.takeIf { it.isNotBlank() && it != serviceName },
                        accountEmail?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (identity.isNotBlank()) {
                        Text(
                            text = identity,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isRefreshing) {
                    CircularProgressIndicator(
                        modifier = Modifier
                            .padding(8.dp)
                            .size(18.dp),
                        strokeWidth = 2.dp,
                    )
                } else {
                    IconButton(onClick = onRefresh) {
                        Icon(imageVector = Icons.Outlined.Refresh, contentDescription = stringResource(R.string.refresh))
                    }
                }
                IconButton(onClick = onSignOut) {
                    Icon(imageVector = Icons.AutoMirrored.Outlined.Logout, contentDescription = stringResource(R.string.sign_out_cloud_service))
                }
                Icon(
                    imageVector = Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                    contentDescription = stringResource(R.string.setting_cloud_view_files),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(20.dp),
                )
            }

            LinearProgressIndicator(
                progress = { usedFraction },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp)),
                strokeCap = StrokeCap.Round,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (totalSpace > 0L) {
                        stringResource(
                            R.string.setting_cloud_space_remaining_total,
                            FileUtil.formatFileSize(remainingSpace),
                            FileUtil.formatFileSize(totalSpace),
                        )
                    } else {
                        stringResource(
                            R.string.setting_cloud_space_used,
                            FileUtil.formatFileSize(usedSpace),
                        )
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (appUsedSpace > 0L) {
                    Text(
                        text = stringResource(
                            R.string.setting_cloud_space_app_used,
                            FileUtil.formatFileSize(appUsedSpace),
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
