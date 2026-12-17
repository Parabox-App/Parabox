package com.ojhdtapp.parabox.ui.navigation.suite

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Extension
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.lerp
import androidx.graphics.shapes.Morph
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.menu.MenuPageEvent
import com.ojhdtapp.parabox.ui.navigation.MenuTab
import com.ojhdtapp.parabox.ui.theme.MorphPolygonShape

private val MinimumExpandedItemHeight = 56.dp
private val CollapsedItemHeight = 48.dp
private val CapsulePadding = 4.dp
private val BottomMargin = 12.dp

@Composable
private fun tabLabelHeight(): Dp = with(LocalDensity.current) {
    MaterialTheme.typography.labelSmall.lineHeight.toDp()
}

private fun expandedItemHeight(labelHeight: Dp) = maxOf(MinimumExpandedItemHeight, labelHeight + 32.dp)

@Composable
internal fun floatingBottomBarClearance(): Dp =
    expandedItemHeight(tabLabelHeight()) + CapsulePadding * 2 + BottomMargin

internal val LocalBottomBarClearance = staticCompositionLocalOf { 0.dp }

internal fun PaddingValues.withBottomBarClearance(clearance: Dp): PaddingValues {
    if (clearance == 0.dp) return this
    val insets = this
    return object : PaddingValues by insets {
        override fun calculateBottomPadding() = insets.calculateBottomPadding() + clearance
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun Modifier.snackbarBottomBarPadding(): Modifier {
    val clearance by animateDpAsState(
        targetValue = LocalBottomBarClearance.current,
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "snackbar_bottom_bar_clearance",
    )
    return this.padding(bottom = clearance.coerceAtLeast(0.dp))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun FloatingMenuNavigationBar(
    currentTab: MenuTab,
    unreadCount: Int,
    collapsed: Boolean,
    enabled: Boolean,
    onSelectTab: (MenuTab) -> Unit,
    onOpenSearch: () -> Unit = {},
    onOpenFavorites: () -> Unit = {},
    onOpenExtensions: () -> Unit = {},
    onEvent: (MenuPageEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    var fabMenuExpanded by rememberSaveable { mutableStateOf(false) }

    LaunchedEffect(collapsed, enabled) {
        if (collapsed || !enabled) {
            fabMenuExpanded = false
        }
    }

    BackHandler(enabled = fabMenuExpanded) {
        fabMenuExpanded = false
    }

    val collapseProgress by animateFloatAsState(
        targetValue = if (collapsed && !fabMenuExpanded) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "bottom navigation collapse",
    )
    val clampedCollapse = collapseProgress.coerceIn(0f, 1f)
    val labelHeight = tabLabelHeight()
    val expandedHeight = expandedItemHeight(labelHeight)
    val itemHeight = lerp(expandedHeight, CollapsedItemHeight, clampedCollapse)
    val groupGap = 8.dp
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter,
    ) {
        AnimatedVisibility(
            visible = fabMenuExpanded,
            enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(colors.scrim.copy(alpha = 0.28f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        fabMenuExpanded = false
                    },
            )
        }

        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .windowInsetsPadding(
                    WindowInsets.navigationBars.union(WindowInsets.displayCutout)
                        .only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                )
                .padding(bottom = BottomMargin),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val tabCount = MenuTab.entries.size
            val minimumTarget = 48.dp
            val capsuleGutters = CapsulePadding * 2 + groupGap
            val expandedActionSize = minOf(
                expandedHeight + CapsulePadding * 2,
                (maxWidth - minimumTarget * tabCount - capsuleGutters).coerceAtLeast(minimumTarget),
            )
            val actionSize = lerp(
                expandedActionSize,
                minOf(expandedActionSize, CollapsedItemHeight + CapsulePadding * 2),
                clampedCollapse,
            )
            val extraWidth = maxWidth - expandedActionSize - capsuleGutters
            val sideMargin = ((extraWidth - minimumTarget * tabCount) / 2).coerceIn(0.dp, 12.dp)
            val expandedWidth = ((extraWidth - sideMargin * 2) / tabCount).coerceIn(minimumTarget, 76.dp)
            val itemWidth = lerp(expandedWidth, minOf(expandedWidth, 56.dp), clampedCollapse)

            val totalBarWidth = itemWidth * tabCount + CapsulePadding * 2 + groupGap + actionSize

            Box(
                modifier = Modifier.width(totalBarWidth),
                contentAlignment = Alignment.BottomEnd,
            ) {
                // Expressive floating quick-action menu anchored directly above the + button
                AnimatedVisibility(
                    visible = fabMenuExpanded,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(bottom = expandedActionSize + 12.dp),
                    enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                        scaleIn(
                            initialScale = 0.86f,
                            transformOrigin = TransformOrigin(1f, 1f),
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) +
                        slideInVertically(animationSpec = motionScheme.fastSpatialSpec()) { it / 3 },
                    exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                        scaleOut(
                            targetScale = 0.86f,
                            transformOrigin = TransformOrigin(1f, 1f),
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) +
                        slideOutVertically(animationSpec = motionScheme.fastSpatialSpec()) { it / 4 },
                ) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        ExpressiveFabMenuPill(
                            icon = Icons.Outlined.Extension,
                            label = stringResource(R.string.msg_add_connection),
                            containerColor = colors.tertiaryContainer,
                            contentColor = colors.onTertiaryContainer,
                            onClick = {
                                fabMenuExpanded = false
                                onOpenExtensions()
                            },
                        )
                        ExpressiveFabMenuPill(
                            icon = Icons.Outlined.Bookmarks,
                            label = stringResource(R.string.favorites_title),
                            containerColor = colors.secondaryContainer,
                            contentColor = colors.onSecondaryContainer,
                            onClick = {
                                fabMenuExpanded = false
                                onOpenFavorites()
                            },
                        )
                        ExpressiveFabMenuPill(
                            icon = Icons.Outlined.Search,
                            label = stringResource(R.string.msg_search_parabox),
                            containerColor = colors.secondaryContainer,
                            contentColor = colors.onSecondaryContainer,
                            onClick = {
                                fabMenuExpanded = false
                                onOpenSearch()
                            },
                        )
                        ExpressiveFabMenuPill(
                            icon = Icons.Outlined.Edit,
                            label = stringResource(R.string.new_contact),
                            containerColor = colors.primaryContainer,
                            contentColor = colors.onPrimaryContainer,
                            onClick = {
                                fabMenuExpanded = false
                                onEvent(MenuPageEvent.OnFABClicked)
                            },
                        )
                    }
                }

                // Bottom floating bar row: navigation capsule + precisely aligned M3 Expressive FAB
                Row(
                    horizontalArrangement = Arrangement.spacedBy(groupGap),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Surface(
                        shape = CircleShape,
                        color = colors.surfaceContainerHigh,
                        shadowElevation = 4.dp,
                    ) {
                        Row(
                            modifier = Modifier.padding(CapsulePadding).selectableGroup(),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MenuTab.entries.forEach { tab ->
                                val selected = currentTab == tab
                                FloatingMenuTab(
                                    modifier = Modifier.width(itemWidth).height(itemHeight),
                                    title = stringResource(tab.labelResId()),
                                    icon = tab.icon(selected),
                                    selected = selected,
                                    enabled = enabled,
                                    labelHeight = labelHeight,
                                    labelVisibility = (1f - clampedCollapse).coerceIn(0f, 1f),
                                    unreadCount = if (tab == MenuTab.Message) unreadCount else 0,
                                    onClick = {
                                        fabMenuExpanded = false
                                        onEvent(MenuPageEvent.OnBarItemClicked(selected))
                                        onSelectTab(tab)
                                    },
                                )
                            }
                        }
                    }

                    ExpressiveMorphActionButton(
                        size = actionSize,
                        expanded = fabMenuExpanded,
                        enabled = enabled,
                        onClick = { fabMenuExpanded = !fabMenuExpanded },
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveMorphActionButton(
    size: Dp,
    expanded: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val colors = MaterialTheme.colorScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val morph = remember {
        Morph(MaterialShapes.Cookie7Sided, MaterialShapes.Circle)
    }
    val morphProgress by animateFloatAsState(
        targetValue = if (expanded) 1f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "floating_fab_morph",
    )
    val buttonShape = remember(morph, morphProgress) {
        MorphPolygonShape(morph, morphProgress.coerceIn(0f, 1f))
    }
    val containerColor by animateColorAsState(
        targetValue = if (expanded) colors.primary else colors.primaryContainer,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "floating_fab_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (expanded) colors.onPrimary else colors.onPrimaryContainer,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "floating_fab_fg",
    )
    val iconRotation by animateFloatAsState(
        targetValue = if (expanded) 45f else 0f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "floating_fab_rotation",
    )
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.92f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "floating_fab_press_scale",
    )

    Surface(
        onClick = onClick,
        enabled = enabled,
        interactionSource = interactionSource,
        modifier = Modifier
            .size(size)
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .semantics { role = Role.Button },
        shape = buttonShape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 4.dp,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Outlined.Add,
                contentDescription = stringResource(R.string.new_contact),
                modifier = Modifier.graphicsLayer {
                    rotationZ = iconRotation
                },
            )
        }
    }
}

@Composable
private fun ExpressiveFabMenuPill(
    icon: ImageVector,
    label: String,
    containerColor: Color,
    contentColor: Color,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = containerColor,
        contentColor = contentColor,
        shadowElevation = 4.dp,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 18.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(20.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun FloatingMenuTab(
    modifier: Modifier,
    title: String,
    icon: ImageVector,
    selected: Boolean,
    enabled: Boolean,
    labelHeight: Dp,
    labelVisibility: Float,
    unreadCount: Int,
    onClick: () -> Unit,
) {
    val colors = MaterialTheme.colorScheme
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()

    val indicatorColor by animateColorAsState(
        targetValue = if (selected) colors.secondaryContainer else Color.Transparent,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "floating_tab_indicator_color",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) colors.onSecondaryContainer else colors.onSurfaceVariant,
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "floating_tab_content_color",
    )
    val indicatorScale by animateFloatAsState(
        targetValue = if (selected) 1f else 0.72f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "floating_tab_indicator_scale",
    )
    val iconScale by animateFloatAsState(
        targetValue = when {
            isPressed -> 0.9f
            selected -> 1.08f
            else -> 1f
        },
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "floating_tab_icon_scale",
    )

    val unreadDescription = if (unreadCount > 0) {
        "${stringResource(R.string.unread)}: $unreadCount"
    } else {
        null
    }

    Box(modifier = modifier) {
        // Expressive spring-scaled active pill indicator
        Box(
            modifier = Modifier
                .matchParentSize()
                .graphicsLayer {
                    scaleX = indicatorScale
                    scaleY = indicatorScale
                }
                .background(
                    color = indicatorColor,
                    shape = CircleShape,
                ),
        )
        // Clip the interaction layer only, so the unread badge can overhang the tab.
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(CircleShape)
                .selectable(
                    selected = selected,
                    enabled = enabled,
                    role = Role.Tab,
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onClick,
                )
                .semantics {
                    contentDescription = title
                    unreadDescription?.let { stateDescription = it }
                },
        )
        Column(
            modifier = Modifier.matchParentSize().clearAndSetSemantics {},
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            BadgedBox(badge = {
                if (unreadCount > 0) {
                    Badge(containerColor = colors.primary, contentColor = colors.onPrimary) {
                        Text(if (unreadCount > 99) "99+" else unreadCount.toString())
                    }
                }
            }) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = contentColor,
                    modifier = Modifier.graphicsLayer {
                        scaleX = iconScale
                        scaleY = iconScale
                    },
                )
            }

            if (labelVisibility > 0f) {
                Box(Modifier.height(labelHeight * labelVisibility).clipToBounds()) {
                    Text(
                        text = title,
                        modifier = Modifier
                            .wrapContentHeight(Alignment.Top, unbounded = true)
                            .graphicsLayer { alpha = labelVisibility }
                            .clearAndSetSemantics {},
                        color = contentColor,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
}
