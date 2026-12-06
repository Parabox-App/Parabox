package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo

@Entity(
    tableName = "transfer_task_entity",
    indices = [
        Index(value = ["resourceKey"]),
        Index(value = ["status", "updatedAt"]),
    ],
)
data class TransferTaskEntity(
    @PrimaryKey
    val taskId: String,
    val resourceKey: String,
    val direction: Int, // TransferDirection
    val destination: Int, // TransferDestination
    val mediaType: Int, // TransferMediaType
    val fileName: String,
    val mimeType: String,
    val extension: String,
    val resourceInfo: ParaboxResourceInfo,
    val status: Int, // TransferStatus
    val transferredBytes: Long = 0L,
    val totalBytes: Long = 0L,
    val speedBytesPerSec: Long = 0L,
    val partFilePath: String? = null,
    val localUri: String? = null,
    val remoteFileId: String? = null,
    val systemDownloadId: Long = -1L,
    val chatId: Long? = null,
    val chatName: String? = null,
    val connectionName: String? = null,
    val messageId: Long? = null,
    val errorMessage: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

object TransferDirection {
    const val DOWNLOAD = 0
    const val UPLOAD = 1
}

object TransferDestination {
    const val LOCAL = 0
    const val EXTENSION = 1
    const val GOOGLE_DRIVE = 2
    const val ONEDRIVE = 3
}

object TransferMediaType {
    const val FILE = 0
    const val VIDEO = 1
    const val AUDIO = 2
    const val IMAGE = 3
}

object TransferStatus {
    const val PENDING = 0
    const val RUNNING = 1
    const val PAUSED = 2
    const val COMPLETED = 3
    const val FAILED = 4
    const val CANCELLED = 5

    fun isActive(status: Int): Boolean = status == PENDING || status == RUNNING
}
