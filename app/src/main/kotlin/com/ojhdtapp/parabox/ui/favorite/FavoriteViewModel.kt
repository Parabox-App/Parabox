package com.ojhdtapp.parabox.ui.favorite

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.FavoriteCategory
import com.ojhdtapp.parabox.domain.model.FavoriteCategoryCounts
import com.ojhdtapp.parabox.domain.model.FavoriteChatGroup
import com.ojhdtapp.parabox.domain.model.FavoriteItem
import com.ojhdtapp.parabox.domain.model.FavoriteJumpTarget
import com.ojhdtapp.parabox.domain.model.FavoriteTag
import com.ojhdtapp.parabox.domain.model.FavoriteViewMode
import com.ojhdtapp.parabox.domain.repository.FavoriteRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class FavoritePlatformOption(
    val extensionId: Long,
    val pkg: String,
    val name: String,
)

data class FavoriteFilterState(
    val category: FavoriteCategory = FavoriteCategory.ALL,
    val selectedTagId: Long? = null,
    val selectedChatId: Long? = null,
    val selectedChatName: String? = null,
    val selectedExtensionId: Long? = null,
    val query: String = "",
    val viewMode: FavoriteViewMode = FavoriteViewMode.TIMELINE,
    val mediaGridMode: Boolean = true,
    val expandedChatKeys: Set<String> = emptySet(),
)

fun favoriteChatGroupKey(
    chatId: Long?,
    pkg: String,
    extensionId: Long,
    chatName: String,
): String = "${chatId ?: -1L}_${pkg}_${extensionId}_$chatName"

data class FavoriteUiState(
    val filter: FavoriteFilterState = FavoriteFilterState(),
    val items: List<FavoriteItem> = emptyList(),
    val chatGroups: List<FavoriteChatGroup> = emptyList(),
    val itemsByChatGroupKey: Map<String, List<FavoriteItem>> = emptyMap(),
    val categoryCounts: FavoriteCategoryCounts = FavoriteCategoryCounts(),
    val tags: List<FavoriteTag> = emptyList(),
    val availablePlatforms: List<FavoritePlatformOption> = emptyList(),
    val isLoading: Boolean = true,
)

sealed interface FavoriteUiEffect {
    data class JumpToOriginal(val target: FavoriteJumpTarget) : FavoriteUiEffect
    data class ShowMessage(val message: String) : FavoriteUiEffect
}

