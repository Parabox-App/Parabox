package com.ojhdtapp.parabox.ui.message.chat

import androidx.paging.ItemSnapshotList
import com.ojhdtapp.parabox.core.util.AnimatedMediaKind
import com.ojhdtapp.parabox.core.util.ExtensionMediaLoader
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import kotlin.math.abs

data class StackedImageEntry(
    val image: ParaboxImage,
    val elementId: Long,
    val message: Message,
    val indexInPaging: Int,
)

sealed interface ImageStackSlot {
    data class Head(
        /** Constituent messages ordered chronologically (oldest -> newest). */
        val messages: List<ChatPageUiModel.MessageWithSender>,
        /** All static images across [messages], ordered chronologically (oldest -> newest). */
        val images: List<StackedImageEntry>,
        /** Highest paging index in reverseLayout (visually top-most). */
        val oldestIndexInPaging: Int,
        /** Lowest paging index in reverseLayout (visually bottom-most, where Head renders). */
        val newestIndexInPaging: Int,
    ) : ImageStackSlot

    data class Member(
        val headIndexInPaging: Int,
    ) : ImageStackSlot
}

object MessageImageStackGrouper {
    const val DEFAULT_MAX_GAP_MS: Long = 60_000L
    const val DEFAULT_MIN_IMAGE_COUNT: Int = 4

    fun isStaticImage(image: ParaboxImage): Boolean =
        ExtensionMediaLoader.detectAnimatedMediaKind(image.fileName) == AnimatedMediaKind.IMAGE

    fun isPureStaticImageMessage(item: ChatPageUiModel.MessageWithSender): Boolean {
        val contents = item.message.contents
        if (contents.isEmpty()) return false
        return contents.all { it is ParaboxImage && isStaticImage(it) }
    }

    /**
     * Extracts static images with their stable [Message.contentsId] from a single [message].
     */
    fun extractSingleMessageStaticImages(
        message: Message,
        indexInPaging: Int = 0,
    ): List<StackedImageEntry> {
        val ids = message.contentsId
        val result = mutableListOf<StackedImageEntry>()
        message.contents.forEachIndexed { idx, element ->
            if (element is ParaboxImage && isStaticImage(element) && idx < ids.size) {
                result.add(
                    StackedImageEntry(
                        image = element,
                        elementId = ids[idx],
                        message = message,
                        indexInPaging = indexInPaging,
                    )
                )
            }
        }
        return result
    }

    /**
     * Scans a Paging3 snapshot (in `reverseLayout = true` order: index 0 is newest) and groups
     * consecutive pure static-image messages from the same sender within [maxGapMs] whenever the
     * combined static image count is at least [minImageCount] (default 4, i.e. > 3).
     *
     * Note: Single messages that alone contain >= [minImageCount] images are handled directly
     * inside `MessageItem` unless they are adjacent to another pure static-image message from
     * the same sender within [maxGapMs], in which case they merge into one combined stack.
     */
    fun computeCrossMessageStacks(
        snapshot: List<ChatPageUiModel?>,
        maxGapMs: Long = DEFAULT_MAX_GAP_MS,
        minImageCount: Int = DEFAULT_MIN_IMAGE_COUNT,
    ): Map<Int, ImageStackSlot> {
        if (snapshot.size < 2) return emptyMap()
        val result = mutableMapOf<Int, ImageStackSlot>()

        val startIndex: Int
        val endExclusive: Int
        if (snapshot is ItemSnapshotList<*>) {
            startIndex = snapshot.placeholdersBefore.coerceAtLeast(0)
            endExclusive = (startIndex + snapshot.items.size).coerceAtMost(snapshot.size)
        } else {
            startIndex = 0
            endExclusive = snapshot.size
        }

        var runStart = startIndex
        while (runStart < endExclusive) {
            val first = snapshot[runStart] as? ChatPageUiModel.MessageWithSender
            if (first == null || !isPureStaticImageMessage(first)) {
                runStart++
                continue
            }

            var runEnd = runStart
            while (runEnd + 1 < endExclusive) {
                val prev = snapshot[runEnd] as ChatPageUiModel.MessageWithSender
                val next = snapshot[runEnd + 1] as? ChatPageUiModel.MessageWithSender ?: break
                if (!isPureStaticImageMessage(next)) break
                if (prev.message.sentByMe != next.message.sentByMe) break
                if (!prev.sender.platformEqual(next.sender)) break
                if (abs(prev.message.timestamp - next.message.timestamp) > maxGapMs) break
                runEnd++
            }

            val runMessageCount = runEnd - runStart + 1
            if (runMessageCount >= 2) {
                // Collect chronologically: in reverseLayout, runEnd is oldest and runStart is newest.
                val orderedMessages = mutableListOf<ChatPageUiModel.MessageWithSender>()
                val orderedImages = mutableListOf<StackedImageEntry>()
                for (idx in runEnd downTo runStart) {
                    val entry = snapshot[idx] as ChatPageUiModel.MessageWithSender
                    orderedMessages.add(entry)
                    orderedImages.addAll(extractSingleMessageStaticImages(entry.message, indexInPaging = idx))
                }
                if (orderedImages.size >= minImageCount) {
                    result[runStart] = ImageStackSlot.Head(
                        messages = orderedMessages,
                        images = orderedImages,
                        oldestIndexInPaging = runEnd,
                        newestIndexInPaging = runStart,
                    )
                    for (idx in (runStart + 1)..runEnd) {
                        result[idx] = ImageStackSlot.Member(headIndexInPaging = runStart)
                    }
                }
            }

            runStart = runEnd + 1
        }
        return result
    }
}
