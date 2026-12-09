package com.ojhdtapp.parabox.domain.model.filter

import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat

sealed class ChatFilter(
    open val label: String? = null,
    val labelResId: Int,
    val descriptionResId: Int,
    val key: String,
    val check: (chat: Chat) -> Boolean
) {
    object Normal : ChatFilter(
        labelResId = R.string.get_chat_filter_normal,
        descriptionResId = R.string.get_chat_filter_normal,
        key = "_#parabox_chat_filter_normal",
        check = {
            !it.isHidden && !it.isPinned && !it.isArchived
        }
    )

    object Archived : ChatFilter(
        labelResId = R.string.get_chat_filter_archived,
        descriptionResId = R.string.get_chat_filter_archived_des,
        key = "_#parabox_chat_filter_archived",
        check = {
            it.isArchived
        }
    )

    object Hidden : ChatFilter(
        labelResId = R.string.get_chat_filter_hidden,
        descriptionResId = R.string.get_chat_filter_hidden_des,
        key = "_#parabox_chat_filter_hidden",
        check = {
            it.isHidden
        }
    )

    object Read : ChatFilter(
        labelResId = R.string.get_chat_filter_read,
        descriptionResId = R.string.get_chat_filter_read_des,
        key = "_#parabox_chat_filter_read",
        check = {
            it.unreadMessageNum == 0
        }
    )

    object Unread : ChatFilter(
        labelResId = R.string.get_chat_filter_unread,
        descriptionResId = R.string.get_chat_filter_unread_des,
        key = "_#parabox_chat_filter_unread",
        check = {
            it.unreadMessageNum > 0
        }
    )

    object Private : ChatFilter(
        labelResId = R.string.get_chat_filter_private,
        descriptionResId = R.string.get_chat_filter_private_des,
        key = "_#parabox_chat_filter_private",
        check = {
            it.type == ParaboxChat.TYPE_PRIVATE
        }
    )

    object Group : ChatFilter(
        labelResId = R.string.get_chat_filter_group,
        descriptionResId = R.string.get_chat_filter_group_des,
        key = "_#parabox_chat_filter_group",
        check = {
            it.type == ParaboxChat.TYPE_GROUP
        }
    )

    class Tag(override val label: String) : ChatFilter(
        labelResId = -1,
        descriptionResId = -1,
        key = label,
        check = {
            it.tags.contains(label)
        }
    )

    class Connection(
        val connectionId: Long,
        override val label: String,
        val extensionName: String = "",
    ) : ChatFilter(
        labelResId = -1,
        descriptionResId = R.string.get_chat_filter_connection_des,
        key = "$CONNECTION_KEY_PREFIX$connectionId",
        check = {
            it.extensionId == connectionId
        }
    )

    override fun equals(other: Any?): Boolean {
        if (this === other) return true
        return other is ChatFilter && key == other.key
    }

    override fun hashCode(): Int = key.hashCode()

    companion object {
        const val CONNECTION_KEY_PREFIX = "_#parabox_chat_filter_connection_"

        fun fromKey(
            key: String,
            fallbackLabel: (Long) -> String = { "#$it" },
            connectionResolver: ((Long) -> Pair<String, String>?)? = null,
        ): ChatFilter? {
            return when {
                key.startsWith(CONNECTION_KEY_PREFIX) -> {
                    val connId = key.removePrefix(CONNECTION_KEY_PREFIX).toLongOrNull() ?: return null
                    val resolved = connectionResolver?.invoke(connId)
                    Connection(
                        connectionId = connId,
                        label = resolved?.first?.takeIf { it.isNotBlank() } ?: fallbackLabel(connId),
                        extensionName = resolved?.second.orEmpty(),
                    )
                }
                key.startsWith("_#parabox_chat_filter_") -> {
                    allFilterList.find { it.key == key }
                }
                else -> Tag(key)
            }
        }

        val allFilterList = listOf<ChatFilter>(
            Archived, Hidden, Read, Unread, Private, Group
        )
    }
}