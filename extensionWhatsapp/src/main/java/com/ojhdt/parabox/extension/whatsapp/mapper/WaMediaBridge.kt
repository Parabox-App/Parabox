package com.ojhdt.parabox.extension.whatsapp.mapper

import android.content.Context
import android.graphics.BitmapFactory
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.util.Base64
import android.util.Log
import android.webkit.MimeTypeMap
import com.ojhdt.parabox.extension.whatsapp.core.WaClientCoordinator
import com.ojhdt.parabox.extension.whatsapp.core.WaMediaMeta
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxMediaHelper
import java.io.File
import java.util.UUID

data class WaLocalMediaProbe(
    val width: Int = 0,
    val height: Int = 0,
    val durationSeconds: Int = 0,
    val mimetype: String = "application/octet-stream",
    val fileName: String = "",
    val isGif: Boolean = false,
    val jpegThumbnailB64: String? = null,
)

interface WaMediaBridge {
    suspend fun resolveIncomingMedia(
        accountId: String,
        chatJid: String,
        messageId: String,
        media: WaMediaMeta,
        hostPackageName: String,
        autoDownload: Boolean,
        maxDownloadBytes: Long,
    ): ParaboxResourceInfo

    suspend fun downloadMediaToCache(
        accountId: String,
        chatJid: String,
        messageId: String,
        media: WaMediaMeta,
    ): File?

    suspend fun stageResourceForUpload(
        accountId: String,
        resourceInfo: ParaboxResourceInfo,
        suggestedName: String? = null,
    ): Pair<File, WaLocalMediaProbe>?
}

