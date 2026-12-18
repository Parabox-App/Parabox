package com.ojhdtapp.parabox.domain.model

data class ChatReadPosition(
    val chatId: Long,
    val anchorMessageId: Long,
    val anchorMessageTimestamp: Long,
    val anchorScrollOffsetPx: Int,
    val atLatest: Boolean,
    val updatedAt: Long,
)
