package com.ojhdtapp.parabox.data.local.entity

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo

@Entity(
    tableName = "chat_entity",
    indices = [
        Index(value = ["pkg", "extensionId", "uid"]),
        Index(value = ["latestMessageId"]),
    ],
)
data class ChatEntity(
    val name: String?,
    val avatar: ParaboxResourceInfo,
    val latestMessageId: Long?,
    val unreadMessageNum: Int = 0,
    val isHidden: Boolean = false,
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isNotificationEnabled: Boolean = true,
    val tags: List<String>,
    val subChatIds: List<Long>,
    val type: Int,
    val pkg: String,
    val uid: String,
    val extensionId: Long?,
    @PrimaryKey(autoGenerate = true) val chatId: Long = 0,
) {
    fun toChat(): Chat {
        val displayAvatar = ExtensionResourceUri.resolveDisplayAvatarInfo(
            avatar = avatar,
            pkg = pkg,
            extensionId = extensionId,
            uid = uid,
            isChat = true,
        )
        return Chat(
            name,
            displayAvatar,
            latestMessageId,
            unreadMessageNum,
            isHidden,
            isPinned,
            isArchived,
            isNotificationEnabled,
            tags,
            subChatIds,
            type,
            pkg,
            uid,
            extensionId,
            chatId
        )
    }
}

@Entity
data class ChatBasicInfoUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "name")
    val name: String?,
    @ColumnInfo(name = "avatar")
    val avatar: ParaboxResourceInfo,
)

@Entity
data class ChatLatestMessageIdUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "latestMessageId")
    val latestMessageId: Long?,
)

@Entity
data class ChatUnreadMessagesNumUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "unreadMessageNum")
    val unreadMessageNum: Int,
)

data class ChatPinUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "isPinned")
    val isPinned: Boolean,
)

data class ChatHideUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "isHidden")
    val isHidden: Boolean,
)

data class ChatArchiveUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "isArchived")
    val isArchived: Boolean,
)

data class ChatTagsUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "tags")
    val tags: List<String>,
)

data class ChatNotificationEnabledUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "isNotificationEnabled")
    val isNotificationEnabled: Boolean,
)

data class ChatCompiledUpdate(
    @ColumnInfo(name = "chatId")
    val chatId: Long,
    @ColumnInfo(name = "name")
    val name: String?,
    @ColumnInfo(name = "avatar")
    val avatar: ParaboxResourceInfo,
    @ColumnInfo(name = "subChatIds")
    val subChatIds: List<Long>,
    @ColumnInfo(name = "latestMessageId")
    val latestMessageId: Long?,
)