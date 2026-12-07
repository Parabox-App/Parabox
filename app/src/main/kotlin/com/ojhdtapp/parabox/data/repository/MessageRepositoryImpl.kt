package com.ojhdtapp.parabox.data.repository

import android.content.Context
import androidx.paging.PagingSource
import androidx.sqlite.db.SimpleSQLiteQuery
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.MessageEntity
import com.ojhdtapp.parabox.data.local.entity.MessageWithSenderEntity
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.QueryMessage
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.domain.repository.MessageRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class MessageRepositoryImpl @Inject constructor(
    val context: Context,
    private val db: AppDatabase,
) : MessageRepository {
    override fun getMessagePagingSource(
        chatIdList: List<Long>,
        filter: List<MessageFilter>
    ): PagingSource<Int, MessageWithSenderEntity> {
        val queryStr = buildString {
            append("SELECT message_entity.* FROM message_entity ")
            append("WHERE chatId IN (${chatIdList.joinToString(",")}) ")
            filter.forEachIndexed { index, messageFilter ->
                append("AND ")
                when (messageFilter) {
                    is MessageFilter.ContentFilter -> {
                        append("contentString LIKE '%{${messageFilter.queryString}}%' ")
                    }

                    is MessageFilter.ContentTypeFilter -> {
                        append("contentTypes & ${messageFilter.andValue} ")
                    }

                    is MessageFilter.DateFilter.WithinThreeDays -> {
                        append("timestamp + 259200000 > ${System.currentTimeMillis()} ")
                    }

                    is MessageFilter.DateFilter.WithinThisWeek -> {
                        append("timestamp + 604800000 > ${System.currentTimeMillis()} ")
                    }

                    is MessageFilter.DateFilter.WithinThisMonth -> {
                        append("timestamp + 2592000000 > ${System.currentTimeMillis()} ")
                    }

                    is MessageFilter.DateFilter.MoreThanAMonth -> {
                        append("timestamp + 2592000000 < ${System.currentTimeMillis()} ")
                    }

                    is MessageFilter.DateFilter.Custom -> {
                        append("timestamp > ${messageFilter.timestampStart} AND timestamp < ${messageFilter.timestampEnd} ")
                    }

                    is MessageFilter.SenderFilter.Custom -> {
                        append("senderId = ${messageFilter.senderId} ")
                    }

                    is MessageFilter.ChatFilter.Custom -> {
                        append("chatId = ${messageFilter.chatId} ")
                    }

                    else -> {

                    }
                }
            }
            append("ORDER BY message_entity.timestamp DESC")
        }
        val query = SimpleSQLiteQuery(queryStr)
        return db.messageDao.getMessagePagingSource(query)
    }

    override fun getMessageById(messageId: Long): Flow<Resource<Message>> {
        return flow {
            emit(Resource.Loading())
            val result = try {
                db.messageDao.getMessageById(messageId)?.toMessage()?.let {
                    Resource.Success(it)
                } ?: Resource.Error("not found")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Resource.Error("unknown error")
            }
            emit(result)
        }
    }

    override fun getMessageWithLimit(limit: Int): Flow<Resource<List<QueryMessage>>> {
        return flow {
            emit(Resource.Loading())
            val result = try {
                Resource.Success(db.messageDao.getMessageWithLimit(limit).map { it.toQueryMessage() })
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                e.printStackTrace()
                Resource.Error("unknown error")
            }
            emit(result)
        }
    }

    override fun queryMessageWithLimit(query: String, limit: Int): Flow<Resource<List<QueryMessage>>> {
        return flow {
            emit(Resource.Loading())
            val result = try {
                if (limit == 0) {
                    Resource.Success(db.messageDao.queryMessage(query).map { it.toQueryMessage() })
                } else {
                    Resource.Success(db.messageDao.queryMessageWithLimit(query, limit).map { it.toQueryMessage() })
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Resource.Error("unknown error")
            }
            emit(result)
        }
    }

    override suspend fun getOldestMessageByChatIds(chatIdList: List<Long>): Message? {
        if (chatIdList.isEmpty()) return null
        return db.messageDao.getOldestMessageByChatIds(chatIdList)?.toMessage()
    }

    override suspend fun searchMessagesInChats(
        chatIdList: List<Long>,
        query: String,
        senderFilter: MessageFilter.SenderFilter,
        dateFilter: MessageFilter.DateFilter,
        contentTypeFilter: MessageFilter.ContentTypeFilter,
        extensionFilter: MessageFilter.ExtensionFilter,
        limit: Int,
    ): List<MessageWithSenderEntity> {
        if (chatIdList.isEmpty()) return emptyList()
        val args = mutableListOf<Any>()
        val sql = buildString {
            append("SELECT message_entity.* FROM message_entity WHERE chatId IN (")
            append(chatIdList.joinToString(",") { "?" })
            args.addAll(chatIdList)
            append(") ")

            val trimmed = query.trim()
            if (trimmed.isNotEmpty()) {
                append("AND contentString LIKE ? ")
                args.add("%$trimmed%")
            }

            if (senderFilter is MessageFilter.SenderFilter.Custom) {
                if (senderFilter.sentByMeOnly) {
                    append("AND sentByMe = 1 ")
                } else {
                    append("AND senderId = ? ")
                    args.add(senderFilter.senderId)
                }
            }

            val (minTs, maxTs) = dateFilter.timeRangeMillis()
            if (minTs != null) {
                append("AND timestamp >= ? ")
                args.add(minTs)
            }
            if (maxTs != null) {
                append("AND timestamp <= ? ")
                args.add(maxTs)
            }

            if (contentTypeFilter !is MessageFilter.ContentTypeFilter.All && contentTypeFilter.andValue > 0) {
                append("AND (contentTypes & ?) > 0 ")
                args.add(contentTypeFilter.andValue)
            }

            if (extensionFilter is MessageFilter.ExtensionFilter.Custom) {
                append("AND extensionId = ? ")
                args.add(extensionFilter.extensionId)
            }

            append("ORDER BY timestamp DESC, messageId DESC LIMIT ?")
            args.add(limit.coerceIn(1, 500))
        }
        return db.messageDao.searchMessagesWithSender(SimpleSQLiteQuery(sql, args.toTypedArray()))
    }

    override suspend fun getMessagesWithSenderByUids(
        pkg: String,
        extensionId: Long,
        uids: List<String>,
    ): List<MessageWithSenderEntity> {
        if (uids.isEmpty()) return emptyList()
        return uids.distinct().chunked(200).flatMap { chunk ->
            db.messageDao.getMessagesWithSenderByUids(pkg, extensionId, chunk)
        }
    }

    override suspend fun countMessagesNewerThan(
        chatIdList: List<Long>,
        timestamp: Long,
        messageId: Long,
    ): Int {
        if (chatIdList.isEmpty()) return 0
        return db.messageDao.countMessagesNewerThan(chatIdList, timestamp, messageId)
    }

    override fun observeMessagesByContentTypes(
        contentTypesMask: Int,
        limit: Int,
    ): Flow<List<QueryMessage>> {
        return db.messageDao.observeMessagesByContentTypes(contentTypesMask, limit)
            .map { list -> list.map { it.toQueryMessage() } }
    }

    override suspend fun updateLoadedForward(
        messageId: Long,
        targetForwardId: String,
        loadedForward: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward,
    ): Boolean {
        val entity = db.messageDao.getMessageById(messageId) ?: return false
        val (updatedContents, changed) = com.ojhdtapp.parabox.domain.util.ForwardTreeUpdater.replaceForwardById(
            elements = entity.contents,
            targetForwardId = targetForwardId,
            loadedForward = loadedForward,
        )
        if (!changed) return false
        val contentString = updatedContents.joinToString(" ") { it.contentToString() }
        return db.messageDao.updateMessageContents(
            messageId = messageId,
            contents = updatedContents,
            contentString = contentString,
        ) > 0
    }
}
