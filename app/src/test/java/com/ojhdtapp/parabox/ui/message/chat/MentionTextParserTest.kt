package com.ojhdtapp.parabox.ui.message.chat

import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MentionTextParserTest {

    private fun contact(id: Long, uid: String, name: String): Contact = Contact(
        name = name,
        avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
        pkg = "com.example.ext",
        uid = uid,
        connectionId = 1L,
        isFriend = true,
        contactId = id,
    )

    @Test
    fun parsesSingleAndMultipleMentionsWithSurroundingText() {
        val alice = contact(1L, "u_alice", "Alice")
        val bob = contact(2L, "u_bob", "张三")

        val elements = MentionTextParser.parse(
            text = "你好 @Alice 和 @张三 明天见",
            pendingMentions = listOf(alice, bob),
        )

        assertEquals(5, elements.size)
        assertEquals(ParaboxPlainText("你好 "), elements[0])
        assertTrue(elements[1] is ParaboxAt)
        assertEquals("u_alice", (elements[1] as ParaboxAt).target.uid)
        assertEquals(ParaboxPlainText(" 和 "), elements[2])
        assertTrue(elements[3] is ParaboxAt)
        assertEquals("u_bob", (elements[3] as ParaboxAt).target.uid)
        assertEquals(ParaboxPlainText(" 明天见"), elements[4])
    }

    @Test
    fun prefersLongestNameWhenPrefixesOverlap() {
        val shortName = contact(1L, "u_short", "张三")
        val longName = contact(2L, "u_long", "张三丰")

        val elements = MentionTextParser.parse(
            text = "@张三丰 你好",
            pendingMentions = listOf(shortName, longName),
        )

        assertEquals(2, elements.size)
        assertTrue(elements[0] is ParaboxAt)
        assertEquals("u_long", (elements[0] as ParaboxAt).target.uid)
        assertEquals(ParaboxPlainText(" 你好"), elements[1])
    }

    @Test
    fun omitsRemovedMentionAndKeepsPlainText() {
        val alice = contact(1L, "u_alice", "Alice")

        val elements = MentionTextParser.parse(
            text = "已经删掉提到了",
            pendingMentions = listOf(alice),
        )

        assertEquals(listOf(ParaboxPlainText("已经删掉提到了")), elements)
    }

    @Test
    fun returnsSinglePlainTextWhenNoPendingMentions() {
        val elements = MentionTextParser.parse(
            text = "@Alice 你好",
            pendingMentions = emptyList(),
        )

        assertEquals(listOf(ParaboxPlainText("@Alice 你好")), elements)
    }
}
