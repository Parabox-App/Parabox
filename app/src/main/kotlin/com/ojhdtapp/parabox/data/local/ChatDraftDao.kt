package com.ojhdtapp.parabox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ojhdtapp.parabox.data.local.entity.ChatDraftEntity

@Dao
interface ChatDraftDao {
    @Query("SELECT * FROM chat_draft_entity WHERE chatId = :chatId LIMIT 1")
    suspend fun getDraftByChatId(chatId: Long): ChatDraftEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertDraft(draft: ChatDraftEntity)

    @Query("DELETE FROM chat_draft_entity WHERE chatId = :chatId")
    suspend fun deleteDraftByChatId(chatId: Long)
}
