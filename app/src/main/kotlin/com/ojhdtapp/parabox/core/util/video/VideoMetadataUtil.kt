package com.ojhdtapp.parabox.core.util.video

import android.content.Context
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.provider.OpenableColumns
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import java.util.Locale

data class ProbedVideoMetadata(
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val fileSize: Long = 0L,
    val fileName: String? = null,
    val mimeType: String? = null,
)

object VideoMetadataUtil {

    /**
     * Resolves a [ParaboxResourceInfo] to a URI string playable by ExoPlayer
     * (`content://`, `file://`, `http(s)://`, or `parabox-ext://`).
     */
    fun resolvePlayableUri(resourceInfo: ParaboxResourceInfo?): String? {
        if (resourceInfo == null) return null
        return when (resourceInfo) {
            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> {
                if (ExtensionResourceUri.isExpiredTdlibFileProviderUri(resourceInfo)) null
                else resourceInfo.uri.toString().takeIf { it.isNotBlank() }
            }
            is ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo -> {
                resourceInfo.url.takeIf { it.isNotBlank() }
            }
            is ParaboxResourceInfo.ParaboxSyncedInfo -> {
                resolvePlayableUri(resourceInfo.local) ?: resolvePlayableUri(resourceInfo.remote)
            }
            is ParaboxResourceInfo.ParaboxRemoteInfo.DriveRemoteInfo -> null
            is ParaboxResourceInfo.ParaboxEmptyInfo -> null
        }
    }

    /**
     * Formats duration in milliseconds into `mm:ss` or `h:mm:ss`.
     */
    fun formatDuration(durationMs: Long): String {
        if (durationMs <= 0L) return "00:00"
        val totalSeconds = (durationMs + 500L) / 1000L
        val hours = totalSeconds / 3600L
        val minutes = (totalSeconds % 3600L) / 60L
        val seconds = totalSeconds % 60L
        return if (hours > 0L) {
            String.format(Locale.US, "%d:%02d:%02d", hours, minutes, seconds)
        } else {
            String.format(Locale.US, "%02d:%02d", minutes, seconds)
        }
    }

    /**
     * Probes local video metadata (duration in ms, rotated width/height, size, filename, mimeType).
     * Must be called off the main thread.
     */
    fun probeLocalVideo(context: Context, uri: Uri): ProbedVideoMetadata {
        var displayName: String? = null
        var fileSize = 0L
        runCatching {
            context.contentResolver.query(
                uri,
                arrayOf(OpenableColumns.DISPLAY_NAME, OpenableColumns.SIZE),
                null,
                null,
                null,
            )?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        fileSize = cursor.getLong(sizeIdx).coerceAtLeast(0L)
                    }
                }
            }
        }
        val mimeType = runCatching { context.contentResolver.getType(uri) }.getOrNull()

        var durationMs = 0L
        var width = 0
        var height = 0
        val retriever = MediaMetadataRetriever()
        try {
            retriever.setDataSource(context, uri)
            durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            if (rotation == 90 || rotation == 270) {
                width = rawH
                height = rawW
            } else {
                width = rawW
                height = rawH
            }
        } catch (_: Exception) {
            // Fall back to zeros when retriever cannot inspect the stream
        } finally {
            runCatching { retriever.release() }
        }

        return ProbedVideoMetadata(
            durationMs = durationMs,
            width = width,
            height = height,
            fileSize = fileSize,
            fileName = displayName,
            mimeType = mimeType,
        )
    }
}
