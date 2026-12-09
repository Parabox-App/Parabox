package com.ojhdtapp.parabox.ui.file

import androidx.annotation.StringRes
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.data.local.entity.AutomationActionType
import com.ojhdtapp.parabox.data.local.entity.AutomationCloudProvider
import com.ojhdtapp.parabox.data.local.entity.AutomationLogEntity
import com.ojhdtapp.parabox.data.local.entity.AutomationLogStatus
import com.ojhdtapp.parabox.data.local.entity.AutomationRuleEntity
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.OneDriveAccountState
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo

enum class WorkFileCategory(@StringRes val labelRes: Int) {
    ALL(R.string.file_category_all),
    VIDEO(R.string.file_category_video),
    DOCUMENT(R.string.file_category_document),
    ARCHIVE(R.string.file_category_archive),
    AUDIO(R.string.file_category_audio),
    OTHER(R.string.file_category_other);

    companion object {
        fun classify(isVideo: Boolean, extension: String): WorkFileCategory {
            if (isVideo) return VIDEO
            return when (extension.lowercase()) {
                "mp4", "m4v", "mkv", "webm", "mov", "avi", "flv" -> VIDEO
                "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv", "rtf" -> DOCUMENT
                "zip", "rar", "7z", "tar", "gz", "bz2", "xz", "apk" -> ARCHIVE
                "mp3", "wav", "m4a", "flac", "ogg", "opus", "aac" -> AUDIO
                else -> OTHER
            }
        }
    }
}

enum class TransferFilterTab(@StringRes val labelRes: Int) {
    ALL(R.string.file_category_all),
    ACTIVE(R.string.file_transfer_tab_active),
    COMPLETED(R.string.file_transfer_tab_completed),
    FAILED(R.string.file_transfer_tab_failed),
}

data class WorkMediaItem(
    val id: String,
    val messageId: Long,
    val elementIndex: Int,
    val isVideo: Boolean,
    val fileName: String,
    val extension: String,
    val fileSize: Long,
    val mimeType: String,
    val category: WorkFileCategory,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val resourceInfo: ParaboxResourceInfo,
    val thumbnailResourceInfo: ParaboxResourceInfo? = null,
    val videoElement: ParaboxVideo? = null,
    val chatId: Long,
    val chatName: String,
    val connectionId: Long,
    val connectionName: String,
    val timestamp: Long,
    val localDownloadResourceKey: String,
    val driveUploadResourceKey: String,
)

data class ConnectionFilterOption(
    val connectionId: Long,
    val name: String,
)

data class ChatFilterOption(
    val chatId: Long,
    val name: String,
)

enum class ChatPickerTarget {
    SEARCH,
    RECENT,
    AUTOMATION_RULE,
}

enum class AutomationLogFilterTab(@StringRes val labelRes: Int) {
    ALL(R.string.file_category_all),
    SUCCESS(R.string.file_automation_status_success),
    RUNNING(R.string.file_automation_status_running),
    FAILED(R.string.file_automation_status_failed),
}

enum class AutomationSizeUnit(val label: String, val bytesPerUnit: Long) {
    KB("KB", 1024L),
    MB("MB", 1024L * 1024L),
    GB("GB", 1024L * 1024L * 1024L),
}

data class AutomationRuleDraft(
    val editingRuleId: String? = null,
    val name: String = "",
    val enabled: Boolean = true,
    val selectedConnectionIds: Set<Long> = emptySet(),
    val selectedChatIds: Set<Long> = emptySet(),
    val selectedCategories: Set<WorkFileCategory> = emptySet(),
    val minSizeText: String = "",
    val maxSizeText: String = "",
    val sizeUnit: AutomationSizeUnit = AutomationSizeUnit.MB,
    val actionType: Int = AutomationActionType.DOWNLOAD_ONLY,
    val cloudProvider: Int = AutomationCloudProvider.AUTO,
) {
    fun parsedMinSizeBytes(): Long? = parseSizeToBytes(minSizeText, sizeUnit)
    fun parsedMaxSizeBytes(): Long? = parseSizeToBytes(maxSizeText, sizeUnit)

    companion object {
        fun parseSizeToBytes(text: String, unit: AutomationSizeUnit): Long? {
            val trimmed = text.trim()
            if (trimmed.isEmpty()) return null
            val num = trimmed.toDoubleOrNull() ?: return null
            if (num <= 0.0) return null
            return (num * unit.bytesPerUnit).toLong().coerceAtLeast(1L)
        }

        fun fromEntity(rule: AutomationRuleEntity): AutomationRuleDraft {
            val minB = rule.minSizeBytes
            val maxB = rule.maxSizeBytes
            val unit = AutomationSizeUnit.MB
            fun formatVal(bytes: Long?): String {
                if (bytes == null || bytes <= 0L) return ""
                val d = bytes.toDouble() / unit.bytesPerUnit.toDouble()
                return if (d == d.toLong().toDouble()) d.toLong().toString() else String.format("%.2f", d).trimEnd('0').trimEnd('.')
            }
            val cats = rule.fileCategoryList()
                .mapNotNull { name -> WorkFileCategory.entries.firstOrNull { it.name == name && it != WorkFileCategory.ALL } }
                .toSet()
            return AutomationRuleDraft(
                editingRuleId = rule.ruleId,
                name = rule.name,
                enabled = rule.enabled,
                selectedConnectionIds = rule.connectionIdList().toSet(),
                selectedChatIds = rule.chatIdList().toSet(),
                selectedCategories = cats,
                minSizeText = formatVal(minB),
                maxSizeText = formatVal(maxB),
                sizeUnit = unit,
                actionType = rule.actionType,
                cloudProvider = rule.cloudProvider,
            )
        }
    }
}

