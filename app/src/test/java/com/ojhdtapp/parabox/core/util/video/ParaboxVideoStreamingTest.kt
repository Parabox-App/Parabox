package com.ojhdtapp.parabox.core.util.video

import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSpec
import com.google.protobuf.ByteString
import com.ojhdtapp.parabox.protocol.v2.MessageElementProto
import com.ojhdtapp.parabox.protocol.v2.ResourceChunk
import com.ojhdtapp.parabox.protocol.v2.VideoElementProto
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import com.ojhdtapp.paraboxdevelopmentkit.protocol.ParaboxProtoMapper.toDomain
import com.ojhdtapp.paraboxdevelopmentkit.protocol.ParaboxProtoMapper.toProto
import kotlinx.coroutines.flow.flow
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ParaboxVideoStreamingTest {

    @Test
    fun `ParaboxVideo proto round-trip preserves metadata and thumbnail`() {
        val video = ParaboxVideo(
            length = 12_500L,
            fileName = "clip.mp4",
            fileSize = 2_048_000L,
            resourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("parabox-ext://conn-1/remote/vid123"),
            width = 1920,
            height = 1080,
            thumbnailResourceInfo = ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo("parabox-ext://conn-1/remote/thumb123"),
            mimeType = "video/mp4",
        )

        val proto = video.toProto()
        val decoded = proto.toDomain() as ParaboxVideo

        assertEquals(12_500L, decoded.length)
        assertEquals("clip.mp4", decoded.fileName)
        assertEquals(2_048_000L, decoded.fileSize)
        assertEquals(1920, decoded.width)
        assertEquals(1080, decoded.height)
        assertEquals("video/mp4", decoded.mimeType)
        assertEquals(
            "parabox-ext://conn-1/remote/vid123",
            (decoded.resourceInfo as ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo).url,
        )
        assertEquals(
            "parabox-ext://conn-1/remote/thumb123",
            (decoded.thumbnailResourceInfo as ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo).url,
        )
    }

    @Test
    fun `legacy VideoElementProto without width height thumbnail decodes with defaults`() {
        val legacyProto = MessageElementProto.newBuilder()
            .setVideo(
                VideoElementProto.newBuilder()
                    .setLength(5_000L)
                    .setHasFileName(true)
                    .setFileName("legacy.mp4")
                    .setFileSize(1024L)
                    .build()
            )
            .build()

        val decoded = legacyProto.toDomain() as ParaboxVideo

        assertEquals(5_000L, decoded.length)
        assertEquals("legacy.mp4", decoded.fileName)
        assertEquals(1024L, decoded.fileSize)
        assertEquals(0, decoded.width)
        assertEquals(0, decoded.height)
        assertNull(decoded.thumbnailResourceInfo)
        assertNull(decoded.mimeType)
    }

    @Test
    fun `formatDuration formats milliseconds accurately`() {
        assertEquals("00:00", VideoMetadataUtil.formatDuration(0L))
        assertEquals("00:05", VideoMetadataUtil.formatDuration(5_000L))
        assertEquals("01:23", VideoMetadataUtil.formatDuration(83_000L))
        assertEquals("1:02:05", VideoMetadataUtil.formatDuration(3_725_000L))
    }

    @UnstableApi
    @Test
    fun `ParaboxExtensionDataSource streams chunks with offset and length`() {
        val payload = ByteArray(100) { it.toByte() }
        var capturedOffset = -1L
        var capturedLength = -1L
        var capturedResourceId = ""

        val dataSource = ParaboxExtensionDataSource { parsed, offset, length ->
            capturedResourceId = parsed.resourceId
            capturedOffset = offset
            capturedLength = length
            flow {
                val start = offset.toInt()
                val end = if (length > 0L) minOf(payload.size, start + length.toInt()) else payload.size
                val slice1End = minOf(end, start + 10)
                if (slice1End > start) {
                    emit(
                        ResourceChunk.newBuilder()
                            .setData(ByteString.copyFrom(payload, start, slice1End - start))
                            .setTotalSize(payload.size.toLong())
                            .setMimeType("video/mp4")
                            .setEof(slice1End >= end)
                            .build()
                    )
                }
                if (end > slice1End) {
                    emit(
                        ResourceChunk.newBuilder()
                            .setData(ByteString.copyFrom(payload, slice1End, end - slice1End))
                            .setTotalSize(payload.size.toLong())
                            .setMimeType("video/mp4")
                            .setEof(true)
                            .build()
                    )
                }
            }
        }

        val openedLen = dataSource.openInternal(
            uriString = "parabox-ext://conn-7/remote/video_abc",
            requestedOffset = 20L,
            requestedLength = 25L,
        )
        assertEquals("remote/video_abc", capturedResourceId)
        assertEquals(20L, capturedOffset)
        assertEquals(25L, capturedLength)
        assertEquals(25L, openedLen)

        val out = ByteArray(30)
        var totalRead = 0
        while (true) {
            val n = dataSource.read(out, totalRead, out.size - totalRead)
            if (n == C.RESULT_END_OF_INPUT) break
            assertTrue(n > 0)
            totalRead += n
        }
        dataSource.close()

        assertEquals(25, totalRead)
        assertArrayEquals(payload.copyOfRange(20, 45), out.copyOfRange(0, 25))
    }
}
