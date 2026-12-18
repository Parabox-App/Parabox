package com.ojhdtapp.parabox.ui.theme

import android.content.Context
import android.content.res.Configuration
import android.graphics.Typeface
import android.graphics.fonts.FontFamily as PlatformFontFamily
import android.graphics.fonts.FontStyle as PlatformFontStyle
import android.os.Build
import androidx.annotation.StringRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.material3.Typography
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.ojhdtapp.parabox.R
import java.util.concurrent.ConcurrentHashMap

// Set of Material typography styles to start with
val Roboto = FontFamily.Default

@OptIn(ExperimentalTextApi::class)
val GoogleSansFontFamily = FontFamily(
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Normal,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Normal.weight),
        ),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Medium,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Medium.weight),
        ),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.SemiBold,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.SemiBold.weight),
        ),
    ),
    Font(
        resId = R.font.google_sans,
        weight = FontWeight.Bold,
        style = FontStyle.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(FontWeight.Bold.weight),
        ),
    ),
    Font(
        resId = R.font.google_sans_italic,
        weight = FontWeight.Normal,
        style = FontStyle.Italic,
    ),
)

val MtrSungFontFamily: FontFamily? by lazy {
    FlavorFonts.mtrSungFontResId?.let { resId ->
        FontFamily(Font(resId = resId, weight = FontWeight.Normal, style = FontStyle.Normal))
    }
}

enum class AppFont(
    val key: String,
    @StringRes val nameResId: Int,
) {
    GOOGLE_SANS(
        key = "google_sans",
        nameResId = R.string.setting_font_google_sans,
    ),
    SYSTEM_DEFAULT(
        key = "system_default",
        nameResId = R.string.setting_font_system_default,
    );

    val fontFamily: FontFamily
        get() = when (this) {
            GOOGLE_SANS -> GoogleSansFontFamily
            SYSTEM_DEFAULT -> FontFamily.Default
        }

    companion object {
        fun fromKey(key: String?): AppFont =
            entries.firstOrNull { it.key == key } ?: GOOGLE_SANS
    }
}

enum class ChineseFont(
    val key: String,
    @StringRes val nameResId: Int,
) {
    SYSTEM_DEFAULT(
        key = "system_default",
        nameResId = R.string.setting_chinese_font_system_default,
    ),
    MTR_SUNG(
        key = "mtr_sung",
        nameResId = R.string.setting_chinese_font_mtr_sung,
    );

    val previewFontFamily: FontFamily
        get() = when (this) {
            SYSTEM_DEFAULT -> FontFamily.Default
            MTR_SUNG -> MtrSungFontFamily ?: FontFamily.Default
        }

    companion object {
        fun fromKey(key: String?): ChineseFont =
            entries.firstOrNull { it.key == key } ?: SYSTEM_DEFAULT
    }
}

fun Configuration.isTraditionalChineseHk(): Boolean {
    val appTag = AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()
    val tag = appTag ?: locales[0]?.toLanguageTag().orEmpty()
    return tag.equals("zh-HK", ignoreCase = true) ||
        tag.startsWith("zh-Hant-HK", ignoreCase = true) ||
        tag.startsWith("zh-Hant", ignoreCase = true)
}

private val combinedFontFamilyCache = ConcurrentHashMap<Pair<AppFont, ChineseFont>, FontFamily>()

