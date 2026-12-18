package com.ojhdtapp.parabox.ui.message.chat

import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatReadPositionHelperTest {

    private fun contact(uid: String = "100") = Contact(
        name = "User_$uid",
        avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
        pkg = "qq",
        uid = uid,
        connectionId = 1L,
        isFriend = true,
        contactId = uid.hashCode().toLong(),
    )

    private fun msg(
        id: Long,
        timestamp: Long,
        chatId: Long = 10L,
        isImage: Boolean = false,
    ): ChatPageUiModel.MessageWithSender {
        val c = contact()
        val contents = if (isImage) {
            listOf(
                ParaboxImage(
                    width = 800,
                    height = 600,
                    fileName = "$id.jpg",
                    resourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://example.com/$id.jpg"),
                )
            )
        } else {
            listOf(ParaboxPlainText("msg $id"))
        }
        return ChatPageUiModel.MessageWithSender(
            message = Message(
                contents = contents,
                contentTypes = 0,
                contentString = "msg $id",
                senderId = c.contactId,
                chatId = chatId,
                timestamp = timestamp,
                sentByMe = false,
                verified = true,
                pkg = c.pkg,
                uid = "u:$id",
                extensionId = 1L,
                messageId = id,
            ),
            sender = c,
        )
    }

    @Test
    fun isSnapshotForChatRejectsForeignChatAndPlaceholders() {
        val chatASnap = listOf<ChatPageUiModel?>(msg(1L, 1000L, chatId = 10L))
        assertTrue(ChatReadPositionHelper.isSnapshotForChat(chatASnap, setOf(10L)))
        assertFalse(ChatReadPositionHelper.isSnapshotForChat(chatASnap, setOf(20L)))
        assertFalse(ChatReadPositionHelper.isSnapshotForChat(listOf(null, null), setOf(10L)))
    }

    @Test
    fun captureAnchorRecordsExactMessageOffsetAndAtLatestFlag() {
        val snapshot = listOf<ChatPageUiModel?>(
            msg(30L, 3000L),
            msg(20L, 2000L),
            msg(10L, 1000L),
        )

        val atLatest = ChatReadPositionHelper.captureAnchor(
            chatId = 10L,
            validChatIds = setOf(10L),
            visibleListIndices = listOf(0, 1),
            firstVisibleItemIndex = 0,
            firstVisibleItemScrollOffset = 12,
            snapshot = snapshot,
            imageStackSlots = emptyMap(),
            atLatestOffsetThresholdPx = 48,
            nowMs = 9999L,
        )
        assertNotNull(atLatest)
        assertEquals(30L, atLatest!!.anchorMessageId)
        assertEquals(3000L, atLatest.anchorMessageTimestamp)
        assertEquals(12, atLatest.anchorScrollOffsetPx)
        assertTrue(atLatest.atLatest)

        val inHistory = ChatReadPositionHelper.captureAnchor(
            chatId = 10L,
            validChatIds = setOf(10L),
            visibleListIndices = listOf(1, 2),
            firstVisibleItemIndex = 1,
            firstVisibleItemScrollOffset = 85,
            snapshot = snapshot,
            imageStackSlots = emptyMap(),
            atLatestOffsetThresholdPx = 48,
            nowMs = 9999L,
        )
        assertNotNull(inHistory)
        assertEquals(20L, inHistory!!.anchorMessageId)
        assertEquals(85, inHistory.anchorScrollOffsetPx)
        assertFalse(inHistory.atLatest)
    }

    @Test
    fun captureAnchorSkipsDividerAndLeadingTransientBubble() {
        val snapshot = listOf<ChatPageUiModel?>(
            msg(30L, 3000L),
            ChatPageUiModel.Divider(2500L),
            msg(20L, 2000L),
        )

        // List index 0 is transient live_recording_audio_bubble; list index 2 is Divider -> falls back to msg 20 with offset 0
        val anchor = ChatReadPositionHelper.captureAnchor(
            chatId = 10L,
            validChatIds = setOf(10L),
            visibleListIndices = listOf(2, 3),
            firstVisibleItemIndex = 2,
            firstVisibleItemScrollOffset = 40,
            snapshot = snapshot,
            imageStackSlots = emptyMap(),
            leadingTransientItemCount = 1,
            nowMs = 9999L,
        )
        assertNotNull(anchor)
        assertEquals(20L, anchor!!.anchorMessageId)
        assertEquals(0, anchor.anchorScrollOffsetPx)
        assertFalse(anchor.atLatest)
    }

    @Test
    fun captureAnchorReturnsNullOnPlaceholder() {
        val snapshot = listOf<ChatPageUiModel?>(
            msg(30L, 3000L),
            null,
            null,
        )
        val anchor = ChatReadPositionHelper.captureAnchor(
            chatId = 10L,
            validChatIds = setOf(10L),
            visibleListIndices = listOf(1, 2),
            firstVisibleItemIndex = 1,
            firstVisibleItemScrollOffset = 0,
            snapshot = snapshot,
            imageStackSlots = emptyMap(),
        )
        assertNull(anchor)
    }

    @Test
    fun captureAndFindAnchorResolveImageStackMemberToHead() {
        val snapshot = listOf<ChatPageUiModel?>(
            msg(4L, 20_000L, isImage = true),
            msg(3L, 15_000L, isImage = true),
            msg(2L, 12_000L, isImage = true),
            msg(1L, 10_000L, isImage = true),
        )
        val slots = MessageImageStackGrouper.computeCrossMessageStacks(snapshot)
        assertTrue(slots[2] is ImageStackSlot.Member)

        val anchor = ChatReadPositionHelper.captureAnchor(
            chatId = 10L,
            validChatIds = setOf(10L),
            visibleListIndices = listOf(2, 3),
            firstVisibleItemIndex = 2,
            firstVisibleItemScrollOffset = 15,
            snapshot = snapshot,
            imageStackSlots = slots,
        )
        assertNotNull(anchor)
        assertEquals(4L, anchor!!.anchorMessageId)
        assertEquals(0, anchor.anchorScrollOffsetPx)

        // Finding member messageId=2 also resolves to head index 0
        assertEquals(0, ChatReadPositionHelper.findAnchorIndexInSnapshot(snapshot, slots, 2L))
    }

    @Test
    fun computeNextProbeIndexMovesInCorrectTimestampDirectionAndStopsOnStraddle() {
        // Descending timestamps: index 0 is newest (ts=10000), index 49 is oldest (ts=5100)
        val snapshot = (0 until 50).map<Int, ChatPageUiModel?> { idx ->
            msg(id = (100 - idx).toLong(), timestamp = 10_000L - idx * 100L)
        }

        // Window around index 10 has timestamps 10000..7000; target is older (ts=4000) -> probe forward (+20 -> 30)
        assertEquals(
            30,
            ChatReadPositionHelper.computeNextProbeIndex(
                snapshot = snapshot,
                currentProbeIndex = 10,
                anchorTimestamp = 4000L,
                totalItemCount = 50,
                stepSize = 20,
            )
        )

        // Window around index 40 has timestamps 8000..5100; target is newer (ts=9500) -> probe backward (-20 -> 20)
        assertEquals(
            20,
            ChatReadPositionHelper.computeNextProbeIndex(
                snapshot = snapshot,
                currentProbeIndex = 40,
                anchorTimestamp = 9500L,
                totalItemCount = 50,
                stepSize = 20,
            )
        )

        // Window around index 10 straddles ts=8500 -> returns null (message missing/deleted)
        assertNull(
            ChatReadPositionHelper.computeNextProbeIndex(
                snapshot = snapshot,
                currentProbeIndex = 10,
                anchorTimestamp = 8500L,
                totalItemCount = 50,
                stepSize = 20,
            )
        )
    }
}
