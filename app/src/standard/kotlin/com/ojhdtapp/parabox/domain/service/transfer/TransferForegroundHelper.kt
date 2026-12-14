package com.ojhdtapp.parabox.domain.service.transfer

import android.content.pm.ServiceInfo
import android.os.Build
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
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
            val notification = notificationUtil.buildTransferProgressNotification(
                taskId = taskId,
                fileName = fileName,
                transferredBytes = transferred,
                totalBytes = total,
                speedBytesPerSec = speed,
                isUpload = isUpload,
                isGoogleDrive = isGoogleDrive,
            )
            val notifId = NotificationUtil.transferNotificationId(taskId)
            val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                ForegroundInfo(notifId, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
            } else {
                ForegroundInfo(notifId, notification)
            }
            worker.setForeground(info)
        }
    }
}
