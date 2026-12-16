package com.ojhdt.parabox.extension.whatsapp

import com.ojhdt.parabox.extension.whatsapp.core.WaEvent
import com.ojhdt.parabox.extension.whatsapp.core.WaGroupMetadata
import com.ojhdt.parabox.extension.whatsapp.core.WaMediaMeta
import com.ojhdt.parabox.extension.whatsapp.core.WaWireMessage
import com.ojhdt.parabox.extension.whatsapp.mapper.WaMessageMapper
import com.ojhdt.parabox.extension.whatsapp.mapper.WaResourceUri
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.ReceiveMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.SendMessage
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxConnectionStatus
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSession
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxSessionEmitter
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.test.runTest
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class WaSessionTest {

    private class RecordingEmitter : ParaboxSessionEmitter {
        val messages = mutableListOf<Pair<ReceiveMessage, Boolean>>()
        val recalls = mutableListOf<String>()
        val statuses = mutableListOf<ParaboxConnectionStatus>()

        override suspend fun emitMessage(message: ReceiveMessage, isBackfill: Boolean): ParaboxResult {
            messages.add(message to isBackfill)
            return ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG)
        }

        override suspend fun emitRecall(messageUuid: String): ParaboxResult {
            recalls.add(messageUuid)
            return ParaboxResult(ParaboxResult.SUCCESS, ParaboxResult.SUCCESS_MSG)
        }

        override fun emitStatus(status: ParaboxConnectionStatus) {
            statuses.add(status)
        }
    }

    private fun attachSession(session: WaSession, scope: CoroutineScope, emitter: ParaboxSessionEmitter) {
        val attachMethod = ParaboxSession::class.java.getDeclaredMethod(
            "attach\$Parabox_Development_Kit_debug",
            CoroutineScope::class.java,
            ParaboxSessionEmitter::class.java,
        )
        attachMethod.isAccessible = true
        attachMethod.invoke(session, scope, emitter)
    }

    @Test
    fun sessionLifecycleReceiveSendRecallForwardSearchAndStream() = runTest {
        val (coordinator, api, mediaBridge) = createTestHarness()
        val accountId = "wa_sess01"
        coordinator.storage.getSessionDbFile(accountId).writeBytes(byteArrayOf(1, 2, 3))
        api.groupsByJid["120363@g.us"] = WaGroupMetadata(
            jid = "120363@g.us",
            subject = "Team Chat",
            participantJids = listOf("8613800000001@s.whatsapp.net", "8613800000002@s.whatsapp.net"),
        )

        val extra = JSONObject().apply {
            put(WaExtensionProvider.KEY_ACCOUNT_ID, accountId)
            put(WaExtensionProvider.KEY_ACCOUNT_JID, "8613800138000@s.whatsapp.net")
            put(WaExtensionProvider.KEY_ACCOUNT_PHONE, "8613800138000")
            put(WaExtensionProvider.KEY_ACCOUNT_PUSH_NAME, "TestMe")
            put(WaExtensionProvider.KEY_AUTO_DOWNLOAD_MEDIA, true)
            put(WaExtensionProvider.KEY_MARK_READ_ON_OPEN, true)
        }

        val session = WaSession("s1", extra, "com.ojhdtapp.parabox", coordinator, mediaBridge)
        val scope = CoroutineScope(SupervisorJob() + Dispatchers.Unconfined)
        val emitter = RecordingEmitter()
        attachSession(session, scope, emitter)

        assertTrue(session.onInitialize())
        assertTrue(session.status.value is ParaboxConnectionStatus.Active)

        // Incoming message -> emitted and indexed
        api.emit(
            accountId,
            WaEvent.MessageReceived(
                WaWireMessage(
                    id = "IN_1",
                    chatJid = "120363@g.us",
                    senderJid = "8613800000001@s.whatsapp.net",
                    senderName = "Alice",
                    chatName = "Team Chat",
                    isGroup = true,
                    fromMe = false,
                    timestampMs = 1700000001000L,
                    kind = "text",
                    text = "Hello Parabox keyword",
                )
            ),
        )
        delay(50)
        assertEquals(1, emitter.messages.size)
        val inUuid = WaMessageMapper.encodeUuid("120363@g.us", "IN_1")
        assertEquals(inUuid, emitter.messages[0].first.uuid)

        // Search finds indexed message
        val found = session.onSearchMessages("120363@g.us", "keyword")
        assertEquals(1, found.size)
        assertEquals(inUuid, found[0].uuid)

        // Chat focus triggers read receipt
        session.onChatFocusChanged("120363@g.us", true)
        assertEquals(1, api.readCalls.size)
        assertEquals(listOf("IN_1"), api.readCalls[0].second)

        // Send message with Quote + @All (expands group members) + @target
        val groupChat = ParaboxChat(ParaboxBasicInfo("Team Chat", ParaboxResourceInfo.ParaboxEmptyInfo), ParaboxChat.TYPE_GROUP, "120363@g.us")
        val sendRes = session.onSendMessage(
            SendMessage(
                contents = listOf(
                    ParaboxQuoteReply(
                        sender = ParaboxContact(ParaboxBasicInfo("Alice", ParaboxResourceInfo.ParaboxEmptyInfo), "8613800000001@s.whatsapp.net"),
                        timestamp = null,
                        id = inUuid,
                        messages = listOf(ParaboxPlainText("Hello")),
                    ),
                    ParaboxAtAll,
                    ParaboxAt(ParaboxContact(ParaboxBasicInfo("Bob", ParaboxResourceInfo.ParaboxEmptyInfo), "8613800000002@s.whatsapp.net")),
                    ParaboxPlainText("check this"),
                ),
                chat = groupChat,
                timestamp = System.currentTimeMillis(),
                uuid = "local_1",
            )
        )
        assertEquals(ParaboxResult.SUCCESS, sendRes.code)
        assertEquals("IN_1", api.sentRequests.last().quotedMessageId)
        assertTrue(api.sentRequests.last().mentionedJids.contains("8613800000001@s.whatsapp.net"))
        assertTrue(api.sentRequests.last().mentionedJids.contains("8613800000002@s.whatsapp.net"))

        // Forward (even with asMergedForward=true, degrades cleanly to individual forwarded send)
        val targetChat = ParaboxChat(ParaboxBasicInfo("Target", ParaboxResourceInfo.ParaboxEmptyInfo), ParaboxChat.TYPE_PRIVATE, "8613900000099@s.whatsapp.net")
        val fwdRes = session.onForwardMessages(targetChat, "120363@g.us", listOf(inUuid), asMergedForward = true)
        assertEquals(ParaboxResult.SUCCESS, fwdRes.code)
        assertTrue(api.sentRequests.last().isForwarded)

        // Recall
        val recallRes = session.onRecallMessage(sendRes.messageUuid!!)
        assertEquals(ParaboxResult.SUCCESS, recallRes.code)
        assertEquals(1, api.revokedCalls.size)

        // Create group chat
        val (createRes, createdChat) = session.onCreateChat(listOf("8613800000001", "8613800000002"), "New WA Group")
        assertEquals(ParaboxResult.SUCCESS, createRes.code)
        assertNotNull(createdChat)
        assertEquals(ParaboxChat.TYPE_GROUP, createdChat?.type)

        // StreamResource
        api.emit(
            accountId,
            WaEvent.MessageReceived(
                WaWireMessage(
                    id = "MEDIA_1",
                    chatJid = "120363@g.us",
                    senderJid = "8613800000001@s.whatsapp.net",
                    timestampMs = 1700000002000L,
                    kind = "image",
                    media = WaMediaMeta(mediaType = "image", mimetype = "image/jpeg", fileLength = 20L),
                )
            ),
        )
        delay(50)
        val chunks = session.onStreamResource(WaResourceUri.encode("120363@g.us", "MEDIA_1"), 0L, 0L).toList()
        assertTrue(chunks.isNotEmpty())
        assertTrue(chunks.last().eof)
        assertEquals("hello-stream-payload", chunks.joinToString("") { it.data.toStringUtf8() })

        // Self basic info
        val selfInfo = session.onGetUserBasicInfo(ParaboxSession.SELF_USER_ID)
        assertEquals("TestMe", selfInfo?.name)

        // Send GIF image -> automatically routed as VideoMessage with gifPlayback=true & video/mp4
        val gifRes = session.onSendMessage(
            SendMessage(
                contents = listOf(
                    ParaboxImage(
                        width = 320,
                        height = 240,
                        fileName = "funny.gif",
                        resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
                    )
                ),
                chat = targetChat,
                timestamp = System.currentTimeMillis(),
                uuid = "local_gif_1",
            )
        )
        assertEquals(ParaboxResult.SUCCESS, gifRes.code)
        val gifReq = api.sentRequests.last()
        assertEquals("video", gifReq.kind)
        assertEquals("video/mp4", gifReq.mimetype)
        assertTrue(gifReq.gifPlayback)
        assertEquals("AQID", gifReq.jpegThumbnailB64)

        session.onClose()
        scope.cancel()
    }
}
