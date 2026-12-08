package com.ojhdtapp.parabox.ui.message.chat

import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageImageStackGrouperTest {

    private fun contact(uid: String, pkg: String = "qq") = Contact(
        name = "User_$uid",
        avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
        pkg = pkg,
        uid = uid,
        connectionId = 1L,
        isFriend = true,
        contactId = uid.hashCode().toLong(),
    )

    private fun image(name: String = "photo.jpg") = ParaboxImage(
        width = 800,
        height = 600,
        fileName = name,
        resourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://example.com/$name"),
    )

    private fun msgItem(
        id: Long,
        senderUid: String,
        timestamp: Long,
        contents: List<ParaboxMessageElement>,
        sentByMe: Boolean = false,
    ): ChatPageUiModel.MessageWithSender {
        val c = contact(senderUid)
        return ChatPageUiModel.MessageWithSender(
            message = Message(
                contents = contents,
                contentTypes = 0,
                contentString = contents.joinToString(" ") { it.contentToString() },
                senderId = c.contactId,
                chatId = 1L,
                timestamp = timestamp,
                sentByMe = sentByMe,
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
    fun threeConsecutiveImageMessagesDoNotStack() {
        // reverseLayout order: index 0 is newest
        val snapshot = listOf<ChatPageUiModel?>(
            msgItem(3, "100", 10_000L, listOf(image("3.jpg"))),
            msgItem(2, "100", 9_000L, listOf(image("2.jpg"))),
            msgItem(1, "100", 8_000L, listOf(image("1.jpg"))),
        )
        val slots = MessageImageStackGrouper.computeCrossMessageStacks(snapshot)
        assertTrue(slots.isEmpty())
    }

    @Test
    fun fourConsecutiveImageMessagesFromSameSenderWithinWindowStackChronologically() {
        val snapshot = listOf<ChatPageUiModel?>(
            msgItem(4, "100", 20_000L, listOf(image("4.jpg"))),
            msgItem(3, "100", 15_000L, listOf(image("3.jpg"))),
            msgItem(2, "100", 12_000L, listOf(image("2.jpg"))),
            msgItem(1, "100", 10_000L, listOf(image("1.jpg"))),
        )
        val slots = MessageImageStackGrouper.computeCrossMessageStacks(snapshot)
        val head = slots[0] as ImageStackSlot.Head
        assertEquals(4, head.images.size)
        assertEquals(listOf("1.jpg", "2.jpg", "3.jpg", "4.jpg"), head.images.map { it.image.fileName })
        assertEquals(3, head.oldestIndexInPaging)
        assertEquals(0, head.newestIndexInPaging)
        assertEquals(ImageStackSlot.Member(0), slots[1])
        assertEquals(ImageStackSlot.Member(0), slots[2])
        assertEquals(ImageStackSlot.Member(0), slots[3])
    }

    @Test
    fun timeGapDividerDifferentSenderAndNonImageBreakStack() {
        val snapshot = listOf<ChatPageUiModel?>(
            // 2 images from 100
            msgItem(10, "100", 200_000L, listOf(image("a.jpg"))),
            msgItem(9, "100", 199_000L, listOf(image("b.jpg"))),
            // > 60s gap breaks run
            msgItem(8, "100", 100_000L, listOf(image("c.jpg"))),
            msgItem(7, "100", 99_000L, listOf(image("d.jpg"))),
            // Divider breaks run
            ChatPageUiModel.Divider(98_000L),
            // Different sender breaks run
            msgItem(6, "200", 97_000L, listOf(image("e.jpg"))),
            msgItem(5, "200", 96_000L, listOf(image("f.jpg"))),
            // Text message breaks run
            msgItem(4, "200", 95_000L, listOf(ParaboxPlainText("hello"), image("g.jpg"))),
            // Animated TGS sticker is excluded from static images
            msgItem(3, "200", 94_000L, listOf(image("sticker.tgs"))),
        )
        val slots = MessageImageStackGrouper.computeCrossMessageStacks(snapshot)
        assertTrue(slots.isEmpty())
        assertFalse(MessageImageStackGrouper.isPureStaticImageMessage(snapshot[7] as ChatPageUiModel.MessageWithSender))
        assertFalse(MessageImageStackGrouper.isPureStaticImageMessage(snapshot[8] as ChatPageUiModel.MessageWithSender))
    }

    @Test
    fun twoAdjacentTwoImageMessagesCombineIntoFourImageStack() {
        val snapshot = listOf<ChatPageUiModel?>(
            msgItem(2, "100", 15_000L, listOf(image("3.jpg"), image("4.jpg"))),
            msgItem(1, "100", 10_000L, listOf(image("1.jpg"), image("2.jpg"))),
        )
        val slots = MessageImageStackGrouper.computeCrossMessageStacks(snapshot)
        val head = slots[0] as ImageStackSlot.Head
        assertEquals(4, head.images.size)
        assertEquals(listOf("1.jpg", "2.jpg", "3.jpg", "4.jpg"), head.images.map { it.image.fileName })
        assertEquals(ImageStackSlot.Member(0), slots[1])
    }

    @Test
    fun extractSingleMessageStaticImagesExcludesAnimatedStickers() {
        val item = msgItem(
            id = 50,
            senderUid = "100",
            timestamp = 10_000L,
            contents = listOf(
                ParaboxPlainText("看看这些照片"),
                image("1.jpg"),
                image("2.png"),
                image("anim.tgs"),
                image("3.jpg"),
                image("4.webp"),
            ),
        )
        val extracted = MessageImageStackGrouper.extractSingleMessageStaticImages(item.message)
        assertEquals(4, extracted.size)
        assertEquals(listOf("1.jpg", "2.png", "3.jpg", "4.webp"), extracted.map { it.image.fileName })
    }
}
