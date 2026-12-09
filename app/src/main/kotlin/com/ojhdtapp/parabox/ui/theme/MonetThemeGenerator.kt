package com.ojhdtapp.parabox.ui.theme

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import com.google.android.material.color.utilities.Hct
import com.google.android.material.color.utilities.MaterialDynamicColors
import com.google.android.material.color.utilities.QuantizerCelebi
import com.google.android.material.color.utilities.SchemeTonalSpot
import com.google.android.material.color.utilities.Score
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.max
import kotlin.math.roundToInt

data class ChatBackgroundAnalysis(
    val seedColor: Int?,
    val topLuminance: Float,
    val bottomLuminance: Float,
)

/**
 * Generates Material You (Monet) dynamic [ColorScheme]s from a custom background image
 * using Google Material Color Utilities bundled in Material Components.
 * Compatible with Android 8+ (API 26+).
 */
@SuppressLint("RestrictedApi")
object MonetThemeGenerator {

    private const val SAMPLE_MAX_EDGE_PX = 112
    private const val MAX_QUANTIZE_COLORS = 128
    private const val BAR_REGION_FRACTION = 0.15f

    /**
     * Decodes a downsampled copy of [uri] and extracts both the Monet seed color and
     * average relative luminance of the top/bottom bar regions.
     */
    suspend fun analyzeBackground(context: Context, uri: Uri): ChatBackgroundAnalysis? = withContext(Dispatchers.Default) {
        val bitmap = decodeDownsampledBitmap(context, uri) ?: return@withContext null
        try {
            analyzeBackground(bitmap)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    /**
     * Extracts Monet seed color and top/bottom region luminance from [bitmap].
     */
    fun analyzeBackground(bitmap: Bitmap): ChatBackgroundAnalysis {
        val seed = extractSeedColor(bitmap)
        val topLum = computeVerticalBandLuminance(bitmap, startFraction = 0f, endFraction = BAR_REGION_FRACTION)
        val bottomLum = computeVerticalBandLuminance(bitmap, startFraction = 1f - BAR_REGION_FRACTION, endFraction = 1f)
        return ChatBackgroundAnalysis(
            seedColor = seed,
            topLuminance = topLum,
            bottomLuminance = bottomLum,
        )
    }

    /**
     * Computes average Rec.709 relative luminance [0f, 1f] of a horizontal band of [bitmap].
     */
    fun computeVerticalBandLuminance(
        bitmap: Bitmap,
        startFraction: Float,
        endFraction: Float,
    ): Float {
        val w = bitmap.width
        val h = bitmap.height
        if (w <= 0 || h <= 0) return 0.5f
        val startY = (h * startFraction.coerceIn(0f, 1f)).roundToInt().coerceIn(0, h - 1)
        val endY = (h * endFraction.coerceIn(0f, 1f)).roundToInt().coerceIn(startY + 1, h)
        val bandH = (endY - startY).coerceAtLeast(1)
        val pixels = IntArray(w * bandH)
        bitmap.getPixels(pixels, 0, w, 0, startY, w, bandH)
        return computePixelsLuminance(pixels)
    }

    internal fun computePixelsLuminance(pixels: IntArray): Float {
        if (pixels.isEmpty()) return 0.5f
        var sum = 0.0
        for (pixel in pixels) {
            sum += Color(pixel).luminance().toDouble()
        }
        return (sum / pixels.size).toFloat().coerceIn(0f, 1f)
    }

    /**
     * Determines whether icons and text placed over a blurred translucent bar should be light (white)
     * or dark, taking into account the local background luminance, optional dark-mode scrim, and bar tint.
     */
    fun shouldUseLightContentOnBlurBar(
        regionLuminance: Float,
        isDarkTheme: Boolean,
        barTintColor: Color,
        barTintAlpha: Float,
        darkScrimAlpha: Float = 0.25f,
    ): Boolean {
        val bgLum = if (isDarkTheme) {
            regionLuminance.coerceIn(0f, 1f) * (1f - darkScrimAlpha.coerceIn(0f, 1f))
        } else {
            regionLuminance.coerceIn(0f, 1f)
        }
        val alpha = barTintAlpha.coerceIn(0f, 1f)
        val effectiveLum = alpha * barTintColor.luminance() + (1f - alpha) * bgLum
        return effectiveLum < 0.5f
    }

    /**
     * Decodes a downsampled copy of [uri] and extracts the top-scored Monet seed color (ARGB).
     */
    suspend fun extractSeedColor(context: Context, uri: Uri): Int? = withContext(Dispatchers.Default) {
        val bitmap = decodeDownsampledBitmap(context, uri) ?: return@withContext null
        try {
            extractSeedColor(bitmap)
        } finally {
            if (!bitmap.isRecycled) {
                bitmap.recycle()
            }
        }
    }

    /**
     * Extracts the top-scored Monet seed color (ARGB) from [bitmap].
     */
    fun extractSeedColor(bitmap: Bitmap): Int? {
        val width = bitmap.width
        val height = bitmap.height
        if (width <= 0 || height <= 0) return null

        val working = if (max(width, height) > SAMPLE_MAX_EDGE_PX) {
            val scale = SAMPLE_MAX_EDGE_PX.toFloat() / max(width, height).toFloat()
            Bitmap.createScaledBitmap(
                bitmap,
                (width * scale).roundToInt().coerceAtLeast(1),
                (height * scale).roundToInt().coerceAtLeast(1),
                true,
            )
        } else {
            bitmap
        }

        return try {
            val w = working.width
            val h = working.height
            val pixels = IntArray(w * h)
            working.getPixels(pixels, 0, w, 0, 0, w, h)
            val quantized = QuantizerCelebi.quantize(pixels, MAX_QUANTIZE_COLORS)
            Score.score(quantized).firstOrNull()
        } finally {
            if (working !== bitmap && !working.isRecycled) {
                working.recycle()
            }
        }
    }

    /**
     * Builds a full Material 3 [ColorScheme] from [seedColor] (ARGB) using the standard
     * Monet TonalSpot algorithm.
     */
    fun generateColorScheme(seedColor: Int, isDark: Boolean): ColorScheme {
        val scheme = SchemeTonalSpot(Hct.fromInt(seedColor), isDark, 0.0)
        val mdc = MaterialDynamicColors()
        fun token(color: com.google.android.material.color.utilities.DynamicColor): Color =
            Color(color.getArgb(scheme))

        return if (isDark) {
            darkColorScheme(
                primary = token(mdc.primary()),
                onPrimary = token(mdc.onPrimary()),
                primaryContainer = token(mdc.primaryContainer()),
                onPrimaryContainer = token(mdc.onPrimaryContainer()),
                inversePrimary = token(mdc.inversePrimary()),
                secondary = token(mdc.secondary()),
                onSecondary = token(mdc.onSecondary()),
                secondaryContainer = token(mdc.secondaryContainer()),
                onSecondaryContainer = token(mdc.onSecondaryContainer()),
                tertiary = token(mdc.tertiary()),
                onTertiary = token(mdc.onTertiary()),
                tertiaryContainer = token(mdc.tertiaryContainer()),
                onTertiaryContainer = token(mdc.onTertiaryContainer()),
                background = token(mdc.background()),
                onBackground = token(mdc.onBackground()),
                surface = token(mdc.surface()),
                onSurface = token(mdc.onSurface()),
                surfaceVariant = token(mdc.surfaceVariant()),
                onSurfaceVariant = token(mdc.onSurfaceVariant()),
                surfaceTint = token(mdc.surfaceTint()),
                inverseSurface = token(mdc.inverseSurface()),
                inverseOnSurface = token(mdc.inverseOnSurface()),
                error = token(mdc.error()),
                onError = token(mdc.onError()),
                errorContainer = token(mdc.errorContainer()),
                onErrorContainer = token(mdc.onErrorContainer()),
                outline = token(mdc.outline()),
                outlineVariant = token(mdc.outlineVariant()),
                scrim = token(mdc.scrim()),
                surfaceBright = token(mdc.surfaceBright()),
                surfaceDim = token(mdc.surfaceDim()),
                surfaceContainer = token(mdc.surfaceContainer()),
                surfaceContainerHigh = token(mdc.surfaceContainerHigh()),
                surfaceContainerHighest = token(mdc.surfaceContainerHighest()),
                surfaceContainerLow = token(mdc.surfaceContainerLow()),
                surfaceContainerLowest = token(mdc.surfaceContainerLowest()),
            )
        } else {
            lightColorScheme(
                primary = token(mdc.primary()),
                onPrimary = token(mdc.onPrimary()),
                primaryContainer = token(mdc.primaryContainer()),
                onPrimaryContainer = token(mdc.onPrimaryContainer()),
                inversePrimary = token(mdc.inversePrimary()),
                secondary = token(mdc.secondary()),
                onSecondary = token(mdc.onSecondary()),
                secondaryContainer = token(mdc.secondaryContainer()),
                onSecondaryContainer = token(mdc.onSecondaryContainer()),
                tertiary = token(mdc.tertiary()),
                onTertiary = token(mdc.onTertiary()),
                tertiaryContainer = token(mdc.tertiaryContainer()),
                onTertiaryContainer = token(mdc.onTertiaryContainer()),
                background = token(mdc.background()),
                onBackground = token(mdc.onBackground()),
                surface = token(mdc.surface()),
                onSurface = token(mdc.onSurface()),
                surfaceVariant = token(mdc.surfaceVariant()),
                onSurfaceVariant = token(mdc.onSurfaceVariant()),
                surfaceTint = token(mdc.surfaceTint()),
                inverseSurface = token(mdc.inverseSurface()),
                inverseOnSurface = token(mdc.inverseOnSurface()),
                error = token(mdc.error()),
                onError = token(mdc.onError()),
                errorContainer = token(mdc.errorContainer()),
                onErrorContainer = token(mdc.onErrorContainer()),
                outline = token(mdc.outline()),
                outlineVariant = token(mdc.outlineVariant()),
                scrim = token(mdc.scrim()),
                surfaceBright = token(mdc.surfaceBright()),
                surfaceDim = token(mdc.surfaceDim()),
                surfaceContainer = token(mdc.surfaceContainer()),
                surfaceContainerHigh = token(mdc.surfaceContainerHigh()),
                surfaceContainerHighest = token(mdc.surfaceContainerHighest()),
                surfaceContainerLow = token(mdc.surfaceContainerLow()),
                surfaceContainerLowest = token(mdc.surfaceContainerLowest()),
            )
        }
    }

    private suspend fun decodeDownsampledBitmap(context: Context, uri: Uri): Bitmap? = withContext(Dispatchers.IO) {
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                val source = ImageDecoder.createSource(context.contentResolver, uri)
                ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
                    decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                    val w = info.size.width
                    val h = info.size.height
                    val longest = max(w, h)
                    if (longest > SAMPLE_MAX_EDGE_PX && longest > 0) {
                        val scale = SAMPLE_MAX_EDGE_PX.toFloat() / longest.toFloat()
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
                while (longest / sampleSize > SAMPLE_MAX_EDGE_PX) {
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
}
