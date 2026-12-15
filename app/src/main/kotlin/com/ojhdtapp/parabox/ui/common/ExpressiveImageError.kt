package com.ojhdtapp.parabox.ui.common

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R

private val PreviewerDarkSurfaceColor = Color(0xFF1E2128)
private val PreviewerDarkBadgeColor = Color(0xFF313643)
private val PreviewerDarkIconColor = Color(0xFFC5C9D6)

/**
 * Material Design 3 Expressive image load failure [Painter] for use with Coil
 * (`error` / `fallback`), [com.origeek.imageViewer.previewer.TransformImageView],
 * and [com.origeek.imageViewer.previewer.ImagePreviewer].
 *
 * Adapts automatically to the active Material 3 color scheme (including Dynamic Color
 * and dark mode) and scales its centered squircle badge proportionally to any container size.
 */
@Composable
fun rememberExpressiveImageErrorPainter(
    onDarkSurface: Boolean = false,
    compact: Boolean = false,
): Painter {
    val surfaceColor = if (onDarkSurface) {
        PreviewerDarkSurfaceColor
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val badgeColor = if (onDarkSurface) {
        PreviewerDarkBadgeColor
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val iconColor = if (onDarkSurface) {
        PreviewerDarkIconColor
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val density = LocalDensity.current
    val intrinsicWidthPx = with(density) { (if (compact) 80.dp else 168.dp).toPx() }
    val intrinsicHeightPx = with(density) { (if (compact) 80.dp else 126.dp).toPx() }
    val minBadgePx = with(density) { (if (compact) 30.dp else 40.dp).toPx() }
    val maxBadgePx = with(density) { (if (compact) 48.dp else 72.dp).toPx() }
    val iconPainter = rememberVectorPainter(Icons.Outlined.BrokenImage)

    return remember(
        surfaceColor,
        badgeColor,
        iconColor,
        intrinsicWidthPx,
        intrinsicHeightPx,
        minBadgePx,
        maxBadgePx,
        iconPainter,
    ) {
        object : Painter() {
            override val intrinsicSize: Size = Size(intrinsicWidthPx, intrinsicHeightPx)

            override fun DrawScope.onDraw() {
                drawRect(color = surfaceColor, size = size)

                val minDim = size.minDimension
                if (minDim <= 0f) return

                val badgeSize = (minDim * 0.44f).coerceIn(
                    minimumValue = minOf(minBadgePx, minDim * 0.72f),
                    maximumValue = minOf(maxBadgePx, minDim * 0.72f),
                )
                val badgeRadius = badgeSize * 0.34f
                val badgeLeft = (size.width - badgeSize) / 2f
                val badgeTop = (size.height - badgeSize) / 2f

                drawRoundRect(
                    color = badgeColor,
                    topLeft = Offset(badgeLeft, badgeTop),
                    size = Size(badgeSize, badgeSize),
                    cornerRadius = CornerRadius(badgeRadius, badgeRadius),
                )

                val iconSize = badgeSize * 0.52f
                val iconLeft = (size.width - iconSize) / 2f
                val iconTop = (size.height - iconSize) / 2f
                translate(left = iconLeft, top = iconTop) {
                    with(iconPainter) {
                        draw(
                            size = Size(iconSize, iconSize),
                            colorFilter = ColorFilter.tint(iconColor),
                        )
                    }
                }
            }
        }
    }
}

/**
 * Material Design 3 Expressive image load failure placeholder composable for explicit
 * `loadFailed` states (e.g., animated stickers, looping videos, and full-screen previewer).
 */
@Composable
fun ExpressiveImageErrorPlaceholder(
    modifier: Modifier = Modifier,
    onDarkSurface: Boolean = false,
    compact: Boolean = false,
    showLabel: Boolean = false,
    label: String = stringResource(R.string.msg_image_load_failed),
) {
    val containerColor = if (onDarkSurface) {
        PreviewerDarkSurfaceColor
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val badgeColor = if (onDarkSurface) {
        PreviewerDarkBadgeColor
    } else {
        MaterialTheme.colorScheme.secondaryContainer
    }
    val iconColor = if (onDarkSurface) {
        PreviewerDarkIconColor
    } else {
        MaterialTheme.colorScheme.onSecondaryContainer
    }
    val labelColor = if (onDarkSurface) {
        PreviewerDarkIconColor
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    val badgeSize = if (compact) 44.dp else 64.dp
    val badgeCorner = if (compact) 15.dp else 22.dp
    val iconSize = if (compact) 22.dp else 30.dp

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(if (compact) 16.dp else 24.dp),
        color = containerColor,
    ) {
        Column(
            modifier = Modifier.padding(
                horizontal = if (compact) 12.dp else 24.dp,
                vertical = if (compact) 12.dp else 20.dp,
            ),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.size(badgeSize),
                shape = RoundedCornerShape(badgeCorner),
                color = badgeColor,
                contentColor = iconColor,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.BrokenImage,
                        contentDescription = label,
                        modifier = Modifier.size(iconSize),
                    )
                }
            }
            if (showLabel) {
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = label,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.Medium,
                    ),
                    color = labelColor,
                    textAlign = TextAlign.Center,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
