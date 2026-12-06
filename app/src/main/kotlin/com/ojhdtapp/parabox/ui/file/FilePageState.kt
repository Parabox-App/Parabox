package com.ojhdtapp.parabox.ui.file

import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveAccountState
import com.ojhdtapp.parabox.domain.cloud.OneDriveAccountState
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo

enum class WorkFileCategory(val label: String) {
    ALL("全部"),
    VIDEO("视频"),
    DOCUMENT("文档"),
    ARCHIVE("压缩包"),
    AUDIO("音频"),
    OTHER("其他");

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

enum class TransferFilterTab(val label: String) {
    ALL("全部"),
    ACTIVE("进行中"),
    COMPLETED("已完成"),
    FAILED("失败"),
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

data class FilePageState(
    val searchQuery: String = "",
    val isSearchActive: Boolean = false,
    val searchCategory: WorkFileCategory = WorkFileCategory.ALL,
    val searchConnectionId: Long? = null,
    val searchChat: Chat? = null,
    val openChatPickerDialog: Boolean = false,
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
    val detailItem: WorkMediaItem? = null,
    val detailTask: TransferTaskEntity? = null,
    val availableConnections: List<ConnectionFilterOption> = emptyList(),
    val tasksByResourceKey: Map<String, TransferTaskEntity> = emptyMap(),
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
        get() = if (recentCategory == WorkFileCategory.ALL) {
            recentItems
        } else {
            recentItems.filter { it.category == recentCategory }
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
