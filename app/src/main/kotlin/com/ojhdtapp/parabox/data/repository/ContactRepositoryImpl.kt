package com.ojhdtapp.parabox.data.repository

import android.content.Context
import androidx.paging.PagingSource
import com.ojhdtapp.parabox.core.util.Resource
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.ContactEntity
import com.ojhdtapp.parabox.data.local.entity.ContactWithExtensionInfoEntity
import com.ojhdtapp.parabox.domain.model.Contact
import com.ojhdtapp.parabox.domain.model.ContactWithExtensionInfo
import com.ojhdtapp.parabox.domain.repository.ContactRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import javax.inject.Inject

class ContactRepositoryImpl @Inject constructor(
    val context: Context,
    private val db: AppDatabase,
) : ContactRepository {
    override fun queryContactWithLimit(query: String, limit: Int): Flow<Resource<List<Contact>>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    if (limit == 0) {
                        Resource.Success(db.contactDao.queryContact(query).map { it.toContact() })
                    } else {
                        Resource.Success(db.contactDao.queryContactWithLimit(query, limit).map { it.toContact() })
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun getContactWithLimit(limit: Int): Flow<Resource<List<Contact>>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    withContext(Dispatchers.IO) {
                        Resource.Success(db.contactDao.getContactWithLimit(limit).map { it.toContact() })
                    }
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun getContactById(contactId: Long): Flow<Resource<Contact>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    withContext(Dispatchers.IO) {
                        db.contactDao.getContactById(contactId)?.toContact()?.let {
                            Resource.Success(it)
                        }
                    } ?: Resource.Error("not found")
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun getContactWithExtensionInfoById(contactId: Long): Flow<Resource<ContactWithExtensionInfo>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    withContext(Dispatchers.IO) {
                        db.contactDao.getContactWithExtensionInfoById(contactId)?.toContactWithExtensionInfo()?.let {
                            Resource.Success(it)
                        }
                    } ?: Resource.Error("not found")
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun getContactByPlatformInfo(
        pkg: String,
        uid: String,
        fallbackName: String?,
        chatId: Long?,
    ): Flow<Resource<Contact>> {
        return flow {
            emit(Resource.Loading())
            try {
                emit(
                    withContext(Dispatchers.IO) {
                        val validUid = uid.takeIf { it.isNotBlank() && it != "0" }
                        val cleanName = fallbackName?.removePrefix("@")?.trim()?.takeIf { it.isNotBlank() }
                        val entity = validUid?.let { db.contactDao.getContactByPlatformInfo(pkg, it) }
                            ?: cleanName?.let { name ->
                                chatId?.let { cid -> db.contactDao.getContactByChatAndName(cid, pkg, name) }
                                    ?: db.contactDao.getContactByPkgAndName(pkg, name)
                            }
                        entity?.toContact()?.let {
                            Resource.Success(it)
                        }
                    } ?: Resource.Error("not found")
                )
            } catch (e: Exception) {
                e.printStackTrace()
                emit(Resource.Error("unknown error"))
            }
        }
    }

    override fun observeAllContactsWithExtensionInfo(): Flow<List<ContactWithExtensionInfo>> {
        return db.contactDao.observeAllContactsWithExtensionInfo().map { list ->
            list.map { it.toContactWithExtensionInfo() }
        }
    }

    override fun getContactPagingSource(): PagingSource<Int, ContactEntity> {
        return db.contactDao.getContactPagingSource()
    }

    override fun getContactWithExtensionInfoPagingSource(friendOnly: Boolean): PagingSource<Int, ContactWithExtensionInfoEntity> {
        return if (friendOnly) {
            db.contactDao.getFriendWithExtensionInfoPagingSource()
        } else {
            db.contactDao.getContactWithExtensionInfoPagingSource()
        }
    }

    override fun getContactInChatWithExtensionInfoPagingSource(chatIds: List<Long>): PagingSource<Int, ContactWithExtensionInfoEntity> {
        return db.contactDao.getContactInChatWithExtensionInfoPagingSource(chatIds)
    }

    override fun observeContactsInChatWithExtensionInfo(chatIds: List<Long>): Flow<List<ContactWithExtensionInfo>> {
        return db.contactDao.observeContactsInChatWithExtensionInfo(chatIds).map { list ->
            list.map { it.toContactWithExtensionInfo() }
        }
    }
}