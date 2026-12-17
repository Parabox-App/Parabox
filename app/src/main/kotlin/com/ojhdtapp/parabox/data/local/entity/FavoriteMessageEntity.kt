package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Junction
import androidx.room.PrimaryKey
import androidx.room.Relation
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo

object FavoriteCategoryMask {
    const val ALL = 0
    const val TEXT = 1 shl 0
    const val MEDIA = 1 shl 1
    const val FILE = 1 shl 2
    const val LINK = 1 shl 3
    const val AUDIO = 1 shl 4
    const val OTHER = 1 shl 5
}

@Entity(
    tableName = "favorite_message_entity",
    indices = [
        Index(value = ["messageId"], unique = true),
        Index(value = ["isPinned", "favoritedAt"]),
        Index(value = ["chatId", "favoritedAt"]),
        Index(value = ["extensionId", "favoritedAt"]),
        Index(value = ["categoryMask"]),
    ],
)
data class FavoriteMessageEntity(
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
    val extractedUrls: List<String> = emptyList(),
    val note: String = "",
    val isPinned: Boolean = false,
    val originalTimestamp: Long,
    val favoritedAt: Long,
    @PrimaryKey(autoGenerate = true) val favoriteId: Long = 0,
)

@Entity(
    tableName = "favorite_tag_entity",
    indices = [
        Index(value = ["name"], unique = true),
        Index(value = ["sortOrder", "createdAt"]),
    ],
)
data class FavoriteTagEntity(
    val name: String,
    val emoji: String = "🏷️",
    val colorToken: Int = 0,
    val sortOrder: Int = 0,
    val isPreset: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    @PrimaryKey(autoGenerate = true) val tagId: Long = 0,
)

@Entity(
    tableName = "favorite_message_tag_cross_ref",
    primaryKeys = ["favoriteId", "tagId"],
    foreignKeys = [
        ForeignKey(
            entity = FavoriteMessageEntity::class,
            parentColumns = ["favoriteId"],
            childColumns = ["favoriteId"],
            onDelete = ForeignKey.CASCADE,
        ),
        ForeignKey(
            entity = FavoriteTagEntity::class,
            parentColumns = ["tagId"],
            childColumns = ["tagId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [
        Index(value = ["tagId"]),
    ],
)
data class FavoriteMessageTagCrossRef(
    val favoriteId: Long,
    val tagId: Long,
    val assignedAt: Long = System.currentTimeMillis(),
)

data class FavoriteMessageWithTagsEntity(
    @Embedded
    val favorite: FavoriteMessageEntity,
    @Relation(
        parentColumn = "favoriteId",
        entityColumn = "tagId",
        associateBy = Junction(FavoriteMessageTagCrossRef::class),
    )
    val tags: List<FavoriteTagEntity>,
)

data class FavoriteTagWithCountEntity(
    @Embedded
    val tag: FavoriteTagEntity,
    val itemCount: Int,
)

data class FavoriteCategoryCountTuple(
    val totalCount: Int,
    val textCount: Int,
    val mediaCount: Int,
    val fileCount: Int,
    val linkCount: Int,
    val audioCount: Int,
)

data class FavoriteChatGroupTuple(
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
