package com.ojhdtapp.parabox.ui.message

import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.theme.Theme

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun EmptyChatNoticeBlock(
    modifier: Modifier = Modifier,
    mainSharedState: MainSharedState,
    onClick: () -> Unit,
) {
    val context = LocalContext.current
    val motionScheme = MaterialTheme.motionScheme
    val infiniteTransition = rememberInfiniteTransition(label = "empty_chat_expressive_bg")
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

    val buttonInteractionSource = remember { MutableInteractionSource() }
    val isButtonPressed by buttonInteractionSource.collectIsPressedAsState()
    val buttonCorner by animateDpAsState(
        targetValue = if (isButtonPressed) 14.dp else 28.dp,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "empty_cta_corner",
    )

    Column(
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .animateContentSize(animationSpec = motionScheme.defaultSpatialSpec()),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BoxWithConstraints {
                if (maxHeight > 360.dp) {
                    Box(
                        modifier = Modifier
                            .padding(bottom = 16.dp)
                            .height(320.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        // Organic rotating M3 Expressive backdrop shapes
                        Box(
                            modifier = Modifier
                                .size(240.dp)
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
                                .size(72.dp)
                                .align(Alignment.TopEnd)
                                .offset(x = (-12).dp, y = 24.dp)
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
                                    }
                                )
                                .crossfade(true)
                                .build(),
                            contentDescription = null,
                            contentScale = ContentScale.FillHeight,
                            modifier = Modifier.height(300.dp),
                        )
                    }
                }
            }

            Text(
                modifier = Modifier.padding(bottom = 14.dp),
                text = stringResource(R.string.contact_empty),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Button(
                onClick = onClick,
                interactionSource = buttonInteractionSource,
                shape = RoundedCornerShape(buttonCorner.coerceAtLeast(0.dp)),
                contentPadding = PaddingValues(horizontal = 24.dp, vertical = 14.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.msg_add_connection),
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}
