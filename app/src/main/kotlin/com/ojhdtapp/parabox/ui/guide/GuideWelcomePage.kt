package com.ojhdtapp.parabox.ui.guide

import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.os.LocaleListCompat
import com.ojhdtapp.parabox.R
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
internal fun GuideWelcomePage(
    replaying: Boolean,
    failed: Boolean,
    start: () -> Unit,
    exit: () -> Unit,
) {
    Box(Modifier.fillMaxSize()) {
        WelcomeBackdrop(Modifier.fillMaxSize().testTag("welcomeBackdrop"))
        WelcomeContent(replaying, failed, start, exit)
    }
}

@Composable
private fun WelcomeContent(replaying: Boolean, failed: Boolean, start: () -> Unit, exit: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding()) {
        val wide = maxWidth >= 640.dp
        val artHeight = ((maxHeight - GuideHeaderHeight) * .47f).coerceIn(180.dp, 490.dp)
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            if (wide) WelcomeArt(Modifier.weight(1f).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight().verticalScroll(rememberScrollState())
                .heightIn(min = this@BoxWithConstraints.maxHeight).padding(top = GuideHeaderHeight),
                verticalArrangement = if (wide) Arrangement.Center else Arrangement.Bottom) {
                if (!wide) WelcomeArt(Modifier.fillMaxWidth().height(artHeight))
                Column(Modifier.padding(horizontal = 28.dp, vertical = 18.dp)) {
                    Text(stringResource(R.string.setup_welcome),
                        style = MaterialTheme.typography.displayLarge,
                        fontWeight = FontWeight.Medium, color = colors.primary)
                    Spacer(Modifier.height(10.dp))
                    Text(stringResource(R.string.setup_intro), style = MaterialTheme.typography.bodyLarge,
                        color = colors.onSurfaceVariant)
                    Spacer(Modifier.height(24.dp))
                    LanguagePicker()
                    if (failed) Text(stringResource(R.string.setup_failed), color = colors.error)
                    FlowRow(Modifier.fillMaxWidth().padding(top = 20.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        itemVerticalAlignment = Alignment.CenterVertically) {
                        TextButton(onClick = exit) {
                            Text(stringResource(if (replaying) R.string.setup_return else R.string.setup_skip))
                        }
                        Button(onClick = start, modifier = Modifier.heightIn(min = 60.dp),
                            contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp)) {
                            Text(stringResource(R.string.setup_start), style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.width(12.dp))
                            Icon(Icons.AutoMirrored.Outlined.ArrowForward, null)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LanguagePicker() {
    val languages = remember { listOf("zh-Hans", "zh-Hant-HK", "en", "ja") }
    val current = LocalConfiguration.current.locales[0]
    var expanded by remember { mutableStateOf(false) }
    Box {
        Surface(onClick = { expanded = true }, shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.secondaryContainer) {
            Row(Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically) {
                Icon(Icons.Outlined.Language, stringResource(R.string.language))
                Text(current.getDisplayName(current), Modifier.weight(1f).padding(horizontal = 14.dp),
                    style = MaterialTheme.typography.titleMedium)
                Icon(Icons.Outlined.ExpandMore, null)
            }
        }
        DropdownMenu(expanded, { expanded = false }, shape = RoundedCornerShape(22.dp)) {
            (listOf("") + languages).forEach { tag ->
                val locale = java.util.Locale.forLanguageTag(tag)
                DropdownMenuItem(
                    text = {
                        Text(if (tag.isEmpty()) stringResource(R.string.setting_language_system_default)
                        else locale.getDisplayName(locale))
                    },
                    onClick = {
                        expanded = false
                        AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(tag))
                    }
                )
            }
        }
    }
}

// The ribbon extends past the page edges and passes behind the headline at low contrast.
@Composable
private fun WelcomeBackdrop(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val drift by rememberInfiniteTransition(label = "Ribbon").animateFloat(
        -1f, 1f, infiniteRepeatable(tween(7000, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "Drift",
    )
    val path = remember { Path() }
    Canvas(modifier.clipToBounds()) {
        val w = size.width
        val h = size.height
        val radius = size.minDimension
        val offset = drift * radius * .09f
        drawCircle(colors.tertiaryContainer.copy(alpha = .44f), radius * .47f,
            Offset(w + offset, h * .16f))
        drawCircle(colors.secondaryContainer.copy(alpha = .44f), radius * .44f,
            Offset(-radius * .2f, h * .55f - offset))
        val y = h * .52f + radius * .065f
        path.reset()
        path.moveTo(-w * .18f, y + offset)
        path.cubicTo(w * .28f, y - radius * .48f, w * .66f, y + radius * .53f + offset, w * 1.2f, y - offset)
        drawPath(path, colors.tertiary.copy(alpha = .10f), style = Stroke(radius * .085f))
    }
}

// Draw in a unit circle so large screens and compact windows share the same composition.
@Composable
private fun WelcomeArt(modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val motion = rememberInfiniteTransition(label = "Welcome")
    val breathe by motion.animateFloat(0f, 1f,
        infiniteRepeatable(tween(5000, easing = FastOutSlowInEasing), RepeatMode.Reverse), label = "Breathe")
    val reveal = remember { Animatable(.62f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, spring(.58f, 125f)) }
    val outline = remember { Path() }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxHeight, maxWidth)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            val halo = lerp(c.primaryContainer, c.tertiaryContainer, breathe)
            drawCircle(Brush.radialGradient(listOf(halo.copy(alpha = .75f), halo.copy(alpha = 0f)),
                center, r * 1.25f), radius = r * 1.25f)
            val amplitude = .035f + .025f * breathe
            outline.reset()
            for (i in 0 until 360) {
                val angle = i * (PI / 180).toFloat()
                val radius = r * (.77f + amplitude * cos(9 * angle))
                val point = center + Offset(cos(angle), sin(angle)) * radius
                if (i == 0) outline.moveTo(point.x, point.y) else outline.lineTo(point.x, point.y)
            }
            outline.close()
            scale(reveal.value) {
                drawPath(outline, Brush.linearGradient(listOf(c.secondaryContainer, halo, c.primaryContainer)))
                drawCircle(c.primary, .48f * r)
            }
        }
        Icon(painterResource(R.drawable.ic_launcher_monochrome), null,
            Modifier.size(side * .85f).graphicsLayer {
                scaleX = reveal.value
                scaleY = reveal.value
            }, tint = c.onPrimary)
    }
}
