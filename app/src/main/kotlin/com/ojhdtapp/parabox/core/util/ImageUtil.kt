package com.ojhdtapp.parabox.core.util

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.drawable.BitmapDrawable
import android.graphics.drawable.Icon
import android.media.MediaMetadataRetriever
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import android.util.Log
import androidx.appcompat.content.res.AppCompatResources
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.core.graphics.drawable.toBitmap
import coil.ImageLoader
import coil.imageLoader
import coil.request.ErrorResult
import coil.request.ImageRequest
import coil.request.SuccessResult
import com.ojhdtapp.parabox.BuildConfig
import com.ojhdtapp.parabox.R
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap

object ImageUtil {
    private val imageBitmap2UriMap = ConcurrentHashMap<String, Uri>()

    fun createNamedAvatarBm(
        width: Int = 150, height: Int = 150,
        backgroundColor: Int,
        textColor: Int,
        name: String?
    ): Bitmap {
        val shortName = name?.takeIf { it.isNotEmpty() }?.substring(0, 1)
        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val rect = Rect(0, 0, width, height)
        val canvas = Canvas(bitmap)

        val backgroundPaint = Paint()
        backgroundPaint.color = backgroundColor
        canvas.drawRect(rect, backgroundPaint)

        val textPaint = Paint()
        textPaint.color = textColor
        textPaint.textSize = 72f
        textPaint.textScaleX = 1f
        textPaint.textAlign = Paint.Align.CENTER
        if (shortName != null) {
            val baselineY = rect.centerY() - (textPaint.descent() + textPaint.ascent()) / 2
            canvas.drawText(shortName, rect.centerX().toFloat(), baselineY, textPaint)
        }
        return bitmap
    }

    fun ByteArray.toAvatarBitmap(): ImageBitmap {
        return BitmapFactory.decodeByteArray(this, 0, this.size).asImageBitmap()
    }

