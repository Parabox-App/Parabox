package com.ojhdtapp.parabox.ui.message.chat

import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatSearchTest {

    private fun sampleMessage(
        contentTypes: Int = 0,
        contentString: String = "hello world",
        senderId: Long = 10L,
        timestamp: Long = 1_700_000_000_000L,
        sentByMe: Boolean = false,
        extensionId: Long = 1L,
    ) = Message(
        contents = emptyList(),
        contentTypes = contentTypes,
        contentString = contentString,
        senderId = senderId,
        chatId = 100L,
        timestamp = timestamp,
        sentByMe = sentByMe,
        verified = true,
        pkg = "com.test",
        uid = "u1",
        extensionId = extensionId,
        messageId = 1L,
    )

    @Test
    fun highlightSnippetIsCaseInsensitiveAndFindsAllMatches() {
        val snippet = buildHighlightedSnippet("Hello Parabox, hello world", "hello")
        assertEquals("Hello Parabox, hello world", snippet.text)
        assertEquals(listOf(0..4, 15..19), snippet.matchRanges)
    }

    @Test
    fun highlightSnippetCentersLongTextWithEllipsis() {
        val prefix = "a".repeat(40)
        val snippet = buildHighlightedSnippet("${prefix}target keyword here", "target", maxContextBefore = 10)
        assertTrue(snippet.text.startsWith("…"))
        assertEquals(1, snippet.matchRanges.size)
        val range = snippet.matchRanges.first()
        assertEquals("target", snippet.text.substring(range))
    }

    @Test
    fun highlightSnippetReturnsPlainTextWhenQueryBlankOrNotFound() {
        assertEquals(emptyList<IntRange>(), buildHighlightedSnippet("some message", "   ").matchRanges)
        assertEquals(emptyList<IntRange>(), buildHighlightedSnippet("some message", "missing").matchRanges)
    }

    @Test
    fun contentTypeFiltersUseDistinctBitmasks() {
        val fileMask = 1 shl ParaboxMessageElement.Companion.TYPE.FILE.ordinal
        val imageMask = 1 shl ParaboxMessageElement.Companion.TYPE.IMAGE.ordinal
        val videoMask = 1 shl ParaboxMessageElement.Companion.TYPE.VIDEO.ordinal
        val audioMask = 1 shl ParaboxMessageElement.Companion.TYPE.AUDIO.ordinal

        assertEquals(fileMask, MessageFilter.ContentTypeFilter.File.andValue)
        assertTrue(MessageFilter.ContentTypeFilter.File.check(sampleMessage(contentTypes = fileMask)))
        assertFalse(MessageFilter.ContentTypeFilter.File.check(sampleMessage(contentTypes = imageMask)))
        assertTrue(MessageFilter.ContentTypeFilter.Video.check(sampleMessage(contentTypes = videoMask)))
        assertTrue(MessageFilter.ContentTypeFilter.Audio.check(sampleMessage(contentTypes = audioMask)))
    }

    @Test
    fun extensionAndSenderFiltersMatchCorrectly() {
        val extFilter = MessageFilter.ExtensionFilter.Custom("Telegram", 42L)
        assertTrue(extFilter.check(sampleMessage(extensionId = 42L)))
        assertFalse(extFilter.check(sampleMessage(extensionId = 99L)))

        val meFilter = MessageFilter.SenderFilter.Custom("我", -1L, sentByMeOnly = true)
        assertTrue(meFilter.check(sampleMessage(sentByMe = true)))
        assertFalse(meFilter.check(sampleMessage(sentByMe = false)))

        val contactFilter = MessageFilter.SenderFilter.Custom("Alice", 10L)
        assertTrue(contactFilter.check(sampleMessage(senderId = 10L)))
        assertFalse(contactFilter.check(sampleMessage(senderId = 11L)))
    }

    @Test
    fun dateFilterTimeRangeMillisMatchesPresetBounds() {
        val now = 10_000_000_000L
        assertEquals(null to null, MessageFilter.DateFilter.All.timeRangeMillis(now))
        assertEquals((now - 259_200_000L) to null, MessageFilter.DateFilter.WithinThreeDays.timeRangeMillis(now))
        assertEquals(null to (now - 2_592_000_000L), MessageFilter.DateFilter.MoreThanAMonth.timeRangeMillis(now))
        assertEquals(100L to 200L, MessageFilter.DateFilter.Custom(100L, 200L).timeRangeMillis(now))
    }
}
