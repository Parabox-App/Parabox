package com.ojhdt.parabox.extension.whatsapp.mapper

import java.net.URLDecoder
import java.net.URLEncoder
import java.nio.charset.StandardCharsets

object WaResourceUri {
    private const val PREFIX = "parabox-res://wa/"

    data class Parsed(
        val chatJid: String,
        val messageId: String,
    )

    fun encode(chatJid: String, messageId: String): String {
        val encChat = URLEncoder.encode(chatJid, StandardCharsets.UTF_8.name())
        val encMsg = URLEncoder.encode(messageId, StandardCharsets.UTF_8.name())
        return "$PREFIX$encChat/$encMsg"
    }

    fun decode(resourceId: String): Parsed? {
        if (!resourceId.startsWith(PREFIX)) return null
        val rest = resourceId.removePrefix(PREFIX)
        val idx = rest.indexOf('/')
        if (idx <= 0 || idx >= rest.lastIndex) return null
        return runCatching {
            val chatJid = URLDecoder.decode(rest.substring(0, idx), StandardCharsets.UTF_8.name())
            val msgId = URLDecoder.decode(rest.substring(idx + 1), StandardCharsets.UTF_8.name())
            if (chatJid.isBlank() || msgId.isBlank()) null else Parsed(chatJid, msgId)
        }.getOrNull()
    }
}
