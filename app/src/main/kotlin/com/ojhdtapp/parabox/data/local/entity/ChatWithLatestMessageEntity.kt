package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Embedded
import androidx.room.Relation
import com.ojhdtapp.parabox.data.local.entity.ChatEntity
import com.ojhdtapp.parabox.data.local.entity.MessageEntity
import com.ojhdtapp.parabox.domain.model.ChatWithLatestMessage

data class ChatWithLatestMessageEntity(
    @Embedded
    val chat: ChatEntity,
    @Relation(parentColumn = "latestMessageId", entityColumn = "messageId")
    val message: MessageEntity?,
    @Relation(parentColumn = "chatId", entityColumn = "chatId")
    val draft: ChatDraftEntity? = null,
){
    fun toChatWithLatestMessage() : ChatWithLatestMessage{
        return ChatWithLatestMessage(
            chat = chat.toChat(),
            message = message?.toMessage(),
            draft = draft?.toChatDraft()?.takeUnless { it.isEmpty },
        )
    }
}
