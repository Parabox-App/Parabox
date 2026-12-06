package com.ojhdtapp.parabox.domain.service.transfer

import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.ui.file.WorkFileCategory
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class TransferFrameworkTest {

    @Test
    fun `formatFileSize formats bytes KB MB GB`() {
        assertEquals("0 B", FileUtil.formatFileSize(0L))
        assertEquals("512 B", FileUtil.formatFileSize(512L))
        assertEquals("1.0 KB", FileUtil.formatFileSize(1024L))
        assertEquals("2.5 MB", FileUtil.formatFileSize((2.5 * 1024 * 1024).toLong()))
        assertEquals("1.0 GB", FileUtil.formatFileSize(1024L * 1024L * 1024L))
    }

    @Test
    fun `resolveMimeType resolves common file and video extensions`() {
        assertEquals("video/mp4", FileUtil.resolveMimeType("demo.mp4"))
        assertEquals("application/pdf", FileUtil.resolveMimeType("report.PDF"))
        assertEquals("application/zip", FileUtil.resolveMimeType("archive.zip"))
        assertEquals("application/octet-stream", FileUtil.resolveMimeType("noext"))
    }

    @Test
    fun `WorkFileCategory classifies video and file extensions`() {
        assertEquals(WorkFileCategory.VIDEO, WorkFileCategory.classify(isVideo = true, extension = ""))
        assertEquals(WorkFileCategory.DOCUMENT, WorkFileCategory.classify(isVideo = false, extension = "pdf"))
        assertEquals(WorkFileCategory.ARCHIVE, WorkFileCategory.classify(isVideo = false, extension = "zip"))
        assertEquals(WorkFileCategory.AUDIO, WorkFileCategory.classify(isVideo = false, extension = "mp3"))
        assertEquals(WorkFileCategory.OTHER, WorkFileCategory.classify(isVideo = false, extension = "bin"))
    }

    @Test
    fun `TransferManager routes direct http URLs vs parabox-ext URLs`() {
        val httpRes = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://example.com/a.pdf")
        val extRes = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("parabox-ext://conn-1/remote/doc_9")

        assertEquals("https://example.com/a.pdf", TransferManager.extractDirectHttpUrl(httpRes))
        assertNull(TransferManager.extractDirectHttpUrl(extRes))
    }

    @Test
    fun `buildResourceKey differentiates local download vs Google Drive upload`() {
        val res = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("parabox-ext://conn-2/remote/file_1")
        val localKey = TransferManager.buildResourceKey(res, TransferDestination.LOCAL, "doc.pdf")
        val driveKey = TransferManager.buildResourceKey(res, TransferDestination.GOOGLE_DRIVE, "doc.pdf")

        assertNotEquals(localKey, driveKey)
    }
}
