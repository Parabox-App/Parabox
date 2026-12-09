package com.ojhdtapp.parabox.domain.service.transfer

import android.content.Context
import android.content.pm.ServiceInfo
import android.os.Build
import android.util.Log
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.parabox.core.util.NotificationUtil
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.android.EntryPointAccessors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.RandomAccessFile

class DriveUploadWorker(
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
    private val notificationUtil: NotificationUtil get() = entryPoint.notificationUtil()

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val taskId = inputData.getString(KEY_TASK_ID) ?: return@withContext Result.failure()
        val dao = database.transferTaskDao
        val task = dao.getById(taskId) ?: return@withContext Result.failure()
        val isOneDrive = task.destination == TransferDestination.ONEDRIVE
        val cloudLabel = if (isOneDrive) "Microsoft OneDrive" else "Google Drive"

        if (isOneDrive) {
            if (!oneDriveManager.isSignedIn()) {
                dao.updateStatus(taskId, TransferStatus.FAILED, applicationContext.getString(R.string.core_onedrive_sign_in_required))
                return@withContext Result.failure()
            }
        } else if (!googleDriveManager.isSignedIn()) {
            dao.updateStatus(taskId, TransferStatus.FAILED, applicationContext.getString(R.string.core_gdrive_sign_in_required))
            return@withContext Result.failure()
        }

        val stagingDir = File(applicationContext.getExternalFilesDir(null) ?: applicationContext.cacheDir, "drive_upload_staging").apply {
            mkdirs()
        }
        val localFile = task.partFilePath?.let { File(it) } ?: File(stagingDir, "${task.taskId}.upload")
        if (task.partFilePath == null) {
            dao.upsert(task.copy(partFilePath = localFile.absolutePath, updatedAt = System.currentTimeMillis()))
        }

        dao.updateProgress(
            taskId = taskId,
            status = TransferStatus.RUNNING,
            transferredBytes = 0L,
            totalBytes = task.totalBytes,
            speedBytesPerSec = 0L,
        )
        runCatching {
            setForeground(createForegroundInfo(taskId, task.fileName, 0L, task.totalBytes, 0L))
        }

        var lastUpdateMs = 0L
        var lastBytes = 0L
        var lastSampleMs = System.currentTimeMillis()
        var currentSpeed = 0L

        suspend fun reportProgress(transferred: Long, total: Long, force: Boolean = false) {
            val now = System.currentTimeMillis()
            if (force || now - lastUpdateMs >= PROGRESS_THROTTLE_MS) {
                val dt = (now - lastSampleMs).coerceAtLeast(1L)
                val delta = (transferred - lastBytes).coerceAtLeast(0L)
                currentSpeed = (delta * 1000L) / dt
                lastBytes = transferred
                lastSampleMs = now
                lastUpdateMs = now
                dao.updateProgress(
                    taskId = taskId,
                    status = TransferStatus.RUNNING,
                    transferredBytes = transferred,
                    totalBytes = total,
                    speedBytesPerSec = currentSpeed,
                    updatedAt = now,
                )
                runCatching {
                    setForeground(createForegroundInfo(taskId, task.fileName, transferred, total, currentSpeed))
                }
            }
        }

        try {
            // Stage remote/extension/content resource to local file first if not yet fully staged
            val stagedFile = ensureLocalFileReady(task.resourceInfo, localFile, task.totalBytes)
            val totalSize = stagedFile.length().coerceAtLeast(1L)

            val uploadResult = if (isOneDrive) {
                oneDriveManager.uploadFileResumable(
                    file = stagedFile,
                    fileName = task.fileName,
                    mimeType = task.mimeType,
                    onProgress = { uploaded, total ->
                        kotlinx.coroutines.runBlocking {
                            reportProgress(uploaded, total)
                        }
                    },
                )
            } else {
                googleDriveManager.uploadFileResumable(
                    file = stagedFile,
                    fileName = task.fileName,
                    mimeType = task.mimeType,
                    onProgress = { uploaded, total ->
                        // Non-blocking progress dispatch onto Room/notification
                        kotlinx.coroutines.runBlocking {
                            reportProgress(uploaded, total)
                        }
                    },
                )
            }
            val remoteFileId = uploadResult.getOrThrow()
            runCatching { stagedFile.delete() }
            dao.markCompleted(
                taskId = taskId,
                finalBytes = totalSize,
                localUri = task.localUri,
                remoteFileId = remoteFileId,
            )
            notificationUtil.sendTransferCompleteNotification(
                taskId = taskId,
                fileName = task.fileName,
                localUri = null,
                mimeType = task.mimeType,
                isUpload = true,
                isGoogleDrive = !isOneDrive,
            )
            Result.success()
        } catch (ce: CancellationException) {
            val latest = dao.getById(taskId)
            if (latest?.status == TransferStatus.CANCELLED) {
                runCatching { localFile.delete() }
            }
            notificationUtil.cancelTransferNotification(taskId)
            throw ce
        } catch (e: Exception) {
            Log.e(TAG, "$cloudLabel upload failed for task=$taskId", e)
            val reason = e.localizedMessage ?: applicationContext.getString(R.string.core_transfer_upload_to_cloud_failed, cloudLabel)
            dao.updateStatus(taskId, TransferStatus.FAILED, reason)
            notificationUtil.sendTransferFailedNotification(
                taskId = taskId,
                fileName = task.fileName,
                reason = reason,
                isUpload = true,
            )
            Result.failure()
        }
    }

    private suspend fun ensureLocalFileReady(
        resourceInfo: ParaboxResourceInfo,
        targetFile: File,
        expectedSize: Long,
    ): File {
        if (targetFile.exists() && expectedSize > 0L && targetFile.length() >= expectedSize) {
            return targetFile
        }
        val effective = when (resourceInfo) {
            is ParaboxResourceInfo.ParaboxSyncedInfo ->
                if (!ExtensionResourceUri.isExpiredTdlibFileProviderUri(resourceInfo.local)) resourceInfo.local else resourceInfo.remote
            else -> resourceInfo
        }
        when (effective) {
            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> {
                val input = applicationContext.contentResolver.openInputStream(effective.uri)
                    ?: throw IllegalStateException(applicationContext.getString(R.string.core_transfer_read_local_failed))
                input.use { src ->
                    targetFile.outputStream().use { out ->
                        src.copyTo(out, 64 * 1024)
                        out.flush()
                    }
                }
            }
            is ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo -> {
                val parsed = ExtensionResourceUri.parse(effective.url)
                if (parsed != null) {
                    val conn = awaitConnectionSuccess(parsed.connectionId)
                        ?: throw IllegalStateException(applicationContext.getString(R.string.core_transfer_ext_not_ready))
                    val startOffset = if (targetFile.exists()) targetFile.length() else 0L
                    RandomAccessFile(targetFile, "rw").use { raf ->
                        raf.seek(startOffset)
                        conn.streamResource(
                            resourceId = parsed.resourceId,
                            offset = startOffset,
                            length = 0L,
                            timeoutSeconds = 600L,
                        ).collect { chunk ->
                            val bytes = chunk.data.toByteArray()
                            if (bytes.isNotEmpty()) raf.write(bytes)
                        }
                    }
                } else {
                    val url = java.net.URL(effective.url)
                    val conn = (url.openConnection() as java.net.HttpURLConnection).apply {
                        connectTimeout = 15_000
                        readTimeout = 30_000
                        instanceFollowRedirects = true
                    }
                    try {
                        if (conn.responseCode !in 200..299) {
                            throw IllegalStateException(applicationContext.getString(R.string.core_transfer_http_fetch_source_failed, conn.responseCode))
                        }
                        conn.inputStream.use { src ->
                            targetFile.outputStream().use { out ->
                                src.copyTo(out, 64 * 1024)
                                out.flush()
                            }
                        }
                    } finally {
                        conn.disconnect()
                    }
                }
            }
            else -> throw IllegalStateException(applicationContext.getString(R.string.core_transfer_upload_unsupported_type))
        }
        if (!targetFile.exists() || targetFile.length() <= 0L) {
            throw IllegalStateException(applicationContext.getString(R.string.core_transfer_source_empty_or_failed))
        }
        return targetFile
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
            isUpload = true,
            isGoogleDrive = true,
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
        private const val TAG = "DriveUploadWorker"
        private const val PROGRESS_THROTTLE_MS = 500L
    }
}
