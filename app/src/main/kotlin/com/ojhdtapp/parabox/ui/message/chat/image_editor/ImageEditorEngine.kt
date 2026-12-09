package com.ojhdtapp.parabox.ui.message.chat.image_editor

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.BitmapShader
import android.graphics.Canvas
import android.graphics.ImageDecoder
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Path
import android.graphics.Shader
import android.net.Uri
import android.os.Build
import androidx.annotation.StringRes
import androidx.core.content.FileProvider
import com.ojhdtapp.parabox.BuildConfig
import com.ojhdtapp.parabox.R
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

enum class EditorTool(@StringRes val labelRes: Int) {
    CROP(R.string.msg_editor_crop),
    ROTATE(R.string.msg_editor_rotate),
    MOSAIC(R.string.msg_editor_mosaic),
    DRAW(R.string.msg_editor_draw),
}

enum class CropAspectRatio(val label: String?, @StringRes val labelRes: Int?, val ratio: Float?) {
    FREE(null, R.string.msg_editor_crop_free, null),
    NINE_SIXTEEN("9:16", null, 9f / 16f),
    THREE_FOUR("3:4", null, 3f / 4f),
    SQUARE("1:1", null, 1f),
    FOUR_THREE("4:3", null, 4f / 3f),
    SIXTEEN_NINE("16:9", null, 16f / 9f),
}

enum class MosaicGrain(@StringRes val labelRes: Int, val blockDivisor: Int) {
    FINE(R.string.msg_editor_grain_fine, 48),
    MEDIUM(R.string.msg_editor_grain_medium, 30),
    COARSE(R.string.msg_editor_grain_coarse, 18),
}

enum class BrushThickness(@StringRes val labelRes: Int, val drawNorm: Float, val mosaicNorm: Float) {
    THIN(R.string.msg_editor_brush_thin, 0.0065f, 0.032f),
    MEDIUM(R.string.msg_editor_brush_medium, 0.0125f, 0.056f),
    THICK(R.string.msg_editor_brush_thick, 0.022f, 0.088f),
}

data class NormalizedPoint(
    val x: Float,
    val y: Float,
)

data class NormalizedRect(
    val left: Float = 0f,
    val top: Float = 0f,
    val right: Float = 1f,
    val bottom: Float = 1f,
) {
    val width: Float get() = (right - left).coerceAtLeast(0f)
    val height: Float get() = (bottom - top).coerceAtLeast(0f)
    val isFull: Boolean get() = left <= 0.001f && top <= 0.001f && right >= 0.999f && bottom >= 0.999f

    fun clamped(minSize: Float = MIN_CROP_SIZE): NormalizedRect {
        val l = left.coerceIn(0f, 1f - minSize)
        val t = top.coerceIn(0f, 1f - minSize)
        val r = right.coerceIn(l + minSize, 1f)
        val b = bottom.coerceIn(t + minSize, 1f)
        return NormalizedRect(l, t, r, b)
    }

    companion object {
        const val MIN_CROP_SIZE = 0.08f
        val FULL = NormalizedRect(0f, 0f, 1f, 1f)
    }
}

sealed interface EditorStroke {
    val points: List<NormalizedPoint>
    val widthNorm: Float

    data class Draw(
        override val points: List<NormalizedPoint>,
        val colorArgb: Int,
        override val widthNorm: Float,
    ) : EditorStroke

    data class Mosaic(
        override val points: List<NormalizedPoint>,
        override val widthNorm: Float,
        val grain: MosaicGrain,
    ) : EditorStroke
}

data class ImageEditorSnapshot(
    val rotationQuarterTurns: Int = 0,
    val cropRect: NormalizedRect = NormalizedRect.FULL,
    val strokes: List<EditorStroke> = emptyList(),
) {
    val normalizedTurns: Int get() = ((rotationQuarterTurns % 4) + 4) % 4
    val hasChanges: Boolean
        get() = normalizedTurns != 0 || !cropRect.isFull || strokes.isNotEmpty()
}

