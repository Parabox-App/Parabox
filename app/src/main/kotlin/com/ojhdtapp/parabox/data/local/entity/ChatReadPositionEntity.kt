package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.ojhdtapp.parabox.domain.model.ChatReadPosition

@Entity(
    tableName = "chat_read_position_entity",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["chatId"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ChatReadPositionEntity(
    @PrimaryKey val chatId: Long,
    val anchorMessageId: Long,
    val anchorMessageTimestamp: Long,
    val anchorScrollOffsetPx: Int,
    val atLatest: Boolean,
    val updatedAt: Long,
) {
    fun toChatReadPosition(): ChatReadPosition {
        return ChatReadPosition(
            chatId = chatId,
            anchorMessageId = anchorMessageId,
            anchorMessageTimestamp = anchorMessageTimestamp,
            anchorScrollOffsetPx = anchorScrollOffsetPx,
            atLatest = atLatest,
            updatedAt = updatedAt,
        )
    }

    companion object {
        fun fromChatReadPosition(position: ChatReadPosition): ChatReadPositionEntity {
            return ChatReadPositionEntity(
                chatId = position.chatId,
                anchorMessageId = position.anchorMessageId,
                anchorMessageTimestamp = position.anchorMessageTimestamp,
                anchorScrollOffsetPx = position.anchorScrollOffsetPx,
                atLatest = position.atLatest,
                updatedAt = position.updatedAt,
            )
        }
    }
}
