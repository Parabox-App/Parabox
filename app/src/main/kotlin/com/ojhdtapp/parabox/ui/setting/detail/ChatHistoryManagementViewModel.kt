package com.ojhdtapp.parabox.ui.setting.detail

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ojhdtapp.parabox.domain.service.storage.ChatHistoryDeleteResult
import com.ojhdtapp.parabox.domain.service.storage.ChatHistoryOverview
import com.ojhdtapp.parabox.domain.service.storage.ChatHistoryStorageService
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

enum class ChatHistoryTab {
    BY_CONNECTION,
    BY_CHAT,
}

enum class ChatHistorySortMode {
    MESSAGE_COUNT,
    RECENT_ACTIVITY,
}

data class PendingDeleteConfirmation(
    val targetChatIds: Set<Long>,
    val targetMessageCount: Int,
    val titleLabel: String?,
)

data class ChatHistoryManagementUiState(
    val isLoading: Boolean = true,
    val isDeleting: Boolean = false,
    val overview: ChatHistoryOverview = ChatHistoryOverview(),
    val activeTab: ChatHistoryTab = ChatHistoryTab.BY_CONNECTION,
    val selectedConnectionFilterKey: String? = null,
    val searchQuery: String = "",
    val sortMode: ChatHistorySortMode = ChatHistorySortMode.MESSAGE_COUNT,
    val selectedChatIds: Set<Long> = emptySet(),
    val pendingConfirmation: PendingDeleteConfirmation? = null,
    val deleteLocalFilesChecked: Boolean = false,
)

sealed interface ChatHistoryManagementEffect {
    data class DeleteCompleted(val result: ChatHistoryDeleteResult) : ChatHistoryManagementEffect
    data class DeleteFailed(val message: String?) : ChatHistoryManagementEffect
}

