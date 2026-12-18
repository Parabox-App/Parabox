package com.ojhdtapp.parabox.ui.favorite

import android.content.res.Configuration
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import androidx.window.core.layout.WindowSizeClass
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.FavoriteTag
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import kotlin.coroutines.cancellation.CancellationException

val FavoriteTagEmojiPresets = listOf(
    "💼", "📚", "📌", "💡", "🔥", "🎯", "⭐", "❤️", "📎", "🎵", "🖼️", "🚀", "📝", "🏷️"
)

@Composable
fun favoriteTagContainerColor(colorToken: Int): Color = when (colorToken % 6) {
    0 -> MaterialTheme.colorScheme.primaryContainer
    1 -> MaterialTheme.colorScheme.secondaryContainer
    2 -> MaterialTheme.colorScheme.tertiaryContainer
    3 -> MaterialTheme.colorScheme.errorContainer
    4 -> MaterialTheme.colorScheme.surfaceContainerHighest
    else -> MaterialTheme.colorScheme.inversePrimary.copy(alpha = 0.35f)
}

@Composable
fun favoriteTagContentColor(colorToken: Int): Color = when (colorToken % 6) {
    0 -> MaterialTheme.colorScheme.onPrimaryContainer
    1 -> MaterialTheme.colorScheme.onSecondaryContainer
    2 -> MaterialTheme.colorScheme.onTertiaryContainer
    3 -> MaterialTheme.colorScheme.onErrorContainer
    4 -> MaterialTheme.colorScheme.onSurface
    else -> MaterialTheme.colorScheme.onPrimaryContainer
}

/**
 * In-window adaptive overlay with native Android Predictive Back gesture support.
 * - On compact portrait screens (when [preferBottomSheetOnCompact] is true): renders as a bottom-anchored
 *   M3 Expressive sheet with drag handle, vertical slide animation, and downward predictive back physics.
 * - On landscape phones, tablets, and large screens (or when [preferBottomSheetOnCompact] is false):
 *   renders as a centered max-width adaptive dialog card with vertical scrolling, IME/cutout safety,
 *   and M3 predictive back scale + directional shift physics.
 */
