package com.ojhdtapp.parabox.ui.message.chat

enum class HistorySyncStatus {
    IDLE,
    LOADING,
    END_REACHED,
    ERROR,
}

enum class HistorySyncTrigger {
    BOUNDARY,
    GAP_HEAL,
}

data class PendingGapHealRequest(
    val anchorUid: String,
    val anchorTimestamp: Long,
    val targetOlderUid: String? = null,
    val targetOlderTimestamp: Long? = null,
)

data class VisibleMessageAnchor(
    val uid: String,
    val timestamp: Long,
    val verified: Boolean = true,
)

object HistoryGapAnchorSelector {
    private const val TDLIB_MSG_ID_SHIFT = 20
    private const val TDLIB_MIN_SHIFTED_ID = 1L shl TDLIB_MSG_ID_SHIFT
    private const val SUSPECTED_TIME_GAP_MS = 3 * 60 * 1000L
    private const val DENSE_VIEWPORT_THRESHOLD = 15

    /**
     * Picks the best history gap-heal anchor from the currently visible messages
     * (ordered newest -> oldest, matching `LazyColumn(reverseLayout = true)`):
     *
     * 1. Filters out unverified local sends and blank UIDs. Returns `null` if the viewport only
     *    contains unloaded Paging placeholders so callers wait for real rows instead of walking
     *    back to an unrelated stale message.
     * 2. Scans adjacent visible pairs `(newer, older)` for an explicit gap (TDLib server message ID
     *    jump > 1 or timestamp jump >= 3 min) and anchors on the **newer** side of the largest gap
     *    so `queryMessageHistory(anchorUid)` fetches into the gap rather than past it.
     * 3. Otherwise anchors at the newest visible item (covering both the entire visible viewport
     *    and messages above it within a single 30-message fetch), or mid-viewport on very dense
     *    screens.
     */
    fun select(visibleNewestFirst: List<VisibleMessageAnchor>): PendingGapHealRequest? {
        val valid = visibleNewestFirst.filter { it.verified && it.uid.isNotBlank() }
        if (valid.isEmpty()) return null

        var bestGapPair: Pair<VisibleMessageAnchor, VisibleMessageAnchor>? = null
        var bestGapScore = 0L

        for (i in 0 until valid.size - 1) {
            val newer = valid[i]
            val older = valid[i + 1]
            val idGap = computeTdlibServerIdGap(newer.uid, older.uid)
            val timeGap = (newer.timestamp - older.timestamp).coerceAtLeast(0L)
            val score = when {
                idGap != null && idGap > 1L -> 1_000_000_000L + idGap
                timeGap >= SUSPECTED_TIME_GAP_MS -> timeGap
                else -> 0L
            }
            if (score > bestGapScore) {
                bestGapScore = score
                bestGapPair = newer to older
            }
        }

        if (bestGapPair != null) {
            val (newer, older) = bestGapPair
            return PendingGapHealRequest(
                anchorUid = newer.uid,
                anchorTimestamp = newer.timestamp,
                targetOlderUid = older.uid,
                targetOlderTimestamp = older.timestamp,
            )
        }

        val anchor = if (valid.size <= DENSE_VIEWPORT_THRESHOLD) {
            valid.first()
        } else {
            valid[valid.size / 2]
        }
        val olderTail = valid.last().takeIf { it.uid != anchor.uid }
        return PendingGapHealRequest(
            anchorUid = anchor.uid,
            anchorTimestamp = anchor.timestamp,
            targetOlderUid = olderTail?.uid,
            targetOlderTimestamp = olderTail?.timestamp,
        )
    }

    internal fun computeTdlibServerIdGap(newerUid: String, olderUid: String): Long? {
        val newerParts = newerUid.split(':')
        val olderParts = olderUid.split(':')
        if (newerParts.size != 2 || olderParts.size != 2) return null
        if (newerParts[0] != olderParts[0]) return null
        val newerId = newerParts[1].toLongOrNull() ?: return null
        val olderId = olderParts[1].toLongOrNull() ?: return null
        if (newerId < TDLIB_MIN_SHIFTED_ID || olderId < TDLIB_MIN_SHIFTED_ID) return null
        val newerServerId = newerId shr TDLIB_MSG_ID_SHIFT
        val olderServerId = olderId shr TDLIB_MSG_ID_SHIFT
        return (newerServerId - olderServerId).takeIf { it > 0L }
    }
}

