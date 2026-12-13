package com.ojhdtapp.parabox.ui.setting

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.defaultMinSize
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.theme.LocalDarkTheme

/**
 * Position of an item inside a Material 3 Expressive segmented settings group.
 */
enum class SettingGroupPosition {
    SINGLE,
    TOP,
    MIDDLE,
    BOTTOM,
}

fun settingGroupPosition(index: Int, count: Int): SettingGroupPosition = when {
    count <= 1 -> SettingGroupPosition.SINGLE
    index <= 0 -> SettingGroupPosition.TOP
    index >= count - 1 -> SettingGroupPosition.BOTTOM
    else -> SettingGroupPosition.MIDDLE
}

private val SettingOuterRadius = 24.dp
private val SettingInnerRadius = 4.dp
val SettingGroupItemGap = 2.dp

fun settingCardShape(position: SettingGroupPosition): RoundedCornerShape = when (position) {
    SettingGroupPosition.SINGLE -> RoundedCornerShape(SettingOuterRadius)
    SettingGroupPosition.TOP -> RoundedCornerShape(
        topStart = SettingOuterRadius,
        topEnd = SettingOuterRadius,
        bottomStart = SettingInnerRadius,
        bottomEnd = SettingInnerRadius,
    )
    SettingGroupPosition.MIDDLE -> RoundedCornerShape(SettingInnerRadius)
    SettingGroupPosition.BOTTOM -> RoundedCornerShape(
        topStart = SettingInnerRadius,
        topEnd = SettingInnerRadius,
        bottomStart = SettingOuterRadius,
        bottomEnd = SettingOuterRadius,
    )
}

fun settingCardShape(index: Int, count: Int): RoundedCornerShape =
    settingCardShape(settingGroupPosition(index, count))

object SettingExpressiveColors {
    @Composable
    fun pageContainerColor(): Color {
        val isDark = LocalDarkTheme.current
        return if (isDark) {
            MaterialTheme.colorScheme.surface
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    }

    @Composable
    fun cardContainerColor(): Color {
        val isDark = LocalDarkTheme.current
        return if (isDark) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surfaceContainerLowest
        }
    }

    @Composable
    fun splitDetailPaneColor(): Color {
        val isDark = LocalDarkTheme.current
        return if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerLow
        } else {
            MaterialTheme.colorScheme.surfaceContainer
        }
    }

    @Composable
    fun navButtonContainerColor(): Color {
        val isDark = LocalDarkTheme.current
        return if (isDark) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerHighest
        }
    }
}