@Composable
fun FavoriteAdaptiveOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    preferBottomSheetOnCompact: Boolean = false,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val configuration = LocalConfiguration.current
    val windowSizeClass = currentWindowAdaptiveInfo().windowSizeClass
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val isMediumOrExpanded = windowSizeClass.isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
    val useBottomSheet = preferBottomSheetOnCompact && !isLandscape && !isMediumOrExpanded

    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    LaunchedEffect(visible) {
        if (visible) {
            backProgress.snapTo(0f)
        }
    }

    if (visible) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                keyboardController?.hide()
                onDismiss()
            } catch (e: CancellationException) {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    val currentProgress = backProgress.value
    val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
    val scrimAlpha = lerp(0.48f, 0.14f, currentProgress)
    val horizontalSafeInsets = WindowInsets.systemBars
        .union(WindowInsets.displayCutout)
        .only(WindowInsetsSides.Horizontal)

    AnimatedVisibility(
        visible = visible,
        modifier = modifier
            .fillMaxSize()
            .zIndex(24f),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = if (useBottomSheet) Alignment.BottomCenter else Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150)),
                    )
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            keyboardController?.hide()
                            onDismiss()
                        },
                    ),
            )
            val sheetShape = if (useBottomSheet) {
                RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
            } else {
                RoundedCornerShape(28.dp)
            }
            val maxHeightFraction = if (isLandscape) 0.88f else 0.82f
            val maxHeightDp = (configuration.screenHeightDp * maxHeightFraction).dp

            Surface(
                modifier = Modifier
                    .animateEnterExit(
                        enter = if (useBottomSheet) {
                            slideInVertically(
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                initialOffsetY = { it },
                            )
                        } else {
                            scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ) + fadeIn(tween(180))
                        },
                        exit = if (useBottomSheet) {
                            slideOutVertically(
                                animationSpec = tween(180),
                                targetOffsetY = { it },
                            )
                        } else {
                            scaleOut(
                                targetScale = 0.94f,
                                animationSpec = tween(150),
                            ) + fadeOut(tween(150))
                        },
                    )
                    .then(
                        if (useBottomSheet) {
                            Modifier
                                .statusBarsPadding()
                                .imePadding()
                                .fillMaxWidth()
                        } else {
                            Modifier
                                .windowInsetsPadding(horizontalSafeInsets)
                                .statusBarsPadding()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(horizontal = 24.dp, vertical = 16.dp)
                                .widthIn(min = 300.dp, max = 480.dp)
                                .fillMaxWidth()
                        }
                    )
                        .heightIn(max = maxHeightDp)
                        .graphicsLayer {
                            if (useBottomSheet) {
                                val scale = lerp(1f, 0.94f, currentProgress)
                                scaleX = scale
                                scaleY = scale
                                translationY = 48.dp.toPx() * currentProgress
                                alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentProgress)
                            } else {
                                val scale = lerp(1f, PredictiveBackDefaults.DialogMinScale, currentProgress)
                                scaleX = scale
                                scaleY = scale
                                translationX = direction * PredictiveBackDefaults.DialogMaxShift.toPx() * currentProgress
                                alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentProgress)
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = sheetShape,
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = AlertDialogDefaults.TonalElevation,
                    shadowElevation = 8.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(if (useBottomSheet) Modifier.navigationBarsPadding() else Modifier)
                            .verticalScroll(rememberScrollState())
                            .padding(
                                start = 24.dp,
                                end = 24.dp,
                                top = if (useBottomSheet) 12.dp else 22.dp,
                                bottom = 20.dp,
                            ),
                    ) {
                        if (useBottomSheet) {
                            Box(
                                modifier = Modifier
                                    .align(Alignment.CenterHorizontally)
                                    .padding(bottom = 14.dp)
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                            )
                        }
                        content()
                    }
                }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FavoriteFilterSheetOverlay(
    visible: Boolean,
    tags: List<FavoriteTag>,
    selectedTagId: Long?,
    availablePlatforms: List<FavoritePlatformOption>,
    selectedExtensionId: Long?,
    onSelectTag: (Long?) -> Unit,
    onCreateTag: () -> Unit,
    onEditTag: (FavoriteTag) -> Unit,
    onSelectPlatform: (Long?) -> Unit,
    onDismiss: () -> Unit,
) {
    FavoriteAdaptiveOverlay(
        visible = visible,
        onDismiss = onDismiss,
        preferBottomSheetOnCompact = true,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(R.string.favorite_custom_tags),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FilledTonalButton(
                    onClick = onCreateTag,
                    shape = CircleShape,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    modifier = Modifier.height(34.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Add,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(
                        text = stringResource(R.string.favorite_new_tag),
                        style = MaterialTheme.typography.labelMedium,
                    )
                }
            }

            FlowRow(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                tags.forEach { tag ->
                    val selected = selectedTagId == tag.tagId
                    val container = if (selected) {
                        favoriteTagContainerColor(tag.colorToken)
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    }
                    val contentColor = if (selected) {
                        favoriteTagContentColor(tag.colorToken)
                    } else {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    }
                    Surface(
                        shape = CircleShape,
                        color = container,
                        border = if (selected) BorderStroke(1.5.dp, contentColor.copy(alpha = 0.45f)) else null,
                        modifier = Modifier
                            .clip(CircleShape)
                            .clickable { onSelectTag(tag.tagId) },
                    ) {
                        Row(
                            modifier = Modifier.padding(start = 12.dp, end = 6.dp, top = 7.dp, bottom = 7.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(text = tag.emoji, fontSize = 15.sp)
                            Text(
                                text = if (tag.itemCount > 0) "${tag.name} ${tag.itemCount}" else tag.name,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                                color = contentColor,
                            )
                            IconButton(
                                onClick = { onEditTag(tag) },
                                modifier = Modifier.size(24.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Edit,
                                    contentDescription = stringResource(R.string.favorite_edit_tag),
                                    tint = contentColor.copy(alpha = 0.75f),
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                }
            }

            if (availablePlatforms.size > 1) {
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))
                Text(
                    text = stringResource(R.string.favorite_platform_filter),
                    style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                FlowRow(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FilterChip(
                        selected = selectedExtensionId == null,
                        onClick = { onSelectPlatform(null) },
                        shape = CircleShape,
                        label = { Text(stringResource(R.string.favorite_all_platforms)) },
                    )
                    availablePlatforms.forEach { platform ->
                        FilterChip(
                            selected = selectedExtensionId == platform.extensionId,
                            onClick = { onSelectPlatform(platform.extensionId) },
                            shape = CircleShape,
                            label = { Text(platform.name) },
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FavoriteTagPickerBottomSheet(
    visible: Boolean,
    allTags: List<FavoriteTag>,
    initialSelectedTagIds: Set<Long>,
    onConfirm: (Set<Long>) -> Unit,
    onCreateNewTag: () -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedIds by remember(initialSelectedTagIds, visible) { mutableStateOf(initialSelectedTagIds) }

    FavoriteAdaptiveOverlay(
        visible = visible,
        onDismiss = onDismiss,
        preferBottomSheetOnCompact = true,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = stringResource(R.string.favorite_manage_tags),
                style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface,
            )
            FilledTonalButton(
                onClick = onCreateNewTag,
                shape = CircleShape,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                modifier = Modifier.height(36.dp),
            ) {
                Icon(
                    imageVector = Icons.Outlined.Add,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(R.string.favorite_new_tag))
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        FlowRow(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            allTags.forEach { tag ->
                val selected = tag.tagId in selectedIds
                val bg = if (selected) {
                    favoriteTagContainerColor(tag.colorToken)
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                }
                val fg = if (selected) {
                    favoriteTagContentColor(tag.colorToken)
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                }
                Surface(
                    shape = CircleShape,
                    color = bg,
                    border = if (selected) {
                        BorderStroke(1.5.dp, fg.copy(alpha = 0.45f))
                    } else {
                        null
                    },
                    modifier = Modifier
                        .clip(CircleShape)
                        .clickable {
                            selectedIds = if (selected) {
                                selectedIds - tag.tagId
                            } else {
                                selectedIds + tag.tagId
                            }
                        },
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(text = tag.emoji, fontSize = 15.sp)
                        Text(
                            text = tag.name,
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                            color = fg,
                        )
                        if (selected) {
                            Icon(
                                imageVector = Icons.Outlined.Check,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onConfirm(selectedIds)
                    onDismiss()
                },
                shape = CircleShape,
            ) {
                Text(text = stringResource(R.string.confirm))
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun FavoriteTagEditorDialog(
    visible: Boolean,
    editingTag: FavoriteTag?,
    onConfirm: (name: String, emoji: String, colorToken: Int) -> Unit,
    onDelete: ((Long) -> Unit)? = null,
    onDismiss: () -> Unit,
) {
    var name by remember(editingTag, visible) { mutableStateOf(editingTag?.name.orEmpty()) }
    var emoji by remember(editingTag, visible) { mutableStateOf(editingTag?.emoji ?: "🏷️") }
    var colorToken by remember(editingTag, visible) { mutableIntStateOf(editingTag?.colorToken ?: 0) }
    var confirmDelete by remember(editingTag, visible) { mutableStateOf(false) }

    FavoriteAdaptiveOverlay(
        visible = visible,
        onDismiss = {
            if (confirmDelete) confirmDelete = false else onDismiss()
        },
        preferBottomSheetOnCompact = false,
    ) {
        if (confirmDelete && editingTag != null) {
            Text(
                text = stringResource(R.string.favorite_action_delete),
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.favorite_tag_delete_confirm, editingTag.name),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.height(20.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = { confirmDelete = false }) {
                    Text(text = stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                TextButton(
                    onClick = {
                        onDelete?.invoke(editingTag.tagId)
                        confirmDelete = false
                        onDismiss()
                    },
                ) {
                    Text(
                        text = stringResource(R.string.favorite_action_delete),
                        color = MaterialTheme.colorScheme.error,
                    )
                }
            }
        } else {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(
                        if (editingTag == null) R.string.favorite_new_tag else R.string.favorite_edit_tag
                    ),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (editingTag != null && onDelete != null) {
                    TextButton(onClick = { confirmDelete = true }) {
                        Icon(
                            imageVector = Icons.Outlined.DeleteOutline,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text(
                            text = stringResource(R.string.favorite_action_delete),
                            color = MaterialTheme.colorScheme.error,
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                OutlinedTextField(
                    value = name,
                    onValueChange = { if (it.length <= 20) name = it },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text(stringResource(R.string.favorite_tag_name_hint)) },
                    leadingIcon = {
                        Text(text = emoji, fontSize = 18.sp)
                    },
                )

                Text(
                    text = stringResource(R.string.favorite_tag_emoji_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    FavoriteTagEmojiPresets.forEach { preset ->
                        val selected = emoji == preset
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(
                                    if (selected) favoriteTagContainerColor(colorToken)
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable { emoji = preset },
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(text = preset, fontSize = 18.sp)
                        }
                    }
                }

                Text(
                    text = stringResource(R.string.favorite_tag_color_label),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    (0..5).forEach { token ->
                        val selected = colorToken == token
                        val swatch = favoriteTagContainerColor(token)
                        Box(
                            modifier = Modifier
                                .size(32.dp)
                                .clip(CircleShape)
                                .background(swatch)
                                .then(
                                    if (selected) {
                                        Modifier.border(
                                            width = 2.dp,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            shape = CircleShape,
                                        )
                                    } else {
                                        Modifier
                                    }
                                )
                                .clickable { colorToken = token },
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Icon(
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = null,
                                    tint = favoriteTagContentColor(token),
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(20.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
            ) {
                TextButton(onClick = onDismiss) {
                    Text(text = stringResource(R.string.cancel))
                }
                Spacer(modifier = Modifier.width(8.dp))
                Button(
                    enabled = name.trim().isNotEmpty(),
                    onClick = {
                        onConfirm(name.trim(), emoji, colorToken)
                        onDismiss()
                    },
                    shape = CircleShape,
                ) {
                    Text(text = stringResource(R.string.confirm))
                }
            }
        }
    }
}

@Composable
fun FavoriteNoteEditorDialog(
    visible: Boolean,
    initialNote: String,
    onConfirm: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var noteText by remember(initialNote, visible) { mutableStateOf(initialNote) }

    FavoriteAdaptiveOverlay(
        visible = visible,
        onDismiss = onDismiss,
        preferBottomSheetOnCompact = false,
    ) {
        Text(
            text = stringResource(
                if (initialNote.isBlank()) R.string.favorite_action_add_note else R.string.favorite_action_edit_note
            ),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.height(14.dp))
        OutlinedTextField(
            value = noteText,
            onValueChange = { if (it.length <= 500) noteText = it },
            modifier = Modifier.fillMaxWidth(),
            minLines = 3,
            maxLines = 6,
            shape = RoundedCornerShape(16.dp),
            placeholder = { Text(stringResource(R.string.favorite_note_hint)) },
        )
        Spacer(modifier = Modifier.height(20.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.End,
        ) {
            TextButton(onClick = onDismiss) {
                Text(text = stringResource(R.string.cancel))
            }
            Spacer(modifier = Modifier.width(8.dp))
            Button(
                onClick = {
                    onConfirm(noteText)
                    onDismiss()
                },
                shape = CircleShape,
            ) {
                Text(text = stringResource(R.string.confirm))
            }
        }
    }
}
