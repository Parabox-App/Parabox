package com.ojhdtapp.parabox.domain.cloud

import kotlinx.serialization.Serializable
import java.time.Instant

@Serializable
enum class CloudProviderType(val serviceCode: Int, val displayName: String) {
    GOOGLE_DRIVE(GoogleDriveManager.SERVICE_CODE, "Google Drive"),
    ONEDRIVE(OneDriveManager.SERVICE_CODE, "Microsoft OneDrive"),
}

enum class CloudFileCategory(val label: String) {
    ALL("全部"),
    IMAGE("图片"),
    VIDEO("视频"),
    AUDIO("音频"),
    OTHER("其他"),
}

enum class CloudFileSortOrder(val label: String) {
    MODIFIED_DESC("最新优先"),
    SIZE_DESC("体积优先"),
}

data class CloudFileItem(
    val id: String,
    val name: String,
    val sizeBytes: Long,
    val mimeType: String,
    val modifiedTimeMillis: Long,
    val provider: CloudProviderType,
    val thumbnailUrl: String? = null,
) {
    val resourceKey: String
        get() = "cloud:${provider.serviceCode}:$id"

    val category: CloudFileCategory
        get() {
            val mime = mimeType.lowercase()
            val ext = name.substringAfterLast('.', "").lowercase()
            return when {
                mime.startsWith("image/") || ext in IMAGE_EXTENSIONS -> CloudFileCategory.IMAGE
                mime.startsWith("video/") || ext in VIDEO_EXTENSIONS -> CloudFileCategory.VIDEO
                mime.startsWith("audio/") || ext in AUDIO_EXTENSIONS -> CloudFileCategory.AUDIO
                else -> CloudFileCategory.OTHER
            }
        }

    companion object {
        private val IMAGE_EXTENSIONS = setOf("jpg", "jpeg", "png", "gif", "webp", "bmp", "heic", "heif", "avif")
        private val VIDEO_EXTENSIONS = setOf("mp4", "mkv", "mov", "webm", "avi", "m4v", "3gp", "flv")
        private val AUDIO_EXTENSIONS = setOf("mp3", "m4a", "aac", "ogg", "opus", "wav", "flac", "amr", "silk")
    }
}

object CloudFileFilterHelper {
    fun filterAndSort(
        items: List<CloudFileItem>,
        query: String,
        category: CloudFileCategory,
        sortOrder: CloudFileSortOrder,
    ): List<CloudFileItem> {
        val trimmed = query.trim()
        val filtered = items.filter { item ->
            val matchesCategory = category == CloudFileCategory.ALL || item.category == category
            val matchesQuery = trimmed.isEmpty() || item.name.contains(trimmed, ignoreCase = true)
            matchesCategory && matchesQuery
        }
        return when (sortOrder) {
            CloudFileSortOrder.MODIFIED_DESC -> filtered.sortedByDescending { it.modifiedTimeMillis }
            CloudFileSortOrder.SIZE_DESC -> filtered.sortedWith(
                compareByDescending<CloudFileItem> { it.sizeBytes }
                    .thenByDescending { it.modifiedTimeMillis },
            )
        }
    }

    fun parseIso8601ToEpochMillis(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrDefault(0L)
    }
}