@Composable
fun ExpressiveBackIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    contentDescription: String = stringResource(R.string.back),
) {
    FilledTonalIconButton(
        onClick = onClick,
        modifier = modifier.size(40.dp),
        shape = CircleShape,
        colors = IconButtonDefaults.filledTonalIconButtonColors(
            containerColor = SettingExpressiveColors.navButtonContainerColor(),
            contentColor = MaterialTheme.colorScheme.onSurface,
        ),
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
            contentDescription = contentDescription,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingDetailScaffold(
    title: String,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    modifier: Modifier = Modifier,
    showBackInSplit: Boolean = false,
    snackbarHost: @Composable () -> Unit = {},
    actions: @Composable RowScope.() -> Unit = {},
    splitActions: (@Composable RowScope.() -> Unit)? = null,
    content: @Composable (PaddingValues) -> Unit,
) {
    val pageBg = SettingExpressiveColors.pageContainerColor()
    if (layoutType == LayoutType.SPLIT) {
        val paneBg = SettingExpressiveColors.splitDetailPaneColor()
        Surface(
            modifier = modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical)),
            color = paneBg,
            shape = RoundedCornerShape(28.dp),
        ) {
            Scaffold(
                containerColor = paneBg,
                snackbarHost = snackbarHost,
                contentWindowInsets = WindowInsets(0, 0, 0, 0),
            ) { innerPadding ->
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 24.dp, bottom = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (showBackInSplit) {
                            ExpressiveBackIconButton(onClick = onNavigateBack)
                        }
                        Text(
                            modifier = Modifier.weight(1f),
                            color = MaterialTheme.colorScheme.onSurface,
                            text = title,
                            style = MaterialTheme.typography.headlineMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (splitActions != null) {
                            splitActions()
                        } else {
                            actions()
                        }
                    }
                    Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                        content(PaddingValues(bottom = 24.dp))
                    }
                }
            }
        }
    } else {
        val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
        Scaffold(
            modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
            containerColor = pageBg,
            snackbarHost = snackbarHost,
            contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            modifier = Modifier.padding(start = 8.dp),
                            text = title,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        ExpressiveBackIconButton(
                            modifier = Modifier.padding(start = 12.dp),
                            onClick = onNavigateBack,
                        )
                    },
                    actions = actions,
                    windowInsets = WindowInsets.statusBars.only(WindowInsetsSides.Top),
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = pageBg,
                        scrolledContainerColor = pageBg,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                        actionIconContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                    scrollBehavior = scrollBehavior,
                )
            },
        ) { innerPadding ->
            content(innerPadding)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SettingItem(
    modifier: Modifier = Modifier,
    title: String,
    subTitle: String? = null,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    selected: Boolean,
    layoutType: LayoutType,
    disabled: Boolean = false,
    clickableOnly: Boolean = false,
    position: SettingGroupPosition = SettingGroupPosition.SINGLE,
    applyHorizontalPadding: Boolean = true,
    applyBottomGap: Boolean = true,
    containerColor: Color = SettingExpressiveColors.cardContainerColor(),
    onLongClick: () -> Unit = {},
    onClick: () -> Unit,
) {
    val targetTopRadius = if (selected && layoutType == LayoutType.SPLIT) {
        SettingOuterRadius
    } else {
        when (position) {
            SettingGroupPosition.SINGLE, SettingGroupPosition.TOP -> SettingOuterRadius
            SettingGroupPosition.MIDDLE, SettingGroupPosition.BOTTOM -> SettingInnerRadius
        }
    }
    val targetBottomRadius = if (selected && layoutType == LayoutType.SPLIT) {
        SettingOuterRadius
    } else {
        when (position) {
            SettingGroupPosition.SINGLE, SettingGroupPosition.BOTTOM -> SettingOuterRadius
            SettingGroupPosition.TOP, SettingGroupPosition.MIDDLE -> SettingInnerRadius
        }
    }
    val animatedTopRadius by animateDpAsState(
        targetValue = targetTopRadius,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "settingItemTopRadius",
    )
    val animatedBottomRadius by animateDpAsState(
        targetValue = targetBottomRadius,
        animationSpec = spring(dampingRatio = 0.8f, stiffness = 420f),
        label = "settingItemBottomRadius",
    )
    val shape = RoundedCornerShape(
        topStart = animatedTopRadius,
        topEnd = animatedTopRadius,
        bottomStart = animatedBottomRadius,
        bottomEnd = animatedBottomRadius,
    )
    val targetColor = if (selected) {
        MaterialTheme.colorScheme.secondaryContainer
    } else {
        containerColor
    }
    val animatedContainerColor by animateColorAsState(
        targetValue = targetColor,
        animationSpec = tween(durationMillis = 180),
        label = "settingItemContainerColor",
    )
    val bottomGap = if (applyBottomGap) {
        when (position) {
            SettingGroupPosition.TOP, SettingGroupPosition.MIDDLE -> SettingGroupItemGap
            SettingGroupPosition.SINGLE, SettingGroupPosition.BOTTOM -> 0.dp
        }
    } else {
        0.dp
    }
    val titleColor = when {
        disabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        selected -> MaterialTheme.colorScheme.onSecondaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }
    val subtitleColor = when {
        disabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.38f)
        selected -> MaterialTheme.colorScheme.onSecondaryContainer.copy(alpha = 0.8f)
        else -> MaterialTheme.colorScheme.onSurfaceVariant
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .then(if (applyHorizontalPadding) Modifier.padding(horizontal = 16.dp) else Modifier)
            .padding(bottom = bottomGap)
            .clip(shape)
            .combinedClickable(
                enabled = !disabled,
                onClick = onClick,
                onLongClick = if (!clickableOnly) onLongClick else null,
            ),
        shape = shape,
        color = animatedContainerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .defaultMinSize(minHeight = 68.dp)
                .padding(horizontal = 20.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (leadingIcon != null) {
                leadingIcon()
                Spacer(modifier = Modifier.width(16.dp))
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(
                        fontSize = 17.sp,
                        lineHeight = 23.sp,
                        fontWeight = FontWeight.Normal,
                    ),
                    color = titleColor,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
                if (subTitle != null) {
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = subTitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = subtitleColor,
                    )
                }
            }
            if (trailingIcon != null) {
                Spacer(modifier = Modifier.width(16.dp))
                trailingIcon()
            }
        }
    }
}

@Composable
fun SettingHeader(
    modifier: Modifier = Modifier,
    text: String,
    isFirst: Boolean = false,
) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.primary,
        style = MaterialTheme.typography.titleSmall.copy(
            fontWeight = FontWeight.Medium,
        ),
        modifier = modifier.padding(
            start = 24.dp,
            top = if (isFirst) 12.dp else 22.dp,
            end = 24.dp,
            bottom = 8.dp,
        ),
    )
}
