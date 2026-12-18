package com.ojhdtapp.parabox.ui.theme

import android.app.UiModeManager
import android.content.Context
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalRippleThemeConfiguration
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.RippleThemeConfiguration
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.core.emptyPreferences
import androidx.hilt.navigation.compose.hiltViewModel
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.dataStore
import com.ojhdtapp.parabox.ui.MainSharedViewModel
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException

enum class Theme(val nameResId: Int, val primaryColor: Color) {
    WILLOW(R.string.color_willow, willow_theme_light_primary),
    SAKURA(R.string.color_sakura, sakura_theme_light_primary),
    GARDENIA(R.string.color_gardenia, gardenia_theme_light_primary),
    WATER(R.string.color_water, water_theme_light_primary),
    PURPLE(R.string.color_purple, md_theme_light_primary),;
    companion object {
        fun fromOrdinal(ordinal: Int): Theme {
            return entries.first { it.ordinal == ordinal }
        }
    }
}
private val WillowLightThemeColors = lightColorScheme(
    primary = willow_theme_light_primary,
    onPrimary = willow_theme_light_onPrimary,
    primaryContainer = willow_theme_light_primaryContainer,
    onPrimaryContainer = willow_theme_light_onPrimaryContainer,
    secondary = willow_theme_light_secondary,
    onSecondary = willow_theme_light_onSecondary,
    secondaryContainer = willow_theme_light_secondaryContainer,
    onSecondaryContainer = willow_theme_light_onSecondaryContainer,
    tertiary = willow_theme_light_tertiary,
    onTertiary = willow_theme_light_onTertiary,
    tertiaryContainer = willow_theme_light_tertiaryContainer,
    onTertiaryContainer = willow_theme_light_onTertiaryContainer,
    error = willow_theme_light_error,
    errorContainer = willow_theme_light_errorContainer,
    onError = willow_theme_light_onError,
    onErrorContainer = willow_theme_light_onErrorContainer,
    background = willow_theme_light_background,
    onBackground = willow_theme_light_onBackground,
    surface = willow_theme_light_surface,
    onSurface = willow_theme_light_onSurface,
    surfaceVariant = willow_theme_light_surfaceVariant,
    onSurfaceVariant = willow_theme_light_onSurfaceVariant,
    outline = willow_theme_light_outline,
    inverseOnSurface = willow_theme_light_inverseOnSurface,
    inverseSurface = willow_theme_light_inverseSurface,
    inversePrimary = willow_theme_light_inversePrimary,
    // ===
    outlineVariant = willow_theme_light_outline_variant,
    scrim = willow_theme_light_scrim,
    surfaceDim = willow_theme_light_surface_dim,
    surfaceBright = willow_theme_light_surface_bright,
    surfaceContainer = willow_theme_light_surface_container,
    surfaceContainerHigh = willow_theme_light_surface_container_high,
    surfaceContainerHighest = willow_theme_light_surface_container_highest,
    surfaceContainerLow = willow_theme_light_surface_container_low,
    surfaceContainerLowest = willow_theme_light_surface_container_lowest
)
private val WillowDarkThemeColors = darkColorScheme(
    primary = willow_theme_dark_primary,
    onPrimary = willow_theme_dark_onPrimary,
    primaryContainer = willow_theme_dark_primaryContainer,
    onPrimaryContainer = willow_theme_dark_onPrimaryContainer,
    secondary = willow_theme_dark_secondary,
    onSecondary = willow_theme_dark_onSecondary,
    secondaryContainer = willow_theme_dark_secondaryContainer,
    onSecondaryContainer = willow_theme_dark_onSecondaryContainer,
    tertiary = willow_theme_dark_tertiary,
    onTertiary = willow_theme_dark_onTertiary,
    tertiaryContainer = willow_theme_dark_tertiaryContainer,
    onTertiaryContainer = willow_theme_dark_onTertiaryContainer,
    error = willow_theme_dark_error,
    errorContainer = willow_theme_dark_errorContainer,
    onError = willow_theme_dark_onError,
    onErrorContainer = willow_theme_dark_onErrorContainer,
    background = willow_theme_dark_background,
    onBackground = willow_theme_dark_onBackground,
    surface = willow_theme_dark_surface,
    onSurface = willow_theme_dark_onSurface,
    surfaceVariant = willow_theme_dark_surfaceVariant,
    onSurfaceVariant = willow_theme_dark_onSurfaceVariant,
    outline = willow_theme_dark_outline,
    inverseOnSurface = willow_theme_dark_inverseOnSurface,
    inverseSurface = willow_theme_dark_inverseSurface,
    inversePrimary = willow_theme_dark_inversePrimary,
    // ===
    outlineVariant = willow_theme_dark_outline_variant,
    scrim = willow_theme_dark_scrim,
    surfaceDim = willow_theme_dark_surface_dim,
    surfaceBright = willow_theme_dark_surface_bright,
    surfaceContainer = willow_theme_dark_surface_container,
    surfaceContainerHigh = willow_theme_dark_surface_container_high,
    surfaceContainerHighest = willow_theme_dark_surface_container_highest,
    surfaceContainerLow = willow_theme_dark_surface_container_low,
    surfaceContainerLowest = willow_theme_dark_surface_container_lowest
)

