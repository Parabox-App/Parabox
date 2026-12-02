package com.ojhdtapp.parabox.core.util

import org.junit.Assert.assertEquals
import org.junit.Test

class FileUtilImageSaveTest {

    @Test
    fun detectsImageFormatsFromMagicBytes() {
        val jpeg = byteArrayOf(0xFF.toByte(), 0xD8.toByte(), 0xFF.toByte(), 0xE0.toByte())
        val png = byteArrayOf(0x89.toByte(), 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A)
        val gif = "GIF89a".toByteArray()
        val webp = "RIFF\u0000\u0000\u0000\u0000WEBP".toByteArray()
        val bmp = byteArrayOf(0x42, 0x4D, 0x00, 0x00)

        assertEquals("image/jpeg" to "jpg", FileUtil.detectImageFormat(jpeg, "cache_hash"))
        assertEquals("image/png" to "png", FileUtil.detectImageFormat(png, "photo.jpg"))
        assertEquals("image/gif" to "gif", FileUtil.detectImageFormat(gif, null))
        assertEquals("image/webp" to "webp", FileUtil.detectImageFormat(webp, null))
        assertEquals("image/bmp" to "bmp", FileUtil.detectImageFormat(bmp, null))
    }

    @Test
    fun fallsBackToSuggestedExtensionOrDefaultJpeg() {
        val unknown = byteArrayOf(0x00, 0x01, 0x02, 0x03)
        assertEquals("image/heic" to "heic", FileUtil.detectImageFormat(unknown, "IMG_001.HEIC"))
        assertEquals("image/png" to "png", FileUtil.detectImageFormat(unknown, "sticker.png"))
        assertEquals("image/jpeg" to "jpg", FileUtil.detectImageFormat(unknown, "no_ext_cache"))
        assertEquals("image/jpeg" to "jpg", FileUtil.detectImageFormat(unknown, null))
    }
}