data class ImageEditorHistory(
    val current: ImageEditorSnapshot = ImageEditorSnapshot(),
    val undoStack: List<ImageEditorSnapshot> = emptyList(),
    val redoStack: List<ImageEditorSnapshot> = emptyList(),
) {
    val canUndo: Boolean get() = undoStack.isNotEmpty()
    val canRedo: Boolean get() = redoStack.isNotEmpty()

    fun commit(next: ImageEditorSnapshot): ImageEditorHistory {
        if (next == current) return this
        val nextUndo = (undoStack + current).takeLast(MAX_HISTORY_SIZE)
        return ImageEditorHistory(
            current = next,
            undoStack = nextUndo,
            redoStack = emptyList(),
        )
    }

    fun undo(): ImageEditorHistory {
        if (undoStack.isEmpty()) return this
        val previous = undoStack.last()
        return ImageEditorHistory(
            current = previous,
            undoStack = undoStack.dropLast(1),
            redoStack = (redoStack + current).takeLast(MAX_HISTORY_SIZE),
        )
    }

    fun redo(): ImageEditorHistory {
        if (redoStack.isEmpty()) return this
        val restored = redoStack.last()
        return ImageEditorHistory(
            current = restored,
            undoStack = (undoStack + current).takeLast(MAX_HISTORY_SIZE),
            redoStack = redoStack.dropLast(1),
        )
    }

    fun reset(): ImageEditorHistory {
        return commit(ImageEditorSnapshot())
    }

    companion object {
        private const val MAX_HISTORY_SIZE = 40
    }
}

object ImageEditorMath {

    /**
     * Converts a normalized point from the rotated image coordinate space (0..1, 0..1)
     * back into the unrotated source image coordinate space (0..1, 0..1).
     */
    fun rotatedToSource(point: NormalizedPoint, quarterTurns: Int): NormalizedPoint {
        val turns = ((quarterTurns % 4) + 4) % 4
        val x = point.x.coerceIn(0f, 1f)
        val y = point.y.coerceIn(0f, 1f)
        return when (turns) {
            1 -> NormalizedPoint(x = y, y = 1f - x)
            2 -> NormalizedPoint(x = 1f - x, y = 1f - y)
            3 -> NormalizedPoint(x = 1f - y, y = x)
            else -> NormalizedPoint(x = x, y = y)
        }
    }

    /**
     * Converts a normalized point from the unrotated source image coordinate space (0..1, 0..1)
     * into the rotated image coordinate space (0..1, 0..1).
     */
    fun sourceToRotated(point: NormalizedPoint, quarterTurns: Int): NormalizedPoint {
        val turns = ((quarterTurns % 4) + 4) % 4
        val x = point.x.coerceIn(0f, 1f)
        val y = point.y.coerceIn(0f, 1f)
        return when (turns) {
            1 -> NormalizedPoint(x = 1f - y, y = x)
            2 -> NormalizedPoint(x = 1f - x, y = 1f - y)
            3 -> NormalizedPoint(x = y, y = 1f - x)
            else -> NormalizedPoint(x = x, y = y)
        }
    }

    /**
     * Rotates a crop rect in rotated-image space by [deltaTurns] (positive = clockwise 90° steps)
     * so that the same visual region remains selected after rotating the canvas.
     */
    fun rotateCropRect(rect: NormalizedRect, deltaTurns: Int): NormalizedRect {
        val turns = ((deltaTurns % 4) + 4) % 4
        return when (turns) {
            1 -> NormalizedRect(
                left = 1f - rect.bottom,
                top = rect.left,
                right = 1f - rect.top,
                bottom = rect.right,
            )
            2 -> NormalizedRect(
                left = 1f - rect.right,
                top = 1f - rect.bottom,
                right = 1f - rect.left,
                bottom = 1f - rect.top,
            )
            3 -> NormalizedRect(
                left = rect.top,
                top = 1f - rect.right,
                right = rect.bottom,
                bottom = 1f - rect.left,
            )
            else -> rect
        }.clamped()
    }

    /**
     * Computes a centered [NormalizedRect] fitting [targetAspect] (width / height in pixels)
     * inside an image with pixel aspect [imageAspect] (rotatedWidth / rotatedHeight).
     */
    fun fitAspectRatioRect(
        imageAspect: Float,
        targetAspect: Float,
    ): NormalizedRect {
        if (imageAspect <= 0f || targetAspect <= 0f) return NormalizedRect.FULL
        return if (targetAspect >= imageAspect) {
            // Full width, reduced height
            val normHeight = (imageAspect / targetAspect).coerceIn(NormalizedRect.MIN_CROP_SIZE, 1f)
            val top = (1f - normHeight) / 2f
            NormalizedRect(0f, top, 1f, top + normHeight)
        } else {
            // Full height, reduced width
            val normWidth = (targetAspect / imageAspect).coerceIn(NormalizedRect.MIN_CROP_SIZE, 1f)
            val left = (1f - normWidth) / 2f
            NormalizedRect(left, 0f, left + normWidth, 1f)
        }
    }
}

