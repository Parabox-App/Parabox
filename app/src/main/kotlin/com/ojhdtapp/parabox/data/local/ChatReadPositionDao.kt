package com.ojhdtapp.parabox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ojhdtapp.parabox.data.local.entity.ChatReadPositionEntity

@Dao
interface ChatReadPositionDao {
    @Query("SELECT * FROM chat_read_position_entity WHERE chatId = :chatId LIMIT 1")
    suspend fun getByChatId(chatId: Long): ChatReadPositionEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(position: ChatReadPositionEntity)

    @Query("DELETE FROM chat_read_position_entity WHERE chatId = :chatId")
    suspend fun deleteByChatId(chatId: Long)
}