@OptIn(ExperimentalCoroutinesApi::class)
@HiltViewModel
class FavoriteViewModel @Inject constructor(
    @ApplicationContext private val context: Context,
    private val favoriteRepository: FavoriteRepository,
) : ViewModel() {

    private val filterState = MutableStateFlow(FavoriteFilterState())

    private val _effects = Channel<FavoriteUiEffect>(Channel.BUFFERED)
    val effects = _effects.receiveAsFlow()

    private val itemsFlow = filterState.flatMapLatest { f ->
        favoriteRepository.observeFavorites(
            category = f.category,
            tagId = f.selectedTagId,
            chatId = f.selectedChatId,
            extensionId = f.selectedExtensionId,
            query = f.query,
        )
    }

    private val allChatGroupsForPlatformsFlow = favoriteRepository.observeChatGroups(
        extensionId = null,
        query = "",
    )

    val uiState: StateFlow<FavoriteUiState> = combine(
        filterState,
        itemsFlow,
        favoriteRepository.observeCategoryCounts(),
        favoriteRepository.observeTags(),
        allChatGroupsForPlatformsFlow,
    ) { values ->
        val filter = values[0] as FavoriteFilterState
        @Suppress("UNCHECKED_CAST")
        val items = values[1] as List<FavoriteItem>
        val counts = values[2] as FavoriteCategoryCounts
        @Suppress("UNCHECKED_CAST")
        val tags = values[3] as List<FavoriteTag>
        @Suppress("UNCHECKED_CAST")
        val allGroups = values[4] as List<FavoriteChatGroup>

        // Single source of truth: derive chat groups directly from filtered items so
        // category, tag, platform, and search filters always apply consistently in BY_CHAT mode.
        val groupedItems = items.groupBy { item ->
            favoriteChatGroupKey(item.chatId, item.pkg, item.extensionId, item.chatName)
        }
        val filteredChatGroups = groupedItems.map { (_, groupItems) ->
            val latest = groupItems.maxByOrNull { it.favoritedAt } ?: groupItems.first()
            FavoriteChatGroup(
                chatId = latest.chatId,
                chatName = latest.chatName,
                chatAvatar = latest.chatAvatar,
                pkg = latest.pkg,
                extensionId = latest.extensionId,
                platformName = latest.platformName,
                itemCount = groupItems.size,
                latestFavoritedAt = latest.favoritedAt,
                latestPreview = latest.contentString,
            )
        }.sortedByDescending { it.latestFavoritedAt }

        val platforms = allGroups
            .distinctBy { it.extensionId }
            .map { FavoritePlatformOption(it.extensionId, it.pkg, it.platformName) }
            .sortedBy { it.name }

        val resolvedChatName = filter.selectedChatName
            ?: filter.selectedChatId?.let { cid ->
                allGroups.firstOrNull { it.chatId == cid }?.chatName
            }

        FavoriteUiState(
            filter = if (resolvedChatName != filter.selectedChatName) {
                filter.copy(selectedChatName = resolvedChatName)
            } else {
                filter
            },
            items = items,
            chatGroups = filteredChatGroups,
            itemsByChatGroupKey = groupedItems,
            categoryCounts = counts,
            tags = tags,
            availablePlatforms = platforms,
            isLoading = false,
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = FavoriteUiState(),
    )

    fun applyInitialFilter(
        categoryKey: String?,
        tagId: Long?,
        chatId: Long?,
    ) {
        filterState.value = FavoriteFilterState(
            category = FavoriteCategory.fromKey(categoryKey),
            selectedTagId = tagId,
            selectedChatId = chatId,
            viewMode = FavoriteViewMode.TIMELINE,
        )
    }

    fun selectCategory(category: FavoriteCategory) {
        filterState.update {
            it.copy(
                category = category,
                selectedTagId = null,
            )
        }
    }

    fun selectTag(tagId: Long?) {
        filterState.update { current ->
            val nextTagId = if (current.selectedTagId == tagId) null else tagId
            current.copy(
                category = if (nextTagId != null) FavoriteCategory.ALL else current.category,
                selectedTagId = nextTagId,
            )
        }
    }

    fun toggleChatGroupExpanded(groupKey: String) {
        filterState.update { current ->
            val next = if (groupKey in current.expandedChatKeys) {
                current.expandedChatKeys - groupKey
            } else {
                current.expandedChatKeys + groupKey
            }
            current.copy(expandedChatKeys = next)
        }
    }

    fun clearChatFilter() {
        filterState.update {
            it.copy(
                selectedChatId = null,
                selectedChatName = null,
            )
        }
    }

    fun selectPlatform(extensionId: Long?) {
        filterState.update { current ->
            current.copy(
                selectedExtensionId = if (current.selectedExtensionId == extensionId) null else extensionId,
            )
        }
    }

    fun updateQuery(query: String) {
        filterState.update { it.copy(query = query) }
    }

    fun setViewMode(mode: FavoriteViewMode) {
        filterState.update {
            it.copy(
                viewMode = mode,
                selectedChatId = if (mode == FavoriteViewMode.BY_CHAT) null else it.selectedChatId,
                selectedChatName = if (mode == FavoriteViewMode.BY_CHAT) null else it.selectedChatName,
            )
        }
    }

    fun toggleMediaGridMode() {
        filterState.update { it.copy(mediaGridMode = !it.mediaGridMode) }
    }

    fun removeFavorite(favoriteId: Long) {
        viewModelScope.launch {
            favoriteRepository.removeFavoriteById(favoriteId)
            _effects.send(FavoriteUiEffect.ShowMessage(context.getString(R.string.favorite_removed_toast)))
        }
    }

    fun togglePin(item: FavoriteItem) {
        viewModelScope.launch {
            favoriteRepository.togglePin(item.favoriteId, !item.isPinned)
        }
    }

    fun updateNote(favoriteId: Long, note: String) {
        viewModelScope.launch {
            favoriteRepository.updateNote(favoriteId, note)
        }
    }

    fun setTagsForFavorite(favoriteId: Long, tagIds: Set<Long>) {
        viewModelScope.launch {
            favoriteRepository.setTagsForFavorite(favoriteId, tagIds)
        }
    }

    fun removeTagFromFavorite(favoriteId: Long, tagId: Long) {
        viewModelScope.launch {
            favoriteRepository.toggleTagForFavorite(favoriteId, tagId)
        }
    }

    fun createTag(name: String, emoji: String, colorToken: Int, assignToFavoriteId: Long? = null) {
        viewModelScope.launch {
            val newId = favoriteRepository.createTag(name, emoji, colorToken)
            if (newId == null) {
                _effects.send(
                    FavoriteUiEffect.ShowMessage(context.getString(R.string.favorite_tag_duplicate_error))
                )
            } else if (assignToFavoriteId != null) {
                favoriteRepository.toggleTagForFavorite(assignToFavoriteId, newId)
            }
        }
    }

    fun updateTag(tagId: Long, name: String, emoji: String, colorToken: Int) {
        viewModelScope.launch {
            favoriteRepository.updateTag(tagId, name, emoji, colorToken)
        }
    }

    fun deleteTag(tagId: Long) {
        viewModelScope.launch {
            favoriteRepository.deleteTag(tagId)
            if (filterState.value.selectedTagId == tagId) {
                filterState.update { it.copy(selectedTagId = null) }
            }
        }
    }

    fun jumpToOriginalMessage(item: FavoriteItem) {
        viewModelScope.launch {
            val target = favoriteRepository.resolveJumpTarget(item)
            if (target != null) {
                _effects.send(FavoriteUiEffect.JumpToOriginal(target))
            } else {
                _effects.send(
                    FavoriteUiEffect.ShowMessage(context.getString(R.string.favorite_original_deleted_toast))
                )
            }
        }
    }
}
