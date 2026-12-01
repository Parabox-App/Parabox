package com.ojhdtapp.parabox.domain.use_case

import android.util.Log
import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.insertSeparators
import androidx.paging.map
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.domain.model.Message
import com.ojhdtapp.parabox.domain.model.filter.MessageFilter
import com.ojhdtapp.parabox.domain.repository.MessageRepository
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.model.ChatPageUiModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetMessage @Inject constructor(
    val repository: MessageRepository
) {
    operator fun invoke(chatIdList: List<Long>, filter: List<MessageFilter>): Flow<PagingData<ChatPageUiModel>> {
        Log.d("parabox", "getMessage: ${chatIdList}")
        return Pager(
            PagingConfig(
                pageSize = 40,
                prefetchDistance = 40,
                enablePlaceholders = true,
                initialLoadSize = 40
            )
        ) {
            repository.getMessagePagingSource(
                chatIdList, filter,
            )
        }
            .flow
            .map { pagingData ->
                pagingData.map {
                    it.toMessageWithSender()
                }
            }.map { it.insertSeparators { before: ChatPageUiModel.MessageWithSender?, after: ChatPageUiModel.MessageWithSender? ->
                if((before?.message?.timestamp?:0) - (after?.message?.timestamp ?: 0) > 180000){
                    ChatPageUiModel.Divider(before!!.message.timestamp)
                } else {
                    null
                }
            } }
    }

    fun byId(messageId: Long): Flow<Resource<Message>> {
        return repository.getMessageById(messageId)
    }

    suspend fun oldestByChatIds(chatIdList: List<Long>): Message? {
        return repository.getOldestMessageByChatIds(chatIdList)
    }

    suspend fun searchInChats(
        chatIdList: List<Long>,
        query: String,
        senderFilter: MessageFilter.SenderFilter = MessageFilter.SenderFilter.All,
        dateFilter: MessageFilter.DateFilter = MessageFilter.DateFilter.All,
        contentTypeFilter: MessageFilter.ContentTypeFilter = MessageFilter.ContentTypeFilter.All,
        extensionFilter: MessageFilter.ExtensionFilter = MessageFilter.ExtensionFilter.All,
        limit: Int = 200,
    ): List<ChatPageUiModel.MessageWithSender> {
        return repository.searchMessagesInChats(
            chatIdList = chatIdList,
            query = query,
            senderFilter = senderFilter,
            dateFilter = dateFilter,
            contentTypeFilter = contentTypeFilter,
            extensionFilter = extensionFilter,
            limit = limit,
        ).map { it.toMessageWithSender() }
    }

    suspend fun byUidsWithSender(
        pkg: String,
        extensionId: Long,
        uids: List<String>,
    ): List<ChatPageUiModel.MessageWithSender> {
        return repository.getMessagesWithSenderByUids(pkg, extensionId, uids)
            .map { it.toMessageWithSender() }
    }

    suspend fun countNewerThan(
        chatIdList: List<Long>,
        timestamp: Long,
        messageId: Long,
    ): Int {
        return repository.countMessagesNewerThan(chatIdList, timestamp, messageId)
    }
}