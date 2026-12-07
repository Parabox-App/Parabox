package com.ojhdtapp.parabox.domain.service.forward

import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxQuoteReply
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxUnsupported
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageForwardHelperTest {

    @Test
    fun transformMentionElement_keepsMentionForSameExtension() {
        val at = ParaboxAt(
            target = ParaboxContact(
                basicInfo = ParaboxBasicInfo("Alice", ParaboxResourceInfo.ParaboxEmptyInfo),
                uid = "u_alice",
            )
        )
        assertEquals(at, MessageForwardHelper.transformMentionElement(at, isCrossExtension = false))
        assertEquals(ParaboxAtAll, MessageForwardHelper.transformMentionElement(ParaboxAtAll, isCrossExtension = false))
    }

    @Test
    fun transformMentionElement_degradesToPlainTextForCrossExtension() {
        val namedAt = ParaboxAt(
            target = ParaboxContact(
                basicInfo = ParaboxBasicInfo("Alice", ParaboxResourceInfo.ParaboxEmptyInfo),
                uid = "u_alice",
            )
        )
        val unnamedAt = ParaboxAt(
            target = ParaboxContact(
                basicInfo = ParaboxBasicInfo("", ParaboxResourceInfo.ParaboxEmptyInfo),
                uid = "u_42",
            )
        )
        assertEquals(
            ParaboxPlainText("@Alice"),
            MessageForwardHelper.transformMentionElement(namedAt, isCrossExtension = true),
        )
        assertEquals(
            ParaboxPlainText("@u_42"),
            MessageForwardHelper.transformMentionElement(unnamedAt, isCrossExtension = true),
        )
        assertEquals(
            ParaboxPlainText("@全体成员"),
            MessageForwardHelper.transformMentionElement(ParaboxAtAll, isCrossExtension = true),
        )
    }

    @Test
    fun buildMergedForward_sortsChronologicallyAndStripsUnsupportedElements() {
        val alice = ParaboxContact(
            basicInfo = ParaboxBasicInfo("Alice", ParaboxResourceInfo.ParaboxEmptyInfo),
            uid = "u1",
        )
        val bob = ParaboxContact(
            basicInfo = ParaboxBasicInfo("Bob", ParaboxResourceInfo.ParaboxEmptyInfo),
            uid = "u2",
        )
        val laterMsg = Message(
            contents = listOf(
                ParaboxQuoteReply(sender = alice, timestamp = 100L, id = "q1", messages = listOf(ParaboxPlainText("hi"))),
                ParaboxPlainText("second"),
                ParaboxUnsupported,
            ),
            contentTypes = 0,
            contentString = "second",
            senderId = 2L,
            chatId = 10L,
            timestamp = 2000L,
            sentByMe = false,
            verified = true,
            pkg = "pkg",
            uid = "m2",
            extensionId = 1L,
            messageId = 20L,
        )
        val earlierMsg = Message(
            contents = listOf(ParaboxPlainText("first")),
            contentTypes = 0,
            contentString = "first",
            senderId = 1L,
            chatId = 10L,
            timestamp = 1000L,
            sentByMe = false,
            verified = true,
            pkg = "pkg",
            uid = "m1",
            extensionId = 1L,
            messageId = 10L,
        )

        val forward = MessageForwardHelper.buildMergedForward(
            messages = listOf(laterMsg, earlierMsg),
            senderLookup = mapOf(1L to alice, 2L to bob),
            sourceChatName = "产品讨论群",
        )

        assertNull(forward.id)
        assertTrue(forward.isLoaded)
        assertEquals("产品讨论群的聊天记录", forward.title)
        assertEquals("查看2条转发消息", forward.summary)
        assertEquals(2, forward.list.size)
        assertEquals("Alice", forward.list[0].sender?.basicInfo?.name)
        assertEquals(listOf(ParaboxPlainText("first")), forward.list[0].messages)
        assertEquals("Bob", forward.list[1].sender?.basicInfo?.name)
        assertEquals(listOf(ParaboxPlainText("second")), forward.list[1].messages)
        assertEquals(listOf("Alice: first", "Bob: second"), forward.preview)
    }

    @Test
    fun formatAsSummaryText_rendersTitleAndNodes() {
        val alice = ParaboxContact(
            basicInfo = ParaboxBasicInfo("Alice", ParaboxResourceInfo.ParaboxEmptyInfo),
            uid = "u1",
        )
        val forward = ParaboxForward(
            title = "测试群的聊天记录",
            preview = emptyList(),
            summary = "查看1条转发消息",
            list = listOf(
                ParaboxForward.ForwardNode(
                    sender = alice,
                    timestamp = 1000L,
                    id = null,
                    messages = listOf(ParaboxPlainText("hello world")),
                )
            ),
            isLoaded = true,
        )

        val rendered = forward.formatAsSummaryText()
        assertTrue(rendered.contains("[合并转发] 测试群的聊天记录"))
        assertTrue(rendered.contains("Alice: hello world"))
    }
}
