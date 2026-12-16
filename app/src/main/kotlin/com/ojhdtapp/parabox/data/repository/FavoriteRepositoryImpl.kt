package com.ojhdtapp.parabox.data.repository

import android.content.Context
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.FavoriteMessageEntity
import com.ojhdtapp.parabox.data.local.entity.FavoriteMessageTagCrossRef
import com.ojhdtapp.parabox.data.local.entity.FavoriteMessageWithTagsEntity
import com.ojhdtapp.parabox.data.local.entity.FavoriteTagEntity
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.FavoriteCategory
import com.ojhdtapp.parabox.domain.model.FavoriteCategoryCounts
import com.ojhdtapp.parabox.domain.model.FavoriteChatGroup
import com.ojhdtapp.parabox.domain.model.FavoriteItem
import com.ojhdtapp.parabox.domain.model.FavoriteJumpTarget
import com.ojhdtapp.parabox.domain.model.FavoriteTag
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.repository.FavoriteRepository
import com.ojhdtapp.parabox.domain.service.favorite.FavoriteContentClassifier
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class FavoriteRepositoryImpl(
    private val context: Context,
    private val db: AppDatabase,
    private val classifier: FavoriteContentClassifier = FavoriteContentClassifier(),
) : FavoriteRepository {

    override fun observeTotalCount(): Flow<Int> =
        db.favoriteDao.observeTotalCount()

    override fun observeCountByChatId(chatId: Long): Flow<Int> =
        db.favoriteDao.observeCountByChatId(chatId)

    override fun observeFavoritedMessageIdsByChat(chatId: Long): Flow<Set<Long>> =
        db.favoriteDao.observeFavoritedMessageIdsByChat(chatId).map { it.toSet() }

    override fun observeCategoryCounts(): Flow<FavoriteCategoryCounts> =
        db.favoriteDao.observeCategoryCounts().map { tuple ->
            FavoriteCategoryCounts(
                all = tuple.totalCount,
                text = tuple.textCount,
                media = tuple.mediaCount,
                file = tuple.fileCount,
                link = tuple.linkCount,
                audio = tuple.audioCount,
            )
        }

    override fun observeTags(): Flow<List<FavoriteTag>> =
        db.favoriteDao.observeTagsWithCount().map { list ->
            list.map { item ->
                FavoriteTag(
                    tagId = item.tag.tagId,
                    name = item.tag.name,
                    emoji = item.tag.emoji,
                    colorToken = item.tag.colorToken,
                    sortOrder = item.tag.sortOrder,
                    isPreset = item.tag.isPreset,
                    itemCount = item.itemCount,
                )
            }
        }

    override fun observeFavorites(
        category: FavoriteCategory,
        tagId: Long?,
        chatId: Long?,
        extensionId: Long?,
        query: String,
    ): Flow<List<FavoriteItem>> =
        db.favoriteDao.observeFilteredFavorites(
            categoryMask = category.mask,
            tagId = tagId,
            chatId = chatId,
            extensionId = extensionId,
            query = query.trim(),
        ).map { list ->
            list.map { it.toDomain() }
        }

    override fun observeChatGroups(
        extensionId: Long?,
        query: String,
    ): Flow<List<FavoriteChatGroup>> =
        db.favoriteDao.observeChatGroups(
            extensionId = extensionId,
            query = query.trim(),
        ).map { list ->
            list.map { tuple ->
                FavoriteChatGroup(
                    chatId = tuple.chatId,
                    chatName = tuple.chatName,
                    chatAvatar = tuple.chatAvatar,
                    pkg = tuple.pkg,
                    extensionId = tuple.extensionId,
                    platformName = tuple.platformName,
                    itemCount = tuple.itemCount,
                    latestFavoritedAt = tuple.latestFavoritedAt,
                    latestPreview = tuple.latestPreview,
                )
            }
        }

    override suspend fun addFavorite(message: Message, chatHint: Chat?): Long = withContext(Dispatchers.IO) {
        val existing = db.favoriteDao.getFavoriteByMessageId(message.messageId)
        if (existing != null) return@withContext existing.favoriteId

        val chatEntity = db.chatDao.getChatByIdWithoutObserve(message.chatId)
        val chat = chatEntity?.toChat() ?: chatHint
        val contact = db.contactDao.getContactById(message.senderId)?.toContact()
        val connectionInfo = db.connectionInfoDao.getConnectionInfoById(message.extensionId)

        val platformName = connectionInfo?.alias?.takeIf { it.isNotBlank() }
            ?: connectionInfo?.name?.takeIf { it.isNotBlank() }
            ?: message.pkg.substringAfterLast('.').ifBlank { "Parabox" }

        val chatName = chat?.name?.takeIf { it.isNotBlank() }
            ?: context.getString(R.string.favorite_unknown_chat)
        val chatAvatar = chat?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo

        val senderName = when {
            message.sentByMe -> context.getString(R.string.favorite_sender_me)
            !contact?.name.isNullOrBlank() -> contact?.name.orEmpty()
            else -> chatName
        }
        val senderAvatar = contact?.avatar ?: ParaboxResourceInfo.ParaboxEmptyInfo

        val classification = classifier.classify(
            contents = message.contents,
            contentString = message.contentString,
        )

        val entity = FavoriteMessageEntity(
            messageId = message.messageId,
            chatId = message.chatId,
            senderId = message.senderId,
            pkg = message.pkg,
            extensionId = message.extensionId,
            platformName = platformName,
            chatName = chatName,
            chatAvatar = chatAvatar,
            senderName = senderName,
            senderAvatar = senderAvatar,
            sentByMe = message.sentByMe,
            contents = message.contents,
            contentTypes = message.contentTypes,
            contentString = message.contentString,
            categoryMask = classification.categoryMask,
            extractedUrls = classification.extractedUrls,
            note = "",
            isPinned = false,
            originalTimestamp = message.timestamp,
            favoritedAt = System.currentTimeMillis(),
        )

        val inserted = db.favoriteDao.insertFavorite(entity)
        if (inserted > 0L) inserted else db.favoriteDao.getFavoriteByMessageId(message.messageId)?.favoriteId ?: -1L
    }

    override suspend fun addFavorites(messages: List<Message>, chatHint: Chat?): List<Long> =
        withContext(Dispatchers.IO) {
            messages.map { addFavorite(it, chatHint) }.filter { it > 0L }
        }

    override suspend fun removeFavoriteById(favoriteId: Long) {
        withContext(Dispatchers.IO) {
            db.favoriteDao.deleteFavoriteById(favoriteId)
        }
    }

    override suspend fun removeFavoriteByMessageId(messageId: Long) {
        withContext(Dispatchers.IO) {
            db.favoriteDao.deleteFavoriteByMessageId(messageId)
        }
    }

    override suspend fun togglePin(favoriteId: Long, isPinned: Boolean) {
        withContext(Dispatchers.IO) {
            db.favoriteDao.updatePinned(favoriteId, isPinned)
        }
    }

    override suspend fun updateNote(favoriteId: Long, note: String) {
        withContext(Dispatchers.IO) {
            db.favoriteDao.updateNote(favoriteId, note.trim())
        }
    }

    override suspend fun createTag(name: String, emoji: String, colorToken: Int): Long? =
        withContext(Dispatchers.IO) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@withContext null
            val sortOrder = db.favoriteDao.getTagCount()
            val id = db.favoriteDao.insertTag(
                FavoriteTagEntity(
                    name = trimmed,
                    emoji = emoji.ifBlank { "🏷️" },
                    colorToken = colorToken,
                    sortOrder = sortOrder,
                    isPreset = false,
                    createdAt = System.currentTimeMillis(),
                )
            )
            if (id > 0L) id else null
        }

    override suspend fun updateTag(tagId: Long, name: String, emoji: String, colorToken: Int) {
        withContext(Dispatchers.IO) {
            val trimmed = name.trim()
            if (trimmed.isEmpty()) return@withContext
            db.favoriteDao.updateTag(
                tagId = tagId,
                name = trimmed,
                emoji = emoji.ifBlank { "🏷️" },
                colorToken = colorToken,
            )
        }
    }

    override suspend fun deleteTag(tagId: Long) {
        withContext(Dispatchers.IO) {
            db.favoriteDao.deleteTagById(tagId)
        }
    }

    override suspend fun setTagsForFavorite(favoriteId: Long, tagIds: Set<Long>) {
        withContext(Dispatchers.IO) {
            db.favoriteDao.clearTagsForFavorite(favoriteId)
            val now = System.currentTimeMillis()
            tagIds.forEach { tagId ->
                db.favoriteDao.insertTagCrossRef(
                    FavoriteMessageTagCrossRef(
                        favoriteId = favoriteId,
                        tagId = tagId,
                        assignedAt = now,
                    )
                )
            }
        }
    }

    override suspend fun addTagToFavorites(favoriteIds: List<Long>, tagId: Long) {
        withContext(Dispatchers.IO) {
            val now = System.currentTimeMillis()
            favoriteIds.forEach { favoriteId ->
                db.favoriteDao.insertTagCrossRef(
                    FavoriteMessageTagCrossRef(
                        favoriteId = favoriteId,
                        tagId = tagId,
                        assignedAt = now,
                    )
                )
            }
        }
    }

    override suspend fun toggleTagForFavorite(favoriteId: Long, tagId: Long) {
        withContext(Dispatchers.IO) {
            val current = db.favoriteDao.getTagIdsForFavorite(favoriteId)
            if (tagId in current) {
                db.favoriteDao.deleteTagCrossRef(favoriteId, tagId)
            } else {
                db.favoriteDao.insertTagCrossRef(
                    FavoriteMessageTagCrossRef(
                        favoriteId = favoriteId,
                        tagId = tagId,
                        assignedAt = System.currentTimeMillis(),
                    )
                )
            }
        }
    }

    override suspend fun resolveJumpTarget(favorite: FavoriteItem): FavoriteJumpTarget? =
        withContext(Dispatchers.IO) {
            val msgId = favorite.messageId ?: return@withContext null
            val existingMessage = db.messageDao.getMessageById(msgId) ?: return@withContext null
            val targetChatId = existingMessage.chatId
            val chatEntity = db.chatDao.getChatByIdWithoutObserve(targetChatId) ?: return@withContext null
            FavoriteJumpTarget(
                chat = chatEntity.toChat(),
                messageId = existingMessage.messageId,
            )
        }

    private fun FavoriteMessageWithTagsEntity.toDomain(): FavoriteItem {
        val f = favorite
        return FavoriteItem(
            favoriteId = f.favoriteId,
            messageId = f.messageId,
            chatId = f.chatId,
            senderId = f.senderId,
            pkg = f.pkg,
            extensionId = f.extensionId,
            platformName = f.platformName,
            chatName = f.chatName,
            chatAvatar = f.chatAvatar,
            senderName = f.senderName,
            senderAvatar = f.senderAvatar,
            sentByMe = f.sentByMe,
            contents = f.contents,
            contentTypes = f.contentTypes,
            contentString = f.contentString,
            categoryMask = f.categoryMask,
            extractedUrls = f.extractedUrls,
            note = f.note,
            isPinned = f.isPinned,
            originalTimestamp = f.originalTimestamp,
            favoritedAt = f.favoritedAt,
            tags = tags.map { t ->
                FavoriteTag(
                    tagId = t.tagId,
                    name = t.name,
                    emoji = t.emoji,
                    colorToken = t.colorToken,
                    sortOrder = t.sortOrder,
                    isPreset = t.isPreset,
                )
            },
        )
    }
}
