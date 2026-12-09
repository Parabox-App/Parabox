package com.ojhdtapp.parabox.domain.service.transfer

import android.content.Context
import android.content.pm.ServiceInfo
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.NotificationUtil
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.TransferMediaType
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile

@EntryPoint
@InstallIn(SingletonComponent::class)
interface TransferWorkerEntryPoint {
    fun database(): AppDatabase
    fun extensionManager(): ExtensionManager
    fun googleDriveManager(): GoogleDriveManager
    fun oneDriveManager(): OneDriveManager
    fun fileUtil(): FileUtil
    fun notificationUtil(): NotificationUtil
}

class FileDownloadWorker(
    appContext: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(appContext, workerParams) {

    private val entryPoint: TransferWorkerEntryPoint by lazy {
        EntryPointAccessors.fromApplication(applicationContext, TransferWorkerEntryPoint::class.java)
    }
    private val database: AppDatabase get() = entryPoint.database()
    private val extensionManager: ExtensionManager get() = entryPoint.extensionManager()
    private val googleDriveManager: GoogleDriveManager get() = entryPoint.googleDriveManager()
    private val oneDriveManager: OneDriveManager get() = entryPoint.oneDriveManager()
    private val fileUtil: FileUtil get() = entryPoint.fileUtil()
    private val notificationUtil: NotificationUtil get() = entryPoint.notificationUtil()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return@withContext Result.failure()
        val dao = database.transferTaskDao
        val task = dao.getById(taskId) ?: return@withContext Result.failure()

        val partDir = File(applicationContext.getExternalFilesDir(null) ?: applicationContext.cacheDir, "downloads_part").apply {
            mkdirs()
        }
        val partFile = task.partFilePath?.let { File(it) } ?: File(partDir, "${task.taskId}.part")
        if (task.partFilePath == null) {
            dao.upsert(task.copy(partFilePath = partFile.absolutePath, updatedAt = System.currentTimeMillis()))
        }

        val initialOffset = if (partFile.exists()) partFile.length().coerceAtLeast(0L) else 0L
        dao.updateProgress(
            taskId = taskId,
            status = TransferStatus.RUNNING,
            transferredBytes = initialOffset,
            totalBytes = task.totalBytes,
            speedBytesPerSec = 0L,
        )

        runCatching {
            setForeground(
                createForegroundInfo(
                    taskId = taskId,
                    fileName = task.fileName,
                    transferred = initialOffset,
                    total = task.totalBytes,
                    speed = 0L,
                )
            )
        }

        var lastProgressUpdateMs = 0L
        var lastBytes = initialOffset
        var lastSampleTimeMs = System.currentTimeMillis()
        var currentSpeed = 0L

        suspend fun reportProgress(downloaded: Long, total: Long, force: Boolean = false) {
            val now = System.currentTimeMillis()
            val dt = (now - lastSampleTimeMs).coerceAtLeast(1L)
            if (force || now - lastProgressUpdateMs >= PROGRESS_THROTTLE_MS) {
                val deltaBytes = (downloaded - lastBytes).coerceAtLeast(0L)
                currentSpeed = if (dt > 0L) (deltaBytes * 1000L) / dt else currentSpeed
                lastBytes = downloaded
                lastSampleTimeMs = now
                lastProgressUpdateMs = now
                dao.updateProgress(
                    taskId = taskId,
                    status = TransferStatus.RUNNING,
                    transferredBytes = downloaded,
                    totalBytes = total,
                    speedBytesPerSec = currentSpeed,
                    updatedAt = now,
                )
                runCatching {
                    setForeground(
                        createForegroundInfo(
                            taskId = taskId,
                            fileName = task.fileName,
                            transferred = downloaded,
                            total = total,
                            speed = currentSpeed,
                        )
                    )
                }
            }
        }

        try {
            val downloadedFile = downloadResourceToFile(
                task = task,
                partFile = partFile,
                initialOffset = initialOffset,
                onProgress = { downloaded, total -> reportProgress(downloaded, total) },
            )

            val finalBytes = downloadedFile.length()
            val publishedUri = when (task.mediaType) {
                TransferMediaType.VIDEO ->
                    fileUtil.publishToVideoGallery(downloadedFile, task.fileName, task.mimeType)
                        ?: fileUtil.publishToDownloads(downloadedFile, task.fileName, task.mimeType)
                else ->
                    fileUtil.publishToDownloads(downloadedFile, task.fileName, task.mimeType)
            } ?: throw IllegalStateException(applicationContext.getString(R.string.core_transfer_save_storage_failed))

            runCatching { downloadedFile.delete() }
            dao.markCompleted(
                taskId = taskId,
                finalBytes = finalBytes,
                localUri = publishedUri.toString(),
            )
            notificationUtil.sendTransferCompleteNotification(
                taskId = taskId,
                fileName = task.fileName,
                localUri = publishedUri.toString(),
                mimeType = task.mimeType,
                isUpload = false,
            )
            Result.success()
        } catch (ce: CancellationException) {
            // Preserve .part file if paused so the user can resume seamlessly; clean up if cancelled.
            val latest = dao.getById(taskId)
            if (latest?.status == TransferStatus.CANCELLED) {
                runCatching { partFile.delete() }
                notificationUtil.cancelTransferNotification(taskId)
            } else if (latest != null && latest.status != TransferStatus.PAUSED) {
                dao.updateProgress(
                    taskId = taskId,
                    status = TransferStatus.PAUSED,
                    transferredBytes = if (partFile.exists()) partFile.length() else latest.transferredBytes,
                    totalBytes = latest.totalBytes,
                    speedBytesPerSec = 0L,
                )
                notificationUtil.cancelTransferNotification(taskId)
            }
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "Download failed for task=$taskId (${task.fileName})", e)
            val errMsg = e.localizedMessage ?: applicationContext.getString(R.string.core_transfer_download_failed)
            dao.updateStatus(
                taskId = taskId,
                status = TransferStatus.FAILED,
                errorMessage = errMsg,
            )
            notificationUtil.sendTransferFailedNotification(
                taskId = taskId,
                fileName = task.fileName,
                reason = errMsg,
                isUpload = false,
            )
            Result.failure()
        }
    }

    private suspend fun downloadResourceToFile(
        task: TransferTaskEntity,
        partFile: File,
        initialOffset: Long,
        onProgress: suspend (downloadedBytes: Long, totalBytes: Long) -> Unit,
    ): File {
        val effectiveInfo = when (val info = task.resourceInfo) {
            is ParaboxResourceInfo.ParaboxSyncedInfo -> {
                if (!ExtensionResourceUri.isExpiredTdlibFileProviderUri(info.local)) info.local else info.remote
            }
            else -> info
        }

        return when (effectiveInfo) {
            is ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo -> {
                val parsed = ExtensionResourceUri.parse(effectiveInfo.url)
                if (parsed != null) {
                    streamExtensionResource(
                        parsed = parsed,
                        partFile = partFile,
                        initialOffset = initialOffset,
                        fallbackTotal = task.totalBytes,
                        onProgress = onProgress,
                    )
                } else {
                    downloadHttpWithResume(
                        urlString = effectiveInfo.url,
                        partFile = partFile,
                        initialOffset = initialOffset,
                        fallbackTotal = task.totalBytes,
                        onProgress = onProgress,
                    )
                }
            }
            is ParaboxResourceInfo.ParaboxRemoteInfo.DriveRemoteInfo -> {
                val res = when (effectiveInfo.driveType) {
                    OneDriveManager.SERVICE_CODE -> oneDriveManager.downloadFile(
                        fileId = effectiveInfo.uuid,
                        destFile = partFile,
                        onProgress = { downloaded, total ->
                            kotlinx.coroutines.runBlocking {
                                onProgress(downloaded, total)
                            }
                        },
                    )
                    else -> googleDriveManager.downloadFile(
                        fileId = effectiveInfo.uuid,
                        destFile = partFile,
                        onProgress = { downloaded, total ->
                            kotlinx.coroutines.runBlocking {
                                onProgress(downloaded, total)
                            }
                        },
                    )
                }
                res.getOrThrow()
            }
            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> {
                copyLocalUriToFile(effectiveInfo.uri, partFile, onProgress)
            }
            is ParaboxResourceInfo.ParaboxEmptyInfo -> {
                throw IllegalStateException(applicationContext.getString(R.string.core_transfer_resource_unavailable))
            }
            is ParaboxResourceInfo.ParaboxSyncedInfo -> {
                throw IllegalStateException(applicationContext.getString(R.string.core_transfer_synced_resource_resolve_failed))
            }
        }
    }

    private suspend fun streamExtensionResource(
        parsed: ExtensionResourceUri.Parsed,
        partFile: File,
        initialOffset: Long,
        fallbackTotal: Long,
        onProgress: suspend (Long, Long) -> Unit,
    ): File {
        val connection = awaitConnectionSuccess(parsed.connectionId)
            ?: throw IllegalStateException(applicationContext.getString(R.string.core_transfer_ext_not_ready_check))

        var writtenBytes = initialOffset
        var totalBytes = fallbackTotal
        RandomAccessFile(partFile, "rw").use { raf ->
            raf.seek(initialOffset)
            connection.streamResource(
                resourceId = parsed.resourceId,
                offset = initialOffset,
                length = 0L,
                timeoutSeconds = STREAM_TIMEOUT_SECONDS,
            ).collect { chunk ->
                val data = chunk.data.toByteArray()
                if (data.isNotEmpty()) {
                    raf.write(data)
                    writtenBytes += data.size
                }
                if (chunk.totalSize > totalBytes) {
                    totalBytes = chunk.totalSize
                }
                onProgress(writtenBytes, maxOf(totalBytes, writtenBytes))
            }
            raf.fd.sync()
        }
        if (writtenBytes <= 0L) {
            throw IllegalStateException(applicationContext.getString(R.string.core_transfer_ext_empty_file))
        }
        return partFile
    }

    private suspend fun downloadHttpWithResume(
        urlString: String,
        partFile: File,
        initialOffset: Long,
        fallbackTotal: Long,
        onProgress: suspend (Long, Long) -> Unit,
    ): File {
        val url = java.net.URL(urlString)
        val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            if (initialOffset > 0L) {
                setRequestProperty("Range", "bytes=$initialOffset-")
            }
        }
        try {
            val code = conn.responseCode
            val resumeAccepted = code == java.net.HttpURLConnection.HTTP_PARTIAL && initialOffset > 0L
            if (code !in 200..299) {
                throw IllegalStateException(applicationContext.getString(R.string.core_transfer_http_download_failed, code))
            }
            val startPos = if (resumeAccepted) initialOffset else 0L
            val contentLen = conn.contentLengthLong.takeIf { it > 0L } ?: 0L
            val totalBytes = when {
                resumeAccepted && contentLen > 0L -> startPos + contentLen
                contentLen > 0L -> contentLen
                else -> fallbackTotal
            }
            var writtenBytes = startPos
            RandomAccessFile(partFile, "rw").use { raf ->
                if (!resumeAccepted) raf.setLength(0L)
                raf.seek(startPos)
                conn.inputStream.use { input ->
                    val buf = ByteArray(64 * 1024)
                    while (true) {
                        val read = input.read(buf)
                        if (read <= 0) break
                        raf.write(buf, 0, read)
                        writtenBytes += read
                        onProgress(writtenBytes, maxOf(totalBytes, writtenBytes))
                    }
                }
            }
            return partFile
        } finally {
            conn.disconnect()
        }
    }

    private suspend fun copyLocalUriToFile(
        uri: Uri,
        partFile: File,
        onProgress: suspend (Long, Long) -> Unit,
    ): File {
        val input = applicationContext.contentResolver.openInputStream(uri)
            ?: throw IllegalStateException(applicationContext.getString(R.string.core_transfer_read_local_failed))
        var written = 0L
        input.use { src ->
            partFile.outputStream().use { out ->
                val buf = ByteArray(64 * 1024)
                while (true) {
                    val read = src.read(buf)
                    if (read <= 0) break
                    out.write(buf, 0, read)
                    written += read
                    onProgress(written, written)
                }
                out.flush()
            }
        }
        return partFile
    }

    private suspend fun awaitConnectionSuccess(connectionId: Long): Connection.ConnectionSuccess? {
        val immediate = extensionManager.connectionFlow.value
            .filterIsInstance<Connection.ConnectionSuccess>()
            .firstOrNull { it.connectionId == connectionId }
        if (immediate != null) return immediate
        return withTimeoutOrNull(10_000L) {
            extensionManager.connectionFlow
                .first { list ->
                    list.filterIsInstance<Connection.ConnectionSuccess>()
                        .any { it.connectionId == connectionId }
                }
                .filterIsInstance<Connection.ConnectionSuccess>()
                .firstOrNull { it.connectionId == connectionId }
        }
    }

    private fun createForegroundInfo(
        taskId: String,
        fileName: String,
        transferred: Long,
        total: Long,
        speed: Long,
    ): ForegroundInfo {
        val notification = notificationUtil.buildTransferProgressNotification(
            taskId = taskId,
            fileName = fileName,
            transferredBytes = transferred,
            totalBytes = total,
            speedBytesPerSec = speed,
            isUpload = false,
        )
        val notifId = NotificationUtil.transferNotificationId(taskId)
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        } else {
            ForegroundInfo(notifId, notification)
        }
    }

    companion object {
        const val KEY_TASK_ID = "task_id"
        private const val TAG = "FileDownloadWorker"
        private const val PROGRESS_THROTTLE_MS = 500L
        private const val STREAM_TIMEOUT_SECONDS = 600L
    }
}
