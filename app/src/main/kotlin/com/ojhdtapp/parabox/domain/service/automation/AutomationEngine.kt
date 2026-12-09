package com.ojhdtapp.parabox.domain.service.automation

import android.content.Context
import android.net.Uri
import android.util.Log
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.data.local.entity.AutomationActionType
import com.ojhdtapp.parabox.data.local.entity.AutomationCloudProvider
import com.ojhdtapp.parabox.data.local.entity.AutomationLogEntity
import com.ojhdtapp.parabox.data.local.entity.AutomationLogStatus
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.data.local.entity.TransferMediaType
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager
import com.ojhdtapp.parabox.domain.cloud.OneDriveManager
import com.ojhdtapp.parabox.domain.service.transfer.TransferManager
import com.ojhdtapp.parabox.ui.file.WorkFileCategory
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Evaluates enabled automation rules on newly arrived file/video messages and orchestrates
 * download -> optional cloud upload -> optional local file deletion via [TransferManager].
 */
@Singleton
class AutomationEngine @Inject constructor(
    @ApplicationContext private val context: Context,
    private val database: AppDatabase,
    private val transferManager: TransferManager,
    private val googleDriveManager: GoogleDriveManager,
    private val oneDriveManager: OneDriveManager,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    fun onIncomingMessage(
        messageId: Long,
        chatId: Long,
        chatName: String,
        connectionId: Long,
        connectionName: String,
        elements: List<ParaboxMessageElement>,
    ) {
        if (messageId <= 0L || elements.isEmpty()) return
        val hasMedia = elements.any { it is ParaboxFile || it is ParaboxVideo }
        if (!hasMedia) return

        scope.launch {
            runCatching {
                val enabledRules = database.automationDao.getEnabledRules()
                if (enabledRules.isEmpty()) return@launch

                elements.forEachIndexed { index, element ->
                    val candidateAndRes = buildCandidate(
                        messageId = messageId,
                        elementIndex = index,
                        chatId = chatId,
                        chatName = chatName,
                        connectionId = connectionId,
                        connectionName = connectionName,
                        element = element,
                    ) ?: return@forEachIndexed

                    val (candidate, resourceInfo) = candidateAndRes
                    val matchedRules = AutomationRuleMatcher.findMatchingRules(enabledRules, candidate)
                    if (matchedRules.isEmpty()) return@forEachIndexed

                    val allowDeleteLocal = AutomationRuleMatcher.shouldDeleteLocalAfterUpload(matchedRules)
                    matchedRules.forEach { rule ->
                        scope.launch {
                            executeRuleForCandidate(
                                rule = rule,
                                candidate = candidate,
                                resourceInfo = resourceInfo,
                                allowDeleteLocal = allowDeleteLocal,
                            )
                        }
                    }
                }
            }.onFailure { err ->
                Log.w(TAG, "Failed to evaluate automation rules for messageId=$messageId", err)
            }
        }
    }

    private fun buildCandidate(
        messageId: Long,
        elementIndex: Int,
        chatId: Long,
        chatName: String,
        connectionId: Long,
        connectionName: String,
        element: ParaboxMessageElement,
    ): Pair<AutomationCandidate, ParaboxResourceInfo>? {
        return when (element) {
            is ParaboxFile -> {
                val safeName = element.name.ifBlank { "file_${messageId}_$elementIndex" }
                val ext = element.extension.ifBlank { safeName.substringAfterLast('.', "") }
                val mime = FileUtil.resolveMimeType(safeName)
                val category = WorkFileCategory.classify(isVideo = false, extension = ext)
                AutomationCandidate(
                    messageId = messageId,
                    elementIndex = elementIndex,
                    connectionId = connectionId,
                    connectionName = connectionName,
                    chatId = chatId,
                    chatName = chatName,
                    fileName = safeName,
                    extension = ext,
                    fileSize = element.size,
                    mimeType = mime,
                    isVideo = false,
                    category = category,
                ) to element.resourceInfo
            }
            is ParaboxVideo -> {
                val safeName = element.fileName?.takeIf { it.isNotBlank() }
                    ?: "video_${messageId}_$elementIndex.mp4"
                val ext = safeName.substringAfterLast('.', "mp4")
                val mime = FileUtil.resolveMimeType(safeName, "video/mp4")
                val category = WorkFileCategory.classify(isVideo = true, extension = ext)
                AutomationCandidate(
                    messageId = messageId,
                    elementIndex = elementIndex,
                    connectionId = connectionId,
                    connectionName = connectionName,
                    chatId = chatId,
                    chatName = chatName,
                    fileName = safeName,
                    extension = ext,
                    fileSize = element.fileSize,
                    mimeType = mime,
                    isVideo = true,
                    category = category,
                ) to element.resourceInfo
            }
            else -> null
        }
    }

    private suspend fun executeRuleForCandidate(
        rule: AutomationRuleEntity,
        candidate: AutomationCandidate,
        resourceInfo: ParaboxResourceInfo,
        allowDeleteLocal: Boolean,
    ) {
        val dao = database.automationDao
        if (dao.existsLogForRuleAndElement(rule.ruleId, candidate.messageId, candidate.elementIndex)) {
            return
        }

        val logId = UUID.randomUUID().toString()
        val now = System.currentTimeMillis()
        dao.upsertLog(
            AutomationLogEntity(
                logId = logId,
                ruleId = rule.ruleId,
                ruleName = rule.name,
                actionType = rule.actionType,
                cloudProvider = rule.cloudProvider,
                messageId = candidate.messageId,
                elementIndex = candidate.elementIndex,
                chatId = candidate.chatId,
                chatName = candidate.chatName,
                connectionId = candidate.connectionId,
                connectionName = candidate.connectionName,
                fileName = candidate.fileName,
                fileSize = candidate.fileSize,
                fileCategory = candidate.category.name,
                status = AutomationLogStatus.RUNNING,
                detailMessage = context.getString(R.string.core_auto_executing, AutomationActionType.shortLabel(rule.actionType)),
                triggeredAt = now,
            )
        )

        val mediaType = if (candidate.isVideo) TransferMediaType.VIDEO else TransferMediaType.FILE
        val requiresUpload = AutomationActionType.requiresCloudUpload(rule.actionType)

        // Pre-validate cloud provider before starting download for upload actions
        val resolvedCloudProvider = if (requiresUpload) {
            resolveTargetCloudProvider(rule.cloudProvider)
        } else {
            null
        }
        if (requiresUpload && resolvedCloudProvider == null) {
            val missingLabel = AutomationCloudProvider.label(rule.cloudProvider)
            dao.updateLogResult(
                logId = logId,
                status = AutomationLogStatus.FAILED,
                detailMessage = context.getString(R.string.core_auto_cloud_not_signed_in, missingLabel),
            )
            dao.trimOldLogs()
            return
        }

        // Step 1: Download locally via TransferManager
        val downloadTask = runCatching {
            transferManager.enqueueDownload(
                resourceInfo = resourceInfo,
                fileName = candidate.fileName,
                fileSize = candidate.fileSize,
                mimeType = candidate.mimeType,
                mediaType = mediaType,
                chatId = candidate.chatId,
                chatName = candidate.chatName,
                connectionName = candidate.connectionName,
                messageId = candidate.messageId,
            )
        }.getOrElse { err ->
            dao.updateLogResult(
                logId = logId,
                status = AutomationLogStatus.FAILED,
                detailMessage = context.getString(
                    R.string.core_auto_enqueue_download_failed,
                    err.localizedMessage ?: context.getString(R.string.core_unknown_error),
                ),
            )
            dao.trimOldLogs()
            return
        }

        dao.updateLogResult(
            logId = logId,
            status = AutomationLogStatus.RUNNING,
            downloadTaskId = downloadTask.taskId,
            detailMessage = context.getString(R.string.core_auto_downloading_local),
            finishedAt = null,
        )

        val completedDownload = awaitTerminalTask(downloadTask.taskId)
        if (completedDownload == null || completedDownload.status != TransferStatus.COMPLETED) {
            val reason = completedDownload?.errorMessage
                ?: if (completedDownload?.status == TransferStatus.CANCELLED) {
                    context.getString(R.string.core_auto_download_cancelled)
                } else {
                    context.getString(R.string.core_auto_download_failed_or_timeout)
                }
            dao.updateLogResult(
                logId = logId,
                status = AutomationLogStatus.FAILED,
                downloadTaskId = downloadTask.taskId,
                detailMessage = reason,
            )
            dao.trimOldLogs()
            return
        }

        if (!requiresUpload) {
            dao.updateLogResult(
                logId = logId,
                status = AutomationLogStatus.SUCCESS,
                downloadTaskId = downloadTask.taskId,
                detailMessage = context.getString(R.string.core_auto_downloaded_local),
            )
            dao.trimOldLogs()
            return
        }

        // Step 2: Upload the freshly downloaded local file to the resolved cloud service
        val uploadResourceInfo: ParaboxResourceInfo = completedDownload.localUri
            ?.takeIf { it.isNotBlank() }
            ?.let { ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(Uri.parse(it)) }
            ?: resourceInfo
        val cloudName = AutomationCloudProvider.label(resolvedCloudProvider!!)

        val uploadEnqueueResult = when (resolvedCloudProvider) {
            AutomationCloudProvider.GOOGLE_DRIVE -> transferManager.enqueueGoogleDriveUpload(
                resourceInfo = uploadResourceInfo,
                fileName = candidate.fileName,
                fileSize = completedDownload.totalBytes.takeIf { it > 0L } ?: candidate.fileSize,
                mimeType = candidate.mimeType,
                mediaType = mediaType,
                chatId = candidate.chatId,
                chatName = candidate.chatName,
                connectionName = candidate.connectionName,
                messageId = candidate.messageId,
            )
            AutomationCloudProvider.ONEDRIVE -> transferManager.enqueueOneDriveUpload(
                resourceInfo = uploadResourceInfo,
                fileName = candidate.fileName,
                fileSize = completedDownload.totalBytes.takeIf { it > 0L } ?: candidate.fileSize,
                mimeType = candidate.mimeType,
                mediaType = mediaType,
                chatId = candidate.chatId,
                chatName = candidate.chatName,
                connectionName = candidate.connectionName,
                messageId = candidate.messageId,
            )
            else -> Result.failure(IllegalStateException(context.getString(R.string.core_auto_unsupported_cloud)))
        }

        val uploadTask = uploadEnqueueResult.getOrElse { err ->
            dao.updateLogResult(
                logId = logId,
                status = AutomationLogStatus.FAILED,
                downloadTaskId = downloadTask.taskId,
                detailMessage = context.getString(
                    R.string.core_auto_enqueue_upload_failed,
                    cloudName,
                    err.localizedMessage ?: context.getString(R.string.core_unknown_error),
                ),
            )
            dao.trimOldLogs()
            return
        }

        dao.updateLogResult(
            logId = logId,
            status = AutomationLogStatus.RUNNING,
            downloadTaskId = downloadTask.taskId,
            uploadTaskId = uploadTask.taskId,
            detailMessage = context.getString(R.string.core_auto_uploading_cloud, cloudName),
            finishedAt = null,
        )

        val completedUpload = awaitTerminalTask(uploadTask.taskId)
        if (completedUpload == null || completedUpload.status != TransferStatus.COMPLETED) {
            val reason = completedUpload?.errorMessage
                ?: if (completedUpload?.status == TransferStatus.CANCELLED) {
                    context.getString(R.string.core_auto_upload_cancelled)
                } else {
                    context.getString(R.string.core_auto_upload_failed_or_timeout, cloudName)
                }
            dao.updateLogResult(
                logId = logId,
                status = AutomationLogStatus.FAILED,
                downloadTaskId = downloadTask.taskId,
                uploadTaskId = uploadTask.taskId,
                detailMessage = reason,
            )
            dao.trimOldLogs()
            return
        }

        // Step 3: Optionally delete the downloaded local file after successful upload
        val shouldDelete = rule.actionType == AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL && allowDeleteLocal
        if (shouldDelete) {
            runCatching { transferManager.deleteLocalFileForTask(downloadTask.taskId) }
        }

        val summaryMsg = when {
            shouldDelete -> context.getString(R.string.core_auto_uploaded_and_deleted, cloudName)
            rule.actionType == AutomationActionType.DOWNLOAD_UPLOAD_AND_DELETE_LOCAL && !allowDeleteLocal ->
                context.getString(R.string.core_auto_uploaded_kept_local, cloudName)
            else -> context.getString(R.string.core_auto_downloaded_and_uploaded, cloudName)
        }
        dao.updateLogResult(
            logId = logId,
            status = AutomationLogStatus.SUCCESS,
            downloadTaskId = downloadTask.taskId,
            uploadTaskId = uploadTask.taskId,
            detailMessage = summaryMsg,
        )
        dao.trimOldLogs()
    }

    private fun resolveTargetCloudProvider(configuredProvider: Int): Int? {
        return when (configuredProvider) {
            AutomationCloudProvider.GOOGLE_DRIVE ->
                if (googleDriveManager.isSignedIn()) AutomationCloudProvider.GOOGLE_DRIVE else null
            AutomationCloudProvider.ONEDRIVE ->
                if (oneDriveManager.isSignedIn()) AutomationCloudProvider.ONEDRIVE else null
            else -> when {
                googleDriveManager.isSignedIn() -> AutomationCloudProvider.GOOGLE_DRIVE
                oneDriveManager.isSignedIn() -> AutomationCloudProvider.ONEDRIVE
                else -> null
            }
        }
    }

    private suspend fun awaitTerminalTask(taskId: String): TransferTaskEntity? {
        return withTimeoutOrNull(TASK_AWAIT_TIMEOUT_MS) {
            transferManager.observeTaskById(taskId)
                .filterNotNull()
                .first { task ->
                    task.status == TransferStatus.COMPLETED ||
                        task.status == TransferStatus.FAILED ||
                        task.status == TransferStatus.CANCELLED
                }
        }
    }

    companion object {
        private const val TAG = "AutomationEngine"
        private const val TASK_AWAIT_TIMEOUT_MS = 60L * 60L * 1000L // 1 hour ceiling per transfer step
    }
}
