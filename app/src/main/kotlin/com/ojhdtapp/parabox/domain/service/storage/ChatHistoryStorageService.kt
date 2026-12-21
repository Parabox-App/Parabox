package com.ojhdtapp.parabox.domain.service.storage

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.room.withTransaction
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.DatabaseBackup
import com.ojhdtapp.parabox.data.local.entity.ChatCompiledUpdate
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAudio
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import java.io.File
import javax.inject.Inject
import javax.inject.Singleton

data class ChatHistoryOverview(
    val dbSizeBytes: Long = 0L,
    val totalChatCount: Int = 0,
    val totalMessageCount: Int = 0,
    val connectionGroups: List<ConnectionHistoryGroup> = emptyList(),
    val chatItems: List<ChatHistoryItem> = emptyList(),
)

data class ConnectionHistoryGroup(
    val groupKey: String,
    val connectionId: Long?,
    val displayName: String,
    val extensionName: String,
    val pkg: String,
    val isRemovedConnection: Boolean,
    val chatCount: Int,
    val messageCount: Int,
    val latestTimestamp: Long,
    val chatIds: List<Long>,
)

data class ChatHistoryItem(
    val chatId: Long,
    val name: String,
    val avatar: ParaboxResourceInfo,
    val groupKey: String,
    val connectionName: String,
    val pkg: String,
    val extensionId: Long?,
    val isRemovedConnection: Boolean,
    val messageCount: Int,
    val latestTimestamp: Long,
    val isPinned: Boolean,
    val isArchived: Boolean,
    val isCompiled: Boolean,
)

data class ChatHistoryDeleteResult(
    val deletedChatCount: Int,
    val deletedMessageCount: Int,
    val deletedFileCount: Int,
    val freedBytes: Long,
)

