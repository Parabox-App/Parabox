package com.ojhdtapp.parabox.ui.file

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.android.gms.auth.api.signin.GoogleSignInClient
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.data.local.AppDatabase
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
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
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

    private val _uiState = MutableStateFlow(FilePageState())
    val uiState: StateFlow<FilePageState> = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<FilePageUiEvent>()
    val uiEffect: SharedFlow<FilePageUiEvent> = _uiEffect.asSharedFlow()

    val activeTransferCountFlow = transferManager.observeActiveCount()

    init {
        viewModelScope.launch {
            database.chatDao.getAllChats().collect { entities ->
                _uiState.update {
                    it.copy(
                        allChats = entities.map { entity -> entity.toChat() },
                        chatPickerLoadState = com.ojhdtapp.parabox.core.util.LoadState.SUCCESS,
                    )
                }
            }
        }

        viewModelScope.launch {
            googleDriveManager.state.collect { driveState ->
                _uiState.update { it.copy(googleDrive = driveState) }
            }
        }

        viewModelScope.launch {
            oneDriveManager.state.collect { odState ->
                _uiState.update { it.copy(oneDrive = odState) }
            }
        }

        viewModelScope.launch {
            transferManager.observeAllTasks().collect { tasks ->
                val map = buildMap {
                    tasks.forEach { task ->
                        if (!containsKey(task.resourceKey)) {
                            put(task.resourceKey, task)
                        }
                    }
                }
                _uiState.update {
                    it.copy(
                        transferTasks = tasks,
                        tasksByResourceKey = map,
                    )
                }
            }
        }

        viewModelScope.launch {
            val mask = (1 shl ParaboxMessageElement.Companion.TYPE.FILE.ordinal) or
                (1 shl ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal)
            combine(
                messageRepository.observeMessagesByContentTypes(mask, limit = 200),
                database.connectionInfoDao.getConnectionInfoList(),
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
                    val chatName = qm.chat?.name?.takeIf { it.isNotBlank() } ?: "未知会话"
                    val connId = msg.extensionId
                    val connName = connNameById[connId] ?: msg.pkg.substringAfterLast('.').ifBlank { "未知连接" }
                    if (connId > 0L) connOptionsMap.putIfAbsent(connId, connName)
                    if (msg.chatId > 0L) chatOptionsMap.putIfAbsent(msg.chatId, chatName)

                    msg.contents.forEachIndexed { idx, element ->
                        when (element) {
                            is ParaboxFile -> {
                                val safeName = element.name.ifBlank { "未命名文件" }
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
                                val safeName = element.fileName?.ifBlank { null } ?: "视频_${msg.messageId}.mp4"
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
                items to connOptionsMap.map { ConnectionFilterOption(it.key, it.value) }
            }.collect { (items, connections) ->
                _uiState.update {
                    it.copy(
                        recentItems = items,
                        availableConnections = connections,
                    )
                }
            }
        }
    }

    fun buildGoogleSignInClient(activityContext: Context): GoogleSignInClient =
        googleDriveManager.buildSignInClient(activityContext)

    fun onEvent(event: FilePageEvent) {
        when (event) {
            is FilePageEvent.UpdateSearchQuery -> _uiState.update { it.copy(searchQuery = event.query) }
            is FilePageEvent.SetSearchActive -> _uiState.update {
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
            is FilePageEvent.SelectSearchCategory -> _uiState.update { it.copy(searchCategory = event.category) }
            is FilePageEvent.SelectSearchConnection -> _uiState.update {
                it.copy(searchConnectionId = if (it.searchConnectionId == event.connectionId) null else event.connectionId)
            }
            is FilePageEvent.SelectSearchChat -> _uiState.update {
                it.copy(searchChat = event.chat, openChatPickerDialog = false)
            }
            is FilePageEvent.OpenChatPickerDialog -> _uiState.update {
                it.copy(
                    openChatPickerDialog = event.open,
                    chatPickerQuery = if (!event.open) "" else it.chatPickerQuery,
                )
            }
            is FilePageEvent.UpdateChatPickerQuery -> _uiState.update {
                it.copy(chatPickerQuery = event.query)
            }
            is FilePageEvent.SelectTransferFilter -> _uiState.update { it.copy(transferFilter = event.filter) }
            is FilePageEvent.SetTransferBlockExpanded -> _uiState.update { it.copy(transferBlockExpanded = event.expanded) }
            is FilePageEvent.SelectRecentCategory -> _uiState.update { it.copy(recentCategory = event.category) }
            is FilePageEvent.ShowItemDetail -> _uiState.update { it.copy(detailItem = event.item) }
            is FilePageEvent.ShowTaskDetail -> _uiState.update { it.copy(detailTask = event.task) }

            is FilePageEvent.DownloadItem -> {
                val item = event.item
                val existing = _uiState.value.tasksByResourceKey[item.localDownloadResourceKey]
                if (existing?.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED && !existing.localUri.isNullOrBlank()) {
                    if (!FileUtil.openFileWithSystem(context, existing.localUri, existing.mimeType)) {
                        viewModelScope.launch {
                            _uiEffect.emit(FilePageUiEvent.ShowSnackBar("无法打开文件，请确认文件仍在本地"))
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
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar("已加入下载队列：${item.fileName}"))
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
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar("已开始上传到 Google Drive：${item.fileName}"))
                    } else {
                        _uiEffect.emit(
                            FilePageUiEvent.ShowSnackBar(
                                res.exceptionOrNull()?.message ?: "请先登录 Google Drive"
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
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar("无法打开文件，请确认文件仍在本地"))
                    }
                }
            }
            is FilePageEvent.ShareCompletedTask -> {
                val uri = event.task.localUri
                if (uri.isNullOrBlank() || !FileUtil.shareFile(context, uri, event.task.mimeType, event.task.fileName)) {
                    viewModelScope.launch {
                        _uiEffect.emit(FilePageUiEvent.ShowSnackBar("无法分享该文件"))
                    }
                }
            }

            is FilePageEvent.OnGoogleSignInResult -> viewModelScope.launch(Dispatchers.IO) {
                googleDriveManager.handleSignInAccount(event.account)
                if (event.account != null) {
                    _uiEffect.emit(FilePageUiEvent.ShowSnackBar("Google Drive 登录成功"))
                }
            }
            FilePageEvent.RefreshGoogleDrive -> viewModelScope.launch(Dispatchers.IO) {
                googleDriveManager.refreshDriveInfo()
            }
            FilePageEvent.SignOutGoogleDrive -> viewModelScope.launch(Dispatchers.IO) {
                googleDriveManager.signOut(context)
                _uiEffect.emit(FilePageUiEvent.ShowSnackBar("已退出 Google Drive"))
            }
            FilePageEvent.RefreshOneDrive -> viewModelScope.launch(Dispatchers.IO) {
                oneDriveManager.refreshDriveInfo()
            }
            FilePageEvent.SignOutOneDrive -> viewModelScope.launch(Dispatchers.IO) {
                oneDriveManager.signOut()
                _uiEffect.emit(FilePageUiEvent.ShowSnackBar("已退出 Microsoft OneDrive"))
            }
        }
    }
}
