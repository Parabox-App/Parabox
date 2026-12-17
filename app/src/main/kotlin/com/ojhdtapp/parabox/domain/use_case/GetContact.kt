package com.ojhdtapp.parabox.domain.use_case

import androidx.paging.Pager
import androidx.paging.PagingConfig
import androidx.paging.PagingData
import androidx.paging.map
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.domain.repository.ContactRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import javax.inject.Inject

class GetContact @Inject constructor(
    val repository: ContactRepository
) {
    fun byId(contactId: Long): Flow<Resource<Contact>> {
        return repository.getContactById(contactId)
    }

    fun withExtensionInfoById(contactId: Long): Flow<Resource<ContactWithExtensionInfo>> {
        return repository.getContactWithExtensionInfoById(contactId)
    }

    fun byPlatformInfo(
        pkg: String,
        uid: String,
        fallbackName: String? = null,
        chatId: Long? = null,
    ): Flow<Resource<Contact>> {
        return repository.getContactByPlatformInfo(pkg, uid, fallbackName, chatId)
    }

    fun observeAllWithExtensionInfo(): Flow<List<ContactWithExtensionInfo>> {
        return repository.observeAllContactsWithExtensionInfo()
    }

    fun pagingSource(friendOnly: Boolean): Flow<PagingData<ContactWithExtensionInfo>> {
        return Pager(
            PagingConfig(
                pageSize = 20,
                enablePlaceholders = true,
                initialLoadSize = 20
            )
        ){ repository.getContactWithExtensionInfoPagingSource(friendOnly) }
            .flow
            .map { pagingData ->
                pagingData.map {
                    it.toContactWithExtensionInfo()
                }
            }
    }
    fun observeInChatWithExtensionInfo(chatIds: List<Long>): Flow<List<ContactWithExtensionInfo>> {
        return repository.observeContactsInChatWithExtensionInfo(chatIds)
    }

    fun inChatPagingSource(chatIds: List<Long>) : Flow<PagingData<ContactWithExtensionInfo>> {
        return Pager(
            PagingConfig(
                pageSize = 20,
                enablePlaceholders = true,
                initialLoadSize = 20
            )
        ){ repository.getContactInChatWithExtensionInfoPagingSource(chatIds) }
            .flow
            .map { pagingData ->
                pagingData.map {
                    it.toContactWithExtensionInfo()
                }
            }
    }

}