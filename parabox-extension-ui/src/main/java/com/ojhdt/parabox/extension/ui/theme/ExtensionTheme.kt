package com.ojhdt.parabox.extension.ui.theme

import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MotionScheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

enum class ExtensionBrand {
    DEMO,
    TELEGRAM,
    QQ,
    WECHAT,
    WHATSAPP,
}

private val DemoLight = lightColorScheme(
    primary = Color(0xFF4355B9),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFDEE0FF),
    onPrimaryContainer = Color(0xFF00105C),
    secondary = Color(0xFF5B5D72),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFE0E1F9),
    onSecondaryContainer = Color(0xFF181A2C),
    tertiary = Color(0xFF77536D),
    tertiaryContainer = Color(0xFFFFD7F1),
)

private val DemoDark = darkColorScheme(
    primary = Color(0xFFBAC3FF),
    onPrimary = Color(0xFF0A2288),
    primaryContainer = Color(0xFF293CA0),
    onPrimaryContainer = Color(0xFFDEE0FF),
    secondary = Color(0xFFC3C5DD),
    secondaryContainer = Color(0xFF434659),
)

private val TelegramLight = lightColorScheme(
    primary = Color(0xFF006494),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFCBE6FF),
    onPrimaryContainer = Color(0xFF001E30),
    secondary = Color(0xFF50606F),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD3E5F6),
    onSecondaryContainer = Color(0xFF0C1D29),
    tertiary = Color(0xFF65587B),
    tertiaryContainer = Color(0xFFEBDCFF),
)

private val TelegramDark = darkColorScheme(
    primary = Color(0xFF8FCEFF),
    onPrimary = Color(0xFF00344F),
    primaryContainer = Color(0xFF004B70),
    onPrimaryContainer = Color(0xFFCBE6FF),
    secondary = Color(0xFFB7C9D9),
    secondaryContainer = Color(0xFF384956),
)

private val QqLight = lightColorScheme(
    primary = Color(0xFF00668B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFFC4E7FF),
    onPrimaryContainer = Color(0xFF001E2C),
    secondary = Color(0xFF4E616D),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1E5F4),
    onSecondaryContainer = Color(0xFF091E28),
    tertiary = Color(0xFF605A7D),
    tertiaryContainer = Color(0xFFE6DEFF),
)

private val QqDark = darkColorScheme(
    primary = Color(0xFF7BD0FF),
    onPrimary = Color(0xFF00354A),
    primaryContainer = Color(0xFF004C69),
    onPrimaryContainer = Color(0xFFC4E7FF),
    secondary = Color(0xFFB5C9D7),
    secondaryContainer = Color(0xFF364955),
)

private val WechatLight = lightColorScheme(
    primary = Color(0xFF006D3B),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF9AF6B6),
    onPrimaryContainer = Color(0xFF00210E),
    secondary = Color(0xFF4F6354),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD2E8D5),
    onSecondaryContainer = Color(0xFF0D1F13),
    tertiary = Color(0xFF3A6470),
    tertiaryContainer = Color(0xFFBEEAF7),
)

private val WechatDark = darkColorScheme(
    primary = Color(0xFF7ED99B),
    onPrimary = Color(0xFF00391C),
    primaryContainer = Color(0xFF00522B),
    onPrimaryContainer = Color(0xFF9AF6B6),
    secondary = Color(0xFFB6CCB9),
    secondaryContainer = Color(0xFF384B3D),
)

private val WhatsappLight = lightColorScheme(
    primary = Color(0xFF006E3A),
    onPrimary = Color.White,
    primaryContainer = Color(0xFF8FF8B4),
    onPrimaryContainer = Color(0xFF00210E),
    secondary = Color(0xFF4E6354),
    onSecondary = Color.White,
    secondaryContainer = Color(0xFFD1E8D5),
    onSecondaryContainer = Color(0xFF0C1F13),
    tertiary = Color(0xFF3C6471),
    tertiaryContainer = Color(0xFFC0E9F9),
)

private val WhatsappDark = darkColorScheme(
    primary = Color(0xFF73DB9A),
    onPrimary = Color(0xFF00391B),
    primaryContainer = Color(0xFF00522A),
    onPrimaryContainer = Color(0xFF8FF8B4),
    secondary = Color(0xFFB5CCB9),
    secondaryContainer = Color(0xFF374B3D),
)

private fun brandColorScheme(brand: ExtensionBrand, darkTheme: Boolean): ColorScheme = when (brand) {
    ExtensionBrand.DEMO -> if (darkTheme) DemoDark else DemoLight
    ExtensionBrand.TELEGRAM -> if (darkTheme) TelegramDark else TelegramLight
    ExtensionBrand.QQ -> if (darkTheme) QqDark else QqLight
    ExtensionBrand.WECHAT -> if (darkTheme) WechatDark else WechatLight
    ExtensionBrand.WHATSAPP -> if (darkTheme) WhatsappDark else WhatsappLight
}

private val ExpressiveExtensionShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(24.dp),
    extraLarge = RoundedCornerShape(28.dp),
)

private val BaseTypography = Typography()

private val ExpressiveExtensionTypography = Typography(
    displaySmall = BaseTypography.displaySmall.copy(fontWeight = FontWeight.Bold),
    headlineLarge = BaseTypography.headlineLarge.copy(fontWeight = FontWeight.Bold),
    headlineMedium = BaseTypography.headlineMedium.copy(fontWeight = FontWeight.SemiBold),
    headlineSmall = BaseTypography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
    titleLarge = BaseTypography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
    titleMedium = BaseTypography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
    labelLarge = BaseTypography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
)

fun ComponentActivity.enableExpressiveEdgeToEdge() {
    enableEdgeToEdge()
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ParaboxExtensionExpressiveTheme(
    brand: ExtensionBrand = ExtensionBrand.DEMO,
    darkTheme: Boolean = isSystemInDarkTheme(),
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit,
) {
    val context = LocalContext.current
    val colorScheme = when {
        dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S -> {
            if (darkTheme) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        }
        else -> brandColorScheme(brand, darkTheme)
    }

    MaterialExpressiveTheme(
        colorScheme = colorScheme,
        motionScheme = MotionScheme.expressive(),
        shapes = ExpressiveExtensionShapes,
        typography = ExpressiveExtensionTypography,
        content = content,
    )
}
