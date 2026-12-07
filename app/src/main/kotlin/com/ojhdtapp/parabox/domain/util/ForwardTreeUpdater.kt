package com.ojhdtapp.parabox.domain.util

import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement

/**
 * Pure recursive helpers for updating lazy-loaded [ParaboxForward] nodes inside a
 * [MessageEntity.contents] tree or an active nested viewer navigation stack.
 */
object ForwardTreeUpdater {

    fun buildPreviewLines(
        nodes: List<ParaboxForward.ForwardNode>,
        maxLines: Int = 4,
    ): List<String> {
        return nodes.take(maxLines).map { node ->
            val sender = node.sender?.basicInfo?.name?.takeIf { it.isNotBlank() }
                ?: node.sender?.uid?.takeIf { it.isNotBlank() }
            val body = node.messages
                .joinToString(" ") { it.contentToString() }
                .replace('\n', ' ')
                .trim()
                .ifBlank { "[消息]" }
            if (sender != null) "$sender: $body" else body
        }
    }

    fun normalizeLoadedForward(
        existing: ParaboxForward?,
        targetForwardId: String,
        loaded: ParaboxForward,
    ): ParaboxForward {
        val resolvedTitle = existing?.title?.takeIf { it.isNotBlank() && it != "聊天记录" }
            ?: loaded.title?.takeIf { it.isNotBlank() }
            ?: existing?.title?.takeIf { it.isNotBlank() }
            ?: "聊天记录"
        val resolvedPreview = loaded.preview.takeIf { it.isNotEmpty() }
            ?: buildPreviewLines(loaded.list)
        val resolvedSummary = loaded.summary?.takeIf { it.isNotBlank() }
            ?: "共 ${loaded.list.size} 条转发消息"
        return ParaboxForward(
            list = loaded.list,
            id = targetForwardId,
            title = resolvedTitle,
            summary = resolvedSummary,
            preview = resolvedPreview,
            isLoaded = true,
        )
    }

    /**
     * Recursively replaces any [ParaboxForward] whose [ParaboxForward.resolveForwardId]
     * matches [targetForwardId]. Returns the updated list and whether any node changed.
     */
    fun replaceForwardById(
        elements: List<ParaboxMessageElement>,
        targetForwardId: String,
        loadedForward: ParaboxForward,
    ): Pair<List<ParaboxMessageElement>, Boolean> {
        var changed = false
        val updated = elements.map { element ->
            if (element is ParaboxForward) {
                val (nextForward, didChange) = replaceInForward(element, targetForwardId, loadedForward)
                if (didChange) changed = true
                nextForward
            } else {
                element
            }
        }
        return updated to changed
    }

    fun replaceInForward(
        forward: ParaboxForward,
        targetForwardId: String,
        loadedForward: ParaboxForward,
    ): Pair<ParaboxForward, Boolean> {
        // If this node itself is unloaded and matches targetForwardId, replace it directly.
        if (!forward.hasLoadedNodes() && forward.resolveForwardId() == targetForwardId) {
            return normalizeLoadedForward(forward, targetForwardId, loadedForward) to true
        }
        // Otherwise recurse into child nodes first so nested unloaded forwards sharing
        // the same forwardId as their already-loaded parent are still resolved cleanly.
        if (forward.list.isNotEmpty()) {
            var changed = false
            val nextNodes = forward.list.map { node ->
                val (nextMessages, didChange) = replaceForwardById(node.messages, targetForwardId, loadedForward)
                if (didChange) {
                    changed = true
                    node.copy(messages = nextMessages)
                } else {
                    node
                }
            }
            if (changed) {
                return forward.copy(list = nextNodes) to true
            }
        }
        // Fallback: allow refreshing an already-loaded node when no deeper match existed.
        if (forward.resolveForwardId() == targetForwardId) {
            return normalizeLoadedForward(forward, targetForwardId, loadedForward) to true
        }
        return forward to false
    }

    fun replaceInStack(
        stack: List<ParaboxForward>,
        targetForwardId: String,
        loadedForward: ParaboxForward,
    ): List<ParaboxForward> {
        return stack.map { entry ->
            replaceInForward(entry, targetForwardId, loadedForward).first
        }
    }
}