private val PurpleLightThemeColors = lightColorScheme(

    primary = md_theme_light_primary,
    onPrimary = md_theme_light_onPrimary,
    primaryContainer = md_theme_light_primaryContainer,
    onPrimaryContainer = md_theme_light_onPrimaryContainer,
    secondary = md_theme_light_secondary,
    onSecondary = md_theme_light_onSecondary,
    secondaryContainer = md_theme_light_secondaryContainer,
    onSecondaryContainer = md_theme_light_onSecondaryContainer,
    tertiary = md_theme_light_tertiary,
    onTertiary = md_theme_light_onTertiary,
    tertiaryContainer = md_theme_light_tertiaryContainer,
    onTertiaryContainer = md_theme_light_onTertiaryContainer,
    error = md_theme_light_error,
    errorContainer = md_theme_light_errorContainer,
    onError = md_theme_light_onError,
    onErrorContainer = md_theme_light_onErrorContainer,
    background = md_theme_light_background,
    onBackground = md_theme_light_onBackground,
    surface = md_theme_light_surface,
    onSurface = md_theme_light_onSurface,
    surfaceVariant = md_theme_light_surfaceVariant,
    onSurfaceVariant = md_theme_light_onSurfaceVariant,
    outline = md_theme_light_outline,
    inverseOnSurface = md_theme_light_inverseOnSurface,
    inverseSurface = md_theme_light_inverseSurface,
    inversePrimary = md_theme_light_inversePrimary,
    outlineVariant = md_theme_light_outline_variant,
    scrim = md_theme_light_scrim,
    surfaceDim = md_theme_light_surface_dim,
    surfaceBright = md_theme_light_surface_bright,
    surfaceContainer = md_theme_light_surface_container,
    surfaceContainerHigh = md_theme_light_surface_container_high,
    surfaceContainerHighest = md_theme_light_surface_container_highest,
    surfaceContainerLow = md_theme_light_surface_container_low,
    surfaceContainerLowest = md_theme_light_surface_container_lowest
//	shadow = md_theme_light_shadow,
)
private val PurpleDarkThemeColors = darkColorScheme(

    primary = md_theme_dark_primary,
    onPrimary = md_theme_dark_onPrimary,
    primaryContainer = md_theme_dark_primaryContainer,
    onPrimaryContainer = md_theme_dark_onPrimaryContainer,
    secondary = md_theme_dark_secondary,
    onSecondary = md_theme_dark_onSecondary,
    secondaryContainer = md_theme_dark_secondaryContainer,
    onSecondaryContainer = md_theme_dark_onSecondaryContainer,
    tertiary = md_theme_dark_tertiary,
    onTertiary = md_theme_dark_onTertiary,
    tertiaryContainer = md_theme_dark_tertiaryContainer,
    onTertiaryContainer = md_theme_dark_onTertiaryContainer,
    error = md_theme_dark_error,
    errorContainer = md_theme_dark_errorContainer,
    onError = md_theme_dark_onError,
    onErrorContainer = md_theme_dark_onErrorContainer,
    background = md_theme_dark_background,
    onBackground = md_theme_dark_onBackground,
    surface = md_theme_dark_surface,
    onSurface = md_theme_dark_onSurface,
    surfaceVariant = md_theme_dark_surfaceVariant,
    onSurfaceVariant = md_theme_dark_onSurfaceVariant,
    outline = md_theme_dark_outline,
    inverseOnSurface = md_theme_dark_inverseOnSurface,
    inverseSurface = md_theme_dark_inverseSurface,
    inversePrimary = md_theme_dark_inversePrimary,
    outlineVariant = md_theme_dark_outline_variant,
    scrim = md_theme_dark_scrim,
    surfaceDim = md_theme_dark_surface_dim,
    surfaceBright = md_theme_dark_surface_bright,
    surfaceContainer = md_theme_dark_surface_container,
    surfaceContainerHigh = md_theme_dark_surface_container_high,
    surfaceContainerHighest = md_theme_dark_surface_container_highest,
    surfaceContainerLow = md_theme_dark_surface_container_low,
    surfaceContainerLowest = md_theme_dark_surface_container_lowest
//	shadow = md_theme_dark_shadow,
)

