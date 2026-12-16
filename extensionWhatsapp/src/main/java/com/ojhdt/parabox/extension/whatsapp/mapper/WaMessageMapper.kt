package com.ojhdt.parabox.extension.whatsapp.mapper

import com.ojhdt.parabox.extension.whatsapp.core.WaWireMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.ReceiveMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxUnsupported
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object WaMessageMapper {
    private const val UUID_PREFIX = "wa:"

    data class ParsedUuid(
        val chatJid: String,
        val messageId: String,
    )

    fun encodeUuid(chatJid: String, messageId: String): String {
        val encChat = URLEncoder.encode(chatJid, StandardCharsets.UTF_8.name())
        val encMsg = URLEncoder.encode(messageId, StandardCharsets.UTF_8.name())
        return "$UUID_PREFIX$encChat:$encMsg"
    }

    fun decodeUuid(uuid: String): ParsedUuid? {
        if (!uuid.startsWith(UUID_PREFIX)) return null
        val rest = uuid.removePrefix(UUID_PREFIX)
        val idx = rest.indexOf(':')
        if (idx <= 0 || idx >= rest.lastIndex) return null
        return runCatching {
            val chatJid = URLDecoder.decode(rest.substring(0, idx), StandardCharsets.UTF_8.name())
            val msgId = URLDecoder.decode(rest.substring(idx + 1), StandardCharsets.UTF_8.name())
            if (chatJid.isBlank() || msgId.isBlank()) null else ParsedUuid(chatJid, msgId)
        }.getOrNull()
    }

    fun chatTypeForJid(jid: String): Int = when {
        jid.endsWith("@g.us") -> ParaboxChat.TYPE_GROUP
        jid.endsWith("@newsletter") || jid.endsWith("@broadcast") -> ParaboxChat.TYPE_OTHER
        else -> ParaboxChat.TYPE_PRIVATE
    }

    fun stripDeviceFromJid(jid: String): String {
        val atIdx = jid.indexOf('@')
        if (atIdx <= 0) return jid
        val userPart = jid.substring(0, atIdx).substringBefore(':')
        val serverPart = jid.substring(atIdx)
        return "$userPart$serverPart"
    }

    fun phoneFromJid(jid: String): String =
        jid.substringBefore('@').substringBefore(':')

    fun normalizeTimestampMs(raw: Long): Long = when {
        raw <= 0L -> System.currentTimeMillis()
        raw < 10_000_000_000L -> raw * 1000L
        else -> raw
    }

    fun mapContentTypeToKind(contentType: Int): String? = when (contentType) {
        ParaboxMessageElement.Companion.TYPE.PLAIN_TEXT.ordinal,
        ParaboxMessageElement.Companion.TYPE.ANNOTATED_TEXT.ordinal -> "text"
        ParaboxMessageElement.Companion.TYPE.IMAGE.ordinal -> "image"
        ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal -> "video"
        ParaboxMessageElement.Companion.TYPE.AUDIO.ordinal -> "audio"
        ParaboxMessageElement.Companion.TYPE.FILE.ordinal -> "document"
        ParaboxMessageElement.Companion.TYPE.LOCATION.ordinal -> "location"
        else -> null
    }

    suspend fun toReceiveMessage(
        wire: WaWireMessage,
        chatName: String,
        senderName: String,
        chatAvatar: ParaboxResourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
        senderAvatar: ParaboxResourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
        resolveName: (String) -> String = { phoneFromJid(it) },
        resolveMedia: suspend (WaWireMessage) -> ParaboxResourceInfo = { ParaboxResourceInfo.ParaboxEmptyInfo },
    ): ReceiveMessage {
        val elements = mutableListOf<ParaboxMessageElement>()

        wire.quote?.let { q ->
            val quoteSenderJid = q.participantJid.ifBlank { wire.chatJid }
            val quoteSenderName = resolveName(quoteSenderJid)
            val quoteBody = q.text.ifBlank { "[Message]" }
            elements.add(
                ParaboxQuoteReply(
                    sender = ParaboxContact(
                        basicInfo = ParaboxBasicInfo(name = quoteSenderName, avatar = ParaboxResourceInfo.ParaboxEmptyInfo),
                        uid = quoteSenderJid,
                    ),
                    timestamp = null,
                    id = encodeUuid(wire.chatJid, q.stanzaId),
                    messages = listOf(ParaboxPlainText(quoteBody)),
                )
            )
        }

        when (wire.kind) {
            "text" -> {
                elements.addAll(buildTextElements(wire.text, wire.mentionedJids, resolveName))
            }
            "image", "sticker" -> {
                val res = resolveMedia(wire)
                val media = wire.media
                elements.add(
                    ParaboxImage(
                        width = media?.width ?: 0,
                        height = media?.height ?: 0,
                        fileName = media?.fileName?.ifBlank { null },
                        resourceInfo = res,
                    )
                )
                if (wire.text.isNotBlank()) {
                    elements.addAll(buildTextElements(wire.text, wire.mentionedJids, resolveName))
                }
            }
            "audio" -> {
                val res = resolveMedia(wire)
                val media = wire.media
                elements.add(
                    ParaboxAudio(
                        length = (media?.durationSeconds ?: 0L) * 1000L,
                        fileName = media?.fileName?.ifBlank { null },
                        fileSize = media?.fileLength ?: 0L,
                        resourceInfo = res,
                    )
                )
            }
            "video" -> {
                val res = resolveMedia(wire)
                val media = wire.media
                elements.add(
                    ParaboxVideo(
                        length = (media?.durationSeconds ?: 0L) * 1000L,
                        fileName = media?.fileName?.ifBlank { null },
                        fileSize = media?.fileLength ?: 0L,
                        resourceInfo = res,
                        width = media?.width ?: 0,
                        height = media?.height ?: 0,
                        mimeType = media?.mimetype?.ifBlank { null },
                    )
                )
                if (wire.text.isNotBlank()) {
                    elements.addAll(buildTextElements(wire.text, wire.mentionedJids, resolveName))
                }
            }
            "document" -> {
                val res = resolveMedia(wire)
                val media = wire.media
                val fname = media?.fileName?.ifBlank { "file" } ?: "file"
                val ext = fname.substringAfterLast('.', "")
                elements.add(
                    ParaboxFile(
                        name = fname,
                        extension = ext,
                        size = media?.fileLength ?: 0L,
                        lastModifiedTime = normalizeTimestampMs(wire.timestampMs),
                        resourceInfo = res,
                    )
                )
                if (wire.text.isNotBlank()) {
                    elements.addAll(buildTextElements(wire.text, wire.mentionedJids, resolveName))
                }
            }
            "location" -> {
                val loc = wire.location
                if (loc != null) {
                    elements.add(
                        ParaboxLocation(
                            latitude = loc.latitude,
                            longitude = loc.longitude,
                            name = loc.name.ifBlank { null },
                            description = loc.address.ifBlank { null },
                        )
                    )
                } else {
                    elements.add(ParaboxPlainText(wire.text.ifBlank { "[Location]" }))
                }
            }
            "poll", "contact", "call" -> {
                elements.add(ParaboxPlainText(wire.text.ifBlank { "[${wire.kind}]" }))
            }
            else -> {
                if (wire.text.isNotBlank()) {
                    elements.add(ParaboxPlainText(wire.text))
                } else {
                    elements.add(ParaboxUnsupported)
                }
            }
        }

        if (elements.isEmpty()) {
            elements.add(ParaboxUnsupported)
        }

        val normalizedSenderJid = stripDeviceFromJid(wire.senderJid.ifBlank { wire.chatJid })
        val resolvedSenderName = senderName.ifBlank { phoneFromJid(normalizedSenderJid) }
        val resolvedChatName = chatName.ifBlank { phoneFromJid(wire.chatJid) }

        return ReceiveMessage(
            contents = elements,
            sender = ParaboxContact(
                basicInfo = ParaboxBasicInfo(name = resolvedSenderName, avatar = senderAvatar),
                uid = normalizedSenderJid,
            ),
            chat = ParaboxChat(
                basicInfo = ParaboxBasicInfo(name = resolvedChatName, avatar = chatAvatar),
                type = chatTypeForJid(wire.chatJid),
                uid = wire.chatJid,
            ),
            timestamp = normalizeTimestampMs(wire.timestampMs),
            uuid = encodeUuid(wire.chatJid, wire.id),
            sentByMe = wire.fromMe,
        )
    }

    private fun buildTextElements(
        text: String,
        mentionedJids: List<String>,
        resolveName: (String) -> String,
    ): List<ParaboxMessageElement> {
        if (text.isEmpty()) return emptyList()
        if (mentionedJids.isEmpty()) return listOf(ParaboxPlainText(text))

        val items = mutableListOf<ParaboxText>()
        val tokenToJid = mentionedJids.associateBy { "@${phoneFromJid(it)}" }
        val regex = Regex(tokenToJid.keys.joinToString("|") { Regex.escape(it) })
        var cursor = 0
        for (match in regex.findAll(text)) {
            if (match.range.first > cursor) {
                items.add(ParaboxPlainText(text.substring(cursor, match.range.first)))
            }
            val jid = tokenToJid[match.value]
            if (jid != null) {
                items.add(
                    ParaboxAt(
                        ParaboxContact(
                            basicInfo = ParaboxBasicInfo(
                                name = resolveName(jid),
                                avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
                            ),
                            uid = jid,
                        )
                    )
                )
            } else {
                items.add(ParaboxPlainText(match.value))
            }
            cursor = match.range.last + 1
        }
        if (cursor < text.length) {
            items.add(ParaboxPlainText(text.substring(cursor)))
        }
        return if (items.size == 1 && items.first() is ParaboxPlainText) {
            items
        } else {
            listOf(ParaboxAnnotatedText(items))
        }
    }
}
