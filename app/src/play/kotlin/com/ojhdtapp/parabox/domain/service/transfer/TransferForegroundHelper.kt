package com.ojhdtapp.parabox.domain.service.transfer

import androidx.work.CoroutineWorker
import com.ojhdtapp.parabox.core.util.NotificationUtil

internal object TransferForegroundHelper {
    suspend fun updateTransferProgress(
        worker: CoroutineWorker,
        notificationUtil: NotificationUtil,
        taskId: String,
        fileName: String,
        transferred: Long,
        total: Long,
        speed: Long,
        isUpload: Boolean,
        isGoogleDrive: Boolean = false,
    ) {
        runCatching {
            notificationUtil.notifyTransferProgressNotification(
                taskId = taskId,
                fileName = fileName,
                transferredBytes = transferred,
                totalBytes = total,
                speedBytesPerSec = speed,
                isUpload = isUpload,
                isGoogleDrive = isGoogleDrive,
            )
        }
    }
}