/**
 * Per-chat pure state machine coordinating upward-scroll history fetches:
 * - Single-flight concurrency guard per chat with conflated pending gap-heal handoff
 * - Half-open verified timestamp range cache `(minReturnedTs, anchorTs]` so lower boundary
 *   messages are never blocked from continuing older fetches
 * - End-of-history detection for boundary fetches without false positives from gap heals
 * - Error cooldown with explicit forceRetry bypass
 */
class ChatHistorySyncController(
    private val errorCooldownMs: Long = DEFAULT_ERROR_COOLDOWN_MS,
    private val nowMs: () -> Long = { System.currentTimeMillis() },
) {
    private data class TimestampRange(val startMs: Long, val endMs: Long)

    private data class ChatSyncEntry(
        var status: HistorySyncStatus = HistorySyncStatus.IDLE,
        var inFlightTrigger: HistorySyncTrigger? = null,
        var lastErrorAtMs: Long = 0L,
        var pendingGapHeal: PendingGapHealRequest? = null,
        val queriedAnchors: MutableSet<String> = HashSet(),
        val verifiedRanges: MutableList<TimestampRange> = mutableListOf(),
    )

    private val entries = HashMap<Long, ChatSyncEntry>()

    @Synchronized
    fun getStatus(chatId: Long): HistorySyncStatus =
        entries[chatId]?.status ?: HistorySyncStatus.IDLE

    @Synchronized
    fun reset(chatId: Long) {
        entries.remove(chatId)
    }

    @Synchronized
    fun tryBegin(
        chatId: Long,
        trigger: HistorySyncTrigger,
        anchorUid: String,
        anchorTimestamp: Long? = null,
        forceRetry: Boolean = false,
        targetOlderUid: String? = null,
        targetOlderTimestamp: Long? = null,
    ): Boolean {
        if (anchorUid.isBlank()) return false
        val entry = entries.getOrPut(chatId) { ChatSyncEntry() }

        if (entry.inFlightTrigger != null) {
            // Preserve the latest settled gap-heal request so rapid scroll -> stop never gets
            // silently dropped while an earlier mid-scroll fetch is still in flight.
            if (trigger == HistorySyncTrigger.GAP_HEAL && anchorTimestamp != null) {
                if (forceRetry || (anchorUid !in entry.queriedAnchors && !isInsideVerifiedRange(entry, anchorTimestamp))) {
                    entry.pendingGapHeal = PendingGapHealRequest(
                        anchorUid = anchorUid,
                        anchorTimestamp = anchorTimestamp,
                        targetOlderUid = targetOlderUid,
                        targetOlderTimestamp = targetOlderTimestamp,
                    )
                }
            }
            return false
        }

        when (trigger) {
            HistorySyncTrigger.BOUNDARY -> {
                if (!forceRetry && entry.status == HistorySyncStatus.END_REACHED) return false
                if (!forceRetry && entry.status == HistorySyncStatus.ERROR) {
                    if (nowMs() - entry.lastErrorAtMs < errorCooldownMs) return false
                }
                if (!forceRetry && anchorUid in entry.queriedAnchors) return false
                entry.status = HistorySyncStatus.LOADING
                entry.inFlightTrigger = trigger
                return true
            }

            HistorySyncTrigger.GAP_HEAL -> {
                if (!forceRetry && entry.lastErrorAtMs > 0L && nowMs() - entry.lastErrorAtMs < errorCooldownMs) {
                    return false
                }
                if (!forceRetry && anchorUid in entry.queriedAnchors) return false
                if (!forceRetry && anchorTimestamp != null && isInsideVerifiedRange(entry, anchorTimestamp)) {
                    return false
                }
                entry.inFlightTrigger = trigger
                return true
            }
        }
    }

    @Synchronized
    fun onSuccess(
        chatId: Long,
        trigger: HistorySyncTrigger,
        anchorUid: String,
        anchorTimestamp: Long?,
        returnedCount: Int,
        insertedCount: Int,
        minReturnedTimestamp: Long?,
        newOldestUid: String?,
    ): HistorySyncStatus {
        val entry = entries.getOrPut(chatId) { ChatSyncEntry() }
        entry.inFlightTrigger = null
        entry.lastErrorAtMs = 0L

        // For GAP_HEAL, only mark the anchor as queried when remote actually returned messages;
        // an empty gap-heal response may come from a transient state or unparseable anchor and
        // should not permanently blacklist the anchor.
        if (trigger == HistorySyncTrigger.BOUNDARY || returnedCount > 0) {
            entry.queriedAnchors.add(anchorUid)
        }

        if (returnedCount > 0 && anchorTimestamp != null && minReturnedTimestamp != null && minReturnedTimestamp < anchorTimestamp) {
            addAndMergeRange(entry, TimestampRange(minReturnedTimestamp, anchorTimestamp))
        }

        if (trigger == HistorySyncTrigger.BOUNDARY) {
            val anchorUnchanged = newOldestUid == null || newOldestUid == anchorUid
            entry.status = if (returnedCount == 0 || (insertedCount == 0 && anchorUnchanged)) {
                HistorySyncStatus.END_REACHED
            } else {
                HistorySyncStatus.IDLE
            }
        }
        return entry.status
    }

    @Synchronized
    fun onFailure(
        chatId: Long,
        trigger: HistorySyncTrigger,
    ): HistorySyncStatus {
        val entry = entries.getOrPut(chatId) { ChatSyncEntry() }
        entry.inFlightTrigger = null
        entry.lastErrorAtMs = nowMs()
        if (trigger == HistorySyncTrigger.BOUNDARY) {
            entry.status = HistorySyncStatus.ERROR
        }
        return entry.status
    }

    /**
     * Pops the latest conflated gap-heal request that arrived while another fetch was in flight,
     * skipping it if the completed fetch already covered its anchor or verified range.
     */
    @Synchronized
    fun consumePendingGapHeal(chatId: Long): PendingGapHealRequest? {
        val entry = entries[chatId] ?: return null
        if (entry.inFlightTrigger != null) return null
        val pending = entry.pendingGapHeal ?: return null
        entry.pendingGapHeal = null
        if (pending.anchorUid in entry.queriedAnchors) return null
        if (isInsideVerifiedRange(entry, pending.anchorTimestamp)) return null
        return pending
    }

    // Half-open `(startMs, endMs]`: an anchor strictly newer than `startMs` up to `endMs` is
    // already covered, while a message at `startMs` itself (the oldest returned item) remains
    // eligible to fetch even older messages below it.
    private fun isInsideVerifiedRange(entry: ChatSyncEntry, timestamp: Long): Boolean =
        entry.verifiedRanges.any { timestamp > it.startMs && timestamp <= it.endMs }

    private fun addAndMergeRange(entry: ChatSyncEntry, incoming: TimestampRange) {
        entry.verifiedRanges.add(incoming)
        if (entry.verifiedRanges.size <= 1) return
        entry.verifiedRanges.sortBy { it.startMs }
        val merged = ArrayList<TimestampRange>(entry.verifiedRanges.size)
        for (range in entry.verifiedRanges) {
            val last = merged.lastOrNull()
            if (last == null || range.startMs > last.endMs) {
                merged.add(range)
            } else {
                merged[merged.lastIndex] = TimestampRange(last.startMs, maxOf(last.endMs, range.endMs))
            }
        }
        entry.verifiedRanges.clear()
        entry.verifiedRanges.addAll(merged)
    }

    companion object {
        const val DEFAULT_ERROR_COOLDOWN_MS = 5_000L
    }
}
