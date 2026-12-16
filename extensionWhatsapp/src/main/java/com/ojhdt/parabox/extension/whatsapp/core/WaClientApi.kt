package com.ojhdt.parabox.extension.whatsapp.core

import kotlinx.coroutines.flow.SharedFlow
import org.json.JSONObject

data class WaSendRequest(
    val chatJid: String,
    val kind: String, // text, image, video, audio, document, location
    val text: String = "",
    val mentionedJids: List<String> = emptyList(),
    val quotedMessageId: String? = null,
    val quotedParticipantJid: String? = null,
    val quotedText: String? = null,
    val filePath: String? = null,
    val mimetype: String? = null,
    val fileName: String? = null,
    val ptt: Boolean = false,
    val durationSeconds: Int = 0,
    val width: Int = 0,
    val height: Int = 0,
    val latitude: Double? = null,
    val longitude: Double? = null,
    val locationName: String? = null,
    val locationAddress: String? = null,
    val isForwarded: Boolean = false,
    val gifPlayback: Boolean = false,
    val jpegThumbnailB64: String? = null,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("chat_jid", chatJid)
        put("kind", kind)
        put("text", text)
        if (mentionedJids.isNotEmpty()) {
            put("mentioned_jids", org.json.JSONArray(mentionedJids))
        }
        if (!quotedMessageId.isNullOrBlank()) put("quoted_message_id", quotedMessageId)
        if (!quotedParticipantJid.isNullOrBlank()) put("quoted_participant_jid", quotedParticipantJid)
        if (!quotedText.isNullOrBlank()) put("quoted_text", quotedText)
        if (!filePath.isNullOrBlank()) put("file_path", filePath)
        if (!mimetype.isNullOrBlank()) put("mimetype", mimetype)
        if (!fileName.isNullOrBlank()) put("file_name", fileName)
        put("ptt", ptt)
        if (durationSeconds > 0) put("duration_seconds", durationSeconds)
        if (width > 0) put("width", width)
        if (height > 0) put("height", height)
        if (latitude != null) put("latitude", latitude)
        if (longitude != null) put("longitude", longitude)
        if (!locationName.isNullOrBlank()) put("location_name", locationName)
        if (!locationAddress.isNullOrBlank()) put("location_address", locationAddress)
        put("is_forwarded", isForwarded)
        put("gif_playback", gifPlayback)
        if (!jpegThumbnailB64.isNullOrBlank()) put("jpeg_thumbnail_b64", jpegThumbnailB64)
    }
}

data class WaSendResult(
    val ok: Boolean,
    val messageId: String = "",
    val timestampMs: Long = System.currentTimeMillis(),
    val error: String = "",
)

interface WaClientApi {
    fun eventsFor(accountId: String): SharedFlow<WaEvent>

    suspend fun startLoginQr(accountId: String, dataDir: String): Boolean
    suspend fun startLoginPairCode(accountId: String, dataDir: String, phoneNumber: String): Boolean
    suspend fun startSession(accountId: String, dataDir: String): Boolean
    suspend fun stopSession(accountId: String)
    suspend fun logout(accountId: String): Boolean

    suspend fun sendMessage(accountId: String, request: WaSendRequest): WaSendResult
    suspend fun revokeMessage(
        accountId: String,
        chatJid: String,
        messageId: String,
        senderJid: String?,
        fromMe: Boolean,
    ): Boolean

    suspend fun downloadMedia(accountId: String, media: WaMediaMeta, destPath: String): Boolean
    suspend fun listParticipatingGroups(accountId: String): List<WaGroupMetadata>
    suspend fun fetchGroupMetadata(accountId: String, groupJid: String): WaGroupMetadata?
    suspend fun fetchUserInfo(accountId: String, userJid: String): WaContactRecord?
    suspend fun fetchProfilePictureUrl(accountId: String, jid: String): String?
    suspend fun isOnWhatsApp(accountId: String, phoneNumber: String): String?
    suspend fun createGroup(accountId: String, subject: String, participantJids: List<String>): WaGroupMetadata?
    suspend fun markChatRead(accountId: String, chatJid: String, messageIds: List<String>, senderJid: String?): Boolean
}
