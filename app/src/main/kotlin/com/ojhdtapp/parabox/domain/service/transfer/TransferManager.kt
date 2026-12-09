package com.ojhdtapp.parabox.domain.service.transfer

import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.util.Log
import androidx.work.Data
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.NotificationUtil
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferDirection
import com.ojhdtapp.parabox.data.local.entity.TransferMediaType
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.CloudFileCategory
import com.ojhdtapp.parabox.domain.cloud.CloudFileItem
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Unified download & upload orchestrator backed by [ParaboxResourceInfo] and Room [TransferTaskEntity].
 *
 * - Standard `http(s)://` downloads are delegated to Android's system [DownloadManager] (native
 *   progress notification + HTTP Range resume) and synced into Room for the Work tab.
 * - `parabox-ext://` (TDLib/QQ/WeChat), Google Drive, and local resources use resumable
 *   [WorkManager] foreground workers (`FileDownloadWorker` / `DriveUploadWorker`) with `.part`
 *   byte-level resume checkpoints and system progress notifications.
 */
@Singleton
class TransferManager @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val googleDriveManager: GoogleDriveManager,
    private val oneDriveManager: OneDriveManager,
    private val notificationUtil: NotificationUtil,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val workManager: WorkManager by lazy { WorkManager.getInstance(context) }
    private val systemDownloadManager: DownloadManager by lazy {
        context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    }

    private var systemDownloadPollJob: Job? = null

    fun observeAllTasks(): Flow<List<TransferTaskEntity>> = database.transferTaskDao.observeAllTasks()

    fun observeActiveCount(): Flow<Int> = database.transferTaskDao.observeActiveCount()

    fun observeTaskByResourceKey(resourceKey: String): Flow<TransferTaskEntity?> =
        database.transferTaskDao.observeByResourceKey(resourceKey)

    fun observeTaskById(taskId: String): Flow<TransferTaskEntity?> =
        database.transferTaskDao.observeById(taskId)

    suspend fun enqueueDownload(
        resourceInfo: ParaboxResourceInfo,
        fileName: String,
        fileSize: Long = 0L,
        mimeType: String? = null,
        mediaType: Int = TransferMediaType.FILE,
        chatId: Long? = null,
        chatName: String? = null,
        connectionName: String? = null,
        messageId: Long? = null,
    ): TransferTaskEntity {
        val safeName = fileName.ifBlank {
            if (mediaType == TransferMediaType.VIDEO) "video_${System.currentTimeMillis()}.mp4"
            else "file_${System.currentTimeMillis()}"
        }
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: FileUtil.resolveMimeType(
            safeName,
            if (mediaType == TransferMediaType.VIDEO) "video/mp4" else "application/octet-stream",
        )
        val ext = safeName.substringAfterLast('.', "")
        val resourceKey = buildResourceKey(resourceInfo, TransferDestination.LOCAL, safeName)

        val existing = database.transferTaskDao.getByResourceKey(resourceKey)
        if (existing != null) {
            when (existing.status) {
                TransferStatus.RUNNING, TransferStatus.PENDING -> return existing
                TransferStatus.COMPLETED -> {
                    if (!existing.localUri.isNullOrBlank()) return existing
                }
                TransferStatus.PAUSED, TransferStatus.FAILED, TransferStatus.CANCELLED -> {
                    resumeOrRestartTask(existing)
                    return database.transferTaskDao.getById(existing.taskId) ?: existing
                }
            }
        }

        val taskId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val httpUrl = extractDirectHttpUrl(resourceInfo)

        if (httpUrl != null) {
            val sysId = enqueueSystemDownloadManager(
                url = httpUrl,
                fileName = safeName,
                mimeType = resolvedMime,
                mediaType = mediaType,
            )
            val entity = TransferTaskEntity(
                taskId = taskId,
                resourceKey = resourceKey,
                direction = TransferDirection.DOWNLOAD,
                destination = TransferDestination.LOCAL,
                mediaType = mediaType,
                fileName = safeName,
                mimeType = resolvedMime,
                extension = ext,
                resourceInfo = resourceInfo,
                status = if (sysId > 0L) TransferStatus.RUNNING else TransferStatus.FAILED,
                totalBytes = fileSize,
                systemDownloadId = sysId,
                chatId = chatId,
                chatName = chatName,
                connectionName = connectionName,
                messageId = messageId,
                errorMessage = if (sysId <= 0L) context.getString(R.string.core_transfer_system_dm_enqueue_failed) else null,
                createdAt = now,
                updatedAt = now,
            )
            database.transferTaskDao.upsert(entity)
            if (sysId > 0L) ensureSystemDownloadPoller()
            return entity
        }

        val entity = TransferTaskEntity(
            taskId = taskId,
            resourceKey = resourceKey,
            direction = TransferDirection.DOWNLOAD,
            destination = TransferDestination.LOCAL,
            mediaType = mediaType,
            fileName = safeName,
            mimeType = resolvedMime,
            extension = ext,
            resourceInfo = resourceInfo,
            status = TransferStatus.PENDING,
            totalBytes = fileSize,
            chatId = chatId,
            chatName = chatName,
            connectionName = connectionName,
            messageId = messageId,
            createdAt = now,
            updatedAt = now,
        )
        database.transferTaskDao.upsert(entity)
        scheduleFileDownloadWorker(taskId)
        return entity
    }

    suspend fun enqueueCloudFileDownload(item: CloudFileItem): TransferTaskEntity {
        val mediaType = when (item.category) {
            CloudFileCategory.VIDEO -> TransferMediaType.VIDEO
            CloudFileCategory.IMAGE -> TransferMediaType.IMAGE
            else -> TransferMediaType.FILE
        }
        return enqueueDownload(
            resourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.DriveRemoteInfo(
                uuid = item.id,
                cloudPath = "/Parabox/${item.name}",
                driveType = item.provider.serviceCode,
            ),
            fileName = item.name,
            fileSize = item.sizeBytes,
            mimeType = item.mimeType,
            mediaType = mediaType,
            connectionName = item.provider.displayName,
        )
    }

    suspend fun enqueueGoogleDriveUpload(
        resourceInfo: ParaboxResourceInfo,
        fileName: String,
        fileSize: Long = 0L,
        mimeType: String? = null,
        mediaType: Int = TransferMediaType.FILE,
        chatId: Long? = null,
        chatName: String? = null,
        connectionName: String? = null,
        messageId: Long? = null,
    ): Result<TransferTaskEntity> {
        if (!googleDriveManager.isSignedIn()) {
            return Result.failure(IllegalStateException(context.getString(R.string.core_transfer_gdrive_signin_hint)))
        }
        val safeName = fileName.ifBlank {
            if (mediaType == TransferMediaType.VIDEO) "video_${System.currentTimeMillis()}.mp4"
            else "file_${System.currentTimeMillis()}"
        }
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: FileUtil.resolveMimeType(safeName)
        val ext = safeName.substringAfterLast('.', "")
        val resourceKey = buildResourceKey(resourceInfo, TransferDestination.GOOGLE_DRIVE, safeName)

        val existing = database.transferTaskDao.getByResourceKey(resourceKey)
        if (existing != null && TransferStatus.isActive(existing.status)) {
            return Result.success(existing)
        }

        val taskId = existing?.taskId ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val entity = TransferTaskEntity(
            taskId = taskId,
            resourceKey = resourceKey,
            direction = TransferDirection.UPLOAD,
            destination = TransferDestination.GOOGLE_DRIVE,
            mediaType = mediaType,
            fileName = safeName,
            mimeType = resolvedMime,
            extension = ext,
            resourceInfo = resourceInfo,
            status = TransferStatus.PENDING,
            totalBytes = fileSize,
            chatId = chatId,
            chatName = chatName,
            connectionName = connectionName,
            messageId = messageId,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        database.transferTaskDao.upsert(entity)
        scheduleDriveUploadWorker(taskId)
        return Result.success(entity)
    }

    suspend fun enqueueOneDriveUpload(
        resourceInfo: ParaboxResourceInfo,
        fileName: String,
        fileSize: Long = 0L,
        mimeType: String? = null,
        mediaType: Int = TransferMediaType.FILE,
        chatId: Long? = null,
        chatName: String? = null,
        connectionName: String? = null,
        messageId: Long? = null,
    ): Result<TransferTaskEntity> {
        if (!oneDriveManager.isSignedIn()) {
            return Result.failure(IllegalStateException(context.getString(R.string.core_transfer_onedrive_signin_hint)))
        }
        val safeName = fileName.ifBlank {
            if (mediaType == TransferMediaType.VIDEO) "video_${System.currentTimeMillis()}.mp4"
            else "file_${System.currentTimeMillis()}"
        }
        val resolvedMime = mimeType?.takeIf { it.isNotBlank() } ?: FileUtil.resolveMimeType(safeName)
        val ext = safeName.substringAfterLast('.', "")
        val resourceKey = buildResourceKey(resourceInfo, TransferDestination.ONEDRIVE, safeName)

        val existing = database.transferTaskDao.getByResourceKey(resourceKey)
        if (existing != null && TransferStatus.isActive(existing.status)) {
            return Result.success(existing)
        }

        val taskId = existing?.taskId ?: UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        val entity = TransferTaskEntity(
            taskId = taskId,
            resourceKey = resourceKey,
            direction = TransferDirection.UPLOAD,
            destination = TransferDestination.ONEDRIVE,
            mediaType = mediaType,
            fileName = safeName,
            mimeType = resolvedMime,
            extension = ext,
            resourceInfo = resourceInfo,
            status = TransferStatus.PENDING,
            totalBytes = fileSize,
            chatId = chatId,
            chatName = chatName,
            connectionName = connectionName,
            messageId = messageId,
            createdAt = existing?.createdAt ?: now,
            updatedAt = now,
        )
        database.transferTaskDao.upsert(entity)
        scheduleDriveUploadWorker(taskId)
        return Result.success(entity)
    }

    suspend fun trackOutgoingUpload(
        taskId: String,
        resourceInfo: ParaboxResourceInfo,
        fileName: String,
        fileSize: Long,
        mimeType: String,
        mediaType: Int,
        chatId: Long?,
        chatName: String?,
        connectionName: String?,
        messageId: Long?,
    ) {
        val now = System.currentTimeMillis()
        val entity = TransferTaskEntity(
            taskId = taskId,
            resourceKey = buildResourceKey(resourceInfo, TransferDestination.EXTENSION, fileName),
            direction = TransferDirection.UPLOAD,
            destination = TransferDestination.EXTENSION,
            mediaType = mediaType,
            fileName = fileName,
            mimeType = mimeType,
            extension = fileName.substringAfterLast('.', ""),
            resourceInfo = resourceInfo,
            status = TransferStatus.RUNNING,
            totalBytes = fileSize,
            chatId = chatId,
            chatName = chatName,
            connectionName = connectionName,
            messageId = messageId,
            createdAt = now,
            updatedAt = now,
        )
        database.transferTaskDao.upsert(entity)
    }

    suspend fun updateOutgoingUploadResult(
        taskId: String,
        success: Boolean,
        totalBytes: Long = 0L,
        errorMessage: String? = null,
    ) {
        if (success) {
            database.transferTaskDao.markCompleted(
                taskId = taskId,
                finalBytes = totalBytes,
                localUri = null,
            )
        } else {
            database.transferTaskDao.updateStatus(
                taskId = taskId,
                status = TransferStatus.FAILED,
                errorMessage = errorMessage ?: context.getString(R.string.core_transfer_send_failed),
            )
        }
    }

    suspend fun pauseTransfer(taskId: String) {
        val task = database.transferTaskDao.getById(taskId) ?: return
        if (task.systemDownloadId > 0L) {
            runCatching { systemDownloadManager.remove(task.systemDownloadId) }
            database.transferTaskDao.updateStatus(taskId, TransferStatus.PAUSED, null)
            return
        }
        database.transferTaskDao.updateStatus(taskId, TransferStatus.PAUSED, null)
        workManager.cancelUniqueWork(uniqueWorkName(taskId))
        notificationUtil.cancelTransferNotification(taskId)
    }

    suspend fun resumeTransfer(taskId: String) {
        val task = database.transferTaskDao.getById(taskId) ?: return
        resumeOrRestartTask(task)
    }

    suspend fun cancelTransfer(taskId: String) {
        val task = database.transferTaskDao.getById(taskId) ?: return
        database.transferTaskDao.updateStatus(taskId, TransferStatus.CANCELLED, null)
        if (task.systemDownloadId > 0L) {
            runCatching { systemDownloadManager.remove(task.systemDownloadId) }
        }
        workManager.cancelUniqueWork(uniqueWorkName(taskId))
        task.partFilePath?.let { path -> runCatching { File(path).delete() } }
        notificationUtil.cancelTransferNotification(taskId)
    }

    suspend fun deleteTask(taskId: String) {
        val task = database.transferTaskDao.getById(taskId)
        cancelTransfer(taskId)
        task?.localUri?.takeIf { it.isNotBlank() }?.let { uriStr ->
            deleteLocalFileByUri(uriStr)
        }
        database.transferTaskDao.deleteById(taskId)
    }

    private fun deleteLocalFileByUri(uriString: String) {
        runCatching {
            val uri = Uri.parse(uriString)
            when (uri.scheme?.lowercase()) {
                "content" -> context.contentResolver.delete(uri, null, null)
                "file" -> uri.path?.let { File(it).delete() }
                else -> File(uriString).takeIf { it.exists() }?.delete()
            }
        }.onFailure { err ->
            Log.w(TAG, "Failed to delete local file for $uriString", err)
        }
    }

    suspend fun deleteLocalFileForTask(taskId: String) {
        val task = database.transferTaskDao.getById(taskId) ?: return
        task.localUri?.takeIf { it.isNotBlank() }?.let { deleteLocalFileByUri(it) }
        task.partFilePath?.let { runCatching { File(it).delete() } }
        database.transferTaskDao.deleteById(taskId)
    }

    suspend fun clearCompleted() {
        database.transferTaskDao.clearCompleted()
    }

    private suspend fun resumeOrRestartTask(task: TransferTaskEntity) {
        if (task.destination == TransferDestination.GOOGLE_DRIVE || task.destination == TransferDestination.ONEDRIVE) {
            database.transferTaskDao.updateStatus(task.taskId, TransferStatus.PENDING, null)
            scheduleDriveUploadWorker(task.taskId)
            return
        }
        val httpUrl = extractDirectHttpUrl(task.resourceInfo)
        if (httpUrl != null && task.partFilePath == null) {
            val sysId = enqueueSystemDownloadManager(
                url = httpUrl,
                fileName = task.fileName,
                mimeType = task.mimeType,
                mediaType = task.mediaType,
            )
            database.transferTaskDao.upsert(
                task.copy(
                    status = if (sysId > 0L) TransferStatus.RUNNING else TransferStatus.FAILED,
                    systemDownloadId = sysId,
                    errorMessage = if (sysId <= 0L) context.getString(R.string.core_transfer_system_dm_enqueue_failed) else null,
                    updatedAt = System.currentTimeMillis(),
                )
            )
            if (sysId > 0L) ensureSystemDownloadPoller()
        } else {
            database.transferTaskDao.updateStatus(task.taskId, TransferStatus.PENDING, null)
            scheduleFileDownloadWorker(task.taskId)
        }
    }

    private fun scheduleFileDownloadWorker(taskId: String) {
        val request = OneTimeWorkRequestBuilder<FileDownloadWorker>()
            .setInputData(Data.Builder().putString(FileDownloadWorker.KEY_TASK_ID, taskId).build())
            .build()
        workManager.enqueueUniqueWork(uniqueWorkName(taskId), ExistingWorkPolicy.REPLACE, request)
    }

    private fun scheduleDriveUploadWorker(taskId: String) {
        val request = OneTimeWorkRequestBuilder<DriveUploadWorker>()
            .setInputData(Data.Builder().putString(DriveUploadWorker.KEY_TASK_ID, taskId).build())
            .build()
        workManager.enqueueUniqueWork(uniqueWorkName(taskId), ExistingWorkPolicy.REPLACE, request)
    }

    private fun enqueueSystemDownloadManager(
        url: String,
        fileName: String,
        mimeType: String,
        mediaType: Int,
    ): Long {
        return try {
            val safeName = fileName.replace(Regex("[\\\\/:*?\"<>|]"), "_")
            val destDir = if (mediaType == TransferMediaType.VIDEO) {
                Environment.DIRECTORY_MOVIES
            } else {
                Environment.DIRECTORY_DOWNLOADS
            }
            val request = DownloadManager.Request(Uri.parse(url))
                .setTitle(safeName)
                .setMimeType(mimeType)
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(true)
                .setDestinationInExternalPublicDir(destDir, "Parabox/$safeName")
            systemDownloadManager.enqueue(request)
        } catch (e: Exception) {
            Log.e(TAG, "System DownloadManager enqueue failed for $url", e)
            -1L
        }
    }

    private fun ensureSystemDownloadPoller() {
        if (systemDownloadPollJob?.isActive == true) return
        systemDownloadPollJob = scope.launch {
            while (isActive) {
                val activeTasks = database.transferTaskDao.getActiveSystemDownloads()
                if (activeTasks.isEmpty()) break
                activeTasks.forEach { task ->
                    syncSystemDownloadTask(task)
                }
                delay(700L)
            }
        }
    }

    private suspend fun syncSystemDownloadTask(task: TransferTaskEntity) {
        val query = DownloadManager.Query().setFilterById(task.systemDownloadId)
        systemDownloadManager.query(query)?.use { cursor ->
            if (!cursor.moveToFirst()) {
                database.transferTaskDao.updateStatus(task.taskId, TransferStatus.CANCELLED, null)
                return
            }
            val statusIdx = cursor.getColumnIndex(DownloadManager.COLUMN_STATUS)
            val downloadedIdx = cursor.getColumnIndex(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR)
            val totalIdx = cursor.getColumnIndex(DownloadManager.COLUMN_TOTAL_SIZE_BYTES)
            val localUriIdx = cursor.getColumnIndex(DownloadManager.COLUMN_LOCAL_URI)
            val reasonIdx = cursor.getColumnIndex(DownloadManager.COLUMN_REASON)

            val dmStatus = if (statusIdx >= 0) cursor.getInt(statusIdx) else -1
            val downloaded = if (downloadedIdx >= 0) cursor.getLong(downloadedIdx).coerceAtLeast(0L) else 0L
            val total = if (totalIdx >= 0) cursor.getLong(totalIdx).coerceAtLeast(task.totalBytes) else task.totalBytes
            val localUri = if (localUriIdx >= 0) cursor.getString(localUriIdx) else null
            val reason = if (reasonIdx >= 0) cursor.getInt(reasonIdx) else 0

            when (dmStatus) {
                DownloadManager.STATUS_RUNNING, DownloadManager.STATUS_PENDING -> {
                    database.transferTaskDao.updateProgress(
                        taskId = task.taskId,
                        status = TransferStatus.RUNNING,
                        transferredBytes = downloaded,
                        totalBytes = total,
                        speedBytesPerSec = 0L,
                    )
                }
                DownloadManager.STATUS_PAUSED -> {
                    database.transferTaskDao.updateProgress(
                        taskId = task.taskId,
                        status = TransferStatus.PAUSED,
                        transferredBytes = downloaded,
                        totalBytes = total,
                        speedBytesPerSec = 0L,
                    )
                }
                DownloadManager.STATUS_SUCCESSFUL -> {
                    val contentUri = runCatching {
                        systemDownloadManager.getUriForDownloadedFile(task.systemDownloadId)?.toString()
                    }.getOrNull() ?: localUri
                    database.transferTaskDao.markCompleted(
                        taskId = task.taskId,
                        finalBytes = maxOf(downloaded, total),
                        localUri = contentUri,
                    )
                }
                DownloadManager.STATUS_FAILED -> {
                    database.transferTaskDao.updateStatus(
                        taskId = task.taskId,
                        status = TransferStatus.FAILED,
                        errorMessage = context.getString(R.string.core_transfer_system_dm_failed, reason),
                    )
                }
            }
        }
    }

    companion object {
        private const val TAG = "TransferManager"

        fun uniqueWorkName(taskId: String): String = "parabox_transfer_$taskId"

        fun extractDirectHttpUrl(resourceInfo: ParaboxResourceInfo): String? {
            val url = when (resourceInfo) {
                is ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo -> resourceInfo.url
                is ParaboxResourceInfo.ParaboxSyncedInfo ->
                    (resourceInfo.remote as? ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo)?.url
                else -> null
            } ?: return null
            val lower = url.lowercase()
            return if (lower.startsWith("http://") || lower.startsWith("https://")) url else null
        }

        fun buildResourceKey(
            resourceInfo: ParaboxResourceInfo,
            destination: Int = TransferDestination.LOCAL,
            fallbackName: String = "",
        ): String {
            val raw = when (resourceInfo) {
                is ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo -> "url:${resourceInfo.url}"
                is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> "uri:${resourceInfo.uri}"
                is ParaboxResourceInfo.ParaboxRemoteInfo.DriveRemoteInfo -> "drive:${resourceInfo.uuid}"
                is ParaboxResourceInfo.ParaboxSyncedInfo -> {
                    val localStr = if (!ExtensionResourceUri.isExpiredTdlibFileProviderUri(resourceInfo.local)) {
                        resourceInfo.local.getModel()?.toString()
                    } else null
                    val remoteStr = resourceInfo.remote.getModel()?.toString()
                    "synced:${remoteStr ?: localStr ?: fallbackName}"
                }
                is ParaboxResourceInfo.ParaboxEmptyInfo -> "empty:$fallbackName"
            }
            return "$destination|$raw"
        }
    }
}
