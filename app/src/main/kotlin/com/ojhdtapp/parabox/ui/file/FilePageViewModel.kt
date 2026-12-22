package com.ojhdtapp.parabox.ui.file

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.AutomationActionType
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferMediaType
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import com.ojhdtapp.parabox.domain.repository.MessageRepository
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.parabox.domain.service.transfer.TransferManager
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.conflate
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.util.UUID
import javax.inject.Inject

@HiltViewModel
class FilePageViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val messageRepository: MessageRepository,
    private val extensionManager: ExtensionManager,
    private val transferManager: TransferManager,
    private val googleDriveManager: GoogleDriveManager,
    private val oneDriveManager: OneDriveManager,
) : ViewModel() {

    private val _localState = MutableStateFlow(FilePageState())

    val isSearchActive: StateFlow<Boolean> = _localState
        .map { it.isSearchActive }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.Eagerly,
            initialValue = false,
        )

    private val _uiEffect = MutableSharedFlow<FilePageUiEvent>()
    val uiEffect: SharedFlow<FilePageUiEvent> = _uiEffect.asSharedFlow()

    val activeTransferCountFlow = transferManager.observeActiveCount()

    private data class RecentMediaBundle(
        val items: List<WorkMediaItem> = emptyList(),
        val availableConnections: List<ConnectionFilterOption> = emptyList(),
        val allConnectionOptions: List<ConnectionFilterOption> = emptyList(),
    )

    private data class TransferBundle(
        val tasks: List<com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity> = emptyList(),
        val tasksByResourceKey: Map<String, com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity> = emptyMap(),
    )

    private data class AutomationBundle(
        val rules: List<AutomationRuleEntity> = emptyList(),
        val logs: List<com.ojhdtapp.parabox.data.local.entity.AutomationLogEntity> = emptyList(),
    )

    private val allChatsFlow = database.chatDao.getAllChats()
        .conflate()
        .map { entities -> entities.map { entity -> entity.toChat() } }
        .onEach { delay(500L) }
        .flowOn(Dispatchers.IO)

    private val transferBundleFlow = transferManager.observeAllTasks()
        .conflate()
        .map { tasks ->
            val map = buildMap {
                tasks.forEach { task ->
                    if (!containsKey(task.resourceKey)) {
                        put(task.resourceKey, task)
                    }
                }
            }
            TransferBundle(tasks = tasks, tasksByResourceKey = map)
        }
        .flowOn(Dispatchers.IO)

    private val recentMediaFlow = run {
        val mask = (1 shl ParaboxMessageElement.Companion.TYPE.FILE.ordinal) or
            (1 shl ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal)
        combine(
            messageRepository.observeMessagesByContentTypes(mask, limit = 200)
                .conflate()
                .onEach { delay(500L) },
            database.connectionInfoDao.getConnectionInfoList().conflate(),
            extensionManager.connectionFlow,
        ) { queryMessages, connInfos, liveConnections ->
            val connNameById = buildMap<Long, String> {
                connInfos.forEach { info ->
                    put(info.connectionId, info.alias.ifBlank { info.name })
                }
                liveConnections.forEach { conn ->
                    put(conn.connectionId, conn.alias.ifBlank { conn.name })
                }
            }
            val items = mutableListOf<WorkMediaItem>()
            val connOptionsMap = linkedMapOf<Long, String>()
            val chatOptionsMap = linkedMapOf<Long, String>()

            queryMessages.forEach { qm ->
                val msg = qm.message
                val chatName = qm.chat?.name?.takeIf { it.isNotBlank() } ?: context.getString(R.string.file_unknown_chat)
                val connId = msg.extensionId
                val connName = connNameById[connId] ?: msg.pkg.substringAfterLast('.').ifBlank { context.getString(R.string.file_unknown_connection) }
                if (connId > 0L) connOptionsMap.putIfAbsent(connId, connName)
                if (msg.chatId > 0L) chatOptionsMap.putIfAbsent(msg.chatId, chatName)

                msg.contents.forEachIndexed { idx, element ->
                    when (element) {
                        is ParaboxFile -> {
                            val safeName = element.name.ifBlank { context.getString(R.string.file_unnamed_file) }
                            val ext = element.extension.ifBlank { safeName.substringAfterLast('.', "") }
                            val mime = FileUtil.resolveMimeType(safeName)
                            items.add(
                                WorkMediaItem(
                                    id = "file_${msg.messageId}_$idx",
                                    messageId = msg.messageId,
                                    elementIndex = idx,
                                    isVideo = false,
                                    fileName = safeName,
                                    extension = ext,
                                    fileSize = element.size,
                                    mimeType = mime,
                                    category = WorkFileCategory.classify(isVideo = false, extension = ext),
                                    resourceInfo = element.resourceInfo,
                                    chatId = msg.chatId,
                                    chatName = chatName,
                                    connectionId = connId,
                                    connectionName = connName,
                                    timestamp = msg.timestamp,
                                    localDownloadResourceKey = TransferManager.buildResourceKey(
                                        element.resourceInfo, TransferDestination.LOCAL, safeName
                                    ),
                                    driveUploadResourceKey = TransferManager.buildResourceKey(
                                        element.resourceInfo, TransferDestination.GOOGLE_DRIVE, safeName
                                    ),
                                )
                            )
                        }
                        is ParaboxVideo -> {
                            val safeName = element.fileName?.ifBlank { null } ?: context.getString(R.string.file_default_video_name, msg.messageId)
                            val ext = safeName.substringAfterLast('.', "mp4")
                            val mime = element.mimeType?.ifBlank { null } ?: FileUtil.resolveMimeType(safeName, "video/mp4")
                            items.add(
                                WorkMediaItem(
                                    id = "video_${msg.messageId}_$idx",
                                    messageId = msg.messageId,
                                    elementIndex = idx,
                                    isVideo = true,
                                    fileName = safeName,
                                    extension = ext,
                                    fileSize = element.fileSize,
                                    mimeType = mime,
                                    category = WorkFileCategory.VIDEO,
                                    durationMs = element.length,
                                    width = element.width,
                                    height = element.height,
                                    resourceInfo = element.resourceInfo,
                                    thumbnailResourceInfo = element.thumbnailResourceInfo,
                                    videoElement = element,
                                    chatId = msg.chatId,
                                    chatName = chatName,
                                    connectionId = connId,
                                    connectionName = connName,
                                    timestamp = msg.timestamp,
                                    localDownloadResourceKey = TransferManager.buildResourceKey(
                                        element.resourceInfo, TransferDestination.LOCAL, safeName
                                    ),
                                    driveUploadResourceKey = TransferManager.buildResourceKey(
                                        element.resourceInfo, TransferDestination.GOOGLE_DRIVE, safeName
                                    ),
                                )
                            )
                        }
                        else -> Unit
                    }
                }
            }
            val allConnOptions = connNameById.entries
                .filter { it.key > 0L }
                .map { ConnectionFilterOption(it.key, it.value) }
            RecentMediaBundle(
                items = items,
                availableConnections = connOptionsMap.map { ConnectionFilterOption(it.key, it.value) },
                allConnectionOptions = allConnOptions,
            )
        }.flowOn(Dispatchers.IO)
    }

    private val automationBundleFlow = combine(
        database.automationDao.observeAllRules().conflate(),
        database.automationDao.observeRecentLogs(limit = 200).conflate(),
    ) { rules, logs ->
        AutomationBundle(rules = rules, logs = logs)
    }.flowOn(Dispatchers.IO)

    private val chatsAndCloudFlow = combine(
        allChatsFlow,
        googleDriveManager.state,
        oneDriveManager.state,
    ) { chats, drive, oneDrive ->
        Triple(chats, drive, oneDrive)
    }

    val uiState: StateFlow<FilePageState> = combine(
        _localState,
        chatsAndCloudFlow,
        transferBundleFlow,
        recentMediaFlow,
        automationBundleFlow,
    ) { local, (chats, drive, oneDrive), transfers, recentMedia, automation ->
        val refreshedDetail = local.detailAutomationRule?.let { current ->
            automation.rules.firstOrNull { it.ruleId == current.ruleId }
        }
        local.copy(
            allChats = chats,
            chatPickerLoadState = com.ojhdtapp.parabox.core.util.LoadState.SUCCESS,
            googleDrive = drive,
            oneDrive = oneDrive,
            transferTasks = transfers.tasks,
            tasksByResourceKey = transfers.tasksByResourceKey,
            recentItems = recentMedia.items,
            availableConnections = recentMedia.availableConnections,
            allConnectionOptions = recentMedia.allConnectionOptions,
            automationRules = automation.rules,
            automationLogs = automation.logs,
            detailAutomationRule = refreshedDetail,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5_000L),
        initialValue = FilePageState(),
    )

    fun buildGoogleSignInClient(activityContext: Context): GoogleSignInClient =
        googleDriveManager.buildSignInClient(activityContext)

    fun onEvent(event: FilePageEvent) {
        when (event) {
            is FilePageEvent.UpdateSearchQuery -> _localState.update { it.copy(searchQuery = event.query) }
            is FilePageEvent.SetSearchActive -> _localState.update {
                if (event.active) it.copy(isSearchActive = true)
                else it.copy(
                    isSearchActive = false,
                    searchQuery = "",
                    searchCategory = WorkFileCategory.ALL,
                    searchConnectionId = null,
                    searchChat = null,
                    openChatPickerDialog = false,
                    chatPickerQuery = "",
                )
            }
            is FilePageEvent.SelectSearchCategory -> _localState.update { it.copy(searchCategory = event.category) }
            is FilePageEvent.SelectSearchConnection -> _localState.update {
                it.copy(searchConnectionId = if (it.searchConnectionId == event.connectionId) null else event.connectionId)
            }
            is FilePageEvent.SelectSearchChat -> _localState.update {
                it.copy(searchChat = event.chat, openChatPickerDialog = false, chatPickerQuery = "")
            }
            is FilePageEvent.OpenChatPickerDialog -> _localState.update {
                it.copy(
                    openChatPickerDialog = event.open,
                    chatPickerTarget = if (event.open) event.target else it.chatPickerTarget,
                    chatPickerQuery = if (!event.open) "" else it.chatPickerQuery,
                )
            }
            is FilePageEvent.UpdateChatPickerQuery -> _localState.update {
                it.copy(chatPickerQuery = event.query)
            }
            is FilePageEvent.SelectTransferFilter -> _localState.update { it.copy(transferFilter = event.filter) }
            is FilePageEvent.SetTransferBlockExpanded -> _localState.update { it.copy(transferBlockExpanded = event.expanded) }
            is FilePageEvent.SelectRecentCategory -> _localState.update { it.copy(recentCategory = event.category) }
            is FilePageEvent.SelectRecentChat -> _localState.update {
                it.copy(recentChat = event.chat, openChatPickerDialog = false, chatPickerQuery = "")
            }
            is FilePageEvent.ShowItemDetail -> _localState.update { it.copy(detailItem = event.item) }
            is FilePageEvent.ShowTaskDetail -> _localState.update { it.copy(detailTask = event.task) }

            is FilePageEvent.DownloadItem -> {
                val item = event.item
                val existing = uiState.value.tasksByResourceKey[item.localDownloadResourceKey]
                if (existing?.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED && !existing.localUri.isNullOrBlank()) {
                    if (!FileUtil.openFileWithSystem(context, existing.localUri, existing.mimeType)) {
                        viewModelScope.launch {
                            _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_open_failed)))
                        }
                    }
                    return
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val task = transferManager.enqueueDownload(
                        resourceInfo = item.resourceInfo,
                        fileName = item.fileName,
                        fileSize = item.fileSize,
                        mimeType = item.mimeType,
                        mediaType = if (item.isVideo) TransferMediaType.VIDEO else TransferMediaType.FILE,
                        chatId = item.chatId,
                        chatName = item.chatName,
                        connectionName = item.connectionName,
                        messageId = item.messageId,
                    )
                    if (task.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED && !task.localUri.isNullOrBlank()) {
                        kotlinx.coroutines.withContext(Dispatchers.Main) {
                            FileUtil.openFileWithSystem(context, task.localUri, task.mimeType)
                        }
                    } else {
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_download_enqueued, item.fileName)))
                    }
                }
            }

            is FilePageEvent.UploadItemToGoogleDrive -> {
                viewModelScope.launch(Dispatchers.IO) {
                    val item = event.item
                    val res = transferManager.enqueueGoogleDriveUpload(
                        resourceInfo = item.resourceInfo,
                        fileName = item.fileName,
                        fileSize = item.fileSize,
                        mimeType = item.mimeType,
                        mediaType = if (item.isVideo) TransferMediaType.VIDEO else TransferMediaType.FILE,
                        chatId = item.chatId,
                        chatName = item.chatName,
                        connectionName = item.connectionName,
                        messageId = item.messageId,
                    )
                    if (res.isSuccess) {
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_gdrive_upload_started, item.fileName)))
                    } else {
                        _uiEffect.emit(
                            FilePageUiEvent.ShowSnackBar(
                                res.exceptionOrNull()?.message ?: context.getString(R.string.file_gdrive_sign_in_first)
                            )
                        )
                    }
                }
            }

            is FilePageEvent.PauseTransfer -> viewModelScope.launch(Dispatchers.IO) {
                transferManager.pauseTransfer(event.taskId)
            }
            is FilePageEvent.ResumeTransfer -> viewModelScope.launch(Dispatchers.IO) {
                transferManager.resumeTransfer(event.taskId)
            }
            is FilePageEvent.CancelTransfer -> viewModelScope.launch(Dispatchers.IO) {
                transferManager.cancelTransfer(event.taskId)
            }
            is FilePageEvent.DeleteTransfer -> viewModelScope.launch(Dispatchers.IO) {
                transferManager.deleteTask(event.taskId)
            }
            FilePageEvent.ClearCompletedTransfers -> viewModelScope.launch(Dispatchers.IO) {
                transferManager.clearCompleted()
            }
            is FilePageEvent.OpenCompletedTask -> {
                val uri = event.task.localUri
                if (uri.isNullOrBlank() || !FileUtil.openFileWithSystem(context, uri, event.task.mimeType)) {
                    viewModelScope.launch {
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_open_failed)))
                    }
                }
            }
            is FilePageEvent.ShareCompletedTask -> {
                val uri = event.task.localUri
                if (uri.isNullOrBlank() || !FileUtil.shareFile(context, uri, event.task.mimeType, event.task.fileName)) {
                    viewModelScope.launch {
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_share_failed)))
                    }
                }
            }

            is FilePageEvent.OnGoogleSignInResult -> viewModelScope.launch(Dispatchers.IO) {
                if (event.account != null) {
                    googleDriveManager.handleSignInAccount(event.account)
                    _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_gdrive_sign_in_success)))
                } else if (!event.errorMessage.isNullOrBlank()) {
                    _uiEffect.emit(FilePageUiEvent.ShowSnackBar(event.errorMessage))
                }
            }
            FilePageEvent.RefreshGoogleDrive -> viewModelScope.launch(Dispatchers.IO) {
                googleDriveManager.refreshDriveInfo()
            }
            FilePageEvent.SignOutGoogleDrive -> viewModelScope.launch(Dispatchers.IO) {
                googleDriveManager.signOut(context)
                _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_gdrive_signed_out)))
            }
            FilePageEvent.RefreshOneDrive -> viewModelScope.launch(Dispatchers.IO) {
                oneDriveManager.refreshDriveInfo()
            }
            FilePageEvent.SignOutOneDrive -> viewModelScope.launch(Dispatchers.IO) {
                oneDriveManager.signOut()
                _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_onedrive_signed_out)))
            }

            FilePageEvent.OpenCreateAutomationRule -> _localState.update {
                it.copy(editingAutomationRule = AutomationRuleDraft())
            }
            is FilePageEvent.OpenEditAutomationRule -> _localState.update {
                it.copy(
                    detailAutomationRule = null,
                    editingAutomationRule = AutomationRuleDraft.fromEntity(event.rule),
                )
            }
            FilePageEvent.DismissAutomationRuleEditor -> _localState.update {
                it.copy(editingAutomationRule = null)
            }
            is FilePageEvent.UpdateAutomationRuleDraft -> _localState.update {
                it.copy(editingAutomationRule = event.draft)
            }
            is FilePageEvent.AddAutomationRuleChat -> _localState.update { state ->
                val draft = state.editingAutomationRule
                state.copy(
                    editingAutomationRule = draft?.copy(
                        selectedChatIds = draft.selectedChatIds + event.chat.chatId,
                    ),
                    openChatPickerDialog = false,
                    chatPickerQuery = "",
                )
            }
            is FilePageEvent.RemoveAutomationRuleChat -> _localState.update { state ->
                val draft = state.editingAutomationRule
                state.copy(
                    editingAutomationRule = draft?.copy(
                        selectedChatIds = draft.selectedChatIds - event.chatId,
                    ),
                )
            }
            FilePageEvent.SaveAutomationRule -> {
                val draft = _localState.value.editingAutomationRule ?: return
                val minBytes = draft.parsedMinSizeBytes()
                val maxBytes = draft.parsedMaxSizeBytes()
                if (minBytes != null && maxBytes != null && minBytes > maxBytes) {
                    viewModelScope.launch {
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_automation_size_range_invalid)))
                    }
                    return
                }
                viewModelScope.launch(Dispatchers.IO) {
                    val now = System.currentTimeMillis()
                    val existing = draft.editingRuleId?.let { database.automationDao.getRuleById(it) }
                    val autoName = buildAutoRuleName(draft)
                    val entity = AutomationRuleEntity(
                        ruleId = existing?.ruleId ?: UUID.randomUUID().toString(),
                        name = draft.name.trim().ifBlank { autoName },
                        enabled = draft.enabled,
                        connectionIdsJson = AutomationRuleEntity.encodeLongList(draft.selectedConnectionIds),
                        chatIdsJson = AutomationRuleEntity.encodeLongList(draft.selectedChatIds),
                        fileCategoriesJson = AutomationRuleEntity.encodeStringList(
                            draft.selectedCategories.filter { it != WorkFileCategory.ALL }.map { it.name }
                        ),
                        minSizeBytes = minBytes,
                        maxSizeBytes = maxBytes,
                        actionType = draft.actionType,
                        cloudProvider = draft.cloudProvider,
                        createdAt = existing?.createdAt ?: now,
                        updatedAt = now,
                    )
                    database.automationDao.upsertRule(entity)
                    _localState.update { it.copy(editingAutomationRule = null) }
                    _uiEffect.emit(
                        FilePageUiEvent.ShowSnackBar(
                            if (existing != null) context.getString(R.string.file_automation_rule_updated, entity.name)
                            else context.getString(R.string.file_automation_rule_created, entity.name)
                        )
                    )
                }
            }
            is FilePageEvent.ToggleAutomationRule -> viewModelScope.launch(Dispatchers.IO) {
                database.automationDao.setRuleEnabled(event.ruleId, event.enabled)
            }
            is FilePageEvent.DeleteAutomationRule -> viewModelScope.launch(Dispatchers.IO) {
                database.automationDao.deleteRule(event.ruleId)
                _localState.update { state ->
                    state.copy(
                        detailAutomationRule = if (state.detailAutomationRule?.ruleId == event.ruleId) null else state.detailAutomationRule,
                    )
                }
                _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_automation_rule_deleted)))
            }
            is FilePageEvent.ShowAutomationRuleDetail -> _localState.update {
                it.copy(detailAutomationRule = event.rule)
            }
            is FilePageEvent.OpenAutomationLogs -> _localState.update {
                it.copy(showAutomationLogsSheet = event.open)
            }
            is FilePageEvent.SelectAutomationLogFilter -> _localState.update {
                it.copy(automationLogFilter = event.filter)
            }
            FilePageEvent.ClearAutomationLogs -> viewModelScope.launch(Dispatchers.IO) {
                database.automationDao.clearAllLogs()
                _uiEffect.emit(FilePageUiEvent.ShowSnackBar(context.getString(R.string.file_automation_logs_cleared)))
            }
        }
    }

    private fun buildAutoRuleName(draft: AutomationRuleDraft): String {
        val catLabel = when {
            draft.selectedCategories.isEmpty() -> context.getString(R.string.file_automation_all_files)
            draft.selectedCategories.size == 1 -> context.getString(draft.selectedCategories.first().labelRes)
            else -> context.getString(
                R.string.file_automation_categories_summary,
                context.getString(draft.selectedCategories.first().labelRes),
                draft.selectedCategories.size,
            )
        }
        return "$catLabel · ${AutomationActionType.shortLabel(context, draft.actionType)}"
    }
}
