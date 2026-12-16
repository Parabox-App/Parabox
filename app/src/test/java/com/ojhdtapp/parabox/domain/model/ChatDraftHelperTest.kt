package com.ojhdtapp.parabox.domain.model

import com.ojhdtapp.parabox.ui.message.chat.MentionTextParser
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatDraftHelperTest {

    private fun contact(id: Long, uid: String, name: String): Contact {
        return Contact(
            name = name,
            avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
            pkg = "com.example.ext",
            uid = uid,
            connectionId = 1L,
            isFriend = true,
            contactId = id,
        )
    }

    @Test
    fun `isEmptyDraft treats blank text without quote as empty`() {
        assertTrue(ChatDraftHelper.isEmptyDraft("", null))
        assertTrue(ChatDraftHelper.isEmptyDraft("   \n\t ", null))
        assertFalse(ChatDraftHelper.isEmptyDraft("hello", null))
        assertFalse(ChatDraftHelper.isEmptyDraft("", 42L))
        assertFalse(ChatDraftHelper.isEmptyDraft("   ", 42L))
    }

    @Test
    fun `pruneMentions drops mentions deleted from text and deduplicates by uid`() {
        val alice = contact(1L, "u1", "Alice")
        val bob = contact(2L, "u2", "Bob")
        val aliceDup = contact(1L, "u1", "Alice")

        val pruned = ChatDraftHelper.pruneMentions(
            text = "Hi @Alice, are you free?",
            mentions = listOf(alice, bob, aliceDup),
        )

        assertEquals(1, pruned.size)
        assertEquals("u1", pruned.first().uid)
        assertEquals("Alice", pruned.first().name)
    }

    @Test
    fun `encoded and decoded mentions roundtrip and still parse with MentionTextParser`() {
        val alice = contact(10L, "uid_alice", "Alice")
        val bob = contact(20L, "uid_bob", "Bob Smith")
        val text = "Hey @Alice and @Bob Smith!"

        val saved = ChatDraftHelper.toDraftAtMentions(text, listOf(alice, bob))
        val json = ChatDraftHelper.encodeMentions(saved)
        val decoded = ChatDraftHelper.decodeMentions(json)

        assertEquals(2, decoded.size)
        assertEquals(10L, decoded[0].contactId)
        assertEquals("uid_bob", decoded[1].uid)
        assertEquals("Bob Smith", decoded[1].name)

        val restoredContacts = decoded.map {
            Contact(
                name = it.name,
                avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
                pkg = it.pkg,
                uid = it.uid,
                connectionId = it.connectionId,
                isFriend = it.isFriend,
                contactId = it.contactId,
            )
        }
        val elements = MentionTextParser.parse(text, restoredContacts)
        assertEquals(5, elements.size)
        assertEquals(ParaboxPlainText("Hey "), elements[0])
        assertTrue(elements[1] is ParaboxAt)
        assertEquals("uid_alice", (elements[1] as ParaboxAt).target.uid)
        assertEquals(ParaboxPlainText(" and "), elements[2])
        assertTrue(elements[3] is ParaboxAt)
        assertEquals("uid_bob", (elements[3] as ParaboxAt).target.uid)
        assertEquals(ParaboxPlainText("!"), elements[4])
    }

    @Test
    fun `decodeMentions handles empty and malformed json safely`() {
        assertTrue(ChatDraftHelper.decodeMentions(null).isEmpty())
        assertTrue(ChatDraftHelper.decodeMentions("").isEmpty())
        assertTrue(ChatDraftHelper.decodeMentions("[]").isEmpty())
        assertTrue(ChatDraftHelper.decodeMentions("{broken").isEmpty())
    }

    @Test
    fun `formatPreviewText collapses newlines and extra whitespace`() {
        assertEquals(
            "line 1 line 2 line 3",
            ChatDraftHelper.formatPreviewText("  line 1\n\n  line 2\t\tline 3  "),
        )
    }
}
