package com.ojhdt.parabox.extension.whatsapp.core

import org.json.JSONObject

data class WaMediaMeta(
    val mediaType: String, // "image" | "video" | "audio" | "document" | "sticker"
    val directPath: String = "",
    val mediaKeyB64: String = "",
    val fileEncSha256B64: String = "",
    val fileSha256B64: String = "",
    val fileLength: Long = 0L,
    val mimetype: String = "",
    val fileName: String = "",
    val width: Int = 0,
    val height: Int = 0,
    val durationSeconds: Long = 0L,
    val ptt: Boolean = false,
) {
    fun toJson(): JSONObject = JSONObject().apply {
        put("media_type", mediaType)
        put("direct_path", directPath)
        put("media_key_b64", mediaKeyB64)
        put("file_enc_sha256_b64", fileEncSha256B64)
        put("file_sha256_b64", fileSha256B64)
        put("file_length", fileLength)
        put("mimetype", mimetype)
        put("file_name", fileName)
        put("width", width)
        put("height", height)
        put("duration_seconds", durationSeconds)
        put("ptt", ptt)
    }

    companion object {
        fun fromJson(obj: JSONObject?): WaMediaMeta? {
            if (obj == null) return null
            val type = obj.optString("media_type").ifBlank { return null }
            return WaMediaMeta(
                mediaType = type,
                directPath = obj.optString("direct_path"),
                mediaKeyB64 = obj.optString("media_key_b64"),
                fileEncSha256B64 = obj.optString("file_enc_sha256_b64"),
                fileSha256B64 = obj.optString("file_sha256_b64"),
                fileLength = obj.optLong("file_length", 0L),
                mimetype = obj.optString("mimetype"),
                fileName = obj.optString("file_name"),
                width = obj.optInt("width", 0),
                height = obj.optInt("height", 0),
                durationSeconds = obj.optLong("duration_seconds", 0L),
                ptt = obj.optBoolean("ptt", false),
            )
        }
    }
}

data class WaQuoteMeta(
    val stanzaId: String,
    val participantJid: String = "",
    val text: String = "",
)

data class WaLocationMeta(
    val latitude: Double,
    val longitude: Double,
    val name: String = "",
    val address: String = "",
)

data class WaWireMessage(
    val id: String,
    val chatJid: String,
    val senderJid: String,
    val senderName: String = "",
    val chatName: String = "",
    val isGroup: Boolean = false,
    val fromMe: Boolean = false,
    val timestampMs: Long,
    val kind: String, // text, image, video, audio, document, sticker, location, poll, contact, call, unsupported
    val text: String = "",
    val mentionedJids: List<String> = emptyList(),
    val media: WaMediaMeta? = null,
    val quote: WaQuoteMeta? = null,
    val location: WaLocationMeta? = null,
    val isForwarded: Boolean = false,
    val rawJson: String = "",
)

data class WaChatRecord(
    val jid: String,
    val name: String,
    val isGroup: Boolean,
    val lastTimestampMs: Long = 0L,
    val avatarUrl: String = "",
)

data class WaContactRecord(
    val jid: String,
    val name: String,
    val pushName: String = "",
    val phone: String = "",
    val avatarUrl: String = "",
)

data class WaGroupMetadata(
    val jid: String,
    val subject: String,
    val participantJids: List<String> = emptyList(),
    val avatarUrl: String = "",
)

sealed interface WaEvent {
    data class QrCode(val code: String, val timeoutSeconds: Int) : WaEvent
    data class PairCode(val code: String, val timeoutSeconds: Int) : WaEvent
    data class PairSuccess(val jid: String, val pushName: String) : WaEvent
    data class Connected(val jid: String, val pushName: String) : WaEvent
    data class Disconnected(val reason: String) : WaEvent
    data class LoggedOut(val reason: String) : WaEvent
    data class RestrictionError(val reason: String) : WaEvent
    data class MessageReceived(val message: WaWireMessage, val isHistorySync: Boolean = false) : WaEvent
    data class MessageRevoked(val chatJid: String, val messageId: String) : WaEvent
    data class HistoryChatsSynced(val chats: List<WaChatRecord>, val contacts: List<WaContactRecord>) : WaEvent
    data class GroupUpdated(val group: WaGroupMetadata) : WaEvent
    data class ContactUpdated(val contact: WaContactRecord) : WaEvent
    data class Error(val message: String) : WaEvent
}
