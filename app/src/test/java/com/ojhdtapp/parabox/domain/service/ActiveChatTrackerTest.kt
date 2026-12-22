package com.ojhdtapp.parabox.domain.service

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ActiveChatTrackerTest {

    @Test
    fun tracksActiveChatAndSubChatsPerOwner() {
        val tracker = ActiveChatTracker()
        val mainOwner = Any()
        val bubbleOwner = Any()

        assertFalse(tracker.isChatActive(10L))
        assertFalse(tracker.isChatActive(0L))
        assertFalse(tracker.isChatActive(-1L))

        tracker.setActiveChat(mainOwner, setOf(10L, 11L, 12L))
        assertTrue(tracker.isChatActive(10L))
        assertTrue(tracker.isChatActive(11L))
        assertTrue(tracker.isChatActive(12L))
        assertFalse(tracker.isChatActive(99L))

        tracker.setActiveChat(bubbleOwner, setOf(12L, 20L))
        tracker.clearActiveChat(mainOwner)

        assertFalse(tracker.isChatActive(10L))
        assertFalse(tracker.isChatActive(11L))
        assertTrue(tracker.isChatActive(12L))
        assertTrue(tracker.isChatActive(20L))

        tracker.clearActiveChat(bubbleOwner)
        assertFalse(tracker.isChatActive(12L))
        assertFalse(tracker.isChatActive(20L))
    }

    @Test
    fun replacingOwnerChatUpdatesActiveSet() {
        val tracker = ActiveChatTracker()
        val owner = Any()

        tracker.setActiveChat(owner, setOf(1L))
        assertTrue(tracker.isChatActive(1L))

        tracker.setActiveChat(owner, setOf(2L))
        assertFalse(tracker.isChatActive(1L))
        assertTrue(tracker.isChatActive(2L))
    }
}
