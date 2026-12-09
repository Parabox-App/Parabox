package com.ojhdtapp.parabox.core.util

import android.content.Context
import com.ojhdtapp.parabox.R
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAnnotatedText
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxMessageElement
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText

object MessageClipboardHelper {

    @Volatile
    internal var appContext: Context? = null

    fun extractCopyableText(contents: List<ParaboxMessageElement>, context: Context? = appContext): String {
        val sb = StringBuilder()
        contents.forEach { element ->
            when (element) {
                is ParaboxPlainText -> sb.append(element.text)
                is ParaboxAnnotatedText -> sb.append(element.contentToString())
                is ParaboxAt -> sb.append("@${element.target.basicInfo.name ?: element.target.uid}")
                is ParaboxAtAll -> sb.append(context?.getString(R.string.core_at_all) ?: "@全体成员")
                else -> Unit
            }
        }
        return sb.toString().trim()
    }

    /**
     * Detects image file extension from magic bytes, falling back to [fallbackFileName]
     * extension or `"png"`, so FileProvider resolves an accurate image MIME type.
     */
    fun detectImageExtension(headerBytes: ByteArray, fallbackFileName: String? = null): String {
        if (headerBytes.size >= 8 &&
            headerBytes[0] == 0x89.toByte() &&
            headerBytes[1] == 0x50.toByte() &&
            headerBytes[2] == 0x4E.toByte() &&
            headerBytes[3] == 0x47.toByte()
        ) {
            return "png"
        }
        if (headerBytes.size >= 3 &&
            headerBytes[0] == 0xFF.toByte() &&
            headerBytes[1] == 0xD8.toByte() &&
            headerBytes[2] == 0xFF.toByte()
        ) {
            return "jpg"
        }
        if (headerBytes.size >= 6 &&
            headerBytes[0] == 0x47.toByte() &&
            headerBytes[1] == 0x49.toByte() &&
            headerBytes[2] == 0x46.toByte() &&
            headerBytes[3] == 0x38.toByte()
        ) {
            return "gif"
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
            return "webp"
        }
        val fromName = fallbackFileName
            ?.substringAfterLast('.', "")
            ?.lowercase()
            ?.takeIf { it in SUPPORTED_IMAGE_EXTENSIONS }
        return fromName ?: "png"
    }

    private val SUPPORTED_IMAGE_EXTENSIONS = setOf("png", "jpg", "jpeg", "gif", "webp", "bmp", "heic")
}
