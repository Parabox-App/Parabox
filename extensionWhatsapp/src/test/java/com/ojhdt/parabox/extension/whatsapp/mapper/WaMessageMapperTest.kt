package com.ojhdt.parabox.extension.whatsapp.mapper

import com.ojhdt.parabox.extension.whatsapp.core.WaLocationMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaMediaMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaQuoteMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaWireMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxLocation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaMessageMapperTest {

    @Test
    fun uuidRoundTripHandlesSpecialCharacters() {
        val chatJid = "120363000000000000@g.us"
        val msgId = "3EB0C123:456"
        val encoded = WaMessageMapper.encodeUuid(chatJid, msgId)
        val decoded = WaMessageMapper.decodeUuid(encoded)
        assertNotNull(decoded)
        assertEquals(chatJid, decoded?.chatJid)
        assertEquals(msgId, decoded?.messageId)
        assertNull(WaMessageMapper.decodeUuid("invalid"))
    }

    @Test
    fun chatTypeClassificationAndJidNormalization() {
        assertEquals(ParaboxChat.TYPE_GROUP, WaMessageMapper.chatTypeForJid("120363@g.us"))
        assertEquals(ParaboxChat.TYPE_PRIVATE, WaMessageMapper.chatTypeForJid("8613800138000@s.whatsapp.net"))
        assertEquals(ParaboxChat.TYPE_OTHER, WaMessageMapper.chatTypeForJid("12345@newsletter"))
        assertEquals("8613800138000@s.whatsapp.net", WaMessageMapper.stripDeviceFromJid("8613800138000:12@s.whatsapp.net"))
        assertEquals("8613800138000", WaMessageMapper.phoneFromJid("8613800138000:12@s.whatsapp.net"))
    }

    @Test
    fun mapsMentionsAndQuoteReplyToParaboxElements() = runTest {
        val wire = WaWireMessage(
            id = "M1",
            chatJid = "120363@g.us",
            senderJid = "8613900000001@s.whatsapp.net",
            senderName = "Bob",
            chatName = "Dev Group",
            isGroup = true,
            fromMe = false,
            timestampMs = 1700000000L, // seconds -> normalized to ms
            kind = "text",
            text = "Hello @8613900000002 how are you?",
            mentionedJids = listOf("8613900000002@s.whatsapp.net"),
            quote = WaQuoteMeta(stanzaId = "ORIG_1", participantJid = "8613900000002@s.whatsapp.net", text = "Previous"),
        )

        val msg = WaMessageMapper.toReceiveMessage(
            wire = wire,
            chatName = "Dev Group",
            senderName = "Bob",
            resolveName = { if (it.startsWith("8613900000002")) "Carol" else it },
        )

        assertEquals(1700000000000L, msg.timestamp)
        assertTrue(msg.contents[0] is ParaboxQuoteReply)
        val quote = msg.contents[0] as ParaboxQuoteReply
        assertEquals(WaMessageMapper.encodeUuid("120363@g.us", "ORIG_1"), quote.id)

        assertTrue(msg.contents[1] is ParaboxAnnotatedText)
        val annotated = msg.contents[1] as ParaboxAnnotatedText
        val atEl = annotated.list.filterIsInstance<ParaboxAt>().firstOrNull()
        assertNotNull(atEl)
        assertEquals("Carol", atEl?.target?.basicInfo?.name)
    }

    @Test
    fun mapsImageWithCaptionAndLocation() = runTest {
        val imgWire = WaWireMessage(
            id = "IMG1",
            chatJid = "8613900000001@s.whatsapp.net",
            senderJid = "8613900000001@s.whatsapp.net",
            timestampMs = 1700000005000L,
            kind = "image",
            text = "Look!",
            media = WaMediaMeta(mediaType = "image", width = 800, height = 600, fileName = "pic.jpg"),
        )
        val imgMsg = WaMessageMapper.toReceiveMessage(
            wire = imgWire,
            chatName = "Bob",
            senderName = "Bob",
            resolveMedia = { ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("parabox-res://wa/a/b") },
        )
        assertTrue(imgMsg.contents[0] is ParaboxImage)
        assertTrue(imgMsg.contents[1] is ParaboxPlainText)
        assertEquals("Look!", (imgMsg.contents[1] as ParaboxPlainText).text)

        val locWire = WaWireMessage(
            id = "LOC1",
            chatJid = "8613900000001@s.whatsapp.net",
            senderJid = "8613900000001@s.whatsapp.net",
            timestampMs = 1700000006000L,
            kind = "location",
            location = WaLocationMeta(31.2304, 121.4737, "Shanghai", "China"),
        )
        val locMsg = WaMessageMapper.toReceiveMessage(locWire, "Bob", "Bob")
        assertTrue(locMsg.contents[0] is ParaboxLocation)
        assertEquals(31.2304, (locMsg.contents[0] as ParaboxLocation).latitude, 0.0001)
    }

    @Test
    fun gifDetectionAndEvenDimensionRounding() {
        val tmp = java.nio.file.Files.createTempFile("wa_gif_test_", ".bin").toFile()
        tmp.writeBytes("GIF89a\u0001\u0000".toByteArray(Charsets.US_ASCII))
        assertTrue(WaGifTranscoder.isGifFile(tmp, "application/octet-stream", "noext"))
        assertTrue(WaGifTranscoder.isGifFile(tmp, "image/gif", null))
        tmp.delete()

        val (w, h) = WaGifTranscoder.computeEvenDimensions(1001, 501, 720)
        assertEquals(0, w % 2)
        assertEquals(0, h % 2)
        assertTrue(w <= 720 && h <= 720)
    }
}
