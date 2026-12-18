package com.ojhdtapp.parabox.core.util

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.PorterDuff
import android.media.MediaMetadataRetriever
import android.os.Build
import android.util.Log
import com.airbnb.lottie.LottieCompositionFactory
import com.airbnb.lottie.LottieDrawable
import com.airbnb.lottie.RenderMode
import java.io.ByteArrayOutputStream
import java.io.File
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Converts Telegram `.tgs` (gzipped Lottie JSON) stickers into standard animated GIF89a bytes
 * with transparency and infinite looping so they can be saved cleanly to the system gallery.
 */
object TgsToGifConverter {

    private const val TAG = "TgsToGifConverter"
    private const val MAX_OUTPUT_DIMENSION = 320
    private const val TARGET_MAX_FPS = 20f
    private const val MAX_FRAME_COUNT = 90
    private const val TRANSPARENT_INDEX = 255

    fun convertTgsBytesToGif(tgsBytes: ByteArray): ByteArray? {
        val json = ExtensionMediaLoader.decompressTgsBytes(tgsBytes)
        if (json == null) {
            Log.w(TAG, "decompressTgsBytes returned null (size=${tgsBytes.size})")
            return null
        }
        val result = runCatching {
            LottieCompositionFactory.fromJsonStringSync(json, null)
        }.onFailure { err ->
            Log.w(TAG, "Failed to parse Lottie composition", err)
        }.getOrNull()
        val composition = result?.value
        if (composition == null) {
            Log.w(TAG, "LottieCompositionFactory returned null composition", result?.exception)
            return null
        }

        val bounds = composition.bounds
        val srcW = bounds.width().takeIf { it > 0 } ?: 512
        val srcH = bounds.height().takeIf { it > 0 } ?: 512
        val scale = MAX_OUTPUT_DIMENSION.toFloat() / max(srcW, srcH).toFloat()
        val outW = (srcW * scale).roundToInt().coerceIn(32, MAX_OUTPUT_DIMENSION)
        val outH = (srcH * scale).roundToInt().coerceIn(32, MAX_OUTPUT_DIMENSION)

        val durationMs = composition.duration.takeIf { it > 0f } ?: 1000f
        val fps = min(composition.frameRate.takeIf { it > 0f } ?: TARGET_MAX_FPS, TARGET_MAX_FPS)
            .coerceIn(10f, TARGET_MAX_FPS)
        val frameCount = ((durationMs / 1000f) * fps).roundToInt().coerceIn(2, MAX_FRAME_COUNT)
        val delayCentiseconds = (durationMs / frameCount / 10f).roundToInt().coerceIn(2, 100)

        val drawable = LottieDrawable().apply {
            renderMode = RenderMode.HARDWARE
            this.composition = composition
            setBounds(0, 0, outW, outH)
            enableMergePathsForKitKatAndAbove(true)
        }

        val bitmap = Bitmap.createBitmap(outW, outH, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val pixels = IntArray(outW * outH)
        val indexed = ByteArray(outW * outH)
        val output = ByteArrayOutputStream(outW * outH)

        return try {
            writeHeaderAndGlobalColorTable(output, outW, outH)
            writeNetscapeLoopExtension(output)

            val denom = (frameCount - 1).coerceAtLeast(1).toFloat()
            for (i in 0 until frameCount) {
                val progress = (i / denom).coerceIn(0f, 1f)
                canvas.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
                drawable.progress = progress
                drawable.draw(canvas)

                bitmap.getPixels(pixels, 0, outW, 0, 0, outW, outH)
                quantizePixels(pixels, indexed)

                writeGraphicControlExtension(output, delayCentiseconds)
                writeImageDescriptor(output, outW, outH)
                writeLzwImageData(output, indexed)
            }

            output.write(0x3B) // GIF Trailer
            output.toByteArray()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to encode TGS to GIF", e)
            null
        } finally {
            bitmap.recycle()
        }
    }

    /**
     * Extracts a scaled first-frame thumbnail from a local `.webm` / `.mp4` file using
     * [MediaMetadataRetriever], avoiding Coil/HWUI image-decoder failures on video stickers.
     */
    fun extractVideoThumbnail(file: File, maxDimension: Int = 200): Bitmap? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val srcW = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_WIDTH)?.toIntOrNull() ?: 0
            val srcH = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_VIDEO_HEIGHT)?.toIntOrNull() ?: 0
            val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1 && srcW > 0 && srcH > 0) {
                val scale = maxDimension.toFloat() / max(srcW, srcH).toFloat()
                val outW = (srcW * scale).roundToInt().coerceIn(32, maxDimension)
                val outH = (srcH * scale).roundToInt().coerceIn(32, maxDimension)
                retriever.getScaledFrameAtTime(
                    0L,
                    MediaMetadataRetriever.OPTION_CLOSEST_SYNC,
                    outW,
                    outH,
                )
            } else {
                retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
            }
            if (rawFrame != null && max(rawFrame.width, rawFrame.height) > maxDimension) {
                val scale = maxDimension.toFloat() / max(rawFrame.width, rawFrame.height).toFloat()
                val outW = (rawFrame.width * scale).roundToInt().coerceIn(32, maxDimension)
                val outH = (rawFrame.height * scale).roundToInt().coerceIn(32, maxDimension)
                val scaled = Bitmap.createScaledBitmap(rawFrame, outW, outH, true)
                if (scaled != rawFrame) rawFrame.recycle()
                scaled
            } else {
                rawFrame
            }
        } catch (e: Exception) {
            Log.w(TAG, "extractVideoThumbnail failed for ${file.name}", e)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    /**
     * Converts a short looping video sticker (`.webm` / `.mp4`) into a standard animated GIF89a
     * so it plays reliably in every Android gallery app.
     */
    fun convertVideoFileToGif(file: File): ByteArray? {
        val retriever = MediaMetadataRetriever()
        return try {
            retriever.setDataSource(file.absolutePath)
            val durationMs = retriever.extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                ?.toLongOrNull()
                ?.takeIf { it > 0L }
                ?: 2000L
            val firstFrame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                ?: return null
            val srcW = firstFrame.width.takeIf { it > 0 } ?: 512
            val srcH = firstFrame.height.takeIf { it > 0 } ?: 512
            firstFrame.recycle()

            val scale = MAX_OUTPUT_DIMENSION.toFloat() / max(srcW, srcH).toFloat()
            val outW = (srcW * scale).roundToInt().coerceIn(32, MAX_OUTPUT_DIMENSION)
            val outH = (srcH * scale).roundToInt().coerceIn(32, MAX_OUTPUT_DIMENSION)

            val targetFps = 15f
            val frameCount = ((durationMs / 1000f) * targetFps).roundToInt().coerceIn(2, 60)
            val delayCentiseconds = (durationMs.toFloat() / frameCount / 10f).roundToInt().coerceIn(3, 100)

            val pixels = IntArray(outW * outH)
            val indexed = ByteArray(outW * outH)
            val output = ByteArrayOutputStream(outW * outH)

            writeHeaderAndGlobalColorTable(output, outW, outH)
            writeNetscapeLoopExtension(output)

            var encodedFrames = 0
            val stepUs = (durationMs * 1000L) / frameCount.coerceAtLeast(1)
            for (i in 0 until frameCount) {
                val timeUs = i * stepUs
                val rawFrame = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
                    retriever.getScaledFrameAtTime(
                        timeUs,
                        MediaMetadataRetriever.OPTION_CLOSEST,
                        outW,
                        outH,
                    )
                } else {
                    retriever.getFrameAtTime(timeUs, MediaMetadataRetriever.OPTION_CLOSEST)
                } ?: continue

                val frameBitmap = if (rawFrame.width != outW || rawFrame.height != outH || rawFrame.config != Bitmap.Config.ARGB_8888) {
                    val scaled = Bitmap.createScaledBitmap(rawFrame, outW, outH, true)
                    val argb = if (scaled.config == Bitmap.Config.ARGB_8888) {
                        scaled
                    } else {
                        scaled.copy(Bitmap.Config.ARGB_8888, false).also {
                            if (scaled != rawFrame) scaled.recycle()
                        }
                    }
                    if (argb != rawFrame) rawFrame.recycle()
                    argb
                } else {
                    rawFrame
                }

                try {
                    frameBitmap.getPixels(pixels, 0, outW, 0, 0, outW, outH)
                    quantizePixels(pixels, indexed)
                    writeGraphicControlExtension(output, delayCentiseconds)
                    writeImageDescriptor(output, outW, outH)
                    writeLzwImageData(output, indexed)
                    encodedFrames++
                } finally {
                    frameBitmap.recycle()
                }
            }

            if (encodedFrames == 0) return null
            output.write(0x3B)
            output.toByteArray()
        } catch (e: Exception) {
            Log.w(TAG, "Failed to encode video sticker to GIF: ${file.name}", e)
            null
        } finally {
            runCatching { retriever.release() }
        }
    }

    private fun writeHeaderAndGlobalColorTable(out: ByteArrayOutputStream, width: Int, height: Int) {
        // GIF89a header
        out.write(byteArrayOf('G'.code.toByte(), 'I'.code.toByte(), 'F'.code.toByte(), '8'.code.toByte(), '9'.code.toByte(), 'a'.code.toByte()))
        // Logical Screen Descriptor
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0xF7) // Global Color Table flag (1), color res (7), sort (0), size (7 => 256 colors)
        out.write(TRANSPARENT_INDEX) // Background color index
        out.write(0x00) // Pixel aspect ratio

        // Global Color Table: 256 RGB entries (768 bytes)
        // 0..215: 6x6x6 RGB cube
        for (r in 0..5) {
            for (g in 0..5) {
                for (b in 0..5) {
                    out.write(r * 51)
                    out.write(g * 51)
                    out.write(b * 51)
                }
            }
        }
        // 216..254: 39-step grayscale ramp
        for (i in 0 until 39) {
            val v = (i * 255 + 19) / 38
            out.write(v)
            out.write(v)
            out.write(v)
        }
        // 255: transparent placeholder
        out.write(0)
        out.write(0)
        out.write(0)
    }

    private fun writeNetscapeLoopExtension(out: ByteArrayOutputStream) {
        out.write(0x21) // Extension Introducer
        out.write(0xFF) // Application Extension Label
        out.write(0x0B) // Block Size (11)
        out.write("NETSCAPE2.0".toByteArray(Charsets.US_ASCII))
        out.write(0x03) // Sub-block size
        out.write(0x01) // Loop sub-block ID
        out.write(0x00) // Loop count low byte (0 = infinite)
        out.write(0x00) // Loop count high byte
        out.write(0x00) // Block terminator
    }

    private fun writeGraphicControlExtension(out: ByteArrayOutputStream, delayCentiseconds: Int) {
        out.write(0x21) // Extension Introducer
        out.write(0xF9) // Graphic Control Label
        out.write(0x04) // Block Size
        // Disposal method = 2 (restore to background, bits 4..2 = 010) + transparent flag (bit 0 = 1) => 0x09
        out.write(0x09)
        writeShortLE(out, delayCentiseconds)
        out.write(TRANSPARENT_INDEX)
        out.write(0x00) // Block terminator
    }

    private fun writeImageDescriptor(out: ByteArrayOutputStream, width: Int, height: Int) {
        out.write(0x2C) // Image Separator
        writeShortLE(out, 0) // Left
        writeShortLE(out, 0) // Top
        writeShortLE(out, width)
        writeShortLE(out, height)
        out.write(0x00) // No local color table, not interlaced
    }

    private fun quantizePixels(pixels: IntArray, indexed: ByteArray) {
        for (i in pixels.indices) {
            val argb = pixels[i]
            val a = (argb ushr 24) and 0xFF
            if (a < 128) {
                indexed[i] = TRANSPARENT_INDEX.toByte()
                continue
            }
            val r = (argb ushr 16) and 0xFF
            val g = (argb ushr 8) and 0xFF
            val b = argb and 0xFF
            val maxC = max(r, max(g, b))
            val minC = min(r, min(g, b))
            if (maxC - minC <= 10) {
                val luma = (r * 77 + g * 150 + b * 29) ushr 8
                val grayIdx = 216 + ((luma * 38 + 127) / 255).coerceIn(0, 38)
                indexed[i] = grayIdx.toByte()
            } else {
                val ri = (r * 5 + 127) / 255
                val gi = (g * 5 + 127) / 255
                val bi = (b * 5 + 127) / 255
                indexed[i] = (ri * 36 + gi * 6 + bi).toByte()
            }
        }
    }

    /**
     * Standard GIF LZW encoder (minCodeSize = 8, max 12-bit codes with hash table).
     */
    private fun writeLzwImageData(out: ByteArrayOutputStream, indexed: ByteArray) {
        val minCodeSize = 8
        val clearCode = 1 shl minCodeSize // 256
        val eoiCode = clearCode + 1 // 257
        out.write(minCodeSize)

        val blockBuf = ByteArray(255)
        var blockLen = 0
        var bitBuf = 0
        var bitCount = 0

        fun flushBlock() {
            if (blockLen > 0) {
                out.write(blockLen)
                out.write(blockBuf, 0, blockLen)
                blockLen = 0
            }
        }

        fun emitCode(code: Int, codeSize: Int) {
            bitBuf = bitBuf or (code shl bitCount)
            bitCount += codeSize
            while (bitCount >= 8) {
                blockBuf[blockLen++] = (bitBuf and 0xFF).toByte()
                if (blockLen == 255) flushBlock()
                bitBuf = bitBuf ushr 8
                bitCount -= 8
            }
        }

        val hashSize = 5003
        val hashKeys = IntArray(hashSize) { -1 }
        val hashValues = IntArray(hashSize)

        var codeSize = minCodeSize + 1
        var nextCode = eoiCode + 1
        var maxCodeForSize = (1 shl codeSize) - 1

        fun resetTable() {
            hashKeys.fill(-1)
            codeSize = minCodeSize + 1
            nextCode = eoiCode + 1
            maxCodeForSize = (1 shl codeSize) - 1
        }

        emitCode(clearCode, codeSize)
        if (indexed.isEmpty()) {
            emitCode(eoiCode, codeSize)
            if (bitCount > 0) {
                blockBuf[blockLen++] = (bitBuf and 0xFF).toByte()
            }
            flushBlock()
            out.write(0x00)
            return
        }

        var prefix = indexed[0].toInt() and 0xFF
        for (i in 1 until indexed.size) {
            val k = indexed[i].toInt() and 0xFF
            val key = (prefix shl 8) or k
            var slot = ((k shl 4) xor prefix) % hashSize
            if (slot < 0) slot += hashSize
            val step = if (slot == 0) 1 else hashSize - slot

            var found = false
            while (hashKeys[slot] != -1) {
                if (hashKeys[slot] == key) {
                    prefix = hashValues[slot]
                    found = true
                    break
                }
                slot -= step
                if (slot < 0) slot += hashSize
            }

            if (!found) {
                emitCode(prefix, codeSize)
                if (nextCode < 4096) {
                    hashKeys[slot] = key
                    hashValues[slot] = nextCode++
                    if (nextCode - 1 > maxCodeForSize && codeSize < 12) {
                        codeSize++
                        maxCodeForSize = (1 shl codeSize) - 1
                    }
                } else {
                    emitCode(clearCode, codeSize)
                    resetTable()
                }
                prefix = k
            }
        }

        emitCode(prefix, codeSize)
        emitCode(eoiCode, codeSize)
        if (bitCount > 0) {
            blockBuf[blockLen++] = (bitBuf and 0xFF).toByte()
        }
        flushBlock()
        out.write(0x00) // Block terminator
    }

    private fun writeShortLE(out: ByteArrayOutputStream, value: Int) {
        out.write(value and 0xFF)
        out.write((value ushr 8) and 0xFF)
    }
}
