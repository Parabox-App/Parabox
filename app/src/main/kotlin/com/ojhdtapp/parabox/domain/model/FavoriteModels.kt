package com.ojhdtapp.parabox.domain.model

import com.ojhdtapp.parabox.data.local.entity.FavoriteCategoryMask
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo

enum class FavoriteCategory(val mask: Int) {
    ALL(FavoriteCategoryMask.ALL),
    TEXT(FavoriteCategoryMask.TEXT),
    MEDIA(FavoriteCategoryMask.MEDIA),
    FILE(FavoriteCategoryMask.FILE),
    LINK(FavoriteCategoryMask.LINK),
    AUDIO(FavoriteCategoryMask.AUDIO);

    companion object {
        fun fromKey(key: String?): FavoriteCategory =
            entries.firstOrNull { it.name.equals(key, ignoreCase = true) } ?: ALL
    }
}

enum class FavoriteViewMode {
    TIMELINE,
    BY_CHAT,
}

data class FavoriteTag(
    val tagId: Long,
    val name: String,
    val emoji: String,
    val colorToken: Int,
    val sortOrder: Int,
    val isPreset: Boolean,
    val itemCount: Int = 0,
)

data class FavoriteCategoryCounts(
    val all: Int = 0,
    val text: Int = 0,
    val media: Int = 0,
    val file: Int = 0,
    val link: Int = 0,
    val audio: Int = 0,
) {
    fun countFor(category: FavoriteCategory): Int = when (category) {
        FavoriteCategory.ALL -> all
        FavoriteCategory.TEXT -> text
        FavoriteCategory.MEDIA -> media
        FavoriteCategory.FILE -> file
        FavoriteCategory.LINK -> link
        FavoriteCategory.AUDIO -> audio
    }
}

data class FavoriteItem(
    val favoriteId: Long,
    val messageId: Long?,
    val chatId: Long?,
    val senderId: Long?,
    val pkg: String,
    val extensionId: Long,
    val platformName: String,
    val chatName: String,
    val chatAvatar: ParaboxResourceInfo,
    val senderName: String,
    val senderAvatar: ParaboxResourceInfo,
    val sentByMe: Boolean,
    val contents: List<ParaboxMessageElement>,
    val contentTypes: Int,
    val contentString: String,
    val categoryMask: Int,
    val extractedUrls: List<String>,
    val note: String,
    val isPinned: Boolean,
    val originalTimestamp: Long,
    val favoritedAt: Long,
    val tags: List<FavoriteTag>,
)

data class FavoriteChatGroup(
    val chatId: Long?,
    val chatName: String,
    val chatAvatar: ParaboxResourceInfo,
    val pkg: String,
    val extensionId: Long,
    val platformName: String,
    val itemCount: Int,
    val latestFavoritedAt: Long,
    val latestPreview: String,
)

data class FavoriteJumpTarget(
    val chat: Chat,
    val messageId: Long,
)
