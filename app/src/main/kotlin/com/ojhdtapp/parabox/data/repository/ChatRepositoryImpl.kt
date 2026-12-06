package com.ojhdtapp.parabox.data.repository

import android.content.Context
import androidx.paging.PagingSource
import androidx.sqlite.db.SimpleSQLiteQuery
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.ChatArchiveUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatBeanEntity
import com.ojhdtapp.parabox.data.local.entity.ChatCompiledUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatEntity
import com.ojhdtapp.parabox.data.local.entity.ChatHideUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatNotificationEnabledUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatPinUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatTagsUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatUnreadMessagesNumUpdate
import com.ojhdtapp.parabox.data.local.entity.ChatWithLatestMessageEntity
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.domain.repository.ChatRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ChatRepositoryImpl @Inject constructor(
    val context: Context,
    private val db: AppDatabase,
) : ChatRepository {
    override fun getChatPagingSource(filter: List<ChatFilter>): PagingSource<Int, ChatWithLatestMessageEntity> {
        val connectionFilters = filter.filterIsInstance<ChatFilter.Connection>()
        val otherFilters = filter.filterNot { it is ChatFilter.Connection }
        val args = mutableListOf<Any>()
        val clauses = mutableListOf<String>()

        if (connectionFilters.isNotEmpty()) {
            val placeholders = connectionFilters.joinToString(",") { "?" }
            clauses.add("chat_entity.extensionId IN ($placeholders)")
            connectionFilters.forEach { args.add(it.connectionId) }
        }

        otherFilters.forEach { chatFilter ->
            when (chatFilter) {
                is ChatFilter.Normal -> clauses.add("NOT chat_entity.isHidden AND NOT chat_entity.isArchived")
                is ChatFilter.Archived -> clauses.add("chat_entity.isArchived")
                is ChatFilter.Group -> clauses.add("chat_entity.type = 0")
                is ChatFilter.Hidden -> clauses.add("chat_entity.isHidden")
                is ChatFilter.Private -> clauses.add("chat_entity.type = 1")
                is ChatFilter.Read -> clauses.add("chat_entity.unreadMessageNum = 0")
                is ChatFilter.Unread -> clauses.add("chat_entity.unreadMessageNum > 0")
                is ChatFilter.Tag -> {
                    clauses.add("chat_entity.tags LIKE ?")
                    args.add("%${chatFilter.label}%")
                }
                is ChatFilter.Connection -> Unit
            }
        }

        val queryStr = buildString {
            append("SELECT chat_entity.* FROM chat_entity ")
            append("INNER JOIN message_entity ON chat_entity.latestMessageId = message_entity.messageId ")
            if (clauses.isNotEmpty()) {
                append("WHERE ")
                append(clauses.joinToString(" AND "))
                append(" ")
            }
            append("ORDER BY message_entity.timestamp DESC")
        }
        val query = SimpleSQLiteQuery(queryStr, args.toTypedArray())
        return db.chatDao.getChatPagingSource(query)
    }

    override fun getPinnedChatPagingSource(): PagingSource<Int, ChatEntity> {
        return db.chatDao.getPinnedChatPagingSource()
    }

    override fun getChatById(id: Long): Flow<Resource<Chat>> {
        return flow {
            emit(Resource.Loading())
            try {
                emitAll(
                    db.chatDao.getChatById(id).map {
                        if (it != null) {
                            Resource.Success(it.toChat())
                        } else {
                            Resource.Error(
                                message = "chat not found"
                            )
                        }
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun queryChatWithLimit(query: String, limit: Int): Flow<Resource<List<Chat>>> {
        return flow {
            emit(Resource.Loading())
            try {
                if (limit == 0) {
                    emit(
                        Resource.Success(db.chatDao.queryChat(query).map { it.toChat() })
                    )
                } else {
                    emit(
                        Resource.Success(db.chatDao.queryChatWithLimit(query, limit).map { it.toChat() })
                    )
                }
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun getChatWithLimit(limit: Int): Flow<Resource<List<Chat>>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    withContext(Dispatchers.IO) {
                        Resource.Success(db.chatDao.getChatWithLimit(limit).map { it.toChat() })
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun getNotificationDisabledChat(): Flow<Resource<List<Chat>>> {
        return flow {
            emit(Resource.Loading())
            try {
               emitAll(
                   db.chatDao.getNotificationDisabledChats().map {
                       Resource.Success(it.map { it.toChat() })
                   }
               )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun updateUnreadMessagesNum(chatId: Long, value: Int): Boolean {
        return db.chatDao.updateUnreadMessageNum(ChatUnreadMessagesNumUpdate(chatId, value)) == 1
    }

    override fun updatePin(chatId: Long, value: Boolean): Boolean {
        return db.chatDao.updateIsPinned(ChatPinUpdate(chatId, value)) == 1
    }

    override fun updateHide(chatId: Long, value: Boolean): Boolean {
        return db.chatDao.updateIsHidden(ChatHideUpdate(chatId, value)) == 1
    }

    override fun updateArchive(chatId: Long, value: Boolean): Boolean {
        return db.chatDao.updateArchived(ChatArchiveUpdate(chatId, value)) == 1
    }

    override fun updateTags(chatId: Long, value: List<String>): Boolean {
        return db.chatDao.updateTags(ChatTagsUpdate(chatId, value)) == 1
    }

    override fun updateNotificationEnabled(chatId: Long, value: Boolean): Boolean {
        return db.chatDao.updateNotificationEnabled(ChatNotificationEnabledUpdate(chatId, value)) == 1
    }

    override fun containsContact(contactId: Long): Flow<Resource<List<Chat>>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    withContext(Dispatchers.IO) {
                        db.contactChatCrossRefDao.getChatsByContactId(contactId).let { chatIds ->
                            Resource.Success(db.chatDao.getChatsByIds(chatIds).map { it.toChat() })
                        }
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error" + e.message))
            }
        }
    }

    override fun withCustomTag(customTagChatFilter: ChatFilter.Tag): Flow<Resource<List<Chat>>> {
        return flow {
            emit(Resource.Loading())
            try {
                emitAll(
                    db.chatDao.queryChatByTag(customTagChatFilter.label).map {
                        Resource.Success(it.map { it.toChat() })
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error" + e.message))
            }
        }
    }

    override suspend fun getChatsByIds(ids: List<Long>): List<Chat> {
        if (ids.isEmpty()) return emptyList()
        return db.chatDao.getChatsByIds(ids).map { it.toChat() }
    }

    override suspend fun getAllChatsSnapshot(): List<Chat> = withContext(Dispatchers.IO) {
        db.chatDao.getAllChatsSnapshot().map { it.toChat() }
    }

    override suspend fun createOrGetChatFromExtension(
        paraboxChat: com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat,
        pkg: String,
        extensionId: Long,
    ): Chat? = withContext(Dispatchers.IO) {
        val existingId = db.chatDao.checkChat(pkg, extensionId, paraboxChat.uid)
        val chatId = if (existingId != null && existingId > 0L) {
            existingId
        } else {
            db.chatDao.insertChat(
                ChatEntity(
                    name = paraboxChat.basicInfo.name,
                    avatar = paraboxChat.basicInfo.avatar,
                    latestMessageId = null,
                    isHidden = false,
                    isPinned = false,
                    isArchived = false,
                    isNotificationEnabled = true,
                    tags = emptyList(),
                    subChatIds = emptyList(),
                    type = paraboxChat.type,
                    pkg = pkg,
                    uid = paraboxChat.uid,
                    extensionId = extensionId,
                )
            )
        }
        if (chatId > 0L) db.chatDao.getChatByIdWithoutObserve(chatId)?.toChat() else null
    }

    override suspend fun saveCompiledChat(
        name: String,
        avatar: com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo,
        subChatIds: List<Long>,
        editingChatId: Long?,
    ): Chat? = withContext(Dispatchers.IO) {
        val selectedChats = db.chatDao.getChatsByIds(subChatIds)
        val flattenedLeafIds = buildList {
            selectedChats.forEach { c ->
                if (c.chatId == editingChatId) return@forEach
                if (c.subChatIds.isNotEmpty()) {
                    addAll(c.subChatIds)
                } else {
                    add(c.chatId)
                }
            }
        }.distinct()
        if (flattenedLeafIds.isEmpty()) return@withContext null

        val leafChats = db.chatDao.getChatsByIds(flattenedLeafIds)
        val resolvedAvatar = if (avatar !is com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo.ParaboxEmptyInfo) {
            avatar
        } else {
            leafChats.firstOrNull()?.toChat()?.avatar
                ?: com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo.ParaboxEmptyInfo
        }
        val latestMsgId = leafChats.mapNotNull { it.latestMessageId }
            .mapNotNull { id -> db.messageDao.getMessageById(id) }
            .maxByOrNull { it.timestamp }
            ?.messageId

        val targetId = if (editingChatId != null && editingChatId > 0L) {
            db.chatDao.updateCompiledChat(
                ChatCompiledUpdate(
                    chatId = editingChatId,
                    name = name,
                    avatar = resolvedAvatar,
                    subChatIds = flattenedLeafIds,
                    latestMessageId = latestMsgId,
                )
            )
            editingChatId
        } else {
            db.chatDao.insertChat(
                ChatEntity(
                    name = name,
                    avatar = resolvedAvatar,
                    latestMessageId = latestMsgId,
                    unreadMessageNum = leafChats.sumOf { it.unreadMessageNum },
                    isHidden = false,
                    isPinned = false,
                    isArchived = false,
                    isNotificationEnabled = true,
                    tags = emptyList(),
                    subChatIds = flattenedLeafIds,
                    type = com.ojhdtapp.paraboxdevelopmentkit.model.chat.ParaboxChat.TYPE_OTHER,
                    pkg = COMPILED_CHAT_PKG,
                    uid = "compiled_${java.util.UUID.randomUUID()}",
                    extensionId = null,
                )
            )
        }
        if (targetId > 0L) {
            MainRepositoryImpl.invalidateCompiledChatsCache()
            db.chatDao.getChatByIdWithoutObserve(targetId)?.toChat()
        } else {
            null
        }
    }

    companion object {
        const val COMPILED_CHAT_PKG = "com.ojhdtapp.parabox.compiled"
    }
}