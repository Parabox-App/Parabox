package com.ojhdtapp.parabox.ui.common

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.FlowRowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.theme.Theme

@OptIn(ExperimentalLayoutApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ExpressiveEmptyStateBlock(
    modifier: Modifier = Modifier,
    mainSharedState: MainSharedState,
    title: String,
    subtitle: String? = null,
    actions: @Composable FlowRowScope.() -> Unit,
) {
    val context = LocalContext.current
    val motionScheme = MaterialTheme.motionScheme
    val infiniteTransition = rememberInfiniteTransition(label = "expressive_empty_state_bg")
    val slowRotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 28000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "empty_shape_rotation",
    )
    val breatheScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 3600),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "empty_shape_breathe",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        val showIllustration = maxHeight > 300.dp
        val compactIllustration = maxHeight <= 440.dp
        val containerHeight = if (compactIllustration) 184.dp else 224.dp
        val imageHeight = if (compactIllustration) 168.dp else 208.dp
        val backdropSize = if (compactIllustration) 144.dp else 176.dp
        val accentSize = if (compactIllustration) 44.dp else 54.dp

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            if (showIllustration) {
                Box(
                    modifier = Modifier
                        .padding(bottom = 12.dp)
                        .height(containerHeight),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(backdropSize)
                            .graphicsLayer {
                                rotationZ = slowRotation
                                scaleX = breatheScale
                                scaleY = breatheScale
                            }
                            .clip(MaterialShapes.SoftBurst.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)),
                    )
                    Box(
                        modifier = Modifier
                            .size(accentSize)
                            .align(Alignment.TopEnd)
                            .offset(x = (-8).dp, y = 16.dp)
                            .graphicsLayer {
                                rotationZ = -slowRotation * 1.4f
                            }
                            .clip(MaterialShapes.Clover4Leaf.toShape())
                            .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.7f)),
                    )
                    AsyncImage(
                        model = ImageRequest.Builder(context)
                            .data(
                                when {
                                    mainSharedState.datastore.enableDynamicColor -> R.drawable.empty_dynamic
                                    mainSharedState.datastore.theme == Theme.WILLOW -> R.drawable.empty_willow
                                    mainSharedState.datastore.theme == Theme.PURPLE -> R.drawable.empty_purple
                                    mainSharedState.datastore.theme == Theme.SAKURA -> R.drawable.empty_sakura
                                    mainSharedState.datastore.theme == Theme.GARDENIA -> R.drawable.empty_gardenia
                                    mainSharedState.datastore.theme == Theme.WATER -> R.drawable.empty_water
                                    else -> R.drawable.empty_willow
                                },
                            )
                            .crossfade(true)
                            .build(),
                        contentDescription = null,
                        contentScale = ContentScale.FillHeight,
                        modifier = Modifier.height(imageHeight),
                    )
                }
            }

            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                color = MaterialTheme.colorScheme.onSurface,
                textAlign = TextAlign.Center,
            )

            if (!subtitle.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    modifier = Modifier.widthIn(max = 300.dp),
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center,
                )
            }

            Spacer(modifier = Modifier.height(18.dp))

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(10.dp, Alignment.CenterHorizontally),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                content = actions,
            )
        }
    }
}
