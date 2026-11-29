package com.ojhdtapp.parabox.ui.message.chat

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ChatHistorySyncControllerTest {

    @Test
    fun singleFlightBlocksConcurrentFetchesForSameChat() {
        val controller = ChatHistorySyncController()
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m100"))
        assertEquals(HistorySyncStatus.LOADING, controller.getStatus(1L))

        // Concurrent boundary or gap heal on same chat is blocked
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m100"))
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m120", anchorTimestamp = 2000L))

        // Independent chat is not blocked
        assertTrue(controller.tryBegin(2L, HistorySyncTrigger.BOUNDARY, anchorUid = "m50"))
    }

    @Test
    fun boundaryReturnsEmptyMarksEndReachedAndPreventsFurtherAutoFetches() {
        val controller = ChatHistorySyncController()
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m1"))

        val status = controller.onSuccess(
            chatId = 1L,
            trigger = HistorySyncTrigger.BOUNDARY,
            anchorUid = "m1",
            anchorTimestamp = 1000L,
            returnedCount = 0,
            insertedCount = 0,
            minReturnedTimestamp = null,
            newOldestUid = "m1",
        )
        assertEquals(HistorySyncStatus.END_REACHED, status)
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m1"))
    }

    @Test
    fun boundaryAdvancesAnchorAllowsNextPageFetch() {
        val controller = ChatHistorySyncController()
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m50"))
        val status = controller.onSuccess(
            chatId = 1L,
            trigger = HistorySyncTrigger.BOUNDARY,
            anchorUid = "m50",
            anchorTimestamp = 5000L,
            returnedCount = 20,
            insertedCount = 20,
            minReturnedTimestamp = 3000L,
            newOldestUid = "m30",
        )
        assertEquals(HistorySyncStatus.IDLE, status)
        // Same anchor is blocked, new anchor succeeds
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m50"))
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m30"))
    }

    @Test
    fun gapHealZeroInsertDoesNotMarkEndReachedAndCachesVerifiedRange() {
        val controller = ChatHistorySyncController()
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m120", anchorTimestamp = 12000L))
        // Gap heal does not flip top boundary status to LOADING
        assertEquals(HistorySyncStatus.IDLE, controller.getStatus(1L))

        val status = controller.onSuccess(
            chatId = 1L,
            trigger = HistorySyncTrigger.GAP_HEAL,
            anchorUid = "m120",
            anchorTimestamp = 12000L,
            returnedCount = 20,
            insertedCount = 0,
            minReturnedTimestamp = 10000L,
            newOldestUid = "m1",
        )
        assertEquals(HistorySyncStatus.IDLE, status)

        // Anchor inside verified range [10000, 12000] is skipped
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m110", anchorTimestamp = 11000L))

        // Anchor outside verified range is allowed
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m95", anchorTimestamp = 9500L))
    }

    @Test
    fun errorCooldownBlocksAutoRetryButForceRetryBypasses() {
        var clock = 10_000L
        val controller = ChatHistorySyncController(errorCooldownMs = 5_000L, nowMs = { clock })

        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m10"))
        val status = controller.onFailure(1L, HistorySyncTrigger.BOUNDARY)
        assertEquals(HistorySyncStatus.ERROR, status)

        // Within cooldown -> blocked
        clock += 2_000L
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m10"))

        // Manual retry bypasses cooldown
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m10", forceRetry = true))
        controller.onFailure(1L, HistorySyncTrigger.BOUNDARY)

        // After cooldown expires -> auto retry allowed
        clock += 6_000L
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.BOUNDARY, anchorUid = "m10"))
    }

    @Test
    fun halfOpenVerifiedRangeAllowsContinuingFromLowerBoundaryMessage() {
        val controller = ChatHistorySyncController()
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m120", anchorTimestamp = 12_000L))
        controller.onSuccess(
            chatId = 1L,
            trigger = HistorySyncTrigger.GAP_HEAL,
            anchorUid = "m120",
            anchorTimestamp = 12_000L,
            returnedCount = 20,
            insertedCount = 20,
            minReturnedTimestamp = 10_000L,
            newOldestUid = null,
        )

        // Strictly inside (10_000, 12_000] -> skipped
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m110", anchorTimestamp = 11_000L))

        // Exactly at lower boundary minReturnedTimestamp (10_000) -> allowed so older history continues
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m100", anchorTimestamp = 10_000L))
    }

    @Test
    fun pendingGapHealConflatesLatestSettledAnchorWhileInFlight() {
        val controller = ChatHistorySyncController()
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m120", anchorTimestamp = 12_000L))

        // Two rapid scroll-stop requests arrive while m120 is still in flight; latest wins
        assertFalse(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m90", anchorTimestamp = 9_000L))
        assertFalse(
            controller.tryBegin(
                chatId = 1L,
                trigger = HistorySyncTrigger.GAP_HEAL,
                anchorUid = "m60",
                anchorTimestamp = 6_000L,
                targetOlderUid = "m40",
                targetOlderTimestamp = 4_000L,
            )
        )
        // Cannot consume while still in flight
        assertNull(controller.consumePendingGapHeal(1L))

        controller.onSuccess(
            chatId = 1L,
            trigger = HistorySyncTrigger.GAP_HEAL,
            anchorUid = "m120",
            anchorTimestamp = 12_000L,
            returnedCount = 20,
            insertedCount = 5,
            minReturnedTimestamp = 10_000L,
            newOldestUid = null,
        )

        val pending = controller.consumePendingGapHeal(1L)
        assertNotNull(pending)
        assertEquals("m60", pending!!.anchorUid)
        assertEquals(6_000L, pending.anchorTimestamp)
        assertEquals("m40", pending.targetOlderUid)
        assertEquals(4_000L, pending.targetOlderTimestamp)
        // Consumed once
        assertNull(controller.consumePendingGapHeal(1L))
    }

    @Test
    fun emptyGapHealResponseDoesNotBlacklistAnchor() {
        val controller = ChatHistorySyncController()
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m80", anchorTimestamp = 8_000L))
        controller.onSuccess(
            chatId = 1L,
            trigger = HistorySyncTrigger.GAP_HEAL,
            anchorUid = "m80",
            anchorTimestamp = 8_000L,
            returnedCount = 0,
            insertedCount = 0,
            minReturnedTimestamp = null,
            newOldestUid = null,
        )
        // Retry on same anchor is still allowed after an empty gap-heal response
        assertTrue(controller.tryBegin(1L, HistorySyncTrigger.GAP_HEAL, anchorUid = "m80", anchorTimestamp = 8_000L))
    }

    @Test
    fun anchorSelectorDetectsTdlibIdGapAndTimeGapAndSkipsPlaceholders() {
        // Only placeholders / unverified sends -> null
        assertNull(HistoryGapAnchorSelector.select(emptyList()))
        assertNull(
            HistoryGapAnchorSelector.select(
                listOf(VisibleMessageAnchor(uid = "local-uuid", timestamp = 1000L, verified = false))
            )
        )

        // TDLib shifted ID gap inside viewport: server IDs 106, 105, [gap 101..104], 100, 99
        val tdShift = 1L shl 20
        val tdVisible = listOf(
            VisibleMessageAnchor(uid = "-100123:${106L * tdShift}", timestamp = 10_600L),
            VisibleMessageAnchor(uid = "-100123:${105L * tdShift}", timestamp = 10_500L),
            VisibleMessageAnchor(uid = "-100123:${100L * tdShift}", timestamp = 10_400L),
            VisibleMessageAnchor(uid = "-100123:${99L * tdShift}", timestamp = 10_300L),
        )
        val tdTarget = HistoryGapAnchorSelector.select(tdVisible)
        assertNotNull(tdTarget)
        assertEquals("-100123:${105L * tdShift}", tdTarget!!.anchorUid)
        assertEquals("-100123:${100L * tdShift}", tdTarget.targetOlderUid)

        // Generic time gap (>= 3 min) picks newer side of the gap
        val timeGapVisible = listOf(
            VisibleMessageAnchor(uid = "msg-4", timestamp = 1_000_000L),
            VisibleMessageAnchor(uid = "msg-3", timestamp = 995_000L),
            VisibleMessageAnchor(uid = "msg-2", timestamp = 700_000L), // 295s gap
            VisibleMessageAnchor(uid = "msg-1", timestamp = 695_000L),
        )
        val timeTarget = HistoryGapAnchorSelector.select(timeGapVisible)
        assertNotNull(timeTarget)
        assertEquals("msg-3", timeTarget!!.anchorUid)
        assertEquals("msg-2", timeTarget.targetOlderUid)

        // Contiguous viewport picks newest visible so one 30-msg fetch covers entire screen + above
        val contiguousVisible = listOf(
            VisibleMessageAnchor(uid = "-100123:${53L * tdShift}", timestamp = 53_000L),
            VisibleMessageAnchor(uid = "-100123:${52L * tdShift}", timestamp = 52_000L),
            VisibleMessageAnchor(uid = "-100123:${51L * tdShift}", timestamp = 51_000L),
        )
        val contiguousTarget = HistoryGapAnchorSelector.select(contiguousVisible)
        assertNotNull(contiguousTarget)
        assertEquals("-100123:${53L * tdShift}", contiguousTarget!!.anchorUid)
        assertEquals("-100123:${51L * tdShift}", contiguousTarget.targetOlderUid)
    }
}