fun resolveEffectiveFontFamily(
    context: Context,
    appFont: AppFont,
    chineseFont: ChineseFont,
    isHkChineseLocale: Boolean,
): FontFamily {
    val mtrSungResId = FlavorFonts.mtrSungFontResId
    if (!FlavorFonts.isMtrSungSupported ||
        mtrSungResId == null ||
        !isHkChineseLocale ||
        chineseFont != ChineseFont.MTR_SUNG
    ) {
        return appFont.fontFamily
    }
    return combinedFontFamilyCache.getOrPut(appFont to chineseFont) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            runCatching {
                val res = context.applicationContext.resources
                val mtrFamily = PlatformFontFamily.Builder(
                    android.graphics.fonts.Font.Builder(res, mtrSungResId)
                        .setWeight(PlatformFontStyle.FONT_WEIGHT_NORMAL)
                        .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                        .build()
                ).build()
                val typeface = when (appFont) {
                    AppFont.GOOGLE_SANS -> {
                        val googleSansFamily = PlatformFontFamily.Builder(
                            android.graphics.fonts.Font.Builder(res, R.font.google_sans)
                                .setWeight(PlatformFontStyle.FONT_WEIGHT_NORMAL)
                                .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                                .setFontVariationSettings("'wght' 400")
                                .build()
                        )
                            .addFont(
                                android.graphics.fonts.Font.Builder(res, R.font.google_sans)
                                    .setWeight(PlatformFontStyle.FONT_WEIGHT_MEDIUM)
                                    .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                                    .setFontVariationSettings("'wght' 500")
                                    .build()
                            )
                            .addFont(
                                android.graphics.fonts.Font.Builder(res, R.font.google_sans)
                                    .setWeight(PlatformFontStyle.FONT_WEIGHT_SEMI_BOLD)
                                    .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                                    .setFontVariationSettings("'wght' 600")
                                    .build()
                            )
                            .addFont(
                                android.graphics.fonts.Font.Builder(res, R.font.google_sans)
                                    .setWeight(PlatformFontStyle.FONT_WEIGHT_BOLD)
                                    .setSlant(PlatformFontStyle.FONT_SLANT_UPRIGHT)
                                    .setFontVariationSettings("'wght' 700")
                                    .build()
                            )
                            .addFont(
                                android.graphics.fonts.Font.Builder(res, R.font.google_sans_italic)
                                    .setWeight(PlatformFontStyle.FONT_WEIGHT_NORMAL)
                                    .setSlant(PlatformFontStyle.FONT_SLANT_ITALIC)
                                    .build()
                            )
                            .build()
                        Typeface.CustomFallbackBuilder(googleSansFamily)
                            .addCustomFallback(mtrFamily)
                            .setSystemFallback("sans-serif")
                            .build()
                    }
                    AppFont.SYSTEM_DEFAULT -> {
                        Typeface.CustomFallbackBuilder(mtrFamily)
                            .setSystemFallback("sans-serif")
                            .build()
                    }
                }
                FontFamily(typeface)
            }.getOrElse {
                MtrSungFontFamily ?: appFont.fontFamily
            }
        } else {
            MtrSungFontFamily ?: appFont.fontFamily
        }
    }
}

fun appTypography(
    context: Context,
    appFont: AppFont = AppFont.GOOGLE_SANS,
    chineseFont: ChineseFont = ChineseFont.SYSTEM_DEFAULT,
    isHkChineseLocale: Boolean = false,
): Typography = appTypography(
    resolveEffectiveFontFamily(
        context = context,
        appFont = appFont,
        chineseFont = chineseFont,
        isHkChineseLocale = isHkChineseLocale,
    )
)

fun appTypography(appFont: AppFont = AppFont.GOOGLE_SANS): Typography =
    appTypography(appFont.fontFamily)

fun appTypography(fontFamily: FontFamily): Typography {
    return Typography(
        fontFamily = fontFamily,
        displayLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 57.sp,
            lineHeight = 64.sp,
            letterSpacing = (-0.25).sp,
        ),
        displayMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 45.sp,
            lineHeight = 52.sp,
            letterSpacing = (-0.25).sp,
        ),
        displaySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 36.sp,
            lineHeight = 44.sp,
            letterSpacing = (-0.2).sp,
        ),
        headlineLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 32.sp,
            lineHeight = 40.sp,
            letterSpacing = (-0.2).sp,
        ),
        headlineMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 28.sp,
            lineHeight = 36.sp,
            letterSpacing = (-0.15).sp,
        ),
        headlineSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 24.sp,
            lineHeight = 32.sp,
            letterSpacing = (-0.1).sp,
        ),
        titleLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 22.sp,
            lineHeight = 28.sp,
            letterSpacing = 0.sp,
        ),
        titleMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.15.sp,
        ),
        titleSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.SemiBold,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
        ),
        labelLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.1.sp,
        ),
        bodyLarge = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.W400,
            fontSize = 16.sp,
            lineHeight = 24.sp,
            letterSpacing = 0.5.sp,
        ),
        bodyMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.W400,
            fontSize = 14.sp,
            lineHeight = 20.sp,
            letterSpacing = 0.25.sp,
        ),
        bodySmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.W400,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.4.sp,
        ),
        labelMedium = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 12.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp,
        ),
        labelSmall = TextStyle(
            fontFamily = fontFamily,
            fontWeight = FontWeight.Medium,
            fontSize = 11.sp,
            lineHeight = 16.sp,
            letterSpacing = 0.5.sp,
        ),
    )
}

val AppTypography = appTypography(GoogleSansFontFamily)
