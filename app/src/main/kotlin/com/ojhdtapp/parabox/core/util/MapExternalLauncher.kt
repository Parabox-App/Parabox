package com.ojhdtapp.parabox.core.util

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.widget.Toast
import com.ojhdtapp.parabox.R
import java.net.URLEncoder
import java.util.Locale

object MapExternalLauncher {
    private val PLACEHOLDER_KEYS = setOf("DEFAULT_API_KEY", "YOUR_API_KEY")

    fun readMapsApiKey(context: Context): String? {
        return readMetaDataKey(context, "com.google.android.geo.API_KEY")
    }

    fun readMapsStaticApiKey(context: Context): String? {
        return readMetaDataKey(context, "com.google.android.geo.STATIC_API_KEY")
            ?: readMapsApiKey(context)
    }

    private fun readMetaDataKey(context: Context, metaDataName: String): String? {
        return runCatching {
            val appInfo = context.packageManager.getApplicationInfo(
                context.packageName,
                PackageManager.GET_META_DATA,
            )
            val key = appInfo.metaData?.getString(metaDataName)?.trim().orEmpty()
            key.takeIf { it.isNotBlank() && it !in PLACEHOLDER_KEYS }
        }.getOrNull()
    }

    fun buildStaticMapUrl(
        latitude: Double,
        longitude: Double,
        apiKey: String?,
        widthPx: Int = 600,
        heightPx: Int = 300,
        zoom: Int = 15,
    ): String? {
        val cleanKey = apiKey?.trim().orEmpty()
        if (cleanKey.isBlank() || cleanKey in PLACEHOLDER_KEYS) return null
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lngStr = String.format(Locale.US, "%.6f", longitude)
        val markerParam = URLEncoder.encode("color:red|$latStr,$lngStr", Charsets.UTF_8.name())
        val keyParam = URLEncoder.encode(cleanKey, Charsets.UTF_8.name())
        return "https://maps.googleapis.com/maps/api/staticmap" +
            "?center=$latStr,$lngStr" +
            "&zoom=$zoom" +
            "&size=${widthPx}x${heightPx}" +
            "&scale=2" +
            "&maptype=roadmap" +
            "&markers=$markerParam" +
            "&key=$keyParam"
    }

    fun buildGeoUriString(
        latitude: Double,
        longitude: Double,
        label: String? = null,
    ): String {
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lngStr = String.format(Locale.US, "%.6f", longitude)
        val cleanLabel = label?.trim().orEmpty()
        return if (cleanLabel.isNotEmpty()) {
            val encodedLabel = URLEncoder.encode(cleanLabel, Charsets.UTF_8.name())
            "geo:$latStr,$lngStr?q=$latStr,$lngStr($encodedLabel)"
        } else {
            "geo:$latStr,$lngStr?q=$latStr,$lngStr"
        }
    }

    fun buildWebMapUrl(latitude: Double, longitude: Double): String {
        val latStr = String.format(Locale.US, "%.6f", latitude)
        val lngStr = String.format(Locale.US, "%.6f", longitude)
        return "https://www.google.com/maps/search/?api=1&query=$latStr,$lngStr"
    }

    fun openInExternalMaps(
        context: Context,
        latitude: Double,
        longitude: Double,
        label: String? = null,
    ) {
        val geoUri = Uri.parse(buildGeoUriString(latitude, longitude, label))
        val mapIntent = Intent(Intent.ACTION_VIEW, geoUri).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val chooser = Intent.createChooser(mapIntent, context.getString(R.string.core_map_choose_app)).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        val launched = if (mapIntent.resolveActivity(context.packageManager) != null) {
            runCatching { context.startActivity(chooser) }.isSuccess
        } else {
            false
        }
        if (!launched) {
            val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildWebMapUrl(latitude, longitude))).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            runCatching { context.startActivity(webIntent) }.onFailure {
                Toast.makeText(context, context.getString(R.string.core_map_no_app_found), Toast.LENGTH_SHORT).show()
            }
        }
    }
}
