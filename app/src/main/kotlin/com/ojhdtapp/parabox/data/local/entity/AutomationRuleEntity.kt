package com.ojhdtapp.parabox.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import org.json.JSONArray

@Entity(tableName = "automation_rule_entity")
data class AutomationRuleEntity(
    @PrimaryKey
    val ruleId: String,
    val name: String,
    val enabled: Boolean = true,
    /** JSON array of Long connection IDs; empty means all connections. */
    val connectionIdsJson: String = "[]",
    /** JSON array of Long chat IDs; empty means all chats. */
    val chatIdsJson: String = "[]",
    /** JSON array of WorkFileCategory.name; empty means all file categories. */
    val fileCategoriesJson: String = "[]",
    /** Inclusive minimum file size in bytes; null means no lower bound. */
    val minSizeBytes: Long? = null,
    /** Inclusive maximum file size in bytes; null means no upper bound. */
    val maxSizeBytes: Long? = null,
    /** One of [AutomationActionType]. */
    val actionType: Int = AutomationActionType.DOWNLOAD_ONLY,
    /** One of [AutomationCloudProvider]. */
    val cloudProvider: Int = AutomationCloudProvider.AUTO,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    fun connectionIdList(): List<Long> = parseLongJsonArray(connectionIdsJson)
    fun chatIdList(): List<Long> = parseLongJsonArray(chatIdsJson)
    fun fileCategoryList(): List<String> = parseStringJsonArray(fileCategoriesJson)

    companion object {
        fun encodeLongList(values: Collection<Long>): String {
            val arr = JSONArray()
            values.distinct().forEach { arr.put(it) }
            return arr.toString()
        }

        fun encodeStringList(values: Collection<String>): String {
            val arr = JSONArray()
            values.distinct().forEach { arr.put(it) }
            return arr.toString()
        }

        fun parseLongJsonArray(raw: String): List<Long> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val v = arr.optLong(i, Long.MIN_VALUE)
                        if (v != Long.MIN_VALUE) add(v)
                    }
                }
            }.getOrDefault(emptyList())
        }

        fun parseStringJsonArray(raw: String): List<String> {
            if (raw.isBlank() || raw == "[]") return emptyList()
            return runCatching {
                val arr = JSONArray(raw)
                buildList(arr.length()) {
                    for (i in 0 until arr.length()) {
                        val v = arr.optString(i, "")
                        if (v.isNotBlank()) add(v)
                    }
                }
            }.getOrDefault(emptyList())
        }
    }
}

object AutomationActionType {
    const val DOWNLOAD_ONLY = 0
    const val DOWNLOAD_AND_UPLOAD = 1
    const val DOWNLOAD_UPLOAD_AND_DELETE_LOCAL = 2

    fun label(actionType: Int): String = when (actionType) {
        DOWNLOAD_ONLY -> "自动下载到本地"
        DOWNLOAD_AND_UPLOAD -> "自动下载后上传到云服务"
        DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> "自动下载后上传到云服务并删除本地"
        else -> "自动下载到本地"
    }

    fun shortLabel(actionType: Int): String = when (actionType) {
        DOWNLOAD_ONLY -> "自动下载"
        DOWNLOAD_AND_UPLOAD -> "下载并上传"
        DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> "上传后删本地"
        else -> "自动下载"
    }

    fun requiresCloudUpload(actionType: Int): Boolean =
        actionType == DOWNLOAD_AND_UPLOAD || actionType == DOWNLOAD_UPLOAD_AND_DELETE_LOCAL
}

object AutomationCloudProvider {
    const val AUTO = 0
    const val GOOGLE_DRIVE = 1
    const val ONEDRIVE = 2

    fun label(provider: Int): String = when (provider) {
        GOOGLE_DRIVE -> "Google Drive"
        ONEDRIVE -> "Microsoft OneDrive"
        else -> "自动选择云服务"
    }
}