@Singleton
class ChatHistoryStorageService @Inject constructor(
    @ApplicationContext private val context: Context,
    private val db: AppDatabase,
) {
    companion object {
        private const val TAG = "ChatHistoryStorage"
        private const val REMOVED_GROUP_KEY = "removed"
        private const val SQL_CHUNK_SIZE = 500
    }

    suspend fun loadSummary(): Pair<Long, Int> = withContext(Dispatchers.IO) {
        getDatabaseDiskSizeBytes() to db.messageDao.getTotalMessageCount()
    }

    suspend fun loadOverview(): ChatHistoryOverview = withContext(Dispatchers.IO) {
        val dbSize = getDatabaseDiskSizeBytes()
        val connections = db.connectionInfoDao.getConnectionInfoList().first()
        val connById = connections.associateBy { it.connectionId }
        val chats = db.chatDao.getAllChatsSnapshot()
        val statsByChat = db.messageDao.getMessageStatsByChat().associateBy { it.chatId }
        val removedLabel = context.getString(R.string.chat_history_removed_connection)
        val unnamedChatLabel = context.getString(R.string.chat_history_unnamed_chat)

        val chatItems = chats.map { chat ->
            val stats = statsByChat[chat.chatId]
            val conn = chat.extensionId?.let { connById[it] }
            val isRemoved = conn == null
            val groupKey = if (conn != null) "conn_${conn.connectionId}" else REMOVED_GROUP_KEY
            val connectionName = conn?.let { it.alias.ifBlank { it.name } } ?: removedLabel
            val displayAvatar = ExtensionResourceUri.resolveDisplayAvatarInfo(
                avatar = chat.avatar,
                pkg = chat.pkg,
                extensionId = chat.extensionId,
                uid = chat.uid,
                isChat = true,
            )
            ChatHistoryItem(
                chatId = chat.chatId,
                name = chat.name?.takeIf { it.isNotBlank() } ?: unnamedChatLabel,
                avatar = displayAvatar,
                groupKey = groupKey,
                connectionName = connectionName,
                pkg = chat.pkg,
                extensionId = chat.extensionId,
                isRemovedConnection = isRemoved,
                messageCount = stats?.messageCount ?: 0,
                latestTimestamp = stats?.latestTimestamp ?: 0L,
                isPinned = chat.isPinned,
                isArchived = chat.isArchived,
                isCompiled = chat.subChatIds.isNotEmpty(),
            )
        }.sortedWith(
            compareByDescending<ChatHistoryItem> { it.messageCount }
                .thenByDescending { it.latestTimestamp }
                .thenBy { it.name.lowercase() }
        )

        val groupedByKey = chatItems.groupBy { it.groupKey }
        val connectionGroups = groupedByKey.map { (groupKey, items) ->
            val firstItem = items.first()
            val conn = firstItem.extensionId?.let { connById[it] }
            ConnectionHistoryGroup(
                groupKey = groupKey,
                connectionId = conn?.connectionId,
                displayName = conn?.let { it.alias.ifBlank { it.name } } ?: removedLabel,
                extensionName = conn?.name ?: "",
                pkg = conn?.pkg ?: firstItem.pkg,
                isRemovedConnection = conn == null,
                chatCount = items.size,
                messageCount = items.sumOf { it.messageCount },
                latestTimestamp = items.maxOfOrNull { it.latestTimestamp } ?: 0L,
                chatIds = items.map { it.chatId },
            )
        }.sortedWith(
            compareBy<ConnectionHistoryGroup> { it.isRemovedConnection }
                .thenByDescending { it.messageCount }
                .thenByDescending { it.chatCount }
        )

        val totalMessages = chatItems.sumOf { it.messageCount }
        ChatHistoryOverview(
            dbSizeBytes = dbSize,
            totalChatCount = chatItems.size,
            totalMessageCount = totalMessages,
            connectionGroups = connectionGroups,
            chatItems = chatItems,
        )
    }

    suspend fun deleteChats(
        chatIds: Set<Long>,
        deleteLocalFiles: Boolean,
    ): ChatHistoryDeleteResult = withContext(Dispatchers.IO) {
        if (chatIds.isEmpty()) {
            return@withContext ChatHistoryDeleteResult(0, 0, 0, 0L)
        }
        val dbSizeBefore = getDatabaseDiskSizeBytes()
        val idList = chatIds.toList()

        // 1. Collect candidate local files before deleting messages from DB
        val candidateFiles = if (deleteLocalFiles) {
            val protectedPaths = collectFavoriteProtectedPaths()
            collectOwnedLocalFiles(idList, protectedPaths)
        } else {
            emptyList()
        }

        // 2. Delete messages, cross-refs, update compiled chats, and delete chat entries in a transaction
        var deletedMessageCount = 0
        var deletedChatCount = 0
        db.withTransaction {
            idList.chunked(SQL_CHUNK_SIZE).forEach { chunk ->
                deletedMessageCount += db.messageDao.deleteMessagesByChatIds(chunk)
                db.contactChatCrossRefDao.deleteByChatIds(chunk)
            }

            // Clean up references inside remaining compiled chats
            val compiledChats = db.chatDao.getCompiledChats()
            val emptyCompiledIds = mutableListOf<Long>()
            for (compiled in compiledChats) {
                if (compiled.chatId in chatIds) continue
                val remainingSubIds = compiled.subChatIds.filterNot { it in chatIds }
                if (remainingSubIds.size != compiled.subChatIds.size) {
                    if (remainingSubIds.isEmpty()) {
                        emptyCompiledIds += compiled.chatId
                    } else {
                        val latestMsg = remainingSubIds
                            .mapNotNull { subId -> db.messageDao.getLatestMessageByChatId(subId) }
                            .maxByOrNull { it.timestamp }
                        db.chatDao.updateCompiledChat(
                            ChatCompiledUpdate(
                                chatId = compiled.chatId,
                                name = compiled.name,
                                avatar = compiled.avatar,
                                subChatIds = remainingSubIds,
                                latestMessageId = latestMsg?.messageId,
                            )
                        )
                    }
                }
            }

            val allChatIdsToDelete = (idList + emptyCompiledIds).distinct()
            allChatIdsToDelete.chunked(SQL_CHUNK_SIZE).forEach { chunk ->
                deletedChatCount += db.chatDao.deleteChatsByIds(chunk)
            }
            db.messageDao.deleteOrphanMessages()
        }

        // 3. Delete owned local files if requested
        var deletedFileCount = 0
        var deletedFileBytes = 0L
        if (candidateFiles.isNotEmpty()) {
            for (file in candidateFiles) {
                runCatching {
                    if (file.exists() && file.isFile) {
                        val size = file.length()
                        if (file.delete()) {
                            deletedFileCount++
                            deletedFileBytes += size
                        }
                    }
                }.onFailure { err ->
                    Log.w(TAG, "Failed to delete local file ${file.absolutePath}: ${err.message}")
                }
            }
        }

        // 4. Reclaim SQLite disk space via WAL checkpoint + VACUUM
        reclaimDatabaseSpace()

        val dbSizeAfter = getDatabaseDiskSizeBytes()
        val freedDbBytes = (dbSizeBefore - dbSizeAfter).coerceAtLeast(0L)
        ChatHistoryDeleteResult(
            deletedChatCount = deletedChatCount,
            deletedMessageCount = deletedMessageCount,
            deletedFileCount = deletedFileCount,
            freedBytes = freedDbBytes + deletedFileBytes,
        )
    }

    private fun reclaimDatabaseSpace() {
        runCatching {
            val sqliteDb = db.openHelper.writableDatabase
            sqliteDb.query("PRAGMA wal_checkpoint(TRUNCATE)").use { cursor ->
                while (cursor.moveToNext()) { /* drain */ }
            }
            sqliteDb.execSQL("VACUUM")
        }.onFailure { err ->
            Log.w(TAG, "SQLite VACUUM failed: ${err.message}")
        }
    }

    private fun getDatabaseDiskSizeBytes(): Long {
        val mainFile = context.getDatabasePath(DatabaseBackup.DATABASE_NAME)
        val walFile = File("${mainFile.path}-wal")
        val shmFile = File("${mainFile.path}-shm")
        var total = 0L
        if (mainFile.exists()) total += mainFile.length()
        if (walFile.exists()) total += walFile.length()
        if (shmFile.exists()) total += shmFile.length()
        return total
    }

    private suspend fun collectFavoriteProtectedPaths(): Set<String> {
        val favorites = db.favoriteDao.getAllFavoritesSnapshot()
        val paths = HashSet<String>()
        for (fav in favorites) {
            extractLocalPaths(fav.contents, paths)
        }
        return paths
    }

    private suspend fun collectOwnedLocalFiles(
        chatIds: List<Long>,
        protectedPaths: Set<String>,
    ): List<File> {
        val ownedRoots = listOfNotNull(
            context.filesDir,
            context.cacheDir,
            context.getExternalFilesDir(null),
            context.externalCacheDir,
        ).mapNotNull { runCatching { it.canonicalPath }.getOrNull() }

        val candidatePaths = LinkedHashSet<String>()
        chatIds.chunked(SQL_CHUNK_SIZE).forEach { chunk ->
            val messages = db.messageDao.getMessagesByChatIds(chunk)
            for (msg in messages) {
                extractLocalPaths(msg.contents, candidatePaths)
            }
        }

        return candidatePaths.mapNotNull { path ->
            if (path in protectedPaths) return@mapNotNull null
            val file = File(path)
            val canonical = runCatching { file.canonicalPath }.getOrNull() ?: return@mapNotNull null
            if (canonical in protectedPaths) return@mapNotNull null
            val isOwned = ownedRoots.any { root ->
                canonical.startsWith("$root${File.separator}")
            }
            if (isOwned && file.exists() && file.isFile) file else null
        }
    }

    private fun extractLocalPaths(
        contents: List<ParaboxMessageElement>,
        target: MutableSet<String>,
    ) {
        for (element in contents) {
            val resInfo = when (element) {
                is ParaboxImage -> element.resourceInfo
                is ParaboxVideo -> element.resourceInfo
                is ParaboxFile -> element.resourceInfo
                is ParaboxAudio -> element.resourceInfo
                else -> null
            } ?: continue
            val uri = when (resInfo) {
                is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> resInfo.uri
                is ParaboxResourceInfo.ParaboxSyncedInfo ->
                    (resInfo.local as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                else -> null
            } ?: continue
            resolveFilePathFromUri(uri)?.let { path ->
                target.add(path)
                runCatching { File(path).canonicalPath }.getOrNull()?.let { target.add(it) }
            }
        }
    }

    private fun resolveFilePathFromUri(uri: Uri): String? {
        return when (uri.scheme) {
            "file" -> uri.path
            null -> uri.path?.takeIf { it.startsWith("/") }
            else -> null
        }
    }
}