class AndroidWaMediaBridge(
    private val context: Context,
    private val coordinator: WaClientCoordinator,
) : WaMediaBridge {

    private val authority: String = "${context.packageName}.fileprovider"

    override suspend fun resolveIncomingMedia(
        accountId: String,
        chatJid: String,
        messageId: String,
        media: WaMediaMeta,
        hostPackageName: String,
        autoDownload: Boolean,
        maxDownloadBytes: Long,
    ): ParaboxResourceInfo {
        val streamUri = WaResourceUri.encode(chatJid, messageId)
        val shouldDownload = autoDownload && (media.fileLength <= 0L || media.fileLength <= maxDownloadBytes)
        if (!shouldDownload) {
            return ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(streamUri)
        }
        val cached = downloadMediaToCache(accountId, chatJid, messageId, media)
            ?: return ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(streamUri)
        return shareLocalFile(cached, hostPackageName)
            ?: ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(streamUri)
    }

    override suspend fun downloadMediaToCache(
        accountId: String,
        chatJid: String,
        messageId: String,
        media: WaMediaMeta,
    ): File? {
        val cacheDir = coordinator.storage.getMediaCacheDir(accountId)
        val ext = guessExtension(media.mimetype, media.fileName, media.mediaType)
        val safeName = "${sanitize(chatJid)}_${sanitize(messageId)}.$ext"
        val target = File(cacheDir, safeName)
        if (target.exists() && target.length() > 0L) {
            return target
        }
        val ok = coordinator.clientApi.downloadMedia(accountId, media, target.absolutePath)
        return if (ok && target.exists() && target.length() > 0L) target else null
    }

    override suspend fun stageResourceForUpload(
        accountId: String,
        resourceInfo: ParaboxResourceInfo,
        suggestedName: String?,
    ): Pair<File, WaLocalMediaProbe>? {
        val uri: Uri = when (resourceInfo) {
            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> resourceInfo.uri
            is ParaboxResourceInfo.ParaboxSyncedInfo ->
                (resourceInfo.local as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
            else -> null
        } ?: return null

        return try {
            val uploadDir = File(context.cacheDir, "wa_upload/$accountId/${UUID.randomUUID()}").apply {
                if (!exists()) mkdirs()
            }
            val resolverMime = context.contentResolver.getType(uri)
            val ext = resolverMime?.let { MimeTypeMap.getSingleton().getExtensionFromMimeType(it) }
                ?: suggestedName?.substringAfterLast('.', "")
                ?: "bin"
            val name = suggestedName?.takeIf { it.isNotBlank() } ?: "upload_${System.currentTimeMillis()}.$ext"
            val dest = File(uploadDir, sanitize(name))
            context.contentResolver.openInputStream(uri)?.use { input ->
                dest.outputStream().use { output -> input.copyTo(output) }
            } ?: return null

            // WhatsApp requires animated GIFs to be sent as H.264 MP4 VideoMessage with gif_playback=true
            if (WaGifTranscoder.isGifFile(dest, resolverMime, name)) {
                val mp4File = File(uploadDir, "${dest.nameWithoutExtension}.mp4")
                val transcoded = WaGifTranscoder.transcodeGifToMp4(dest, mp4File)
                if (transcoded != null) {
                    val thumbB64 = transcoded.jpegThumbnail?.let {
                        Base64.encodeToString(it, Base64.NO_WRAP)
                    }
                    return transcoded.mp4File to WaLocalMediaProbe(
                        width = transcoded.width,
                        height = transcoded.height,
                        durationSeconds = transcoded.durationSeconds,
                        mimetype = "video/mp4",
                        fileName = mp4File.name,
                        isGif = true,
                        jpegThumbnailB64 = thumbB64,
                    )
                }
                Log.w(TAG, "GIF transcode returned null; falling back to static JPEG for WhatsApp compatibility")
                val fallbackJpeg = File(uploadDir, "${dest.nameWithoutExtension}.jpg")
                val bmp = BitmapFactory.decodeFile(dest.absolutePath)
                if (bmp != null) {
                    fallbackJpeg.outputStream().use { out ->
                        bmp.compress(android.graphics.Bitmap.CompressFormat.JPEG, 85, out)
                    }
                    val w = bmp.width
                    val h = bmp.height
                    bmp.recycle()
                    return fallbackJpeg to WaLocalMediaProbe(
                        width = w,
                        height = h,
                        mimetype = "image/jpeg",
                        fileName = fallbackJpeg.name,
                        isGif = false,
                    )
                }
            }

            val probe = probeFile(dest, resolverMime, name)
            dest to probe
        } catch (e: Exception) {
            Log.w(TAG, "Failed to stage upload URI: $uri", e)
            null
        }
    }

    private fun probeFile(file: File, mimeHint: String?, fileName: String): WaLocalMediaProbe {
        val ext = fileName.substringAfterLast('.', "").lowercase()
        val mime = mimeHint?.takeIf { it.isNotBlank() }
            ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
            ?: "application/octet-stream"
        var width = 0
        var height = 0
        var duration = 0
        if (mime.startsWith("image/")) {
            runCatching {
                val opts = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                BitmapFactory.decodeFile(file.absolutePath, opts)
                width = opts.outWidth.coerceAtLeast(0)
                height = opts.outHeight.coerceAtLeast(0)
            }
        } else if (mime.startsWith("video/") || mime.startsWith("audio/")) {
            val retriever = MediaMetadataRetriever()
            runCatching {
                retriever.setDataSource(file.absolutePath)
                duration = (retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L).div(1000L).toInt()
                width = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)
                    ?.toIntOrNull() ?: 0
                height = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)
                    ?.toIntOrNull() ?: 0
            }
            runCatching { retriever.release() }
        }
        return WaLocalMediaProbe(
            width = width,
            height = height,
            durationSeconds = duration,
            mimetype = mime,
            fileName = fileName,
        )
    }

    private fun shareLocalFile(file: File, hostPackageName: String): ParaboxResourceInfo? {
        return try {
            val uri = ParaboxMediaHelper.shareFileWithHost(
                context = context,
                authority = authority,
                file = file,
                hostPackageName = hostPackageName,
            )
            ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(uri)
        } catch (e: Exception) {
            Log.w(TAG, "FileProvider share failed for ${file.absolutePath}", e)
            null
        }
    }

    private fun guessExtension(mime: String, fileName: String, mediaType: String): String {
        val fromName = fileName.substringAfterLast('.', "").takeIf { it.length in 1..8 && fileName.contains('.') }
        if (!fromName.isNullOrBlank()) return fromName.lowercase()
        val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime.substringBefore(';').trim())
        if (!fromMime.isNullOrBlank()) return fromMime
        return when (mediaType) {
            "image" -> "jpg"
            "sticker" -> "webp"
            "video" -> "mp4"
            "audio" -> "ogg"
            else -> "bin"
        }
    }

    private fun sanitize(input: String): String =
        input.replace(Regex("[^a-zA-Z0-9._-]"), "_").take(80)

    companion object {
        private const val TAG = "WaMediaBridge"
    }
}
