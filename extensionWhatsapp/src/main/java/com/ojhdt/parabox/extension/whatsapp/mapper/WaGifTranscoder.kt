package com.ojhdt.parabox.extension.whatsapp.mapper

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Movie
import android.media.Image
import android.media.MediaCodec
import android.media.MediaCodecInfo
import android.media.MediaFormat
import android.media.MediaMuxer
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

data class WaGifTranscodeResult(
    val mp4File: File,
    val width: Int,
    val height: Int,
    val durationSeconds: Int,
    val jpegThumbnail: ByteArray?,
)

object WaGifTranscoder {
    private const val TAG = "WaGifTranscoder"
    private const val TARGET_FPS = 15
    private const val MAX_DIMENSION = 720
    private const val MAX_DURATION_MS = 30_000
    private const val TIMEOUT_US = 10_000L

    fun isGifFile(file: File, mimeHint: String?, fileName: String?): Boolean {
        if (mimeHint?.equals("image/gif", ignoreCase = true) == true) return true
        if (fileName?.endsWith(".gif", ignoreCase = true) == true) return true
        if (!file.exists() || file.length() < 6L) return false
        return runCatching {
            val header = ByteArray(6)
            FileInputStream(file).use { input ->
                if (input.read(header) < 6) return@runCatching false
            }
            val magic = String(header, Charsets.US_ASCII)
            magic == "GIF87a" || magic == "GIF89a"
        }.getOrDefault(false)
    }

