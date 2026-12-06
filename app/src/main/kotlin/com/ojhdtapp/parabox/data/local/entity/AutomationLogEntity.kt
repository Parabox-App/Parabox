package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "automation_log_entity",
    indices = [
        Index(value = ["ruleId", "triggeredAt"]),
        Index(value = ["status", "triggeredAt"]),
    ],
)
data class AutomationLogEntity(
    @PrimaryKey
    val logId: String,
    val ruleId: String,
    val ruleName: String,
    val actionType: Int,
    val cloudProvider: Int,
    val messageId: Long,
    val elementIndex: Int,
    val chatId: Long,
    val chatName: String,
    val connectionId: Long,
    val connectionName: String,
    val fileName: String,
    val fileSize: Long,
    val fileCategory: String,
    /** One of [AutomationLogStatus]. */
    val status: Int,
    val downloadTaskId: String? = null,
    val uploadTaskId: String? = null,
    val detailMessage: String? = null,
    val triggeredAt: Long = System.currentTimeMillis(),
    val finishedAt: Long? = null,
)

object AutomationLogStatus {
    const val RUNNING = 0
    const val SUCCESS = 1
    const val FAILED = 2
    const val SKIPPED = 3

    fun label(status: Int): String = when (status) {
        RUNNING -> "执行中"
        SUCCESS -> "成功"
        FAILED -> "失败"
        SKIPPED -> "已跳过"
        else -> "未知"
    }
}