private val SakuraLightThemeColors = lightColorScheme(
    primary = sakura_theme_light_primary,
    onPrimary = sakura_theme_light_onPrimary,
    primaryContainer = sakura_theme_light_primaryContainer,
    onPrimaryContainer = sakura_theme_light_onPrimaryContainer,
    secondary = sakura_theme_light_secondary,
    onSecondary = sakura_theme_light_onSecondary,
    secondaryContainer = sakura_theme_light_secondaryContainer,
    onSecondaryContainer = sakura_theme_light_onSecondaryContainer,
    tertiary = sakura_theme_light_tertiary,
    onTertiary = sakura_theme_light_onTertiary,
    tertiaryContainer = sakura_theme_light_tertiaryContainer,
    onTertiaryContainer = sakura_theme_light_onTertiaryContainer,
    error = sakura_theme_light_error,
    errorContainer = sakura_theme_light_errorContainer,
    onError = sakura_theme_light_onError,
    onErrorContainer = sakura_theme_light_onErrorContainer,
    background = sakura_theme_light_background,
    onBackground = sakura_theme_light_onBackground,
    surface = sakura_theme_light_surface,
    onSurface = sakura_theme_light_onSurface,
    surfaceVariant = sakura_theme_light_surfaceVariant,
    onSurfaceVariant = sakura_theme_light_onSurfaceVariant,
    outline = sakura_theme_light_outline,
    inverseOnSurface = sakura_theme_light_inverseOnSurface,
    inverseSurface = sakura_theme_light_inverseSurface,
    inversePrimary = sakura_theme_light_inversePrimary,
    // ===
    outlineVariant = sakura_theme_light_outline_variant,
    scrim = sakura_theme_light_scrim,
    surfaceDim = sakura_theme_light_surface_dim,
    surfaceBright = sakura_theme_light_surface_bright,
    surfaceContainer = sakura_theme_light_surface_container,
    surfaceContainerHigh = sakura_theme_light_surface_container_high,
    surfaceContainerHighest = sakura_theme_light_surface_container_highest,
    surfaceContainerLow = sakura_theme_light_surface_container_low,
    surfaceContainerLowest = sakura_theme_light_surface_container_lowest
)
private val SakuraDarkThemeColors = darkColorScheme(
    primary = sakura_theme_dark_primary,
    onPrimary = sakura_theme_dark_onPrimary,
    primaryContainer = sakura_theme_dark_primaryContainer,
    onPrimaryContainer = sakura_theme_dark_onPrimaryContainer,
    secondary = sakura_theme_dark_secondary,
    onSecondary = sakura_theme_dark_onSecondary,
    secondaryContainer = sakura_theme_dark_secondaryContainer,
    onSecondaryContainer = sakura_theme_dark_onSecondaryContainer,
    tertiary = sakura_theme_dark_tertiary,
    onTertiary = sakura_theme_dark_onTertiary,
    tertiaryContainer = sakura_theme_dark_tertiaryContainer,
    onTertiaryContainer = sakura_theme_dark_onTertiaryContainer,
    error = sakura_theme_dark_error,
    errorContainer = sakura_theme_dark_errorContainer,
    onError = sakura_theme_dark_onError,
    onErrorContainer = sakura_theme_dark_onErrorContainer,
    background = sakura_theme_dark_background,
    onBackground = sakura_theme_dark_onBackground,
    surface = sakura_theme_dark_surface,
    onSurface = sakura_theme_dark_onSurface,
    surfaceVariant = sakura_theme_dark_surfaceVariant,
    onSurfaceVariant = sakura_theme_dark_onSurfaceVariant,
    outline = sakura_theme_dark_outline,
    inverseOnSurface = sakura_theme_dark_inverseOnSurface,
    inverseSurface = sakura_theme_dark_inverseSurface,
    inversePrimary = sakura_theme_dark_inversePrimary,
    // ===
    outlineVariant = sakura_theme_dark_outline_variant,
    scrim = sakura_theme_dark_scrim,
    surfaceDim = sakura_theme_dark_surface_dim,
    surfaceBright = sakura_theme_dark_surface_bright,
    surfaceContainer = sakura_theme_dark_surface_container,
    surfaceContainerHigh = sakura_theme_dark_surface_container_high,
    surfaceContainerHighest = sakura_theme_dark_surface_container_highest,
    surfaceContainerLow = sakura_theme_dark_surface_container_low,
    surfaceContainerLowest = sakura_theme_dark_surface_container_lowest
)
private val GardeniaLightThemeColors = lightColorScheme(
    primary = gardenia_theme_light_primary,
    onPrimary = gardenia_theme_light_onPrimary,
    primaryContainer = gardenia_theme_light_primaryContainer,
    onPrimaryContainer = gardenia_theme_light_onPrimaryContainer,
    secondary = gardenia_theme_light_secondary,
    onSecondary = gardenia_theme_light_onSecondary,
    secondaryContainer = gardenia_theme_light_secondaryContainer,
    onSecondaryContainer = gardenia_theme_light_onSecondaryContainer,
    tertiary = gardenia_theme_light_tertiary,
    onTertiary = gardenia_theme_light_onTertiary,
    tertiaryContainer = gardenia_theme_light_tertiaryContainer,
    onTertiaryContainer = gardenia_theme_light_onTertiaryContainer,
    error = gardenia_theme_light_error,
    errorContainer = gardenia_theme_light_errorContainer,
    onError = gardenia_theme_light_onError,
    onErrorContainer = gardenia_theme_light_onErrorContainer,
    background = gardenia_theme_light_background,
    onBackground = gardenia_theme_light_onBackground,
    surface = gardenia_theme_light_surface,
    onSurface = gardenia_theme_light_onSurface,
    surfaceVariant = gardenia_theme_light_surfaceVariant,
    onSurfaceVariant = gardenia_theme_light_onSurfaceVariant,
    outline = gardenia_theme_light_outline,
    inverseOnSurface = gardenia_theme_light_inverseOnSurface,
    inverseSurface = gardenia_theme_light_inverseSurface,
    inversePrimary = gardenia_theme_light_inversePrimary,
    // ===
    outlineVariant = gardenia_theme_light_outline_variant,
    scrim = gardenia_theme_light_scrim,
    surfaceDim = gardenia_theme_light_surface_dim,
    surfaceBright = gardenia_theme_light_surface_bright,
    surfaceContainer = gardenia_theme_light_surface_container,
    surfaceContainerHigh = gardenia_theme_light_surface_container_high,
    surfaceContainerHighest = gardenia_theme_light_surface_container_highest,
    surfaceContainerLow = gardenia_theme_light_surface_container_low,
    surfaceContainerLowest = gardenia_theme_light_surface_container_lowest
)
private val GardeniaDarkThemeColors = darkColorScheme(
    primary = gardenia_theme_dark_primary,
    onPrimary = gardenia_theme_dark_onPrimary,
    primaryContainer = gardenia_theme_dark_primaryContainer,
    onPrimaryContainer = gardenia_theme_dark_onPrimaryContainer,
    secondary = gardenia_theme_dark_secondary,
    onSecondary = gardenia_theme_dark_onSecondary,
    secondaryContainer = gardenia_theme_dark_secondaryContainer,
    onSecondaryContainer = gardenia_theme_dark_onSecondaryContainer,
    tertiary = gardenia_theme_dark_tertiary,
    onTertiary = gardenia_theme_dark_onTertiary,
    tertiaryContainer = gardenia_theme_dark_tertiaryContainer,
    onTertiaryContainer = gardenia_theme_dark_onTertiaryContainer,
    error = gardenia_theme_dark_error,
    errorContainer = gardenia_theme_dark_errorContainer,
    onError = gardenia_theme_dark_onError,
    onErrorContainer = gardenia_theme_dark_onErrorContainer,
    background = gardenia_theme_dark_background,
    onBackground = gardenia_theme_dark_onBackground,
    surface = gardenia_theme_dark_surface,
    onSurface = gardenia_theme_dark_onSurface,
    surfaceVariant = gardenia_theme_dark_surfaceVariant,
    onSurfaceVariant = gardenia_theme_dark_onSurfaceVariant,
    outline = gardenia_theme_dark_outline,
    inverseOnSurface = gardenia_theme_dark_inverseOnSurface,
    inverseSurface = gardenia_theme_dark_inverseSurface,
    inversePrimary = gardenia_theme_dark_inversePrimary,
    // ===
    outlineVariant = gardenia_theme_dark_outline_variant,
    scrim = gardenia_theme_dark_scrim,
    surfaceDim = gardenia_theme_dark_surface_dim,
    surfaceBright = gardenia_theme_dark_surface_bright,
    surfaceContainer = gardenia_theme_dark_surface_container,
    surfaceContainerHigh = gardenia_theme_dark_surface_container_high,
    surfaceContainerHighest = gardenia_theme_dark_surface_container_highest,
    surfaceContainerLow = gardenia_theme_dark_surface_container_low,
    surfaceContainerLowest = gardenia_theme_dark_surface_container_lowest
)
private val WaterLightThemeColors = lightColorScheme(
    primary = water_theme_light_primary,
    onPrimary = water_theme_light_onPrimary,
    primaryContainer = water_theme_light_primaryContainer,
    onPrimaryContainer = water_theme_light_onPrimaryContainer,
    secondary = water_theme_light_secondary,
    onSecondary = water_theme_light_onSecondary,
    secondaryContainer = water_theme_light_secondaryContainer,
    onSecondaryContainer = water_theme_light_onSecondaryContainer,
    tertiary = water_theme_light_tertiary,
    onTertiary = water_theme_light_onTertiary,
    tertiaryContainer = water_theme_light_tertiaryContainer,
    onTertiaryContainer = water_theme_light_onTertiaryContainer,
    error = water_theme_light_error,
    errorContainer = water_theme_light_errorContainer,
    onError = water_theme_light_onError,
    onErrorContainer = water_theme_light_onErrorContainer,
    background = water_theme_light_background,
    onBackground = water_theme_light_onBackground,
    surface = water_theme_light_surface,
    onSurface = water_theme_light_onSurface,
    surfaceVariant = water_theme_light_surfaceVariant,
    onSurfaceVariant = water_theme_light_onSurfaceVariant,
    outline = water_theme_light_outline,
    inverseOnSurface = water_theme_light_inverseOnSurface,
    inverseSurface = water_theme_light_inverseSurface,
    inversePrimary = water_theme_light_inversePrimary,
    // ===
    outlineVariant = water_theme_light_outline_variant,
    scrim = water_theme_light_scrim,
    surfaceDim = water_theme_light_surface_dim,
    surfaceBright = water_theme_light_surface_bright,
    surfaceContainer = water_theme_light_surface_container,
    surfaceContainerHigh = water_theme_light_surface_container_high,
    surfaceContainerHighest = water_theme_light_surface_container_highest,
    surfaceContainerLow = water_theme_light_surface_container_low,
    surfaceContainerLowest = water_theme_light_surface_container_lowest
)
private val WaterDarkThemeColors = darkColorScheme(
    primary = water_theme_dark_primary,
    onPrimary = water_theme_dark_onPrimary,
    primaryContainer = water_theme_dark_primaryContainer,
    onPrimaryContainer = water_theme_dark_onPrimaryContainer,
    secondary = water_theme_dark_secondary,
    onSecondary = water_theme_dark_onSecondary,
    secondaryContainer = water_theme_dark_secondaryContainer,
    onSecondaryContainer = water_theme_dark_onSecondaryContainer,
    tertiary = water_theme_dark_tertiary,
    onTertiary = water_theme_dark_onTertiary,
    tertiaryContainer = water_theme_dark_tertiaryContainer,
    onTertiaryContainer = water_theme_dark_onTertiaryContainer,
    error = water_theme_dark_error,
    errorContainer = water_theme_dark_errorContainer,
    onError = water_theme_dark_onError,
    onErrorContainer = water_theme_dark_onErrorContainer,
    background = water_theme_dark_background,
    onBackground = water_theme_dark_onBackground,
    surface = water_theme_dark_surface,
    onSurface = water_theme_dark_onSurface,
    surfaceVariant = water_theme_dark_surfaceVariant,
    onSurfaceVariant = water_theme_dark_onSurfaceVariant,
    outline = water_theme_dark_outline,
    inverseOnSurface = water_theme_dark_inverseOnSurface,
    inverseSurface = water_theme_dark_inverseSurface,
    inversePrimary = water_theme_dark_inversePrimary,
    // ===
    outlineVariant = water_theme_dark_outline_variant,
    scrim = water_theme_dark_scrim,
    surfaceDim = water_theme_dark_surface_dim,
    surfaceBright = water_theme_dark_surface_bright,
    surfaceContainer = water_theme_dark_surface_container,
    surfaceContainerHigh = water_theme_dark_surface_container_high,
    surfaceContainerHighest = water_theme_dark_surface_container_highest,
    surfaceContainerLow = water_theme_dark_surface_container_low,
    surfaceContainerLowest = water_theme_dark_surface_container_lowest
)