    @Suppress("DEPRECATION")
    fun transcodeGifToMp4(gifFile: File, outMp4: File): WaGifTranscodeResult? {
        val movie = Movie.decodeFile(gifFile.absolutePath) ?: return null
        val srcW = movie.width()
        val srcH = movie.height()
        if (srcW <= 0 || srcH <= 0) return null

        val (outW, outH) = computeEvenDimensions(srcW, srcH, MAX_DIMENSION)
        val rawDuration = movie.duration()
        val durationMs = (if (rawDuration <= 0) 1000 else rawDuration).coerceIn(200, MAX_DURATION_MS)
        val frameStepMs = 1000L / TARGET_FPS
        val totalFrames = max(2, ((durationMs + frameStepMs - 1) / frameStepMs).toInt())

        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val scaleX = outW.toFloat() / srcW.toFloat()
        val scaleY = outH.toFloat() / srcH.toFloat()
        val argbPixels = IntArray(outW * outH)

        var thumbnailBytes: ByteArray? = null
        var encoder: MediaCodec? = null
        var muxer: MediaMuxer? = null
        var muxerStarted = false
        var trackIndex = -1

        try {
            val format = MediaFormat.createVideoFormat(MediaFormat.MIMETYPE_VIDEO_AVC, outW, outH).apply {
                setInteger(MediaFormat.KEY_COLOR_FORMAT, MediaCodecInfo.CodecCapabilities.COLOR_FormatYUV420Flexible)
                setInteger(MediaFormat.KEY_BIT_RATE, (outW * outH * 4).coerceIn(400_000, 2_000_000))
                setInteger(MediaFormat.KEY_FRAME_RATE, TARGET_FPS)
                setInteger(MediaFormat.KEY_I_FRAME_INTERVAL, 1)
            }

            encoder = MediaCodec.createEncoderByType(MediaFormat.MIMETYPE_VIDEO_AVC)
            encoder.configure(format, null, null, MediaCodec.CONFIGURE_FLAG_ENCODE)
            encoder.start()

            if (outMp4.exists()) outMp4.delete()
            muxer = MediaMuxer(outMp4.absolutePath, MediaMuxer.OutputFormat.MUXER_OUTPUT_MPEG_4)

            val bufferInfo = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            var frameIndex = 0

            while (!outputDone) {
                if (!inputDone) {
                    val inIdx = encoder.dequeueInputBuffer(TIMEOUT_US)
                    if (inIdx >= 0) {
                        if (frameIndex >= totalFrames) {
                            encoder.queueInputBuffer(
                                inIdx,
                                0,
                                0,
                                frameIndex * (1_000_000L / TARGET_FPS),
                                MediaCodec.BUFFER_FLAG_END_OF_STREAM,
                            )
                            inputDone = true
                        } else {
                            val timeMs = min(frameIndex * frameStepMs, durationMs.toLong()).toInt()
                            canvas.drawColor(Color.WHITE)
                            canvas.save()
                            canvas.scale(scaleX, scaleY)
                            movie.setTime(timeMs)
                            movie.draw(canvas, 0f, 0f)
                            canvas.restore()

                            if (frameIndex == 0) {
                                thumbnailBytes = encodeJpegThumbnail(bitmap)
                            }

                            val image = encoder.getInputImage(inIdx)
                            if (image != null) {
                                bitmap.getPixels(argbPixels, 0, outW, 0, 0, outW, outH)
                                writeArgbToYuv420Image(argbPixels, outW, outH, image)
                                val bufferSize = encoder.getInputBuffer(inIdx)?.capacity()
                                    ?: (outW * outH * 3 / 2)
                                val ptsUs = frameIndex * (1_000_000L / TARGET_FPS)
                                encoder.queueInputBuffer(inIdx, 0, bufferSize, ptsUs, 0)
                            } else {
                                val buf = encoder.getInputBuffer(inIdx)
                                if (buf != null) {
                                    bitmap.getPixels(argbPixels, 0, outW, 0, 0, outW, outH)
                                    val nv12 = argbToNv12(argbPixels, outW, outH)
                                    buf.clear()
                                    buf.put(nv12, 0, min(nv12.size, buf.capacity()))
                                    val ptsUs = frameIndex * (1_000_000L / TARGET_FPS)
                                    encoder.queueInputBuffer(inIdx, 0, min(nv12.size, buf.capacity()), ptsUs, 0)
                                }
                            }
                            frameIndex++
                        }
                    }
                }

                val outIdx = encoder.dequeueOutputBuffer(bufferInfo, TIMEOUT_US)
                when {
                    outIdx == MediaCodec.INFO_TRY_AGAIN_LATER -> Unit
                    outIdx == MediaCodec.INFO_OUTPUT_FORMAT_CHANGED -> {
                        if (!muxerStarted) {
                            trackIndex = muxer.addTrack(encoder.outputFormat)
                            muxer.start()
                            muxerStarted = true
                        }
                    }
                    outIdx >= 0 -> {
                        val outBuf = encoder.getOutputBuffer(outIdx)
                        if (outBuf != null && bufferInfo.size > 0 &&
                            (bufferInfo.flags and MediaCodec.BUFFER_FLAG_CODEC_CONFIG) == 0 &&
                            muxerStarted
                        ) {
                            outBuf.position(bufferInfo.offset)
                            outBuf.limit(bufferInfo.offset + bufferInfo.size)
                            muxer.writeSampleData(trackIndex, outBuf, bufferInfo)
                        }
                        encoder.releaseOutputBuffer(outIdx, false)
                        if ((bufferInfo.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                            outputDone = true
                        }
                    }
                }
            }

            if (!muxerStarted || !outMp4.exists() || outMp4.length() == 0L) {
                return null
            }
            return WaGifTranscodeResult(
                mp4File = outMp4,
                width = outW,
                height = outH,
                durationSeconds = max(1, (durationMs / 1000.0).roundToInt()),
                jpegThumbnail = thumbnailBytes,
            )
        } catch (e: Exception) {
            Log.w(TAG, "GIF to MP4 transcoding failed for ${gifFile.name}", e)
            runCatching { if (outMp4.exists()) outMp4.delete() }
            return null
        } finally {
            bitmap.recycle()
            runCatching { encoder?.stop() }
            runCatching { encoder?.release() }
            if (muxerStarted) {
                runCatching { muxer?.stop() }
            }
            runCatching { muxer?.release() }
        }
    }

    internal fun computeEvenDimensions(srcW: Int, srcH: Int, maxDim: Int): Pair<Int, Int> {
        val scale = if (max(srcW, srcH) > maxDim) {
            maxDim.toDouble() / max(srcW, srcH).toDouble()
        } else {
            1.0
        }
        val w = max(16, ((srcW * scale).roundToInt() / 2) * 2)
        val h = max(16, ((srcH * scale).roundToInt() / 2) * 2)
        return w to h
    }

    private fun encodeJpegThumbnail(src: Bitmap): ByteArray? = runCatching {
        val maxThumb = 256
        val thumb = if (max(src.width, src.height) > maxThumb) {
            val scale = maxThumb.toFloat() / max(src.width, src.height).toFloat()
            Bitmap.createScaledBitmap(
                src,
                max(1, (src.width * scale).roundToInt()),
                max(1, (src.height * scale).roundToInt()),
                true,
            )
        } else {
            src
        }
        val baos = ByteArrayOutputStream()
        thumb.compress(Bitmap.CompressFormat.JPEG, 70, baos)
        if (thumb !== src) thumb.recycle()
        baos.toByteArray()
    }.getOrNull()

    private fun writeArgbToYuv420Image(argb: IntArray, width: Int, height: Int, image: Image) {
        val planes = image.planes
        val yBuf = planes[0].buffer
        val uBuf = planes[1].buffer
        val vBuf = planes[2].buffer

        val yRowStride = planes[0].rowStride
        val yPixelStride = planes[0].pixelStride
        val uRowStride = planes[1].rowStride
        val uPixelStride = planes[1].pixelStride
        val vRowStride = planes[2].rowStride
        val vPixelStride = planes[2].pixelStride

        for (j in 0 until height) {
            val rowOffset = j * width
            for (i in 0 until width) {
                val px = argb[rowOffset + i]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF

                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yBuf.put(j * yRowStride + i * yPixelStride, y.coerceIn(0, 255).toByte())

                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    val uvRow = j shr 1
                    val uvCol = i shr 1
                    uBuf.put(uvRow * uRowStride + uvCol * uPixelStride, u.coerceIn(0, 255).toByte())
                    vBuf.put(uvRow * vRowStride + uvCol * vPixelStride, v.coerceIn(0, 255).toByte())
                }
            }
        }
    }

    private fun argbToNv12(argb: IntArray, width: Int, height: Int): ByteArray {
        val frameSize = width * height
        val yuv = ByteArray(frameSize * 3 / 2)
        var yIndex = 0
        var uvIndex = frameSize
        for (j in 0 until height) {
            for (i in 0 until width) {
                val px = argb[j * width + i]
                val r = (px shr 16) and 0xFF
                val g = (px shr 8) and 0xFF
                val b = px and 0xFF
                val y = ((66 * r + 129 * g + 25 * b + 128) shr 8) + 16
                yuv[yIndex++] = y.coerceIn(0, 255).toByte()
                if ((j and 1) == 0 && (i and 1) == 0) {
                    val u = ((-38 * r - 74 * g + 112 * b + 128) shr 8) + 128
                    val v = ((112 * r - 94 * g - 18 * b + 128) shr 8) + 128
                    yuv[uvIndex++] = u.coerceIn(0, 255).toByte()
                    yuv[uvIndex++] = v.coerceIn(0, 255).toByte()
                }
            }
        }
        return yuv
    }
}
