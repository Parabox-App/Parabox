package com.ojhdtapp.parabox.core.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentResolver
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.provider.MediaStore
import android.provider.OpenableColumns
import android.util.Log
import android.webkit.MimeTypeMap
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.core.content.FileProvider
import coil.annotation.ExperimentalCoilApi
import coil.imageLoader
import com.ojhdtapp.parabox.BuildConfig
import com.ojhdtapp.parabox.R
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.apache.commons.io.FileUtils
import java.io.BufferedInputStream
import java.io.File
import java.io.InputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import javax.inject.Inject

class FileUtil @Inject constructor(
    @ApplicationContext val context: Context
) {
    fun checkResourceModelAvailable(model: Any?): Boolean {
        return when (model) {
            is Uri -> model.checkUriAvailable()
            is String -> model.checkPathAvailable()
            is File -> model.exists()
            else -> false
        }
    }

    fun getUriFromResourceModel(model: Any?): Uri? {
        return when (model) {
            is Uri -> model
            is String -> Uri.parse(model)
            is File -> getUriForFile(model)
            else -> null
        }
    }

    fun Uri.checkUriAvailable(): Boolean {
        return try {
            val parcelFileDescriptor: ParcelFileDescriptor? =
                context.contentResolver.openFileDescriptor(this, "r")
            parcelFileDescriptor?.close()
            true
        } catch (e: Exception) {
            false
        }
    }

    fun String.checkPathAvailable(): Boolean {
        return try {
            val file = File(this)
            file.exists()
        } catch (e: Exception) {
            false
        }
    }

    fun Uri.replacedImageIfUnavailable(): Any {
        return if (!checkUriAvailable()) {
            R.drawable.image_lost
        } else this
    }

    fun getFileNameExtension(file: Any): String? {
        val fromName = getFileName(file)
            ?.takeIf { it.contains('.') }
            ?.substringAfterLast('.')
            ?.lowercase()
            ?.takeIf { it.isNotBlank() && it.length <= 5 && it.all(Char::isLetterOrDigit) }
        if (fromName != null) return fromName

        if (file is Uri) {
            val mime = runCatching { context.contentResolver.getType(file) }.getOrNull()
            if (!mime.isNullOrBlank()) {
                val fromMime = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)?.lowercase()
                if (!fromMime.isNullOrBlank()) {
                    return if (fromMime == "jpeg") "jpg" else fromMime
                }
            }
        }
        return null
    }

    fun getFileName(file: Any): String? {
        return when (file) {
            is Uri -> getUriFileName(file)
            is File -> file.name
            else -> null
        }
    }

    private fun getUriFileName(uri: Uri): String? {
        return when (uri.scheme) {
            ContentResolver.SCHEME_CONTENT -> runCatching {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    cursor.moveToFirst()
                    return@use cursor.getColumnIndexOrThrow(OpenableColumns.DISPLAY_NAME)
                        .let(cursor::getString)
                }
            }.getOrNull()

            else -> uri.path?.let(::File)?.name
        }
    }

    fun openInputStream(file: Any): InputStream? {
        return when (file) {
            is Uri -> context.contentResolver.openInputStream(file)
            is File -> FileUtils.openInputStream(file)
            else -> null
        }
    }

    fun createPathOnExternalFilesDir(root: String, name: String): File {
        val path = File(context.getExternalFilesDir(root), name)
        return path
    }

    fun deleteFileOnExternalFilesDir(root: String, name: String): Boolean {
        val path = File(context.getExternalFilesDir(root), name)
        return if (path.exists()) {
            path.delete()
        } else {
            false
        }
    }

    fun copyFileToPath(file: Any, path: File): Boolean {
        return when (file) {
            is Uri -> copyFileToPath(file, path)
            is File -> copyFileToPath(file, path)
            else -> false
        }
    }

    private fun copyFileToPath(uri: Uri, path: File): Boolean {
        return try {
            path.parentFile?.let { parent ->
                if (!parent.exists()) parent.mkdirs()
            }
            val inputStream = context.contentResolver.openInputStream(uri) ?: return false
            inputStream.use {
                FileUtils.copyInputStreamToFile(it, path)
            }
            path.exists() && path.length() > 0L
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    private fun copyFileToPath(file: File, path: File): Boolean {
        return try {
            FileUtils.copyFile(file, path)
            true
        } catch (e: Exception) {
            e.printStackTrace()
            false
        }
    }

    fun getFileNameWithoutExtension(file: Any): String? {
        return getFileName(file)?.substringBeforeLast('.', "*/*")
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun saveImageToGallery(image: ParaboxImage): Boolean = withContext(Dispatchers.IO) {
        val candidateModels = collectCandidateModels(image.resourceInfo)
        for (model in candidateModels) {
            val saved = runCatching {
                withResolvedImageStream(model, image.fileName) { stream, name ->
                    writeImageStreamToGallery(stream, name)
                } ?: false
            }.onFailure { err ->
                Log.w("FileUtil", "saveImageToGallery failed for model=$model: ${err.message}")
            }.getOrDefault(false)
            if (saved) return@withContext true
        }
        false
    }

    @OptIn(ExperimentalCoilApi::class)
    suspend fun saveImageToMemeDir(image: ParaboxImage): File? = withContext(Dispatchers.IO) {
        val candidateModels = collectCandidateModels(image.resourceInfo)
        for (model in candidateModels) {
            val savedFile = runCatching {
                withResolvedImageStream(model, image.fileName) { stream, name ->
                    writeImageStreamToMemeDir(stream, name)
                }
            }.onFailure { err ->
                Log.w("FileUtil", "saveImageToMemeDir failed for model=$model: ${err.message}")
            }.getOrNull()
            if (savedFile != null) return@withContext savedFile
        }
        null
    }

    suspend fun copyImageToClipboard(image: ParaboxImage): Boolean = withContext(Dispatchers.IO) {
        val candidateModels = collectCandidateModels(image.resourceInfo)
        for (model in candidateModels) {
            val stagedFile = runCatching {
                withResolvedImageStream(model, image.fileName) { stream, name ->
                    writeImageStreamToClipboardCache(stream, name)
                }
            }.onFailure { err ->
                Log.w("FileUtil", "copyImageToClipboard failed for model=$model: ${err.message}")
            }.getOrNull()
            if (stagedFile != null && stagedFile.exists() && stagedFile.length() > 0L) {
                val contentUri = getUriForFile(stagedFile) ?: continue
                return@withContext withContext(Dispatchers.Main) {
                    runCatching {
                        val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager
                            ?: return@runCatching false
                        cm.setPrimaryClip(ClipData.newUri(context.contentResolver, "Parabox Image", contentUri))
                        true
                    }.onFailure { err ->
                        Log.w("FileUtil", "setPrimaryClip failed for image uri=$contentUri: ${err.message}")
                    }.getOrDefault(false)
                }
            }
        }
        false
    }

    private fun writeImageStreamToClipboardCache(stream: InputStream, fallbackName: String?): File? {
        val buffered = if (stream is BufferedInputStream) stream else BufferedInputStream(stream)
        buffered.mark(16)
        val header = ByteArray(16)
        val readLen = buffered.read(header).coerceAtLeast(0)
        buffered.reset()
        val ext = MessageClipboardHelper.detectImageExtension(
            headerBytes = if (readLen == header.size) header else header.copyOf(readLen),
            fallbackFileName = fallbackName,
        )
        val dir = File(context.cacheDir, "clipboard_images").apply { mkdirs() }
        val target = File(dir, "clip_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$ext")
        target.outputStream().use { out ->
            buffered.copyTo(out)
            out.flush()
        }
        // Keep only the 5 most recent clipboard images to bound cache usage
        runCatching {
            dir.listFiles()
                ?.sortedByDescending { it.lastModified() }
                ?.drop(5)
                ?.forEach { it.delete() }
        }
        return target.takeIf { it.exists() && it.length() > 0L }
    }

    private fun collectCandidateModels(resourceInfo: ParaboxResourceInfo): List<Any> = buildList {
        when (resourceInfo) {
            is ParaboxResourceInfo.ParaboxSyncedInfo -> {
                addAll(collectCandidateModels(resourceInfo.local))
                addAll(collectCandidateModels(resourceInfo.remote))
            }
            else -> {
                resourceInfo.getModel()?.let { add(it) }
            }
        }
    }

    @OptIn(ExperimentalCoilApi::class)
    private suspend fun <T> withResolvedImageStream(
        model: Any,
        suggestedFileName: String?,
        consumer: (InputStream, String?) -> T,
    ): T? {
        // 1. Try ExtensionMediaLoader (handles parabox-ext://, File, file:// URI)
        ExtensionMediaLoader.openCachedMedia(context, model)?.use { handle ->
            return handle.file.inputStream().use { stream ->
                consumer(stream, suggestedFileName ?: handle.file.name)
            }
        }

        // 2. Try content:// URI via ContentResolver
        val uri = when (model) {
            is Uri -> model
            is String -> Uri.parse(model)
            else -> null
        }
        if (uri != null && uri.scheme == ContentResolver.SCHEME_CONTENT) {
            val resolvedName = suggestedFileName ?: getUriFileName(uri)
            return context.contentResolver.openInputStream(uri)?.use { stream ->
                consumer(stream, resolvedName)
            }
        }

        // 3. Try http:// or https:// URL (check Coil DiskCache first, then network)
        val urlString = when (model) {
            is String -> model
            is Uri -> model.toString()
            else -> null
        }
        if (urlString != null && (urlString.startsWith("http://") || urlString.startsWith("https://"))) {
            context.imageLoader.diskCache?.openSnapshot(urlString)?.use { snapshot ->
                return snapshot.data.toFile().inputStream().use { stream ->
                    consumer(stream, suggestedFileName ?: uri?.lastPathSegment)
                }
            }
            val conn = (URL(urlString).openConnection() as? HttpURLConnection) ?: return null
            conn.connectTimeout = 15_000
            conn.readTimeout = 15_000
            conn.instanceFollowRedirects = true
            return try {
                conn.connect()
                if (conn.responseCode !in 200..299) return null
                conn.inputStream.use { stream ->
                    consumer(stream, suggestedFileName ?: uri?.lastPathSegment)
                }
            } finally {
                conn.disconnect()
            }
        }

        return null
    }

    private fun writeImageStreamToMemeDir(rawInput: InputStream, suggestedFileName: String?): File? {
        val buffered = BufferedInputStream(rawInput, 16 * 1024)
        buffered.mark(32)
        val header = ByteArray(16)
        val readCount = buffered.read(header)
        if (readCount <= 0) return null
        buffered.reset()

        val (_, extension) = detectImageFormat(header.copyOf(readCount), suggestedFileName)
        val uniqueName = "${EXTERNAL_FILES_DIR_MEME}_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}.$extension"
        val destFile = createPathOnExternalFilesDir(EXTERNAL_FILES_DIR_MEME, uniqueName)
        destFile.parentFile?.let { parent ->
            if (!parent.exists()) parent.mkdirs()
        }
        return try {
            FileUtils.openOutputStream(destFile).use { output ->
                buffered.copyTo(output, DEFAULT_BUFFER_SIZE)
                output.flush()
            }
            if (destFile.exists() && destFile.length() > 0L) destFile else null
        } catch (e: Exception) {
            runCatching { destFile.delete() }
            Log.w("FileUtil", "Failed to write meme image", e)
            null
        }
    }

    private fun writeImageStreamToGallery(rawInput: InputStream, suggestedFileName: String?): Boolean {
        val buffered = BufferedInputStream(rawInput, 16 * 1024)
        buffered.mark(32)
        val header = ByteArray(16)
        val readCount = buffered.read(header)
        if (readCount <= 0) return false
        buffered.reset()

        val headerSlice = header.copyOf(readCount)
        val isMp4Header = readCount >= 8 &&
            headerSlice[4] == 'f'.code.toByte() &&
            headerSlice[5] == 't'.code.toByte() &&
            headerSlice[6] == 'y'.code.toByte() &&
            headerSlice[7] == 'p'.code.toByte()
        val isWebmHeader = readCount >= 4 &&
            headerSlice[0] == 0x1A.toByte() &&
            headerSlice[1] == 0x45.toByte() &&
            headerSlice[2] == 0xDF.toByte() &&
            headerSlice[3] == 0xA3.toByte()
        val isLoopingVideo = ExtensionMediaLoader.detectAnimatedMediaKind(suggestedFileName) == AnimatedMediaKind.LOOPING_VIDEO ||
            isMp4Header || isWebmHeader

        if (isLoopingVideo) {
            val ext = suggestedFileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
            val tempExt = if (isWebmHeader || ext == "webm") "webm" else "mp4"
            val tempFile = File(context.cacheDir, "gif_export_${System.currentTimeMillis()}.$tempExt")
            try {
                tempFile.outputStream().use { out ->
                    buffered.copyTo(out, DEFAULT_BUFFER_SIZE)
                    out.flush()
                }
                val gifBytes = TgsToGifConverter.convertVideoFileToGif(tempFile)
                if (gifBytes != null) {
                    return writeImageStreamToGallery(java.io.ByteArrayInputStream(gifBytes), "sticker.gif")
                }
                // Fallback: save original video if GIF encoding fails
                val (videoMime, videoExt) = if (tempExt == "webm") {
                    "video/webm" to "webm"
                } else {
                    "video/mp4" to "mp4"
                }
                val displayName = buildGalleryImageName(videoExt)
                val resolver = context.contentResolver
                return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    val contentValues = ContentValues().apply {
                        put(MediaStore.Video.Media.MIME_TYPE, videoMime)
                        put(MediaStore.Video.Media.DISPLAY_NAME, displayName)
                        put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Parabox")
                        put(MediaStore.Video.Media.IS_PENDING, 1)
                    }
                    val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, contentValues)
                        ?: return false
                    try {
                        resolver.openOutputStream(uri)?.use { output ->
                            tempFile.inputStream().use { it.copyTo(output, DEFAULT_BUFFER_SIZE) }
                            output.flush()
                        } ?: run {
                            resolver.delete(uri, null, null)
                            return false
                        }
                        val finishValues = ContentValues().apply {
                            put(MediaStore.Video.Media.IS_PENDING, 0)
                        }
                        resolver.update(uri, finishValues, null, null)
                        true
                    } catch (e: Exception) {
                        runCatching { resolver.delete(uri, null, null) }
                        Log.w("FileUtil", "Failed to write MediaStore video animation", e)
                        false
                    }
                } else {
                    val dir = File(
                        Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                        "Parabox",
                    )
                    if (!dir.exists() && !dir.mkdirs()) return false
                    val destFile = File(dir, displayName)
                    try {
                        FileUtils.openOutputStream(destFile).use { output ->
                            tempFile.inputStream().use { it.copyTo(output, DEFAULT_BUFFER_SIZE) }
                            output.flush()
                        }
                        MediaScannerConnection.scanFile(
                            context,
                            arrayOf(destFile.absolutePath),
                            arrayOf(videoMime),
                            null,
                        )
                        true
                    } catch (e: Exception) {
                        runCatching { destFile.delete() }
                        Log.w("FileUtil", "Failed to write legacy external video animation", e)
                        false
                    }
                }
            } finally {
                runCatching { tempFile.delete() }
            }
        }

        val isGzipHeader = readCount >= 2 &&
            headerSlice[0] == 0x1F.toByte() &&
            headerSlice[1] == 0x8B.toByte()
        val isTgsLottie = ExtensionMediaLoader.detectAnimatedMediaKind(suggestedFileName) == AnimatedMediaKind.TGS_LOTTIE ||
            isGzipHeader

        if (isTgsLottie) {
            val rawBytes = buffered.readBytes()
            val gifBytes = TgsToGifConverter.convertTgsBytesToGif(rawBytes)
            if (gifBytes == null) {
                Log.w("FileUtil", "TGS->GIF conversion failed for name=$suggestedFileName bytes=${rawBytes.size}")
                return false
            }
            return writeImageStreamToGallery(java.io.ByteArrayInputStream(gifBytes), "sticker.gif")
        }

        val (mimeType, extension) = detectImageFormat(headerSlice, suggestedFileName)
        val displayName = buildGalleryImageName(extension)
        val resolver = context.contentResolver

        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val contentValues = ContentValues().apply {
                put(MediaStore.Images.Media.MIME_TYPE, mimeType)
                put(MediaStore.Images.Media.DISPLAY_NAME, displayName)
                put(MediaStore.Images.Media.RELATIVE_PATH, "${Environment.DIRECTORY_PICTURES}/Parabox")
                put(MediaStore.Images.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, contentValues)
                ?: return false
            try {
                resolver.openOutputStream(uri)?.use { output ->
                    buffered.copyTo(output, DEFAULT_BUFFER_SIZE)
                    output.flush()
                } ?: run {
                    resolver.delete(uri, null, null)
                    return false
                }
                val finishValues = ContentValues().apply {
                    put(MediaStore.Images.Media.IS_PENDING, 0)
                }
                resolver.update(uri, finishValues, null, null)
                true
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                Log.w("FileUtil", "Failed to write MediaStore image", e)
                false
            }
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_PICTURES),
                "Parabox",
            )
            if (!dir.exists() && !dir.mkdirs()) return false
            val destFile = File(dir, displayName)
            try {
                FileUtils.openOutputStream(destFile).use { output ->
                    buffered.copyTo(output, DEFAULT_BUFFER_SIZE)
                    output.flush()
                }
                MediaScannerConnection.scanFile(
                    context,
                    arrayOf(destFile.absolutePath),
                    arrayOf(mimeType),
                    null,
                )
                true
            } catch (e: Exception) {
                runCatching { destFile.delete() }
                Log.w("FileUtil", "Failed to write legacy external image", e)
                false
            }
        }
    }

    fun saveImageToExternalStorage(file: Any): Boolean {
        val stream = openInputStream(file) ?: return false
        return stream.use { writeImageStreamToGallery(it, getFileName(file)) }
    }

    fun getUriForFile(file: File): Uri? {
        return try {
            FileProvider.getUriForFile(
                context,
                BuildConfig.APPLICATION_ID + ".provider", file
            )
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    /**
     * Publishes [sourceFile] into the system Downloads/Parabox directory so it is visible in
     * Android's Files/Downloads app. On API 26-28 also registers it with [android.app.DownloadManager].
     */
    fun publishToDownloads(sourceFile: File, fileName: String, mimeType: String): Uri? {
        if (!sourceFile.exists()) return null
        val safeName = fileName.ifBlank { sourceFile.name }.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val resolvedMime = mimeType.ifBlank { resolveMimeType(safeName) }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, safeName)
                put(MediaStore.Downloads.MIME_TYPE, resolvedMime)
                put(MediaStore.Downloads.RELATIVE_PATH, "${Environment.DIRECTORY_DOWNLOADS}/Parabox")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values) ?: return null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out, DEFAULT_BUFFER_SIZE)
                    }
                    out.flush()
                } ?: throw IllegalStateException("Unable to open Downloads output stream")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                Log.w("FileUtil", "Failed to publish file to MediaStore.Downloads", e)
                null
            }
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "Parabox",
            )
            if (!dir.exists() && !dir.mkdirs()) return null
            val destFile = uniqueTargetFile(dir, safeName)
            try {
                sourceFile.inputStream().use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output, DEFAULT_BUFFER_SIZE)
                        output.flush()
                    }
                }
                @Suppress("DEPRECATION")
                runCatching {
                    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as android.app.DownloadManager
                    dm.addCompletedDownload(
                        destFile.name,
                        destFile.name,
                        true,
                        resolvedMime,
                        destFile.absolutePath,
                        destFile.length(),
                        false,
                    )
                }
                getUriForFile(destFile) ?: Uri.fromFile(destFile)
            } catch (e: Exception) {
                runCatching { destFile.delete() }
                Log.w("FileUtil", "Failed to publish file to legacy Downloads", e)
                null
            }
        }
    }

    /**
     * Publishes [sourceFile] into system Movies/Parabox via MediaStore.Video so it appears in Gallery.
     */
    fun publishToVideoGallery(sourceFile: File, fileName: String, mimeType: String): Uri? {
        if (!sourceFile.exists()) return null
        val safeName = fileName.ifBlank { "parabox_video_${System.currentTimeMillis()}.mp4" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val resolvedMime = mimeType.ifBlank { resolveMimeType(safeName, "video/mp4") }
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val resolver = context.contentResolver
            val values = ContentValues().apply {
                put(MediaStore.Video.Media.DISPLAY_NAME, safeName)
                put(MediaStore.Video.Media.MIME_TYPE, resolvedMime)
                put(MediaStore.Video.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MOVIES}/Parabox")
                put(MediaStore.Video.Media.IS_PENDING, 1)
            }
            val uri = resolver.insert(MediaStore.Video.Media.EXTERNAL_CONTENT_URI, values) ?: return null
            try {
                resolver.openOutputStream(uri)?.use { out ->
                    sourceFile.inputStream().use { input ->
                        input.copyTo(out, DEFAULT_BUFFER_SIZE)
                    }
                    out.flush()
                } ?: throw IllegalStateException("Unable to open Video output stream")
                values.clear()
                values.put(MediaStore.Video.Media.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                uri
            } catch (e: Exception) {
                runCatching { resolver.delete(uri, null, null) }
                Log.w("FileUtil", "Failed to publish video to MediaStore", e)
                null
            }
        } else {
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_MOVIES),
                "Parabox",
            )
            if (!dir.exists() && !dir.mkdirs()) return null
            val destFile = uniqueTargetFile(dir, safeName)
            try {
                sourceFile.inputStream().use { input ->
                    destFile.outputStream().use { output ->
                        input.copyTo(output, DEFAULT_BUFFER_SIZE)
                        output.flush()
                    }
                }
                MediaScannerConnection.scanFile(context, arrayOf(destFile.absolutePath), arrayOf(resolvedMime), null)
                getUriForFile(destFile) ?: Uri.fromFile(destFile)
            } catch (e: Exception) {
                runCatching { destFile.delete() }
                null
            }
        }
    }

    /**
     * Copies a transient picker [uri] into a persistent staging file under externalFilesDir
     * so retries and background uploads don't lose URI read permission.
     */
    fun stageUriForPersistentUpload(uri: Uri, suggestedName: String): File? {
        val stagingDir = File(context.getExternalFilesDir(null) ?: context.filesDir, "upload_staging").apply {
            mkdirs()
        }
        val safeName = suggestedName.ifBlank { "file_${System.currentTimeMillis()}" }
            .replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val destFile = File(stagingDir, "${System.currentTimeMillis()}_$safeName")
        return try {
            context.contentResolver.openInputStream(uri)?.use { input ->
                destFile.outputStream().use { output ->
                    input.copyTo(output, DEFAULT_BUFFER_SIZE)
                    output.flush()
                }
            } ?: return null
            destFile.takeIf { it.exists() && it.length() > 0L }
        } catch (e: Exception) {
            runCatching { destFile.delete() }
            Log.w("FileUtil", "Failed to stage upload URI: $uri", e)
            null
        }
    }

    private fun uniqueTargetFile(dir: File, name: String): File {
        var candidate = File(dir, name)
        if (!candidate.exists()) return candidate
        val base = name.substringBeforeLast('.', name)
        val ext = name.substringAfterLast('.', "")
        var idx = 1
        while (candidate.exists()) {
            val suffix = if (ext.isNotEmpty()) "$base ($idx).$ext" else "$base ($idx)"
            candidate = File(dir, suffix)
            idx++
        }
        return candidate
    }

    companion object {
        fun formatFileSize(bytes: Long): String {
            if (bytes <= 0L) return "0 B"
            val units = arrayOf("B", "KB", "MB", "GB", "TB")
            var value = bytes.toDouble()
            var idx = 0
            while (value >= 1024.0 && idx < units.lastIndex) {
                value /= 1024.0
                idx++
            }
            return if (idx == 0) {
                "${bytes} B"
            } else {
                String.format(java.util.Locale.US, "%.1f %s", value, units[idx])
            }
        }

        fun resolveMimeType(fileName: String?, fallback: String = "application/octet-stream"): String {
            val ext = fileName?.substringAfterLast('.', "")?.lowercase().orEmpty()
            if (ext.isBlank()) return fallback
            return when (ext) {
                "mp4", "m4v" -> "video/mp4"
                "mkv" -> "video/x-matroska"
                "webm" -> "video/webm"
                "mov" -> "video/quicktime"
                "avi" -> "video/x-msvideo"
                "pdf" -> "application/pdf"
                "zip" -> "application/zip"
                "rar" -> "application/vnd.rar"
                "7z" -> "application/x-7z-compressed"
                "apk" -> "application/vnd.android.package-archive"
                "doc" -> "application/msword"
                "docx" -> "application/vnd.openxmlformats-officedocument.wordprocessingml.document"
                "xls" -> "application/vnd.ms-excel"
                "xlsx" -> "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
                "ppt" -> "application/vnd.ms-powerpoint"
                "pptx" -> "application/vnd.openxmlformats-officedocument.presentationml.presentation"
                "txt", "log", "md" -> "text/plain"
                "mp3" -> "audio/mpeg"
                "wav" -> "audio/wav"
                "m4a" -> "audio/mp4"
                "ogg", "opus" -> "audio/ogg"
                "jpg", "jpeg" -> "image/jpeg"
                "png" -> "image/png"
                "gif" -> "image/gif"
                "webp" -> "image/webp"
                else -> MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext) ?: fallback
            }
        }

        fun openFileWithSystem(context: Context, uriString: String, mimeType: String): Boolean {
            return try {
                val uri = Uri.parse(uriString)
                val intent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                    setDataAndType(uri, mimeType.ifBlank { "*/*" })
                    addFlags(
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION or
                            android.content.Intent.FLAG_ACTIVITY_NEW_TASK
                    )
                }
                context.startActivity(android.content.Intent.createChooser(intent, context.getString(R.string.core_file_open)).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                true
            } catch (e: Exception) {
                Log.w("FileUtil", "Failed to open file: $uriString", e)
                false
            }
        }

        fun shareFile(context: Context, uriString: String, mimeType: String, title: String? = null): Boolean {
            return try {
                val uri = Uri.parse(uriString)
                val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                    type = mimeType.ifBlank { "*/*" }
                    putExtra(android.content.Intent.EXTRA_STREAM, uri)
                    addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                context.startActivity(android.content.Intent.createChooser(intent, title ?: context.getString(R.string.core_file_share)).apply {
                    addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK)
                })
                true
            } catch (e: Exception) {
                Log.w("FileUtil", "Failed to share file: $uriString", e)
                false
            }
        }

        fun createTempFile(context: Context, type: String, extension: String): File{
            return File.createTempFile(type, extension, context.cacheDir)
        }

        fun getFileNameFromPath(path: String): String {
            return path.substringAfterLast('/')
        }

        fun detectImageFormat(headerBytes: ByteArray, suggestedFileName: String? = null): Pair<String, String> {
            // 1. Magic byte sniffing (most reliable, works even for extensionless cache files)
            if (headerBytes.size >= 3 &&
                headerBytes[0] == 0xFF.toByte() &&
                headerBytes[1] == 0xD8.toByte() &&
                headerBytes[2] == 0xFF.toByte()
            ) {
                return "image/jpeg" to "jpg"
            }
            if (headerBytes.size >= 8 &&
                headerBytes[0] == 0x89.toByte() &&
                headerBytes[1] == 0x50.toByte() &&
                headerBytes[2] == 0x4E.toByte() &&
                headerBytes[3] == 0x47.toByte()
            ) {
                return "image/png" to "png"
            }
            if (headerBytes.size >= 6 &&
                headerBytes[0] == 0x47.toByte() &&
                headerBytes[1] == 0x49.toByte() &&
                headerBytes[2] == 0x46.toByte() &&
                headerBytes[3] == 0x38.toByte()
            ) {
                return "image/gif" to "gif"
            }
            if (headerBytes.size >= 12 &&
                headerBytes[0] == 0x52.toByte() &&
                headerBytes[1] == 0x49.toByte() &&
                headerBytes[2] == 0x46.toByte() &&
                headerBytes[3] == 0x46.toByte() &&
                headerBytes[8] == 0x57.toByte() &&
                headerBytes[9] == 0x45.toByte() &&
                headerBytes[10] == 0x42.toByte() &&
                headerBytes[11] == 0x50.toByte()
            ) {
                return "image/webp" to "webp"
            }
            if (headerBytes.size >= 2 &&
                headerBytes[0] == 0x42.toByte() &&
                headerBytes[1] == 0x4D.toByte()
            ) {
                return "image/bmp" to "bmp"
            }

            // 2. Fallback to suggested filename extension if valid image type
            val ext = suggestedFileName
                ?.substringAfterLast('.', "")
                ?.lowercase()
                ?.takeIf { it.isNotBlank() && it.length <= 5 }
            return when (ext) {
                "jpg", "jpeg" -> "image/jpeg" to "jpg"
                "png" -> "image/png" to "png"
                "gif" -> "image/gif" to "gif"
                "webp" -> "image/webp" to "webp"
                "bmp" -> "image/bmp" to "bmp"
                "heic" -> "image/heic" to "heic"
                "heif" -> "image/heif" to "heif"
                "avif" -> "image/avif" to "avif"
                else -> "image/jpeg" to DEFAULT_IMAGE_EXTENSION
            }
        }

        private fun buildGalleryImageName(extension: String): String {
            val timestamp = System.currentTimeMillis().toDateAndTimeString()
                .replace(':', '-')
                .replace(' ', '_')
                .replace('/', '-')
            return "Parabox_${timestamp}_${System.nanoTime() % 10_000}.$extension"
        }

        const val EXTERNAL_FILES_DIR_MEME = "meme"
        const val EXTERNAL_FILES_DIR_CAMERA = "camera"
        const val DEFAULT_IMAGE_NAME = "image"
        const val DEFAULT_IMAGE_EXTENSION = "jpg"
        const val DEFAULT_AUDIO_NAME = "audio"
        const val DEFAULT_AUDIO_EXTENSION = "mp3"
    }
}

val LocalFileUtil = staticCompositionLocalOf<FileUtil> {
    error("No FileUtil provided")
}