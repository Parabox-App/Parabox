package com.ojhdtapp.parabox.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface TransferTaskDao {

    @Query("SELECT * FROM transfer_task_entity ORDER BY createdAt DESC, taskId ASC")
    fun observeAllTasks(): Flow<List<TransferTaskEntity>>

    @Query(
        "SELECT COUNT(*) FROM transfer_task_entity " +
            "WHERE status IN (${TransferStatus.PENDING}, ${TransferStatus.RUNNING})"
    )
    fun observeActiveCount(): Flow<Int>

    @Query(
        "SELECT * FROM transfer_task_entity " +
            "WHERE resourceKey = :resourceKey " +
            "ORDER BY updatedAt DESC LIMIT 1"
    )
    fun observeByResourceKey(resourceKey: String): Flow<TransferTaskEntity?>

    @Query("SELECT * FROM transfer_task_entity WHERE taskId = :taskId LIMIT 1")
    suspend fun getById(taskId: String): TransferTaskEntity?

    @Query("SELECT * FROM transfer_task_entity WHERE taskId = :taskId LIMIT 1")
    fun observeById(taskId: String): Flow<TransferTaskEntity?>

    @Query(
        "SELECT * FROM transfer_task_entity " +
            "WHERE resourceKey = :resourceKey " +
            "ORDER BY updatedAt DESC LIMIT 1"
    )
    suspend fun getByResourceKey(resourceKey: String): TransferTaskEntity?

    @Query("SELECT * FROM transfer_task_entity WHERE systemDownloadId = :downloadId LIMIT 1")
    suspend fun getBySystemDownloadId(downloadId: Long): TransferTaskEntity?

    @Query(
        "SELECT * FROM transfer_task_entity " +
            "WHERE systemDownloadId > 0 AND status IN (${TransferStatus.PENDING}, ${TransferStatus.RUNNING})"
    )
    suspend fun getActiveSystemDownloads(): List<TransferTaskEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: TransferTaskEntity)

    @Query(
        "UPDATE transfer_task_entity " +
            "SET status = :status, transferredBytes = :transferredBytes, totalBytes = :totalBytes, " +
            "speedBytesPerSec = :speedBytesPerSec, updatedAt = :updatedAt " +
            "WHERE taskId = :taskId"
    )
    suspend fun updateProgress(
        taskId: String,
        status: Int,
        transferredBytes: Long,
        totalBytes: Long,
        speedBytesPerSec: Long,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query(
        "UPDATE transfer_task_entity " +
            "SET status = :status, errorMessage = :errorMessage, speedBytesPerSec = 0, updatedAt = :updatedAt " +
            "WHERE taskId = :taskId"
    )
    suspend fun updateStatus(
        taskId: String,
        status: Int,
        errorMessage: String? = null,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query(
        "UPDATE transfer_task_entity " +
            "SET status = ${TransferStatus.COMPLETED}, transferredBytes = :finalBytes, totalBytes = :finalBytes, " +
            "speedBytesPerSec = 0, localUri = :localUri, remoteFileId = :remoteFileId, " +
            "partFilePath = NULL, errorMessage = NULL, updatedAt = :updatedAt " +
            "WHERE taskId = :taskId"
    )
    suspend fun markCompleted(
        taskId: String,
        finalBytes: Long,
        localUri: String?,
        remoteFileId: String? = null,
        updatedAt: Long = System.currentTimeMillis(),
    )

    @Query("DELETE FROM transfer_task_entity WHERE taskId = :taskId")
    suspend fun deleteById(taskId: String)

    @Query(
        "DELETE FROM transfer_task_entity " +
            "WHERE status IN (${TransferStatus.COMPLETED}, ${TransferStatus.CANCELLED})"
    )
    suspend fun clearCompleted()
}