val LocalDarkTheme = compositionLocalOf { false }

@Composable
fun DataStoreKeys.DarkMode.isDarkTheme(): Boolean {
    val systemDark = isSystemInDarkTheme()
    return when (this) {
        DataStoreKeys.DarkMode.YES -> true
        DataStoreKeys.DarkMode.NO -> false
        DataStoreKeys.DarkMode.FOLLOW_SYSTEM -> systemDark
    }
}

fun applyAppNightMode(context: Context, darkMode: DataStoreKeys.DarkMode) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = context.getSystemService(Context.UI_MODE_SERVICE) as? UiModeManager
        manager?.setApplicationNightMode(
            when (darkMode) {
                DataStoreKeys.DarkMode.YES -> UiModeManager.MODE_NIGHT_YES
                DataStoreKeys.DarkMode.NO -> UiModeManager.MODE_NIGHT_NO
                DataStoreKeys.DarkMode.FOLLOW_SYSTEM -> UiModeManager.MODE_NIGHT_AUTO
            }
        )
    } else {
        AppCompatDelegate.setDefaultNightMode(
            when (darkMode) {
                DataStoreKeys.DarkMode.YES -> AppCompatDelegate.MODE_NIGHT_YES
                DataStoreKeys.DarkMode.NO -> AppCompatDelegate.MODE_NIGHT_NO
                DataStoreKeys.DarkMode.FOLLOW_SYSTEM -> AppCompatDelegate.MODE_NIGHT_FOLLOW_SYSTEM
            }
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun AppTheme(
    useDarkTheme: Boolean? = null,
    content: @Composable() () -> Unit
) {
    val context = LocalContext.current
    val mainSharedViewModel = hiltViewModel<MainSharedViewModel>()
    val mainSharedState by mainSharedViewModel.uiState.collectAsState()
    val resolvedDarkTheme = useDarkTheme ?: mainSharedState.datastore.darkMode.isDarkTheme()
    val customMonetSeed = mainSharedState.datastore.let { ds ->
        if (ds.chatBackgroundUri.isNotBlank() && ds.enableChatBackgroundMonet) {
            ds.chatBackgroundSeedColor
        } else {
            null
        }
    }
    val customMonetColors = remember(customMonetSeed, resolvedDarkTheme) {
        customMonetSeed?.let { seed ->
            MonetThemeGenerator.generateColorScheme(seedColor = seed, isDark = resolvedDarkTheme)
        }
    }
    val colors = when {
        customMonetColors != null -> customMonetColors
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && mainSharedState.datastore.enableDynamicColor
                && !resolvedDarkTheme -> dynamicLightColorScheme(context)
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                && mainSharedState.datastore.enableDynamicColor
                && resolvedDarkTheme -> dynamicDarkColorScheme(context)
        resolvedDarkTheme -> when (mainSharedState.datastore.theme) {
            Theme.WILLOW -> WillowDarkThemeColors
            Theme.PURPLE -> PurpleDarkThemeColors
            Theme.SAKURA -> SakuraDarkThemeColors
            Theme.GARDENIA -> GardeniaDarkThemeColors
            Theme.WATER -> WaterDarkThemeColors
        }

        else -> when (mainSharedState.datastore.theme) {
            Theme.WILLOW -> WillowLightThemeColors
            Theme.PURPLE -> PurpleLightThemeColors
            Theme.SAKURA -> SakuraLightThemeColors
            Theme.GARDENIA -> GardeniaLightThemeColors
            Theme.WATER -> WaterLightThemeColors
        }
    }
    val avatarShape = mainSharedState.datastore.avatarShape.toComposeShape()
    val isHkChineseLocale = LocalConfiguration.current.isTraditionalChineseHk()
    val typography = remember(
        mainSharedState.datastore.appFont,
        mainSharedState.datastore.chineseFont,
        isHkChineseLocale,
    ) {
        appTypography(
            context = context,
            appFont = mainSharedState.datastore.appFont,
            chineseFont = mainSharedState.datastore.chineseFont,
            isHkChineseLocale = isHkChineseLocale,
        )
    }
    val rippleThemeConfiguration = remember {
        RippleThemeConfiguration(
            focus = RippleThemeConfiguration.Focus.InsetRing(
                outerStrokeInset = 0.dp,
                outerStrokeWidth = 2.dp,
                innerStrokeInset = 2.dp,
                innerStrokeWidth = 1.dp,
            )
        )
    }
    CompositionLocalProvider(
        LocalDarkTheme provides resolvedDarkTheme,
        LocalAvatarShape provides avatarShape,
        LocalRippleThemeConfiguration provides rippleThemeConfiguration,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            shapes = Shapes,
            typography = typography,
            content = content
        )
    }
}

private data class DarkDynamicThemePrefs(
    val enableDynamicColor: Boolean = true,
    val selectedTheme: Theme = Theme.WILLOW,
    val customMonetSeed: Int? = null,
    val appFont: AppFont = AppFont.GOOGLE_SANS,
    val chineseFont: ChineseFont = ChineseFont.SYSTEM_DEFAULT,
)

/**
 * Lightweight Material You dark theme for standalone dark-surface activities (e.g., [VideoPlayerActivity]).
 * Reads dynamic color and palette preferences directly from DataStore without instantiating [MainSharedViewModel].
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ParaboxDarkDynamicTheme(
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val prefsFlow = remember(context) {
        context.dataStore.data
            .catch { e ->
                if (e is IOException) emit(emptyPreferences()) else throw e
            }
            .map { prefs ->
                val dynamic = prefs[DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR] ?: true
                val theme = prefs[DataStoreKeys.SETTINGS_THEME]?.let { ordinal ->
                    Theme.entries.getOrNull(ordinal)
                } ?: Theme.WILLOW
                val bgUri = prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_URI] ?: ""
                val bgMonet = prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET] ?: false
                val bgSeed = if (bgUri.isNotBlank() && bgMonet) {
                    prefs[DataStoreKeys.SETTINGS_CHAT_BACKGROUND_SEED_COLOR]
                } else {
                    null
                }
                val appFont = AppFont.fromKey(prefs[DataStoreKeys.SETTINGS_FONT_FAMILY])
                val chineseFont = ChineseFont.fromKey(prefs[DataStoreKeys.SETTINGS_CHINESE_FONT_FAMILY])
                DarkDynamicThemePrefs(dynamic, theme, bgSeed, appFont, chineseFont)
            }
    }
    val themePrefs by prefsFlow.collectAsState(initial = DarkDynamicThemePrefs())
    val (enableDynamicColor, selectedTheme, customMonetSeed, appFont, chineseFont) = themePrefs
    val customMonetColors = remember(customMonetSeed) {
        customMonetSeed?.let { seed ->
            MonetThemeGenerator.generateColorScheme(seedColor = seed, isDark = true)
        }
    }
    val colors = when {
        customMonetColors != null -> customMonetColors
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && enableDynamicColor ->
            dynamicDarkColorScheme(context)
        else -> when (selectedTheme) {
            Theme.WILLOW -> WillowDarkThemeColors
            Theme.PURPLE -> PurpleDarkThemeColors
            Theme.SAKURA -> SakuraDarkThemeColors
            Theme.GARDENIA -> GardeniaDarkThemeColors
            Theme.WATER -> WaterDarkThemeColors
        }
    }
    val isHkChineseLocale = LocalConfiguration.current.isTraditionalChineseHk()
    val typography = remember(appFont, chineseFont, isHkChineseLocale) {
        appTypography(
            context = context,
            appFont = appFont,
            chineseFont = chineseFont,
            isHkChineseLocale = isHkChineseLocale,
        )
    }
    val rippleThemeConfiguration = remember {
        RippleThemeConfiguration(
            focus = RippleThemeConfiguration.Focus.InsetRing(
                outerStrokeInset = 0.dp,
                outerStrokeWidth = 2.dp,
                innerStrokeInset = 2.dp,
                innerStrokeWidth = 1.dp,
            )
        )
    }
    CompositionLocalProvider(
        LocalDarkTheme provides true,
        LocalRippleThemeConfiguration provides rippleThemeConfiguration,
    ) {
        MaterialExpressiveTheme(
            colorScheme = colors,
            motionScheme = MotionScheme.expressive(),
            shapes = Shapes,
            typography = typography,
            content = content,
        )
    }
}