@HiltViewModel
class ChatHistoryManagementViewModel @Inject constructor(
    private val storageService: ChatHistoryStorageService,
) : ViewModel() {

    private val _uiState = MutableStateFlow(ChatHistoryManagementUiState())
    val uiState = _uiState.asStateFlow()

    private val _uiEffect = MutableSharedFlow<ChatHistoryManagementEffect>(extraBufferCapacity = 4)
    val uiEffect = _uiEffect.asSharedFlow()

    init {
        refresh()
    }

    fun refresh() {
        viewModelScope.launch {
            _uiState.update { it.copy(isLoading = true) }
            runCatching { storageService.loadOverview() }
                .onSuccess { overview ->
                    val validIds = overview.chatItems.map { it.chatId }.toSet()
                    val validGroupKeys = overview.connectionGroups.map { it.groupKey }.toSet()
                    _uiState.update { state ->
                        state.copy(
                            isLoading = false,
                            overview = overview,
                            selectedChatIds = state.selectedChatIds.intersect(validIds),
                            selectedConnectionFilterKey = state.selectedConnectionFilterKey
                                ?.takeIf { it in validGroupKeys },
                        )
                    }
                }
                .onFailure {
                    _uiState.update { it.copy(isLoading = false) }
                }
        }
    }

    fun selectTab(tab: ChatHistoryTab) {
        _uiState.update { it.copy(activeTab = tab) }
    }

    fun drillDownToConnection(groupKey: String) {
        _uiState.update {
            it.copy(
                activeTab = ChatHistoryTab.BY_CHAT,
                selectedConnectionFilterKey = groupKey,
            )
        }
    }

    fun selectConnectionFilter(groupKey: String?) {
        _uiState.update { it.copy(selectedConnectionFilterKey = groupKey) }
    }

    fun updateSearchQuery(query: String) {
        _uiState.update { it.copy(searchQuery = query) }
    }

    fun selectSortMode(mode: ChatHistorySortMode) {
        _uiState.update { it.copy(sortMode = mode) }
    }

    fun toggleChatSelection(chatId: Long) {
        _uiState.update { state ->
            val next = if (chatId in state.selectedChatIds) {
                state.selectedChatIds - chatId
            } else {
                state.selectedChatIds + chatId
            }
            state.copy(selectedChatIds = next)
        }
    }

    fun selectAllVisible(visibleChatIds: List<Long>) {
        _uiState.update { state ->
            val allSelected = visibleChatIds.isNotEmpty() && visibleChatIds.all { it in state.selectedChatIds }
            val next = if (allSelected) {
                state.selectedChatIds - visibleChatIds.toSet()
            } else {
                state.selectedChatIds + visibleChatIds
            }
            state.copy(selectedChatIds = next)
        }
    }

    fun clearSelection() {
        _uiState.update { it.copy(selectedChatIds = emptySet()) }
    }

    fun requestDeleteConnection(groupKey: String) {
        val group = _uiState.value.overview.connectionGroups.firstOrNull { it.groupKey == groupKey } ?: return
        if (group.chatIds.isEmpty()) return
        _uiState.update {
            it.copy(
                pendingConfirmation = PendingDeleteConfirmation(
                    targetChatIds = group.chatIds.toSet(),
                    targetMessageCount = group.messageCount,
                    titleLabel = group.displayName,
                ),
                deleteLocalFilesChecked = false,
            )
        }
    }

    fun requestDeleteSingleChat(chatId: Long) {
        val item = _uiState.value.overview.chatItems.firstOrNull { it.chatId == chatId } ?: return
        _uiState.update {
            it.copy(
                pendingConfirmation = PendingDeleteConfirmation(
                    targetChatIds = setOf(item.chatId),
                    targetMessageCount = item.messageCount,
                    titleLabel = item.name,
                ),
                deleteLocalFilesChecked = false,
            )
        }
    }

    fun requestDeleteSelectedChats() {
        val state = _uiState.value
        if (state.selectedChatIds.isEmpty()) return
        val selectedItems = state.overview.chatItems.filter { it.chatId in state.selectedChatIds }
        val messageCount = selectedItems.sumOf { it.messageCount }
        val titleLabel = if (selectedItems.size == 1) selectedItems.first().name else null
        _uiState.update {
            it.copy(
                pendingConfirmation = PendingDeleteConfirmation(
                    targetChatIds = state.selectedChatIds,
                    targetMessageCount = messageCount,
                    titleLabel = titleLabel,
                ),
                deleteLocalFilesChecked = false,
            )
        }
    }

    fun setDeleteLocalFilesChecked(checked: Boolean) {
        _uiState.update { it.copy(deleteLocalFilesChecked = checked) }
    }

    fun dismissDeleteConfirmation() {
        if (_uiState.value.isDeleting) return
        _uiState.update { it.copy(pendingConfirmation = null) }
    }

    fun confirmDelete() {
        val state = _uiState.value
        val confirmation = state.pendingConfirmation ?: return
        if (state.isDeleting) return
        val deleteLocalFiles = state.deleteLocalFilesChecked

        viewModelScope.launch {
            _uiState.update { it.copy(isDeleting = true) }
            runCatching {
                storageService.deleteChats(
                    chatIds = confirmation.targetChatIds,
                    deleteLocalFiles = deleteLocalFiles,
                )
            }.onSuccess { result ->
                val freshOverview = runCatching { storageService.loadOverview() }
                    .getOrDefault(state.overview)
                val validIds = freshOverview.chatItems.map { it.chatId }.toSet()
                val validGroupKeys = freshOverview.connectionGroups.map { it.groupKey }.toSet()
                _uiState.update { current ->
                    current.copy(
                        isDeleting = false,
                        overview = freshOverview,
                        pendingConfirmation = null,
                        selectedChatIds = (current.selectedChatIds - confirmation.targetChatIds).intersect(validIds),
                        selectedConnectionFilterKey = current.selectedConnectionFilterKey
                            ?.takeIf { it in validGroupKeys },
                    )
                }
                _uiEffect.tryEmit(ChatHistoryManagementEffect.DeleteCompleted(result))
            }.onFailure { err ->
                _uiState.update { it.copy(isDeleting = false, pendingConfirmation = null) }
                _uiEffect.tryEmit(ChatHistoryManagementEffect.DeleteFailed(err.message))
            }
        }
    }
}
