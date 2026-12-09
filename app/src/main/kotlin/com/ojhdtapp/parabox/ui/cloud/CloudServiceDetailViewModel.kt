package com.ojhdtapp.parabox.ui.cloud

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.CloudFileCategory
import com.ojhdtapp.parabox.domain.cloud.CloudFileFilterHelper
import com.ojhdtapp.parabox.domain.cloud.CloudFileItem
import com.ojhdtapp.parabox.domain.cloud.CloudFileSortOrder
import com.ojhdtapp.parabox.domain.cloud.CloudProviderType
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import com.ojhdtapp.parabox.domain.service.transfer.TransferManager
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class CloudServiceDetailUiState(
    val provider: CloudProviderType = CloudProviderType.GOOGLE_DRIVE,
    val files: List<CloudFileItem> = emptyList(),
    val isLoading: Boolean = false,
    val isRefreshing: Boolean = false,
    val errorMessage: String? = null,
    val searchQuery: String = "",
    val selectedCategory: CloudFileCategory = CloudFileCategory.ALL,
    val sortOrder: CloudFileSortOrder = CloudFileSortOrder.MODIFIED_DESC,
    val deletingFileIds: Set<String> = emptySet(),
    val downloadTasksByResourceKey: Map<String, TransferTaskEntity> = emptyMap(),
) {
    val visibleFiles: List<CloudFileItem>
        get() = CloudFileFilterHelper.filterAndSort(
            items = files,
            query = searchQuery,
            category = selectedCategory,
            sortOrder = sortOrder,
        )

    fun downloadTaskFor(item: CloudFileItem): TransferTaskEntity? {
        val key = TransferManager.buildResourceKey(
            resourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.DriveRemoteInfo(
                uuid = item.id,
                cloudPath = "/Parabox/${item.name}",
                driveType = item.provider.serviceCode,
            ),
            destination = TransferDestination.LOCAL,
        )
        return downloadTasksByResourceKey[key]
    }
}

