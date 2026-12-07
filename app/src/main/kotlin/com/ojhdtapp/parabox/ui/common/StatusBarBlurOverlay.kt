package com.ojhdtapp.parabox.ui.common

import android.os.Build
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.statusBars
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeProgressive
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.hazeEffect

/** Gentle feather band below the status bar that dissolves before top bars/search bars. */
internal val StatusBarBlurExtend = 12.dp
private val StatusBarBlurRadius = 10.dp
private const val StatusBarBlurHoldFraction = 0.15f
private const val StatusBarHandOffStartFraction = 0.35f
private const val StatusBarBlurTintAlpha = 0.38f
private const val StatusBarFallbackTintAlpha = 0.58f
private const val GradientStopCount = 12

/**
 * C2-continuous Perlin smootherstep (`6x^5 - 15x^4 + 10x^3`).
 * Both 1st and 2nd derivatives are 0 at the endpoints, avoiding visible Mach bands.
 */
internal fun smootherstep(x: Float): Float {
    val t = x.coerceIn(0f, 1f)
    return t * t * t * (t * (t * 6f - 15f) + 10f)
}

internal fun statusBarSmoothstepEasing(fraction: Float, holdFraction: Float = StatusBarBlurHoldFraction): Float {
    val t = fraction.coerceIn(0f, 1f)
    if (t <= holdFraction) return 0f
    val denom = (1f - holdFraction).coerceAtLeast(1e-4f)
    return smootherstep((t - holdFraction) / denom)
}

private fun easedVerticalGradient(
    color: Color,
    maxAlpha: Float,
    holdFraction: Float,
): Brush {
    val stops = Array(GradientStopCount + 1) { index ->
        val t = index.toFloat() / GradientStopCount
        val fade = statusBarSmoothstepEasing(t, holdFraction)
        t to color.copy(alpha = (maxAlpha * (1f - fade)).coerceIn(0f, 1f))
    }
    return Brush.verticalGradient(colorStops = stops)
}

/**
 * Oolong-inspired progressive status bar blur overlay:
 * - On Android 12+ (API 31+): renders a downsampled progressive [hazeEffect] with C2 smootherstep
 *   easing over a generous feather band, paired with a multi-stop alpha hand-off mask and gentle
 *   theme surface veil so there is no hard cutoff or Mach band.
 * - On Android 8-11 (API 26-30): gracefully degrades to the same C2 multi-stop gradient veil.
 * - Strictly touch pass-through (no pointer input modifiers).
 */
@OptIn(ExperimentalHazeApi::class)
@Composable
fun StatusBarProgressiveBlurOverlay(
    hazeState: HazeState,
    enabled: Boolean,
    modifier: Modifier = Modifier,
) {
    if (!enabled) return
    val density = LocalDensity.current
    val statusBarTopPx = WindowInsets.statusBars.getTop(density)
    if (statusBarTopPx <= 0) return

    val extendPx = with(density) { StatusBarBlurExtend.toPx() }
    val totalHeightDp = with(density) { (statusBarTopPx + extendPx).toDp() }
    val surfaceColor = MaterialTheme.colorScheme.surface

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S) {
        val fallbackBrush = remember(surfaceColor) {
            easedVerticalGradient(
                color = surfaceColor,
                maxAlpha = StatusBarFallbackTintAlpha,
                holdFraction = StatusBarBlurHoldFraction,
            )
        }
        Box(
            modifier = modifier
                .fillMaxWidth()
                .height(totalHeightDp)
                .background(fallbackBrush),
        )
        return
    }

    val progressive = remember {
        HazeProgressive.verticalGradient(
            easing = { t -> statusBarSmoothstepEasing(t, StatusBarBlurHoldFraction) },
            startIntensity = 1f,
            endIntensity = 0f,
        )
    }
    val handOff = remember {
        easedVerticalGradient(
            color = Color.Black,
            maxAlpha = 1f,
            holdFraction = StatusBarHandOffStartFraction,
        )
    }
    val veilBrush = remember(surfaceColor) {
        easedVerticalGradient(
            color = surfaceColor,
            maxAlpha = StatusBarBlurTintAlpha,
            holdFraction = StatusBarBlurHoldFraction,
        )
    }
    val style = remember(surfaceColor) {
        HazeStyle(
            backgroundColor = surfaceColor,
            blurRadius = StatusBarBlurRadius,
            noiseFactor = 0f,
            tint = null,
        )
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(totalHeightDp)
            .hazeEffect(state = hazeState, style = style) {
                this.progressive = progressive
                this.mask = handOff
                this.inputScale = HazeInputScale.Fixed(0.5f)
            }
            .background(veilBrush),
    )
}
