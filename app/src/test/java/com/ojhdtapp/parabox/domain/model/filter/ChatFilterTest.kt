package com.ojhdtapp.parabox.domain.model.filter

import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatFilterTest {

    private fun sampleChat(extensionId: Long?) = Chat(
        name = "Test",
        avatar = ParaboxResourceInfo.ParaboxEmptyInfo,
        latestMessageId = 1L,
        tags = emptyList(),
        subChatIds = emptyList(),
        type = 1,
        pkg = "com.test",
        uid = "u1",
        extensionId = extensionId,
        chatId = 1L,
    )

    @Test
    fun connectionFilterRoundTripsThroughFromKey() {
        val original = ChatFilter.Connection(connectionId = 7L, label = "Telegram", extensionName = "TDLib")
        val restored = ChatFilter.fromKey(original.key) { id ->
            if (id == 7L) "My TG" to "Telegram (TDLib)" else null
        } as ChatFilter.Connection

        assertEquals(7L, restored.connectionId)
        assertEquals("My TG", restored.label)
        assertEquals("Telegram (TDLib)", restored.extensionName)
        assertEquals(original, restored)
    }

    @Test
    fun equalityDistinguishesDistinctConnectionsAndTags() {
        val tdlib = ChatFilter.Connection(1L, "TDLib")
        val qq = ChatFilter.Connection(2L, "QQ")
        val tagA = ChatFilter.Tag("Work")
        val tagB = ChatFilter.Tag("Friends")

        assertNotEquals(tdlib, qq)
        assertNotEquals(tagA, tagB)
        assertNotEquals(tdlib, tagA)
        assertEquals(ChatFilter.Connection(1L, "Renamed"), tdlib)
    }

    @Test
    fun connectionFilterCheckMatchesExtensionId() {
        val tdlib = ChatFilter.Connection(10L, "TDLib")
        assertTrue(tdlib.check(sampleChat(extensionId = 10L)))
        assertFalse(tdlib.check(sampleChat(extensionId = 20L)))
        assertFalse(tdlib.check(sampleChat(extensionId = null)))
    }
}
