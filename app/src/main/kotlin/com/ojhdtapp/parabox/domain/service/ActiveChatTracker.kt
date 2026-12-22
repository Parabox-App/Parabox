package com.ojhdtapp.parabox.domain.service

import java.util.concurrent.ConcurrentHashMap
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Tracks chat IDs (including sub-chat IDs of compiled chats) currently visible in a foreground
 * chat detail view so incoming messages for those chats do not accumulate unread counts.
 */
@Singleton
class ActiveChatTracker @Inject constructor() {
    private val activeChatsByOwner = ConcurrentHashMap<Any, Set<Long>>()

    fun setActiveChat(owner: Any, chatIds: Set<Long>) {
        val validIds = chatIds.filterTo(HashSet()) { it > 0L }
        if (validIds.isEmpty()) {
            activeChatsByOwner.remove(owner)
        } else {
            activeChatsByOwner[owner] = validIds
        }
    }

    fun clearActiveChat(owner: Any) {
        activeChatsByOwner.remove(owner)
    }

    fun isChatActive(chatId: Long): Boolean {
        if (chatId <= 0L) return false
        return activeChatsByOwner.values.any { chatId in it }
    }
}
