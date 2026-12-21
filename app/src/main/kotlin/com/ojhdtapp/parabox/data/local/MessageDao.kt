package com.ojhdtapp.parabox.data.local

import androidx.paging.PagingSource
import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.RawQuery
import androidx.room.RoomWarnings
import androidx.room.Transaction
import androidx.room.Update
import androidx.sqlite.db.SupportSQLiteQuery
import com.ojhdtapp.parabox.data.local.entity.ChatEntity
import com.ojhdtapp.parabox.data.local.entity.ContactEntity
import com.ojhdtapp.parabox.data.local.entity.MessageEntity
import com.ojhdtapp.parabox.data.local.entity.MessageSendResultUpdate
import com.ojhdtapp.parabox.data.local.entity.MessageVerifyStateUpdate
import com.ojhdtapp.parabox.data.local.entity.MessageWithSenderEntity
import com.ojhdtapp.parabox.data.local.entity.QueryMessageEntity
import com.ojhdtapp.parabox.domain.model.QueryMessage
import kotlinx.coroutines.flow.Flow

@Dao
interface MessageDao {
    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessage(message: MessageEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertMessages(messages: List<MessageEntity>): List<Long>

    @RawQuery(observedEntities = [MessageEntity::class, ContactEntity::class])
    fun getMessagePagingSource(query: SupportSQLiteQuery): PagingSource<Int, MessageWithSenderEntity>

    @SuppressWarnings(RoomWarnings.CURSOR_MISMATCH)
    @Query(
        "SELECT * FROM message_entity " +
                "WHERE chatId IN (:chatIdList) " + "ORDER BY message_entity.timestamp DESC"
    )
    fun getMessagePagingSource(chatIdList: List<Long>): PagingSource<Int, MessageEntity>

    @Query(
        "SELECT * FROM message_entity " +
                "WHERE messageId = :messageId " +
                "LIMIT 1"
    )
    fun getMessageById(messageId: Long): MessageEntity?

    @Query(
        "SELECT messageId FROM message_entity " +
                "WHERE pkg = :pkg AND extensionId = :extensionId AND uid = :uid " +
                "LIMIT 1"
    )
    suspend fun checkMessage(pkg: String, extensionId: Long, uid: String): Long?

    @Query(
        "SELECT uid FROM message_entity " +
                "WHERE pkg = :pkg AND extensionId = :extensionId AND uid IN (:uids)"
    )
    suspend fun getExistingUids(pkg: String, extensionId: Long, uids: List<String>): List<String>

    @Query(
        "SELECT * FROM message_entity " +
                "WHERE chatId = :chatId " +
                "ORDER BY timestamp DESC, messageId DESC " +
                "LIMIT 1"
    )
    suspend fun getLatestMessageByChatId(chatId: Long): MessageEntity?

    @Query(
        "SELECT * FROM message_entity " +
                "WHERE chatId IN (:chatIdList) AND uid != '' " +
                "ORDER BY timestamp ASC, messageId ASC " +
                "LIMIT 1"
    )
    suspend fun getOldestMessageByChatIds(chatIdList: List<Long>): MessageEntity?

    @Query("DELETE FROM message_entity WHERE messageId = :messageId")
    fun deleteMessageById(messageId: Long): Int

    @Query("DELETE FROM message_entity WHERE messageId IN (:messageIdList)")
    fun deleteMessageById(messageIdList: List<Long>): Int

    @Query("SELECT COUNT(*) FROM message_entity")
    suspend fun getTotalMessageCount(): Int

    @Query(
        "SELECT chatId AS chatId, COUNT(*) AS messageCount, COALESCE(MAX(timestamp), 0) AS latestTimestamp " +
            "FROM message_entity GROUP BY chatId"
    )
    suspend fun getMessageStatsByChat(): List<ChatMessageStatsTuple>

    @Query("SELECT * FROM message_entity WHERE chatId IN (:chatIds)")
    suspend fun getMessagesByChatIds(chatIds: List<Long>): List<MessageEntity>

    @Query("DELETE FROM message_entity WHERE chatId IN (:chatIds)")
    suspend fun deleteMessagesByChatIds(chatIds: List<Long>): Int

    @Query("DELETE FROM message_entity WHERE chatId NOT IN (SELECT chatId FROM chat_entity)")
    suspend fun deleteOrphanMessages(): Int

    @Update(entity = MessageEntity::class)
    fun updateVerifiedState(obj: MessageVerifyStateUpdate): Int

    @Update(entity = MessageEntity::class)
    fun updateSendResult(obj: MessageSendResultUpdate): Int

    @Query("UPDATE message_entity SET verified = 0, timestamp = :timestamp WHERE messageId = :messageId")
    fun updateTimestampAndUnverify(messageId: Long, timestamp: Long): Int

    @Query("UPDATE message_entity SET contents = :contents, contentString = :contentString WHERE messageId = :messageId")
    suspend fun updateMessageContents(
        messageId: Long,
        contents: List<com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement>,
        contentString: String,
    ): Int

//    @Query("SELECT * FROM message_entity WHERE name LIKE '%' || :query || '%' OR contentString LIKE '%' || :query || '%'")
//    fun queryMessage(query: String): List<MessageEntity>
//
//    @Query("SELECT * FROM message_entity " +
//            "JOIN contact_message_cross_ref ON contact_message_cross_ref.messageId = message_entity.messageId " +
//            "JOIN contact_entity ON contact_entity.contactId = contact_message_cross_ref.contactId " +
//            "WHERE message_entity.name LIKE '%' || :query || '%' OR message_entity.contentString LIKE '%' || :query || '%' ")
//    fun queryContactWithMessages(query: String) : Map<ContactEntity, List<MessageEntity>>

    @Transaction
    @Query("SELECT * FROM message_entity WHERE contentString LIKE '%' || :query || '%'")
    fun queryMessage(query: String): List<QueryMessageEntity>

    @Transaction
    @Query("SELECT * FROM message_entity WHERE contentString LIKE '%' || :query || '%' LIMIT :limit")
    fun queryMessageWithLimit(query: String, limit: Int): List<QueryMessageEntity>

    @Transaction
    @Query(
        "SELECT * FROM message_entity " +
                "ORDER BY message_entity.timestamp DESC " +
                "LIMIT :limit"
    )
    fun getMessageWithLimit(limit: Int): List<QueryMessageEntity>

    @Transaction
    @RawQuery(observedEntities = [MessageEntity::class, ContactEntity::class])
    suspend fun searchMessagesWithSender(query: SupportSQLiteQuery): List<MessageWithSenderEntity>

    @Transaction
    @Query(
        "SELECT * FROM message_entity " +
                "WHERE pkg = :pkg AND extensionId = :extensionId AND uid IN (:uids) " +
                "ORDER BY timestamp DESC, messageId DESC"
    )
    suspend fun getMessagesWithSenderByUids(
        pkg: String,
        extensionId: Long,
        uids: List<String>,
    ): List<MessageWithSenderEntity>

    @Transaction
    @Query(
        "SELECT * FROM message_entity " +
                "WHERE (contentTypes & :contentTypesMask) > 0 " +
                "ORDER BY timestamp DESC, messageId DESC " +
                "LIMIT :limit"
    )
    fun observeMessagesByContentTypes(
        contentTypesMask: Int,
        limit: Int,
    ): Flow<List<QueryMessageEntity>>

    @Query(
        "SELECT COUNT(*) FROM message_entity " +
                "WHERE chatId IN (:chatIdList) " +
                "AND (timestamp > :timestamp OR (timestamp = :timestamp AND messageId > :messageId))"
    )
    suspend fun countMessagesNewerThan(
        chatIdList: List<Long>,
        timestamp: Long,
        messageId: Long,
    ): Int
}

data class ChatMessageStatsTuple(
    val chatId: Long,
    val messageCount: Int,
    val latestTimestamp: Long,
)