    fun Bitmap.getCircledBitmap(): Bitmap {
        val output = Bitmap.createBitmap(this.width, this.height, Bitmap.Config.ARGB_8888)
//        val output = copy(Bitmap.Config.ARGB_8888, true)
        val canvas = Canvas(output)
        val paint = Paint()
        val rect = Rect(0, 0, this.width, this.height)
        paint.isAntiAlias = true
        canvas.drawARGB(0, 0, 0, 0)
        canvas.drawCircle(this.width / 2f, this.height / 2f, this.width / 2f, paint)
        paint.xfermode = PorterDuffXfermode(PorterDuff.Mode.SRC_IN)
        canvas.drawBitmap(this, rect, rect, paint)
        return output
    }
    fun checkBitmapLight(bitmap: Bitmap, skipStep: Int = 2): Boolean {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)
        var lightPixelCount = 0
        var darkPixelCount = 0
        for (i in pixels.indices step skipStep) {
            val pixel = pixels[i]
            val red = pixel shr 16 and 0xFF
            val green = pixel shr 8 and 0xFF
            val blue = pixel and 0xFF
            val luminance = 0.299 * red + 0.587 * green + 0.114 * blue
            if (luminance > 192) {
                lightPixelCount++
            } else {
                darkPixelCount++
            }
        }
        val lightRatio = lightPixelCount.toFloat() / pixels.size
        val darkRatio = darkPixelCount.toFloat() / pixels.size
        val isLight = lightRatio > darkRatio
        return isLight
    }

    suspend fun getBitmapWithCoil(context: Context, model: Any?, maxSizePx: Int = 1024): Bitmap? {
        if (model == null || (model is String && model.isBlank())) return null
        return try {
            val loader = context.imageLoader
            val request = ImageRequest.Builder(context)
                .data(model)
                .size(maxSizePx)
                .allowHardware(false)
                .build()
            val result = loader.execute(request)
            if (result is SuccessResult) {
                (result.drawable as? BitmapDrawable)?.bitmap
                    ?: runCatching { result.drawable.toBitmap() }.getOrNull()
            } else {
                null
            }
        } catch (e: Exception) {
            e.printStackTrace()
            null
        }
    }

    fun getCachedImageUri(context: Context, cacheKey: String): Uri? {
        return imageBitmap2UriMap[cacheKey]?.also { cached ->
            grantNotificationUriReadPermissions(context, cached)
        }
    }

    suspend fun getVideoFrameBitmap(context: Context, model: Any?): Bitmap? {
        return try {
            val handle = ExtensionMediaLoader.openCachedMedia(context, model) ?: return null
            handle.use {
                val retriever = MediaMetadataRetriever()
                try {
                    retriever.setDataSource(it.file.absolutePath)
                    retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST_SYNC)
                } finally {
                    runCatching { retriever.release() }
                }
            }
        } catch (e: Exception) {
            Log.w("parabox", "getVideoFrameBitmap failed: $model", e)
            null
        }
    }

    fun getImageUriFromBitmapWithCache(context: Context, bm: Bitmap, cacheKey: String? = null): Uri? {
        if (cacheKey != null) {
            imageBitmap2UriMap[cacheKey]?.let { cached ->
                grantNotificationUriReadPermissions(context, cached)
                return cached
            }
        }
        val targetDir = File(context.externalCacheDir ?: context.cacheDir, "bm")
        if (!targetDir.exists()) targetDir.mkdirs()
        targetDir.listFiles()?.sortedByDescending { it.lastModified() }
            ?.forEachIndexed { index, file ->
                if (index > 20) {
                    file.delete()
                }
            }
        return getImageUriFromBitmap(context, bm)?.also {
            if (cacheKey != null) {
                imageBitmap2UriMap[cacheKey] = it
            }
        }
    }

    fun getImageUriFromBitmap(context: Context, bm: Bitmap): Uri? {
        return try {
            val targetDir = File(context.externalCacheDir ?: context.cacheDir, "bm")
            if (!targetDir.exists()) targetDir.mkdirs()
            val tempFile = File(targetDir, buildFileName(FileUtil.DEFAULT_IMAGE_NAME, "png"))
            FileOutputStream(tempFile).use { out ->
                bm.compress(Bitmap.CompressFormat.PNG, 95, out)
            }
            val uri = FileProvider.getUriForFile(
                context,
                BuildConfig.APPLICATION_ID + ".provider",
                tempFile,
            )
            grantNotificationUriReadPermissions(context, uri)
            uri
        } catch (e: Exception) {
            Log.e("parabox", "getImageUriFromBitmap failed", e)
            null
        }
    }

    /**
     * Renders a Material Design 3 Expressive image load failure bitmap suitable for
     * Android system notifications and non-Compose surfaces.
     */
    fun createImageErrorBitmap(
        context: Context,
        width: Int = 512,
        height: Int = 340,
    ): Bitmap {
        val isNight = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val surfaceColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.getColor(
                context,
                if (isNight) android.R.color.system_neutral1_800 else android.R.color.system_neutral1_100,
            )
        } else {
            if (isNight) 0xFF24272E.toInt() else 0xFFECEEF4.toInt()
        }
        val badgeColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.getColor(
                context,
                if (isNight) android.R.color.system_accent2_700 else android.R.color.system_accent2_100,
            )
        } else {
            if (isNight) 0xFF363B47.toInt() else 0xFFDCE2F0.toInt()
        }
        val iconColor = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            ContextCompat.getColor(
                context,
                if (isNight) android.R.color.system_accent2_100 else android.R.color.system_accent2_800,
            )
        } else {
            if (isNight) 0xFFC4C7D0.toInt() else 0xFF44474F.toInt()
        }

        val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = surfaceColor
        canvas.drawRect(0f, 0f, width.toFloat(), height.toFloat(), paint)

        val badgeSize = (minOf(width, height) * 0.44f)
        val badgeRadius = badgeSize * 0.34f
        val left = (width - badgeSize) / 2f
        val top = (height - badgeSize) / 2f
        paint.color = badgeColor
        canvas.drawRoundRect(
            RectF(left, top, left + badgeSize, top + badgeSize),
            badgeRadius,
            badgeRadius,
            paint,
        )

        AppCompatResources.getDrawable(context, R.drawable.ic_broken_image_expressive)?.mutate()?.let { drawable ->
            drawable.setTint(iconColor)
            val iconSize = (badgeSize * 0.52f).toInt()
            val iconLeft = (width - iconSize) / 2
            val iconTop = (height - iconSize) / 2
            drawable.setBounds(iconLeft, iconTop, iconLeft + iconSize, iconTop + iconSize)
            drawable.draw(canvas)
        }
        return bitmap
    }

    private fun grantNotificationUriReadPermissions(context: Context, uri: Uri) {
        val packages = listOf(
            context.packageName,
            "com.android.systemui",
        )
        packages.forEach { pkg ->
            runCatching {
                context.grantUriPermission(pkg, uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
        }
    }
}