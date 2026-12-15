package com.ojhdtapp.parabox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ojhdtapp.parabox.data.local.entity.MessageTranslationEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageTranslationDao {
    @Query(
        """
        SELECT * FROM message_translation_entity
        WHERE chatId = :chatId AND targetLang = :targetLang
        """
    )
    fun observeByChatId(chatId: Long, targetLang: String): Flow<List<MessageTranslationEntity>>

    @Query(
        """
        SELECT * FROM message_translation_entity
        WHERE chatId IN (:chatIds) AND targetLang = :targetLang
        """
    )
    fun observeByChatIds(chatIds: List<Long>, targetLang: String): Flow<List<MessageTranslationEntity>>

    @Query(
        """
        SELECT * FROM message_translation_entity
        WHERE messageId = :messageId AND targetLang = :targetLang
        LIMIT 1
        """
    )
    suspend fun get(messageId: Long, targetLang: String): MessageTranslationEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: MessageTranslationEntity)

    @Query(
        """
        UPDATE message_translation_entity
        SET isVisible = :isVisible, updatedAt = :updatedAt
        WHERE messageId = :messageId AND targetLang = :targetLang
        """
    )
    suspend fun updateVisibility(
        messageId: Long,
        targetLang: String,
        isVisible: Boolean,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM message_translation_entity WHERE messageId = :messageId")
    suspend fun deleteByMessageId(messageId: Long)

    @Query("DELETE FROM message_translation_entity")
    suspend fun deleteAll()
}
