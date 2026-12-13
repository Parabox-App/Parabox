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
import androidx.compose.ui.graphics.drawscope.rotate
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

// The ribbons extend past the page edges and pass behind the headline at low contrast.
@Composable
private fun WelcomeBackdrop(modifier: Modifier) {
    val colors = MaterialTheme.colorScheme
    val drift by rememberInfiniteTransition(label = "Ribbons").animateFloat(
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
        repeat(3) { i ->
            val y = h * .52f + i * radius * .065f
            path.reset()
            path.moveTo(-w * .18f, y + offset)
            path.cubicTo(w * .28f, y - radius * .48f, w * .66f, y + radius * .53f + offset, w * 1.2f, y - offset)
            drawPath(path, colors.tertiary.copy(alpha = .10f),
                style = Stroke(if (i == 1) radius * .085f else 2.dp.toPx()))
        }
    }
}

// Draw in a unit circle so large screens and compact windows share the same composition.
@Composable
private fun WelcomeArt(modifier: Modifier) {
    val c = MaterialTheme.colorScheme
    val motion = rememberInfiniteTransition(label = "Welcome")
    val phase by motion.animateFloat(0f, (2 * PI).toFloat(),
        infiniteRepeatable(tween(24000, easing = LinearEasing)), label = "Orbit")
    val reveal = remember { Animatable(.62f) }
    LaunchedEffect(Unit) { reveal.animateTo(1f, spring(.58f, 125f)) }
    val outline = remember { Path() }
    BoxWithConstraints(modifier, contentAlignment = Alignment.Center) {
        val side = minOf(maxHeight, maxWidth)
        Canvas(Modifier.fillMaxSize()) {
            val r = size.minDimension / 2
            val t = phase
            val breathe = sin(t * 4)
            val blend = (cos(t * 2) + 1) / 2
            val accent = lerp(c.tertiary, c.secondary, blend)
            val halo = lerp(c.primaryContainer, c.tertiaryContainer, blend)
            drawCircle(Brush.radialGradient(listOf(halo.copy(alpha = .75f), halo.copy(alpha = 0f)),
                center, r * 1.25f), radius = r * 1.25f)
            fun orbit(distance: Float, angle: Float) =
                center + Offset(cos(angle), sin(angle)) * (distance * r)
            fun wave(radius: Float, petals: Int, amplitude: Float, angle: Float) {
                outline.reset()
                for (i in 0 until 360) {
                    val a = i * (PI / 180).toFloat()
                    val point = orbit(radius + amplitude * cos(petals * (a + angle)), a)
                    if (i == 0) outline.moveTo(point.x, point.y) else outline.lineTo(point.x, point.y)
                }
                outline.close()
            }
            scale(reveal.value) {
                // Slow drifting contour inspired by the original welcome screen.
                wave(1.08f + .09f * breathe, 18, .034f, -t)
                drawPath(outline, accent.copy(alpha = .32f), style = Stroke(2.dp.toPx()))
                wave(.77f, 9, .055f + .03f * breathe, t * .5f)
                drawPath(outline, Brush.linearGradient(listOf(c.secondaryContainer, halo, c.primaryContainer)))
                wave(.48f, 6, .028f * breathe, -t)
                drawPath(outline, c.primary)
                val star = orbit(.84f, -.68f + .16f * sin(t))
                rotate(45f * breathe, star) {
                    repeat(4) {
                        rotate(45f * it, star) {
                            drawLine(c.tertiary, star - Offset(0f, r * .14f),
                                star + Offset(0f, r * .14f), .054f * r, StrokeCap.Round)
                        }
                    }
                }
                val bubble = orbit(.86f, 2.52f + .17f * cos(t))
                drawCircle(c.tertiaryContainer, .17f * r, bubble)
                repeat(3) {
                    drawCircle(c.onTertiaryContainer, .022f * r,
                        bubble + Offset((it - 1) * r * .065f, .015f * r * sin(t * 6 + it)))
                }
                drawCircle(c.secondary, .07f * r, orbit(.87f, 3.9f + .22f * sin(t)))
                drawCircle(c.primary, .045f * r, orbit(.93f, .58f + .24f * cos(t)))
            }
        }
        Icon(painterResource(R.drawable.ic_launcher_monochrome), null,
            Modifier.size(side * .85f).graphicsLayer {
                scaleX = reveal.value
                scaleY = reveal.value
                rotationZ = 4f * sin(phase * 2)
            }, tint = c.onPrimary)
    }
}
