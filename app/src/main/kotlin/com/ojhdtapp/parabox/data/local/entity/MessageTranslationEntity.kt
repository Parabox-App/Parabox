package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "message_translation_entity",
    primaryKeys = ["messageId", "targetLang"],
    foreignKeys = [
        ForeignKey(
            entity = MessageEntity::class,
            parentColumns = ["messageId"],
            childColumns = ["messageId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["chatId", "targetLang"]),
        Index(value = ["messageId"]),
    ],
)
data class MessageTranslationEntity(
    val messageId: Long,
    val chatId: Long,
    val sourceLang: String,
    val targetLang: String,
    val translatedText: String,
    val engine: Int,
    val isVisible: Boolean = true,
    val updatedAt: Long = System.currentTimeMillis(),
) {
    companion object {
        const val ENGINE_ML_KIT = 0
        const val ENGINE_CLOUD_GEMINI = 1
    }
}
