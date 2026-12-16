package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey
import com.ojhdtapp.parabox.domain.model.ChatDraft
import com.ojhdtapp.parabox.domain.model.ChatDraftHelper

@Entity(
    tableName = "chat_draft_entity",
    foreignKeys = [
        ForeignKey(
            entity = ChatEntity::class,
            parentColumns = ["chatId"],
            childColumns = ["chatId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
)
data class ChatDraftEntity(
    @PrimaryKey val chatId: Long,
    val text: String,
    val quoteReplyMessageId: Long?,
    val quoteReplySenderName: String?,
    val quoteReplyPreview: String?,
    val atMentionsJson: String,
    val updatedAt: Long,
) {
    fun toChatDraft(): ChatDraft {
        return ChatDraft(
            chatId = chatId,
            text = text,
            quoteReplyMessageId = quoteReplyMessageId,
            quoteReplySenderName = quoteReplySenderName,
            quoteReplyPreview = quoteReplyPreview,
            atMentions = ChatDraftHelper.decodeMentions(atMentionsJson),
            updatedAt = updatedAt,
        )
    }

    companion object {
        fun fromChatDraft(draft: ChatDraft): ChatDraftEntity {
            return ChatDraftEntity(
                chatId = draft.chatId,
                text = draft.text,
                quoteReplyMessageId = draft.quoteReplyMessageId,
                quoteReplySenderName = draft.quoteReplySenderName,
                quoteReplyPreview = draft.quoteReplyPreview,
                atMentionsJson = ChatDraftHelper.encodeMentions(draft.atMentions),
                updatedAt = draft.updatedAt,
            )
        }
    }
}
