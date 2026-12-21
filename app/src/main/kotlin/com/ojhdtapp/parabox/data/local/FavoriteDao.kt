package com.ojhdtapp.parabox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import com.ojhdtapp.parabox.data.local.entity.FavoriteCategoryCountTuple
import com.ojhdtapp.parabox.data.local.entity.FavoriteCategoryMask
import com.ojhdtapp.parabox.data.local.entity.FavoriteChatGroupTuple
import com.ojhdtapp.parabox.data.local.entity.FavoriteMessageEntity
import com.ojhdtapp.parabox.data.local.entity.FavoriteMessageTagCrossRef
import com.ojhdtapp.parabox.data.local.entity.FavoriteMessageWithTagsEntity
import com.ojhdtapp.parabox.data.local.entity.FavoriteTagEntity
import com.ojhdtapp.parabox.data.local.entity.FavoriteTagWithCountEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface FavoriteDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertFavorite(entity: FavoriteMessageEntity): Long

    @Query("SELECT * FROM favorite_message_entity WHERE favoriteId = :favoriteId LIMIT 1")
    suspend fun getFavoriteById(favoriteId: Long): FavoriteMessageEntity?

    @Query("SELECT * FROM favorite_message_entity WHERE messageId = :messageId LIMIT 1")
    suspend fun getFavoriteByMessageId(messageId: Long): FavoriteMessageEntity?

    @Query("SELECT * FROM favorite_message_entity")
    suspend fun getAllFavoritesSnapshot(): List<FavoriteMessageEntity>

    @Query("DELETE FROM favorite_message_entity WHERE favoriteId = :favoriteId")
    suspend fun deleteFavoriteById(favoriteId: Long): Int

    @Query("DELETE FROM favorite_message_entity WHERE messageId = :messageId")
    suspend fun deleteFavoriteByMessageId(messageId: Long): Int

    @Query("UPDATE favorite_message_entity SET note = :note WHERE favoriteId = :favoriteId")
    suspend fun updateNote(favoriteId: Long, note: String): Int

    @Query("UPDATE favorite_message_entity SET isPinned = :isPinned WHERE favoriteId = :favoriteId")
    suspend fun updatePinned(favoriteId: Long, isPinned: Boolean): Int

    @Query("SELECT COUNT(*) FROM favorite_message_entity")
    fun observeTotalCount(): Flow<Int>

    @Query("SELECT COUNT(*) FROM favorite_message_entity WHERE chatId = :chatId")
    fun observeCountByChatId(chatId: Long): Flow<Int>

    @Query("SELECT messageId FROM favorite_message_entity WHERE chatId = :chatId AND messageId IS NOT NULL")
    fun observeFavoritedMessageIdsByChat(chatId: Long): Flow<List<Long>>

    @Transaction
    @Query(
        """
        SELECT f.* FROM favorite_message_entity f
        WHERE (:categoryMask = 0 OR (f.categoryMask & :categoryMask) > 0)
          AND (:tagId IS NULL OR EXISTS (
              SELECT 1 FROM favorite_message_tag_cross_ref r
              WHERE r.favoriteId = f.favoriteId AND r.tagId = :tagId
          ))
          AND (:chatId IS NULL OR f.chatId = :chatId)
          AND (:extensionId IS NULL OR f.extensionId = :extensionId)
          AND (:query = ''
               OR f.contentString LIKE '%' || :query || '%'
               OR f.note LIKE '%' || :query || '%'
               OR f.senderName LIKE '%' || :query || '%'
               OR f.chatName LIKE '%' || :query || '%'
               OR f.platformName LIKE '%' || :query || '%')
        ORDER BY f.isPinned DESC, f.favoritedAt DESC, f.favoriteId DESC
        """
    )
    fun observeFilteredFavorites(
        categoryMask: Int,
        tagId: Long?,
        chatId: Long?,
        extensionId: Long?,
        query: String,
    ): Flow<List<FavoriteMessageWithTagsEntity>>

    @Query(
        """
        SELECT
            COUNT(*) AS totalCount,
            COALESCE(SUM(CASE WHEN (categoryMask & ${FavoriteCategoryMask.TEXT}) > 0 THEN 1 ELSE 0 END), 0) AS textCount,
            COALESCE(SUM(CASE WHEN (categoryMask & ${FavoriteCategoryMask.MEDIA}) > 0 THEN 1 ELSE 0 END), 0) AS mediaCount,
            COALESCE(SUM(CASE WHEN (categoryMask & ${FavoriteCategoryMask.FILE}) > 0 THEN 1 ELSE 0 END), 0) AS fileCount,
            COALESCE(SUM(CASE WHEN (categoryMask & ${FavoriteCategoryMask.LINK}) > 0 THEN 1 ELSE 0 END), 0) AS linkCount,
            COALESCE(SUM(CASE WHEN (categoryMask & ${FavoriteCategoryMask.AUDIO}) > 0 THEN 1 ELSE 0 END), 0) AS audioCount
        FROM favorite_message_entity
        """
    )
    fun observeCategoryCounts(): Flow<FavoriteCategoryCountTuple>

    @Query(
        """
        SELECT
            f.chatId AS chatId,
            f.chatName AS chatName,
            f.chatAvatar AS chatAvatar,
            f.pkg AS pkg,
            f.extensionId AS extensionId,
            f.platformName AS platformName,
            COUNT(*) AS itemCount,
            MAX(f.favoritedAt) AS latestFavoritedAt,
            (SELECT f2.contentString FROM favorite_message_entity f2
             WHERE (f2.chatId = f.chatId OR (f2.chatId IS NULL AND f.chatId IS NULL AND f2.chatName = f.chatName))
             ORDER BY f2.favoritedAt DESC, f2.favoriteId DESC LIMIT 1) AS latestPreview
        FROM favorite_message_entity f
        WHERE (:query = ''
               OR f.chatName LIKE '%' || :query || '%'
               OR f.platformName LIKE '%' || :query || '%'
               OR f.contentString LIKE '%' || :query || '%')
          AND (:extensionId IS NULL OR f.extensionId = :extensionId)
        GROUP BY f.chatId, f.chatName, f.pkg, f.extensionId
        ORDER BY latestFavoritedAt DESC
        """
    )
    fun observeChatGroups(
        extensionId: Long?,
        query: String,
    ): Flow<List<FavoriteChatGroupTuple>>

    // --- Tags ---

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTag(tag: FavoriteTagEntity): Long

    @Query("SELECT * FROM favorite_tag_entity WHERE tagId = :tagId LIMIT 1")
    suspend fun getTagById(tagId: Long): FavoriteTagEntity?

    @Query("SELECT COUNT(*) FROM favorite_tag_entity")
    suspend fun getTagCount(): Int

    @Query("UPDATE favorite_tag_entity SET name = :name, emoji = :emoji, colorToken = :colorToken WHERE tagId = :tagId")
    suspend fun updateTag(tagId: Long, name: String, emoji: String, colorToken: Int): Int

    @Query("DELETE FROM favorite_tag_entity WHERE tagId = :tagId")
    suspend fun deleteTagById(tagId: Long): Int

    @Query(
        """
        SELECT t.*, COUNT(r.favoriteId) AS itemCount
        FROM favorite_tag_entity t
        LEFT JOIN favorite_message_tag_cross_ref r ON t.tagId = r.tagId
        GROUP BY t.tagId
        ORDER BY t.sortOrder ASC, t.createdAt ASC
        """
    )
    fun observeTagsWithCount(): Flow<List<FavoriteTagWithCountEntity>>

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertTagCrossRef(crossRef: FavoriteMessageTagCrossRef): Long

    @Query("DELETE FROM favorite_message_tag_cross_ref WHERE favoriteId = :favoriteId AND tagId = :tagId")
    suspend fun deleteTagCrossRef(favoriteId: Long, tagId: Long): Int

    @Query("DELETE FROM favorite_message_tag_cross_ref WHERE favoriteId = :favoriteId")
    suspend fun clearTagsForFavorite(favoriteId: Long): Int

    @Query("SELECT tagId FROM favorite_message_tag_cross_ref WHERE favoriteId = :favoriteId")
    suspend fun getTagIdsForFavorite(favoriteId: Long): List<Long>
}