data class FilePageState(
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val searchCategory: WorkFileCategory = WorkFileCategory.ALL,
    val searchConnectionId: Long? = null,
    val searchChat: Chat? = null,
    val openChatPickerDialog: Boolean = false,
    val chatPickerTarget: ChatPickerTarget = ChatPickerTarget.SEARCH,
    val chatPickerQuery: String = "",
    val allChats: List<Chat> = emptyList(),
    val chatPickerLoadState: LoadState = LoadState.LOADING,
    val googleDrive: GoogleDriveAccountState = GoogleDriveAccountState(),
    val oneDrive: OneDriveAccountState = OneDriveAccountState(),
    val transferTasks: List<TransferTaskEntity> = emptyList(),
    val transferFilter: TransferFilterTab = TransferFilterTab.ALL,
    val transferBlockExpanded: Boolean = false,
    val recentItems: List<WorkMediaItem> = emptyList(),
    val recentCategory: WorkFileCategory = WorkFileCategory.ALL,
    val recentChat: Chat? = null,
    val detailItem: WorkMediaItem? = null,
    val detailTask: TransferTaskEntity? = null,
    val availableConnections: List<ConnectionFilterOption> = emptyList(),
    val allConnectionOptions: List<ConnectionFilterOption> = emptyList(),
    val tasksByResourceKey: Map<String, TransferTaskEntity> = emptyMap(),
    val automationRules: List<AutomationRuleEntity> = emptyList(),
    val automationLogs: List<AutomationLogEntity> = emptyList(),
    val automationLogFilter: AutomationLogFilterTab = AutomationLogFilterTab.ALL,
    val editingAutomationRule: AutomationRuleDraft? = null,
    val detailAutomationRule: AutomationRuleEntity? = null,
    val showAutomationLogsSheet: Boolean = false,
) {
    val filteredPickerChats: List<Chat>
        get() {
            val q = chatPickerQuery.trim().lowercase()
            return if (q.isEmpty()) allChats
            else allChats.filter { it.name.lowercase().contains(q) }
        }
    val hasAnyCloudService: Boolean
        get() = googleDrive.isSignedIn || oneDrive.isSignedIn

    val activeTransferCount: Int
        get() = transferTasks.count {
            it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.RUNNING ||
                it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.PENDING
        }

    val filteredTransferTasks: List<TransferTaskEntity>
        get() = when (transferFilter) {
            TransferFilterTab.ALL -> transferTasks
            TransferFilterTab.ACTIVE -> transferTasks.filter {
                it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.RUNNING ||
                    it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.PENDING ||
                    it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.PAUSED
            }
            TransferFilterTab.COMPLETED -> transferTasks.filter {
                it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.COMPLETED
            }
            TransferFilterTab.FAILED -> transferTasks.filter {
                it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.FAILED ||
                    it.status == com.ojhdtapp.parabox.data.local.entity.TransferStatus.CANCELLED
            }
        }

    val filteredRecentItems: List<WorkMediaItem>
        get() = recentItems.filter { item ->
            val matchesCategory = recentCategory == WorkFileCategory.ALL || item.category == recentCategory
            val matchesChat = recentChat == null || item.chatId == recentChat.chatId
            matchesCategory && matchesChat
        }

    val filteredAutomationLogs: List<AutomationLogEntity>
        get() = when (automationLogFilter) {
            AutomationLogFilterTab.ALL -> automationLogs
            AutomationLogFilterTab.SUCCESS -> automationLogs.filter { it.status == AutomationLogStatus.SUCCESS }
            AutomationLogFilterTab.RUNNING -> automationLogs.filter { it.status == AutomationLogStatus.RUNNING }
            AutomationLogFilterTab.FAILED -> automationLogs.filter {
                it.status == AutomationLogStatus.FAILED || it.status == AutomationLogStatus.SKIPPED
            }
        }

    val searchResults: List<WorkMediaItem>
        get() {
            val q = searchQuery.trim().lowercase()
            return recentItems.filter { item ->
                val matchesCategory = searchCategory == WorkFileCategory.ALL || item.category == searchCategory
                val matchesConn = searchConnectionId == null || item.connectionId == searchConnectionId
                val matchesChat = searchChat == null || item.chatId == searchChat.chatId
                val matchesQuery = q.isEmpty() ||
                    item.fileName.lowercase().contains(q) ||
                    item.extension.lowercase().contains(q) ||
                    item.chatName.lowercase().contains(q) ||
                    item.connectionName.lowercase().contains(q)
                matchesCategory && matchesConn && matchesChat && matchesQuery
            }
        }
}