@HiltViewModel
class CloudServiceDetailViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val googleDriveManager: GoogleDriveManager,
    private val oneDriveManager: OneDriveManager,
    private val transferManager: TransferManager,
) : ViewModel() {

    val googleDriveState: StateFlow<GoogleDriveAccountState> = googleDriveManager.state
    val oneDriveState: StateFlow<OneDriveAccountState> = oneDriveManager.state

    private val _uiState = MutableStateFlow(CloudServiceDetailUiState())
    val uiState: StateFlow<CloudServiceDetailUiState> = _uiState.asStateFlow()

    private val _snackbarMessage = MutableSharedFlow<String>(extraBufferCapacity = 8)
    val snackbarMessage: SharedFlow<String> = _snackbarMessage.asSharedFlow()

    private var loadedProvider: CloudProviderType? = null

    init {
        viewModelScope.launch {
            transferManager.observeAllTasks().collect { tasks ->
                val map = tasks
                    .filter { it.destination == TransferDestination.LOCAL }
                    .associateBy { it.resourceKey }
                _uiState.update { it.copy(downloadTasksByResourceKey = map) }
            }
        }
    }

    fun bindProvider(provider: CloudProviderType) {
        if (loadedProvider == provider && (_uiState.value.files.isNotEmpty() || _uiState.value.isLoading)) {
            return
        }
        loadedProvider = provider
        _uiState.update {
            it.copy(
                provider = provider,
                files = emptyList(),
                errorMessage = null,
                searchQuery = "",
                selectedCategory = CloudFileCategory.ALL,
            )
        }
        refreshFiles(isPullToRefresh = false)
    }

    fun refreshFiles(isPullToRefresh: Boolean = true) {
        val provider = _uiState.value.provider
        viewModelScope.launch {
            _uiState.update {
                if (isPullToRefresh) {
                    it.copy(isRefreshing = true, errorMessage = null)
                } else {
                    it.copy(isLoading = true, errorMessage = null)
                }
            }

            // Refresh storage quota in parallel
            launch {
                when (provider) {
                    CloudProviderType.GOOGLE_DRIVE -> googleDriveManager.refreshDriveInfo()
                    CloudProviderType.ONEDRIVE -> oneDriveManager.refreshDriveInfo()
                }
            }

            val result = when (provider) {
                CloudProviderType.GOOGLE_DRIVE -> googleDriveManager.listUploadedFiles()
                CloudProviderType.ONEDRIVE -> oneDriveManager.listUploadedFiles()
            }

            result.onSuccess { list ->
                _uiState.update {
                    it.copy(
                        files = list,
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = null,
                    )
                }
            }.onFailure { err ->
                val message = err.localizedMessage ?: context.getString(R.string.file_cloud_load_failed)
                _uiState.update {
                    it.copy(
                        isLoading = false,
                        isRefreshing = false,
                        errorMessage = message,
                    )
                }
                if (isPullToRefresh) {
                    _snackbarMessage.tryEmit(message)
                }
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectCategory(category: CloudFileCategory) {
        _uiState.update { it.copy(selectedCategory = category) }
    }

    fun toggleSortOrder() {
        _uiState.update {
            val next = when (it.sortOrder) {
                CloudFileSortOrder.MODIFIED_DESC -> CloudFileSortOrder.SIZE_DESC
                CloudFileSortOrder.SIZE_DESC -> CloudFileSortOrder.MODIFIED_DESC
            }
            it.copy(sortOrder = next)
        }
    }

    fun downloadOrOpenFile(item: CloudFileItem) {
        val existing = _uiState.value.downloadTaskFor(item)
        if (existing != null) {
            when (existing.status) {
                TransferStatus.COMPLETED -> {
                    val uri = existing.localUri
                    if (!uri.isNullOrBlank()) {
                        openLocalUri(uri, item.mimeType)
                        return
                    }
                }
                TransferStatus.RUNNING, TransferStatus.PENDING -> {
                    viewModelScope.launch {
                        transferManager.pauseTransfer(existing.taskId)
                        _snackbarMessage.tryEmit(context.getString(R.string.file_cloud_download_paused, item.name))
                    }
                    return
                }
                TransferStatus.PAUSED -> {
                    viewModelScope.launch {
                        transferManager.resumeTransfer(existing.taskId)
                        _snackbarMessage.tryEmit(context.getString(R.string.file_cloud_download_resumed, item.name))
                    }
                    return
                }
                else -> Unit
            }
        }

        viewModelScope.launch {
            runCatching {
                transferManager.enqueueCloudFileDownload(item)
            }.onSuccess {
                _snackbarMessage.tryEmit(context.getString(R.string.file_cloud_download_started, item.name))
            }.onFailure { err ->
                _snackbarMessage.tryEmit(err.localizedMessage ?: context.getString(R.string.file_cloud_download_start_failed))
            }
        }
    }

    fun deleteFile(item: CloudFileItem) {
        if (_uiState.value.deletingFileIds.contains(item.id)) return
        viewModelScope.launch {
            _uiState.update { it.copy(deletingFileIds = it.deletingFileIds + item.id) }
            val res = when (item.provider) {
                CloudProviderType.GOOGLE_DRIVE -> googleDriveManager.deleteFile(item.id)
                CloudProviderType.ONEDRIVE -> oneDriveManager.deleteFile(item.id)
            }
            res.onSuccess {
                _uiState.update { state ->
                    state.copy(
                        files = state.files.filterNot { it.id == item.id },
                        deletingFileIds = state.deletingFileIds - item.id,
                    )
                }
                _snackbarMessage.tryEmit(context.getString(R.string.file_cloud_delete_success, item.name))
            }.onFailure { err ->
                _uiState.update { state ->
                    state.copy(deletingFileIds = state.deletingFileIds - item.id)
                }
                _snackbarMessage.tryEmit(err.localizedMessage ?: context.getString(R.string.file_cloud_delete_failed))
            }
        }
    }

    private fun openLocalUri(uriString: String, mimeType: String) {
        runCatching {
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(Uri.parse(uriString), mimeType.ifBlank { "*/*" })
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, context.getString(R.string.file_action_open_file)).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            })
        }.onFailure {
            _snackbarMessage.tryEmit(context.getString(R.string.file_no_app_to_open))
        }
    }
}
