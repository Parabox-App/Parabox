package com.ojhdtapp.parabox.core.util.video

import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.OpenableColumns
import android.util.LruCache
import com.ojhdtapp.parabox.core.util.ExtensionResourceUri
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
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

data class LocalVideoPreview(
    val thumbnail: Bitmap?,
    val durationMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
)

object VideoMetadataUtil {

    private const val LOCAL_PREVIEW_CACHE_MAX_BYTES = 16 * 1024 * 1024 // 16 MiB
    private const val LOCAL_THUMB_MAX_DIMENSION = 640

    private val localPreviewCache = object : LruCache<String, LocalVideoPreview>(LOCAL_PREVIEW_CACHE_MAX_BYTES) {
        override fun sizeOf(key: String, value: LocalVideoPreview): Int {
            return (value.thumbnail?.allocationByteCount ?: 1024).coerceAtLeast(1024)
        }
    }

    fun getCachedLocalVideoPreview(uri: Uri): LocalVideoPreview? =
        localPreviewCache.get(uri.toString())

    /**
     * Extracts a scaled video frame thumbnail along with duration and rotation-corrected dimensions
     * from a local/downloaded video [Uri] (`content://` or `file://`). Uses both `setDataSource(context, uri)`
     * and a `ParcelFileDescriptor` fallback so `MediaStore.Downloads` URIs decode reliably across Android versions.
     * Must be called off the main thread.
     */
    fun extractLocalVideoPreview(context: Context, uri: Uri): LocalVideoPreview? {
        val key = uri.toString()
        localPreviewCache.get(key)?.let { return it }

        val retriever = MediaMetadataRetriever()
        var pfd: android.os.ParcelFileDescriptor? = null
        try {
            val bound = runCatching {
                retriever.setDataSource(context, uri)
                true
            }.getOrElse {
                runCatching {
                    pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    val fd = pfd?.fileDescriptor ?: return@getOrElse false
                    retriever.setDataSource(fd)
                    true
                }.getOrDefault(false)
            }
            if (!bound) return null

            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()?.coerceAtLeast(0L) ?: 0L
            val rawW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                ?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val rawH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                ?.toIntOrNull()?.coerceAtLeast(0) ?: 0
            val rotation = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_ROTATION)
                ?.toIntOrNull() ?: 0
            val (width, height) = if (rotation == 90 || rotation == 270) rawH to rawW else rawW to rawH

            val frame = extractScaledFrame(retriever)
            val preview = LocalVideoPreview(
                thumbnail = frame,
                durationMs = durationMs,
                width = width,
                height = height,
            )
            if (frame != null || durationMs > 0L || (width > 0 && height > 0)) {
                localPreviewCache.put(key, preview)
            }
            return preview
        } catch (_: Exception) {
            return null
        } finally {
            runCatching { retriever.release() }
            runCatching { pfd?.close() }
        }
    }

    private fun extractScaledFrame(retriever: MediaMetadataRetriever): Bitmap? {
        val frame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            runCatching {
                retriever.getScaledFrameAtTime(
                    -1L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    LOCAL_THUMB_MAX_DIMENSION,
                    LOCAL_THUMB_MAX_DIMENSION,
                )
            }.getOrNull() ?: runCatching {
                retriever.getScaledFrameAtTime(
                    0L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    LOCAL_THUMB_MAX_DIMENSION,
                    LOCAL_THUMB_MAX_DIMENSION,
                )
            }.getOrNull()
        } else {
            runCatching {
                retriever.getFrameAtTime(-1L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull() ?: runCatching {
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }.getOrNull()
        }
        return frame
    }

    /**
     * Video container extensions natively supported by Android Media3 / ExoPlayer.
     */
    val SUPPORTED_VIDEO_EXTENSIONS: Set<String> = setOf(
        "mp4",
        "m4v",
        "mov",
        "webm",
        "mkv",
        "3gp",
        "3gpp",
        "3g2",
        "ts",
        "m2ts",
        "flv",
        "avi",
    )

    fun extractNormalizedExtension(fileName: String?, explicitExtension: String?): String? {
        val fromExplicit = explicitExtension
            ?.trim()
            ?.removePrefix(".")
            ?.lowercase(Locale.US)
            ?.takeIf { it.isNotEmpty() }
        if (fromExplicit != null) return fromExplicit

        val trimmedName = fileName?.trim().orEmpty()
        val dotIndex = trimmedName.lastIndexOf('.')
        if (dotIndex <= 0 || dotIndex >= trimmedName.lastIndex) return null
        return trimmedName.substring(dotIndex + 1).lowercase(Locale.US).takeIf { it.isNotEmpty() }
    }

    fun isSupportedVideoFile(fileName: String?, explicitExtension: String?): Boolean {
        val ext = extractNormalizedExtension(fileName, explicitExtension) ?: return false
        return ext in SUPPORTED_VIDEO_EXTENSIONS
    }

    fun guessVideoMimeType(fileName: String?, explicitExtension: String?): String {
        return when (extractNormalizedExtension(fileName, explicitExtension)) {
            "mp4", "m4v" -> "video/mp4"
            "mov" -> "video/quicktime"
            "webm" -> "video/webm"
            "mkv" -> "video/x-matroska"
            "3gp", "3gpp" -> "video/3gpp"
            "3g2" -> "video/3gpp2"
            "ts", "m2ts" -> "video/mp2t"
            "flv" -> "video/x-flv"
            "avi" -> "video/x-msvideo"
            else -> "video/mp4"
        }
    }

    /**
     * Converts a [ParaboxFile] into a playable [ParaboxVideo] if its extension is a supported
     * video format and it has a playable URI (or completed local download URI). Returns `null`
     * when the file should remain rendered as a regular file bubble.
     */
    fun toPlayableVideoOrNull(
        file: ParaboxFile,
        localCompletedUri: Uri? = null,
    ): ParaboxVideo? {
        if (!isSupportedVideoFile(file.name, file.extension)) return null
        val effectiveResource = if (localCompletedUri != null) {
            ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(localCompletedUri)
        } else {
            file.resourceInfo
        }
        if (resolvePlayableUri(effectiveResource) == null) return null
        return ParaboxVideo(
            length = 0L,
            fileName = file.name.takeIf { it.isNotBlank() },
            fileSize = file.size,
            resourceInfo = effectiveResource,
            width = 0,
            height = 0,
            thumbnailResourceInfo = null,
            mimeType = guessVideoMimeType(file.name, file.extension),
        )
    }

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
