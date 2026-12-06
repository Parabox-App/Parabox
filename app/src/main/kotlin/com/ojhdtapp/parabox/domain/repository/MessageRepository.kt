package com.ojhdtapp.parabox.domain.repository

import androidx.paging.PagingSource
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.data.local.entity.MessageEntity
import com.ojhdtapp.parabox.data.local.entity.MessageWithSenderEntity
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.QueryMessage
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import kotlinx.coroutines.flow.Flow

interface MessageRepository {
    fun getMessagePagingSource(chatIdList: List<Long>, filter: List<MessageFilter>): PagingSource<Int, MessageWithSenderEntity>
    fun getMessageById(messageId: Long): Flow<Resource<Message>>
    fun getMessageWithLimit(limit: Int): Flow<Resource<List<QueryMessage>>>
    fun queryMessageWithLimit(query: String, limit: Int): Flow<Resource<List<QueryMessage>>>
    suspend fun getOldestMessageByChatIds(chatIdList: List<Long>): Message?
    suspend fun searchMessagesInChats(
        chatIdList: List<Long>,
        query: String,
        senderFilter: MessageFilter.SenderFilter = MessageFilter.SenderFilter.All,
        dateFilter: MessageFilter.DateFilter = MessageFilter.DateFilter.All,
        contentTypeFilter: MessageFilter.ContentTypeFilter = MessageFilter.ContentTypeFilter.All,
        extensionFilter: MessageFilter.ExtensionFilter = MessageFilter.ExtensionFilter.All,
        limit: Int = 200,
    ): List<MessageWithSenderEntity>

    suspend fun getMessagesWithSenderByUids(
        pkg: String,
        extensionId: Long,
        uids: List<String>,
    ): List<MessageWithSenderEntity>

    suspend fun countMessagesNewerThan(
        chatIdList: List<Long>,
        timestamp: Long,
        messageId: Long,
    ): Int

    fun observeMessagesByContentTypes(
        contentTypesMask: Int,
        limit: Int = 200,
    ): Flow<List<QueryMessage>>

    suspend fun updateLoadedForward(
        messageId: Long,
        targetForwardId: String,
        loadedForward: com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxForward,
    ): Boolean
}