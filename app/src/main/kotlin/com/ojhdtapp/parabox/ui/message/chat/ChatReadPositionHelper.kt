package com.ojhdtapp.parabox.ui.message.chat

import androidx.paging.ItemSnapshotList
import com.ojhdtapp.parabox.domain.model.ChatReadPosition
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel

internal object ChatReadPositionHelper {

    private fun loadedRange(snapshot: List<ChatPageUiModel?>): IntRange {
        if (snapshot is ItemSnapshotList<*>) {
            val start = snapshot.placeholdersBefore.coerceAtLeast(0)
            val endExclusive = (start + snapshot.items.size).coerceAtMost(snapshot.size)
            return start until endExclusive
        }
        return snapshot.indices
    }

    /**
     * Checks whether [snapshot] already contains items belonging to [validChatIds].
     * Prevents cross-chat pollution when a top-level LazyPagingItems transitions from chat A to chat B.
     */
    fun isSnapshotForChat(
        snapshot: List<ChatPageUiModel?>,
        validChatIds: Set<Long>,
    ): Boolean {
        if (validChatIds.isEmpty()) return false
        val range = loadedRange(snapshot)
        for (i in range) {
            val entry = snapshot[i] as? ChatPageUiModel.MessageWithSender ?: continue
            return entry.message.chatId in validChatIds
        }
        return false
    }

    /**
     * Extracts the bottom-most visible message anchor (in reverseLayout) for persistence.
     * Returns null if the snapshot belongs to another chat, is empty, or the bottom-most
     * visible paging slot is still an unloaded placeholder.
     */
    fun captureAnchor(
        chatId: Long,
        validChatIds: Set<Long>,
        visibleListIndices: List<Int>,
        firstVisibleItemIndex: Int,
        firstVisibleItemScrollOffset: Int,
        snapshot: List<ChatPageUiModel?>,
        imageStackSlots: Map<Int, ImageStackSlot>,
        leadingTransientItemCount: Int = 0,
        atLatestOffsetThresholdPx: Int = 64,
        nowMs: Long = System.currentTimeMillis(),
    ): ChatReadPosition? {
        if (visibleListIndices.isEmpty() || snapshot.isEmpty()) return null
        if (!isSnapshotForChat(snapshot, validChatIds)) return null

        val sortedIndices = if (visibleListIndices.size <= 1) {
            visibleListIndices
        } else {
            visibleListIndices.sorted()
        }

        for (listIndex in sortedIndices) {
            val pagingIndex = listIndex - leadingTransientItemCount
            if (pagingIndex < 0 || pagingIndex >= snapshot.size) continue

            val item = snapshot[pagingIndex] ?: return null
            if (item is ChatPageUiModel.Divider) continue

            val entry = item as? ChatPageUiModel.MessageWithSender ?: continue
            if (entry.message.chatId !in validChatIds) return null

            val isPrimaryVisible = listIndex == firstVisibleItemIndex
            val rawOffsetPx = if (isPrimaryVisible) {
                firstVisibleItemScrollOffset.coerceAtLeast(0)
            } else {
                0
            }

            val resolvedPagingIndex: Int
            val resolvedEntry: ChatPageUiModel.MessageWithSender
            val resolvedOffsetPx: Int

            when (val slot = imageStackSlots[pagingIndex]) {
                is ImageStackSlot.Member -> {
                    val headEntry = snapshot.getOrNull(slot.headIndexInPaging) as? ChatPageUiModel.MessageWithSender
                    if (headEntry != null) {
                        resolvedPagingIndex = slot.headIndexInPaging
                        resolvedEntry = headEntry
                        resolvedOffsetPx = 0
                    } else {
                        resolvedPagingIndex = pagingIndex
                        resolvedEntry = entry
                        resolvedOffsetPx = 0
                    }
                }

                else -> {
                    resolvedPagingIndex = pagingIndex
                    resolvedEntry = entry
                    resolvedOffsetPx = rawOffsetPx
                }
            }

            val atLatest = resolvedPagingIndex == 0 && resolvedOffsetPx <= atLatestOffsetThresholdPx
            return ChatReadPosition(
                chatId = chatId,
                anchorMessageId = resolvedEntry.message.messageId,
                anchorMessageTimestamp = resolvedEntry.message.timestamp,
                anchorScrollOffsetPx = resolvedOffsetPx,
                atLatest = atLatest,
                updatedAt = nowMs,
            )
        }
        return null
    }

    /**
     * Finds the paging index for [anchorMessageId] in [snapshot], resolving image stack
     * members to their stack head index. Returns -1 if not currently loaded.
     */
    fun findAnchorIndexInSnapshot(
        snapshot: List<ChatPageUiModel?>,
        imageStackSlots: Map<Int, ImageStackSlot>,
        anchorMessageId: Long,
    ): Int {
        val range = loadedRange(snapshot)
        for (i in range) {
            val entry = snapshot[i] as? ChatPageUiModel.MessageWithSender ?: continue
            if (entry.message.messageId == anchorMessageId) {
                return when (val slot = imageStackSlots[i]) {
                    is ImageStackSlot.Member -> slot.headIndexInPaging
                    else -> i
                }
            }
        }
        return -1
    }

    /**
     * Computes the next paging index to probe when [anchorMessageId] was not found around
     * [currentProbeIndex] (for example, because TimeDivider separators shifted the SQL offset).
     * Returns null when the loaded window already straddles [anchorTimestamp] (message deleted)
     * or no further progress can be made.
     */
    fun computeNextProbeIndex(
        snapshot: List<ChatPageUiModel?>,
        currentProbeIndex: Int,
        anchorTimestamp: Long,
        totalItemCount: Int,
        stepSize: Int = 20,
    ): Int? {
        if (totalItemCount <= 0 || snapshot.isEmpty()) return null
        val windowStart = (currentProbeIndex - 20).coerceAtLeast(0)
        val windowEnd = (currentProbeIndex + 20).coerceAtMost(snapshot.lastIndex)

        var newestTs: Long? = null
        var oldestTs: Long? = null
        for (i in windowStart..windowEnd) {
            val entry = snapshot[i] as? ChatPageUiModel.MessageWithSender ?: continue
            val ts = entry.message.timestamp
            if (newestTs == null || ts > newestTs) newestTs = ts
            if (oldestTs == null || ts < oldestTs) oldestTs = ts
        }

        if (newestTs == null || oldestTs == null) {
            // Window still unloaded; probe slightly further into history (dividers only shift forward).
            val fallback = (currentProbeIndex + stepSize).coerceIn(0, totalItemCount - 1)
            return fallback.takeIf { it != currentProbeIndex }
        }

        // Loaded window already straddles the target timestamp, yet anchorMessageId wasn't found.
        if (anchorTimestamp in oldestTs..newestTs) {
            return null
        }

        val next = if (oldestTs > anchorTimestamp) {
            // Loaded items are all newer than target -> move toward older messages (larger index).
            (currentProbeIndex + stepSize).coerceIn(0, totalItemCount - 1)
        } else {
            // Loaded items are all older than target -> move toward newer messages (smaller index).
            (currentProbeIndex - stepSize).coerceIn(0, totalItemCount - 1)
        }
        return next.takeIf { it != currentProbeIndex }
    }
}
