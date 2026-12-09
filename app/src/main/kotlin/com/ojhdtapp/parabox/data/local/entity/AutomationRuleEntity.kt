package com.ojhdtapp.parabox.data.local.entity

import android.content.Context
import androidx.annotation.StringRes
import androidx.room.Entity
import androidx.room.PrimaryKey
import com.ojhdtapp.parabox.R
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

    @StringRes
    fun labelRes(actionType: Int): Int = when (actionType) {
        DOWNLOAD_ONLY -> R.string.file_automation_action_download_only
        DOWNLOAD_AND_UPLOAD -> R.string.file_automation_action_download_and_upload
        DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> R.string.file_automation_action_download_upload_delete_local
        else -> R.string.file_automation_action_download_only
    }

    fun label(context: Context, actionType: Int): String = context.getString(labelRes(actionType))

    @StringRes
    fun shortLabelRes(actionType: Int): Int = when (actionType) {
        DOWNLOAD_ONLY -> R.string.file_automation_action_short_download_only
        DOWNLOAD_AND_UPLOAD -> R.string.file_automation_action_short_download_and_upload
        DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> R.string.file_automation_action_short_download_upload_delete_local
        else -> R.string.file_automation_action_short_download_only
    }

    fun shortLabel(context: Context, actionType: Int): String = context.getString(shortLabelRes(actionType))

    @Deprecated("Use labelRes(actionType) or label(context, actionType)")
    fun label(actionType: Int): String = when (actionType) {
        DOWNLOAD_ONLY -> "Auto-download to device"
        DOWNLOAD_AND_UPLOAD -> "Auto-download and upload to cloud"
        DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> "Auto-download, upload to cloud & delete local"
        else -> "Auto-download to device"
    }

    @Deprecated("Use shortLabelRes(actionType) or shortLabel(context, actionType)")
    fun shortLabel(actionType: Int): String = when (actionType) {
        DOWNLOAD_ONLY -> "Auto-download"
        DOWNLOAD_AND_UPLOAD -> "Download & upload"
        DOWNLOAD_UPLOAD_AND_DELETE_LOCAL -> "Upload & free space"
        else -> "Auto-download"
    }

    fun requiresCloudUpload(actionType: Int): Boolean =
        actionType == DOWNLOAD_AND_UPLOAD || actionType == DOWNLOAD_UPLOAD_AND_DELETE_LOCAL
}

object AutomationCloudProvider {
    const val AUTO = 0
    const val GOOGLE_DRIVE = 1
    const val ONEDRIVE = 2

    @StringRes
    fun labelRes(provider: Int): Int = when (provider) {
        GOOGLE_DRIVE -> R.string.file_cloud_provider_google_drive
        ONEDRIVE -> R.string.file_cloud_provider_onedrive
        else -> R.string.file_automation_cloud_auto
    }

    fun label(context: Context, provider: Int): String = context.getString(labelRes(provider))

    @Deprecated("Use labelRes(provider) or label(context, provider)")
    fun label(provider: Int): String = when (provider) {
        GOOGLE_DRIVE -> "Google Drive"
        ONEDRIVE -> "Microsoft OneDrive"
        else -> "Auto-select cloud service"
    }
}
