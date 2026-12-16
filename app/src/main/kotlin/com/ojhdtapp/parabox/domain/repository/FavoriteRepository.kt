package com.ojhdtapp.parabox.domain.repository

import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.FavoriteCategory
import com.ojhdtapp.parabox.domain.model.FavoriteCategoryCounts
import com.ojhdtapp.parabox.domain.model.FavoriteChatGroup
import com.ojhdtapp.parabox.domain.model.FavoriteItem
import com.ojhdtapp.parabox.domain.model.FavoriteJumpTarget
import com.ojhdtapp.parabox.domain.model.FavoriteTag
import com.ojhdtapp.parabox.domain.model.Message
import kotlinx.coroutines.flow.Flow

interface FavoriteRepository {
    fun observeTotalCount(): Flow<Int>

    fun observeCountByChatId(chatId: Long): Flow<Int>

    fun observeFavoritedMessageIdsByChat(chatId: Long): Flow<Set<Long>>

    fun observeCategoryCounts(): Flow<FavoriteCategoryCounts>

    fun observeTags(): Flow<List<FavoriteTag>>

    fun observeFavorites(
        category: FavoriteCategory = FavoriteCategory.ALL,
        tagId: Long? = null,
        chatId: Long? = null,
        extensionId: Long? = null,
        query: String = "",
    ): Flow<List<FavoriteItem>>

    fun observeChatGroups(
        extensionId: Long? = null,
        query: String = "",
    ): Flow<List<FavoriteChatGroup>>

    /**
     * Saves a message snapshot into Favorites. Returns the favoriteId (existing or newly inserted).
     */
    suspend fun addFavorite(message: Message, chatHint: Chat? = null): Long

    /**
     * Batch saves messages into Favorites. Returns the list of favoriteIds.
     */
    suspend fun addFavorites(messages: List<Message>, chatHint: Chat? = null): List<Long>

    suspend fun removeFavoriteById(favoriteId: Long)

    suspend fun removeFavoriteByMessageId(messageId: Long)

    suspend fun togglePin(favoriteId: Long, isPinned: Boolean)

    suspend fun updateNote(favoriteId: Long, note: String)

    // --- Tags ---

    suspend fun createTag(name: String, emoji: String, colorToken: Int): Long?

    suspend fun updateTag(tagId: Long, name: String, emoji: String, colorToken: Int)

    suspend fun deleteTag(tagId: Long)

    suspend fun setTagsForFavorite(favoriteId: Long, tagIds: Set<Long>)

    suspend fun addTagToFavorites(favoriteIds: List<Long>, tagId: Long)

    suspend fun toggleTagForFavorite(favoriteId: Long, tagId: Long)

    /**
     * Resolves the original Chat and verifies the original Message still exists in the database.
     * Returns null if the original chat or message has been deleted.
     */
    suspend fun resolveJumpTarget(favorite: FavoriteItem): FavoriteJumpTarget?
}
