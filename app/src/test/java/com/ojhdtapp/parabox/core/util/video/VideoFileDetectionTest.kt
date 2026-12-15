package com.ojhdtapp.parabox.core.util.video

import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxFile
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class VideoFileDetectionTest {

    @Test
    fun recognizesSupportedVideoExtensionsCaseInsensitively() {
        assertTrue(VideoMetadataUtil.isSupportedVideoFile("clip.MP4", ""))
        assertTrue(VideoMetadataUtil.isSupportedVideoFile("movie", ".mkv"))
        assertTrue(VideoMetadataUtil.isSupportedVideoFile("demo.webm", null))
        assertTrue(VideoMetadataUtil.isSupportedVideoFile("capture.MOV", "MOV"))
        assertFalse(VideoMetadataUtil.isSupportedVideoFile("archive.zip", "zip"))
        assertFalse(VideoMetadataUtil.isSupportedVideoFile("notes.pdf", null))
        assertFalse(VideoMetadataUtil.isSupportedVideoFile("README", ""))
    }

    @Test
    fun convertsPlayableVideoFileToParaboxVideo() {
        val file = ParaboxFile(
            name = "sample.mp4",
            extension = "mp4",
            size = 1024L * 1024L,
            lastModifiedTime = 1700000000L,
            resourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://example.com/sample.mp4"),
        )
        val video = VideoMetadataUtil.toPlayableVideoOrNull(file)
        assertNotNull(video)
        assertEquals("sample.mp4", video!!.fileName)
        assertEquals(1024L * 1024L, video.fileSize)
        assertEquals("video/mp4", video.mimeType)
        assertEquals(file.resourceInfo, video.resourceInfo)
    }

    @Test
    fun returnsNullWhenFileIsNotVideoOrHasNoPlayableUri() {
        val nonVideo = ParaboxFile(
            name = "doc.pdf",
            extension = "pdf",
            size = 512L,
            lastModifiedTime = 0L,
            resourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("https://example.com/doc.pdf"),
        )
        assertNull(VideoMetadataUtil.toPlayableVideoOrNull(nonVideo))

        val emptyUriVideo = ParaboxFile(
            name = "clip.mp4",
            extension = "mp4",
            size = 512L,
            lastModifiedTime = 0L,
            resourceInfo = ParaboxResourceInfo.ParaboxEmptyInfo,
        )
        assertNull(VideoMetadataUtil.toPlayableVideoOrNull(emptyUriVideo))
    }
}