object ImageEditorEngine {
    private const val MAX_EDIT_EDGE_PX = 2048
    private const val MAX_CACHED_EDITED_FILES = 30
    private const val EDITED_IMAGES_DIR = "edited_images"

    /**
     * Decodes [uri] into a mutable software ARGB_8888 [Bitmap] with EXIF orientation applied
     * and longest edge bounded by [maxEdgePx].
     */
    suspend fun decodeBitmapForEditing(
        context: Context,
        uri: Uri,
        maxEdgePx: Int = MAX_EDIT_EDGE_PX,
    ): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    decoder.isMutableRequired = true
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > maxEdgePx && longest > 0) {
                        val scale = maxEdgePx.toFloat() / longest.toFloat()
                        decoder.setTargetSize(
                            (w * scale).roundToInt().coerceAtLeast(1),
                            (h * scale).roundToInt().coerceAtLeast(1),
                        )
                    }
                }
            } else {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                val longest = max(bounds.outWidth, bounds.outHeight)
                var sampleSize = 1
                while (longest / sampleSize > maxEdgePx) {
                    sampleSize *= 2
                }
                val opts = BitmapFactory.Options().apply {
                    inSampleSize = sampleSize
                    inPreferredConfig = Bitmap.Config.ARGB_8888
                }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            }
        }.getOrNull()
    }

    /**
     * Creates a pixelated copy of [source] with the same pixel dimensions for hardware-accelerated
     * [BitmapShader] mosaic painting.
     */
    fun buildMosaicBitmap(source: Bitmap, grain: MosaicGrain): Bitmap {
        val longest = max(source.width, source.height).coerceAtLeast(1)
        val blockPx = (longest.toFloat() / grain.blockDivisor.toFloat()).roundToInt().coerceAtLeast(6)
        val smallW = (source.width / blockPx).coerceAtLeast(2)
        val smallH = (source.height / blockPx).coerceAtLeast(2)
        val downscaled = Bitmap.createScaledBitmap(source, smallW, smallH, false)
        val pixelated = Bitmap.createScaledBitmap(downscaled, source.width, source.height, false)
        if (downscaled !== pixelated) {
            downscaled.recycle()
        }
        return pixelated
    }

    /**
     * Applies strokes, rotation, and crop from [snapshot] onto [source] and returns the final [Bitmap].
     */
    fun renderFinalBitmap(
        source: Bitmap,
        snapshot: ImageEditorSnapshot,
        mosaicCache: Map<MosaicGrain, Bitmap> = emptyMap(),
    ): Bitmap {
        val working = source.copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(working)
        val minEdge = min(working.width, working.height).toFloat().coerceAtLeast(1f)

        val localMosaics = mutableMapOf<MosaicGrain, Bitmap>()
        try {
            snapshot.strokes.forEach { stroke ->
                when (stroke) {
                    is EditorStroke.Mosaic -> {
                        val mosaicBmp = mosaicCache[stroke.grain]
                            ?: localMosaics.getOrPut(stroke.grain) { buildMosaicBitmap(source, stroke.grain) }
                        drawMosaicStrokeOnCanvas(canvas, working.width.toFloat(), working.height.toFloat(), minEdge, stroke, mosaicBmp)
                    }
                    is EditorStroke.Draw -> {
                        drawFreehandStrokeOnCanvas(canvas, working.width.toFloat(), working.height.toFloat(), minEdge, stroke)
                    }
                }
            }
        } finally {
            localMosaics.values.forEach { it.recycle() }
        }

        val rotated = if (snapshot.normalizedTurns != 0) {
            val matrix = Matrix().apply { postRotate(snapshot.normalizedTurns * 90f) }
            val out = Bitmap.createBitmap(working, 0, 0, working.width, working.height, matrix, true)
            if (out !== working) working.recycle()
            out
        } else {
            working
        }

        val crop = snapshot.cropRect.clamped()
        if (crop.isFull) return rotated

        val leftPx = (crop.left * rotated.width).roundToInt().coerceIn(0, rotated.width - 1)
        val topPx = (crop.top * rotated.height).roundToInt().coerceIn(0, rotated.height - 1)
        val widthPx = (crop.width * rotated.width).roundToInt().coerceIn(1, rotated.width - leftPx)
        val heightPx = (crop.height * rotated.height).roundToInt().coerceIn(1, rotated.height - topPx)
        val cropped = Bitmap.createBitmap(rotated, leftPx, topPx, widthPx, heightPx)
        if (cropped !== rotated) rotated.recycle()
        return cropped
    }

    fun buildSmoothPath(
        points: List<NormalizedPoint>,
        width: Float,
        height: Float,
    ): Path {
        val path = Path()
        if (points.isEmpty()) return path
        val first = points.first()
        path.moveTo(first.x * width, first.y * height)
        if (points.size == 1) {
            path.lineTo(first.x * width + 0.5f, first.y * height + 0.5f)
            return path
        }
        for (i in 1 until points.size) {
            val prev = points[i - 1]
            val curr = points[i]
            val midX = (prev.x + curr.x) * 0.5f * width
            val midY = (prev.y + curr.y) * 0.5f * height
            path.quadTo(prev.x * width, prev.y * height, midX, midY)
        }
        val last = points.last()
        path.lineTo(last.x * width, last.y * height)
        return path
    }

    private fun drawFreehandStrokeOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        minEdge: Float,
        stroke: EditorStroke.Draw,
    ) {
        if (stroke.points.isEmpty()) return
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = stroke.colorArgb
            style = Paint.Style.STROKE
            strokeWidth = (stroke.widthNorm * minEdge).coerceAtLeast(2f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
        }
        canvas.drawPath(buildSmoothPath(stroke.points, width, height), paint)
    }

    private fun drawMosaicStrokeOnCanvas(
        canvas: Canvas,
        width: Float,
        height: Float,
        minEdge: Float,
        stroke: EditorStroke.Mosaic,
        mosaicBitmap: Bitmap,
    ) {
        if (stroke.points.isEmpty()) return
        val paint = Paint().apply {
            isAntiAlias = true
            isFilterBitmap = false
            style = Paint.Style.STROKE
            strokeWidth = (stroke.widthNorm * minEdge).coerceAtLeast(8f)
            strokeCap = Paint.Cap.ROUND
            strokeJoin = Paint.Join.ROUND
            shader = BitmapShader(mosaicBitmap, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
        }
        canvas.drawPath(buildSmoothPath(stroke.points, width, height), paint)
    }

    /**
     * Renders and persists the edited image to `cacheDir/edited_images/` and returns a
     * FileProvider content [Uri] usable by Coil, MyImagePreviewer, and all extensions.
     */
    suspend fun exportEditedImage(
        context: Context,
        source: Bitmap,
        snapshot: ImageEditorSnapshot,
        mosaicCache: Map<MosaicGrain, Bitmap> = emptyMap(),
    ): Uri? = withContext(Dispatchers.IO) {
        runCatching {
            val resultBitmap = renderFinalBitmap(source, snapshot, mosaicCache)
            try {
                val targetDir = File(context.cacheDir, EDITED_IMAGES_DIR)
                if (!targetDir.exists()) targetDir.mkdirs()

                val hasAlpha = resultBitmap.hasAlpha()
                val ext = if (hasAlpha) "png" else "jpg"
                val outFile = File(targetDir, "edited_${System.currentTimeMillis()}.$ext")
                FileOutputStream(outFile).use { fos ->
                    if (hasAlpha) {
                        resultBitmap.compress(Bitmap.CompressFormat.PNG, 100, fos)
                    } else {
                        resultBitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
                    }
                }

                // Prune older edited cache files
                targetDir.listFiles()
                    ?.sortedByDescending { it.lastModified() }
                    ?.drop(MAX_CACHED_EDITED_FILES)
                    ?.forEach { it.delete() }

                FileProvider.getUriForFile(
                    context,
                    "${BuildConfig.APPLICATION_ID}.provider",
                    outFile,
                )
            } finally {
                if (resultBitmap !== source) {
                    resultBitmap.recycle()
                }
            }
        }.getOrNull()
    }
}
