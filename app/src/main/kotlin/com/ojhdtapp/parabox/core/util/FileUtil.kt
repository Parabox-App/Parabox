package com.ojhdtapp.parabox.core.util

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

        val (mimeType, extension) = detectImageFormat(header.copyOf(readCount), suggestedFileName)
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

    companion object {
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