package com.ojhdtapp.parabox.core.util

import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxBasicInfo
import com.ojhdtapp.paraboxdevelopmentkit.model.contact.ParaboxContact
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAt
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxAtAll
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxImage
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxPlainText
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Test

class MessageClipboardHelperTest {

    @Test
    fun extractCopyableTextCombinesTextAndMentionsAndIgnoresImages() {
        val contact = ParaboxContact(
            basicInfo = ParaboxBasicInfo(name = "Alice", avatar = ParaboxResourceInfo.ParaboxEmptyInfo),
            uid = "u1",
        )
        val img = ParaboxImage(resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo)
        val elements = listOf(
            ParaboxAt(contact),
            ParaboxPlainText(" 你好 "),
            img,
            ParaboxPlainText("世界"),
        )
        assertEquals("@Alice 你好 世界", MessageClipboardHelper.extractCopyableText(elements))

        val atAllElements = listOf(ParaboxAtAll, ParaboxPlainText(" 请查看"))
        assertEquals("@全体成员 请查看", MessageClipboardHelper.extractCopyableText(atAllElements))

        assertEquals("", MessageClipboardHelper.extractCopyableText(listOf(img)))
    }

    @Test
    fun detectImageExtensionFromMagicBytesAndFallbackName() {
        val pngHeader = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        assertEquals("png", MessageClipboardHelper.detectImageExtension(pngHeader))

        val jpgHeader = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        assertEquals("jpg", MessageClipboardHelper.detectImageExtension(jpgHeader))

        val gifHeader = "GIF89a".toByteArray()
        assertEquals("gif", MessageClipboardHelper.detectImageExtension(gifHeader))

        val webpHeader = "RIFF1234WEBP".toByteArray()
        assertEquals("webp", MessageClipboardHelper.detectImageExtension(webpHeader))

        val unknown = byteArrayOf(0x01, 0x02, 0x03)
        assertEquals("jpeg", MessageClipboardHelper.detectImageExtension(unknown, "photo.JPEG"))
        assertEquals("png", MessageClipboardHelper.detectImageExtension(unknown, "noext"))
    }
}
