package com.ojhdtapp.parabox.ui.theme

import android.graphics.Matrix
import androidx.annotation.StringRes
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.LayoutDirection
import androidx.graphics.shapes.Morph
import androidx.graphics.shapes.RoundedPolygon
import androidx.graphics.shapes.toPath
import com.ojhdtapp.parabox.R

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
enum class AvatarShape(
    val key: String,
    @StringRes val nameResId: Int,
    val polygon: RoundedPolygon?,
) {
    CIRCLE(
        key = "circle",
        nameResId = R.string.avatar_shape_circle,
        polygon = null,
    ),
    SQUARE(
        key = "square",
        nameResId = R.string.avatar_shape_square,
        polygon = MaterialShapes.Square,
    ),
    OVAL(
        key = "oval",
        nameResId = R.string.avatar_shape_oval,
        polygon = MaterialShapes.Oval,
    ),
    ARCH(
        key = "arch",
        nameResId = R.string.avatar_shape_arch,
        polygon = MaterialShapes.Arch,
    ),
    SLANTED(
        key = "slanted",
        nameResId = R.string.avatar_shape_slanted,
        polygon = MaterialShapes.Slanted,
    ),
    CLOVER_4_LEAF(
        key = "clover_4_leaf",
        nameResId = R.string.avatar_shape_clover_4_leaf,
        polygon = MaterialShapes.Clover4Leaf,
    ),
    FLOWER(
        key = "flower",
        nameResId = R.string.avatar_shape_flower,
        polygon = MaterialShapes.Flower,
    ),
    COOKIE_7_SIDED(
        key = "cookie_7_sided",
        nameResId = R.string.avatar_shape_cookie_7_sided,
        polygon = MaterialShapes.Cookie7Sided,
    ),
    COOKIE_9_SIDED(
        key = "cookie_9_sided",
        nameResId = R.string.avatar_shape_cookie_9_sided,
        polygon = MaterialShapes.Cookie9Sided,
    ),
    SUNNY(
        key = "sunny",
        nameResId = R.string.avatar_shape_sunny,
        polygon = MaterialShapes.Sunny,
    ),
    SOFT_BURST(
        key = "soft_burst",
        nameResId = R.string.avatar_shape_soft_burst,
        polygon = MaterialShapes.SoftBurst,
    ),
    GEM(
        key = "gem",
        nameResId = R.string.avatar_shape_gem,
        polygon = MaterialShapes.Gem,
    );

    val morphPolygon: RoundedPolygon
        get() = polygon ?: MaterialShapes.Circle

    @Composable
    fun toComposeShape(): Shape = polygon?.toShape() ?: CircleShape

    companion object {
        fun fromKey(key: String?): AvatarShape =
            entries.firstOrNull { it.key == key } ?: CIRCLE
    }
}

class MorphPolygonShape(
    private val morph: Morph,
    private val percentage: Float,
) : Shape {
    private val matrix = Matrix()
    private val androidPath = android.graphics.Path()

    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline {
        androidPath.rewind()
        morph.toPath(progress = percentage.coerceIn(0f, 1f), path = androidPath)
        matrix.reset()
        matrix.setScale(size.width, size.height)
        androidPath.transform(matrix)
        return Outline.Generic(androidPath.asComposePath())
    }
}

val LocalAvatarShape = compositionLocalOf<Shape> { CircleShape }
