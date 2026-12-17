package com.ojhdtapp.parabox.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import com.ojhdtapp.parabox.data.local.entity.ContactBasicInfoUpdate
import com.ojhdtapp.parabox.data.local.entity.ContactEntity
import com.ojhdtapp.parabox.data.local.entity.ContactFriendStatusUpdate
import com.ojhdtapp.parabox.data.local.entity.ContactFriendSyncUpdate
import com.ojhdtapp.parabox.data.local.entity.ContactWithExtensionInfoEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface ContactDao {
    @Query("SELECT contactId FROM contact_entity " +
            "WHERE pkg = :pkg AND connectionId = :connectionId AND uid = :uid LIMIT 1")
    fun checkContact(pkg: String, connectionId: Long, uid: String) : Long?

    @Query("SELECT * FROM contact_entity " +
            "WHERE pkg = :pkg AND uid = :uid LIMIT 1")
    fun getContactByPlatformInfo(pkg: String, uid: String) : ContactEntity?

    @Query("SELECT c.* FROM contact_entity c " +
            "INNER JOIN contact_chat_cross_ref r ON c.contactId = r.contactId " +
            "WHERE r.chatId = :chatId AND c.pkg = :pkg AND c.name = :name LIMIT 1")
    fun getContactByChatAndName(chatId: Long, pkg: String, name: String): ContactEntity?

    @Query("SELECT * FROM contact_entity " +
            "WHERE pkg = :pkg AND name = :name LIMIT 1")
    fun getContactByPkgAndName(pkg: String, name: String): ContactEntity?

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    fun insertContact(contact: ContactEntity): Long

    @Query(
        "SELECT * FROM contact_entity " +
                "WHERE contactId = :contactId " +
                "LIMIT 1"
    )
    fun getContactById(contactId: Long): ContactEntity?

    @Query("SELECT * FROM contact_entity WHERE contactId IN (:contactIds)")
    suspend fun getContactsByIds(contactIds: List<Long>): List<ContactEntity>

    @Transaction
    @Query(
        "SELECT * FROM contact_entity " +
                "WHERE contactId = :contactId " +
                "LIMIT 1"
    )
    fun getContactWithExtensionInfoById(contactId: Long): ContactWithExtensionInfoEntity?

    @Query("SELECT * FROM contact_entity WHERE name LIKE '%' || :query || '%'")
    fun queryContact(query: String): List<ContactEntity>

    @Query("SELECT * FROM contact_entity WHERE name LIKE '%' || :query || '%' LIMIT :limit")
    fun queryContactWithLimit(query: String, limit: Int): List<ContactEntity>

    @Query(
        "SELECT * FROM contact_entity " +
                "LIMIT :limit"
    )
    fun getContactWithLimit(limit: Int): List<ContactEntity>

    @Update(entity = ContactEntity::class)
    fun updateBasicInfo(obj: ContactBasicInfoUpdate): Int

    @Update(entity = ContactEntity::class)
    fun updateFriendSync(obj: ContactFriendSyncUpdate): Int

    @Update(entity = ContactEntity::class)
    fun updateFriendStatus(obj: ContactFriendStatusUpdate): Int

    @Query("SELECT * FROM contact_entity WHERE pkg = :pkg AND connectionId = :connectionId")
    fun getContactsByConnection(pkg: String, connectionId: Long): List<ContactEntity>

    @Query("SELECT * FROM contact_entity " +
            "ORDER BY name")
    fun getContactPagingSource(): PagingSource<Int, ContactEntity>

    @Transaction
    @Query(
        "SELECT contact_entity.* FROM contact_entity " +
            "INNER JOIN connection_info_entity ON contact_entity.connectionId = connection_info_entity.connectionId " +
            "WHERE contact_entity.uid != '__parabox_self__' " +
            "ORDER BY contact_entity.name collate localized"
    )
    fun observeAllContactsWithExtensionInfo(): Flow<List<ContactWithExtensionInfoEntity>>

    @Transaction
    @Query(
        "SELECT contact_entity.* FROM contact_entity " +
            "INNER JOIN connection_info_entity ON contact_entity.connectionId = connection_info_entity.connectionId " +
            "WHERE contact_entity.uid != '__parabox_self__' " +
            "ORDER BY contact_entity.name collate localized"
    )
    fun getContactWithExtensionInfoPagingSource(): PagingSource<Int, ContactWithExtensionInfoEntity>

    @Transaction
    @Query(
        "SELECT contact_entity.* FROM contact_entity " +
            "INNER JOIN connection_info_entity ON contact_entity.connectionId = connection_info_entity.connectionId " +
            "WHERE contact_entity.isFriend AND contact_entity.uid != '__parabox_self__' " +
            "ORDER BY contact_entity.name collate localized"
    )
    fun getFriendWithExtensionInfoPagingSource(): PagingSource<Int, ContactWithExtensionInfoEntity>

    @Transaction
    @Query("SELECT contact_entity.* FROM contact_entity " +
            "INNER JOIN contact_chat_cross_ref ref ON contact_entity.contactId == ref.contactId " +
            "WHERE ref.chatId IN (:chatIds) " +
            "ORDER BY contact_entity.name collate localized")
    fun getContactInChatWithExtensionInfoPagingSource(chatIds: List<Long>) : PagingSource<Int, ContactWithExtensionInfoEntity>

    @Transaction
    @Query(
        "SELECT DISTINCT contact_entity.* FROM contact_entity " +
            "INNER JOIN contact_chat_cross_ref ref ON contact_entity.contactId == ref.contactId " +
            "WHERE ref.chatId IN (:chatIds) " +
            "ORDER BY contact_entity.name collate localized"
    )
    fun observeContactsInChatWithExtensionInfo(chatIds: List<Long>): Flow<List<ContactWithExtensionInfoEntity>>
}