package com.ojhdtapp.parabox.ui.setting.detail

import android.util.Log
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.DeleteSweep
import androidx.compose.material.icons.outlined.FileOpen
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.MainActivity
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.LocalCacheUtil
import com.ojhdtapp.parabox.core.util.toSizeString
import com.ojhdtapp.parabox.data.local.DatabaseBackup
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun StorageSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onOpenChatHistoryManagement: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    SettingDetailScaffold(
        modifier = modifier,
        title = stringResource(R.string.setting_category_storage),
        layoutType = layoutType,
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Content(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding(),
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            state = state,
            mainSharedState = mainSharedState,
            layoutType = layoutType,
            onOpenChatHistoryManagement = onOpenChatHistoryManagement,
            onEvent = onEvent,
            onMainSharedEvent = onMainSharedEvent,
        )
    }
}

@Composable
private fun Content(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onOpenChatHistoryManagement: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val cacheUtil = LocalCacheUtil.current
    val appDatabase = (context as? MainActivity)?.appDatabase
    var databaseOperationRunning by remember { mutableStateOf(false) }
    val backupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/octet-stream")
    ) { uri ->
        if (uri != null && appDatabase != null && !databaseOperationRunning) {
            databaseOperationRunning = true
            coroutineScope.launch {
                try {
                    DatabaseBackup.export(context, appDatabase, uri)
                    Toast.makeText(context, R.string.backup_text, Toast.LENGTH_SHORT).show()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.e("DatabaseBackup", "Database export failed", error)
                    Toast.makeText(context, R.string.backup_failed, Toast.LENGTH_LONG).show()
                } finally {
                    databaseOperationRunning = false
                }
            }
        }
    }
    val restoreLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null && !databaseOperationRunning) {
            databaseOperationRunning = true
            coroutineScope.launch {
                try {
                    DatabaseBackup.stageRestore(context, uri)
                    Toast.makeText(context, R.string.restore_success, Toast.LENGTH_LONG).show()
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Log.e("DatabaseBackup", "Database import failed", error)
                    Toast.makeText(context, R.string.restore_failed, Toast.LENGTH_LONG).show()
                } finally {
                    databaseOperationRunning = false
                }
            }
        }
    }
    val cacheSize by cacheUtil.cacheSizeStateFlow.collectAsState()
    var cleaningCache by remember {
        mutableStateOf(false)
    }
    var dbSizeBytes by remember { mutableStateOf<Long?>(null) }
    var totalMessageCount by remember { mutableStateOf<Int?>(null) }
    LaunchedEffect(Unit) {
        cacheUtil.getCacheSize()
        if (appDatabase != null) {
            kotlinx.coroutines.withContext(Dispatchers.IO) {
                val mainFile = context.getDatabasePath(DatabaseBackup.DATABASE_NAME)
                val walFile = java.io.File("${mainFile.path}-wal")
                val shmFile = java.io.File("${mainFile.path}-shm")
                val size = (if (mainFile.exists()) mainFile.length() else 0L) +
                    (if (walFile.exists()) walFile.length() else 0L) +
                    (if (shmFile.exists()) shmFile.length() else 0L)
                val count = runCatching { appDatabase.messageDao.getTotalMessageCount() }.getOrNull()
                dbSizeBytes = size
                totalMessageCount = count
            }
        }
    }
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        item {
            SettingHeader(
                text = stringResource(id = R.string.backup_and_restore),
                isFirst = true,
            )
        }
        item {
            SettingItem(
                title = stringResource(R.string.backup_title),
                disabled = databaseOperationRunning || appDatabase == null,
                subTitle = stringResource(R.string.backup_subtitle),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.FileOpen,
                        contentDescription = "backup",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
            ) {
                backupLauncher.launch("Parabox-backup-${java.time.LocalDate.now()}.sqlite3")
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.restore_title),
                disabled = databaseOperationRunning,
                subTitle = stringResource(R.string.restore_subtitle),
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Restore,
                        contentDescription = "restore",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.BOTTOM,
            ) {
                restoreLauncher.launch(arrayOf("*/*"))
            }
        }
        item {
            SettingHeader(
                text = stringResource(R.string.space_management),
            )
        }
        item {
            val historySubtitle = if (dbSizeBytes != null && totalMessageCount != null) {
                stringResource(
                    R.string.chat_history_management_entry_subtitle_stats,
                    dbSizeBytes!!.toSizeString(),
                    totalMessageCount!!,
                )
            } else {
                stringResource(R.string.chat_history_management_entry_subtitle)
            }
            SettingItem(
                title = stringResource(R.string.chat_history_management_title),
                subTitle = historySubtitle,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.Forum,
                        contentDescription = "chat history management",
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                trailingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.ChevronRight,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
            ) {
                onOpenChatHistoryManagement()
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.clean_cache_title),
                subTitle = stringResource(id = R.string.clean_cache_subtitle, cacheSize.toSizeString()),
                disabled = cleaningCache,
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Outlined.DeleteSweep,
                        contentDescription = "clean cache",
                        tint = if (cleaningCache) MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f) else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                },
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.BOTTOM,
            ) {
                if (!cleaningCache) {
                    coroutineScope.launch(Dispatchers.IO) {
                        cleaningCache = true
                        cacheUtil.clearCache()
                        delay(1500)
                        cleaningCache = false
                        cacheUtil.getCacheSize()
                    }
                }
            }
        }
    }
}
