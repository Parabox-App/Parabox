package com.ojhdtapp.parabox.ui.setting

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.HelpOutline
import androidx.compose.material.icons.automirrored.outlined.Label
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.EditNotifications
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.Science
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeTopAppBar
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.common.LayoutType

private data class SettingCategoryEntry(
    val key: String,
    val setting: Setting,
    val titleResId: Int,
    val icon: ImageVector,
    val contentDescription: String,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingPage(
    modifier: Modifier = Modifier,
    layoutType: LayoutType,
    selectedCategory: Setting,
    onSelectCategory: (Setting) -> Unit,
    onExitSettings: () -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()
    val pageBg = SettingExpressiveColors.pageContainerColor()
    val isSplit = layoutType == LayoutType.SPLIT

    val categoryGroups = remember {
        listOf(
            listOf(
                SettingCategoryEntry("cat_general", Setting.GENERAL, R.string.setting_category_general, Icons.Outlined.Settings, "general settings"),
                SettingCategoryEntry("cat_extension", Setting.ADDONS, R.string.setting_category_extension, Icons.Outlined.LibraryAdd, "extension settings"),
                SettingCategoryEntry("cat_labels", Setting.LABELS, R.string.setting_category_labels, Icons.AutoMirrored.Outlined.Label, "label settings"),
            ),
            listOf(
                SettingCategoryEntry("cat_appearance", Setting.APPEARANCE, R.string.setting_category_appearance, Icons.Outlined.Palette, "interface settings"),
                SettingCategoryEntry("cat_notification", Setting.NOTIFICATION, R.string.notification, Icons.Outlined.EditNotifications, "notification settings"),
            ),
            listOf(
                SettingCategoryEntry("cat_storage", Setting.STORAGE, R.string.setting_category_storage, Icons.Outlined.Storage, "storage settings"),
                SettingCategoryEntry("cat_cloud", Setting.CLOUD, R.string.cloud_service, Icons.Outlined.Cloud, "cloud settings"),
            ),
            listOf(
                SettingCategoryEntry("cat_experimental", Setting.EXPERIMENTAL, R.string.setting_category_experimental, Icons.Outlined.Science, "experimental settings"),
                SettingCategoryEntry("cat_help", Setting.HELP, R.string.support, Icons.AutoMirrored.Outlined.HelpOutline, "support settings"),
            ),
        )
    }

    Scaffold(
        modifier = modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = if (!isSplit) pageBg else Color.Transparent,
        contentWindowInsets = WindowInsets.navigationBars.only(WindowInsetsSides.Bottom),
        topBar = {
            MaterialTheme(
                typography = MaterialTheme.typography.copy(
                    headlineMedium = MaterialTheme.typography.displaySmall,
                ),
            ) {
                LargeTopAppBar(
                    title = {
                        Text(
                            text = stringResource(R.string.settings),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        ExpressiveBackIconButton(
                            modifier = Modifier.padding(start = 12.dp),
                            onClick = onExitSettings,
                        )
                    },
                    windowInsets = WindowInsets.statusBars.only(WindowInsetsSides.Top),
                    scrollBehavior = scrollBehavior,
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = pageBg,
                        scrolledContainerColor = pageBg,
                        titleContentColor = MaterialTheme.colorScheme.onSurface,
                        navigationIconContentColor = MaterialTheme.colorScheme.onSurface,
                    ),
                )
            }
        },
    ) { innerPadding ->
        LazyColumn(
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 8.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
        ) {
            categoryGroups.forEachIndexed { groupIndex, group ->
                group.forEachIndexed { itemIndex, entry ->
                    item(key = entry.key) {
                        val selected = isSplit && selectedCategory == entry.setting
                        val prevSelected = isSplit && itemIndex > 0 && selectedCategory == group[itemIndex - 1].setting
                        val nextSelected = isSplit && itemIndex < group.lastIndex && selectedCategory == group[itemIndex + 1].setting
                        val topRounded = selected || itemIndex == 0 || prevSelected
                        val bottomRounded = selected || itemIndex == group.lastIndex || nextSelected
                        val position = when {
                            topRounded && bottomRounded -> SettingGroupPosition.SINGLE
                            topRounded -> SettingGroupPosition.TOP
                            bottomRounded -> SettingGroupPosition.BOTTOM
                            else -> SettingGroupPosition.MIDDLE
                        }
                        val hasNextInGroup = itemIndex < group.lastIndex
                        SettingItem(
                            modifier = if (hasNextInGroup) {
                                Modifier.padding(bottom = SettingGroupItemGap)
                            } else {
                                Modifier
                            },
                            title = stringResource(entry.titleResId),
                            leadingIcon = {
                                SettingCategoryIconBadge(
                                    icon = entry.icon,
                                    contentDescription = entry.contentDescription,
                                    selected = selected,
                                )
                            },
                            selected = selected,
                            layoutType = layoutType,
                            position = position,
                            applyBottomGap = false,
                        ) {
                            onSelectCategory(entry.setting)
                        }
                    }
                }
                if (groupIndex < categoryGroups.lastIndex) {
                    item(key = "spacer_$groupIndex") {
                        Spacer(modifier = Modifier.height(14.dp))
                    }
                }
            }
        }
    }
}

@Composable
private fun SettingCategoryIconBadge(
    icon: ImageVector,
    contentDescription: String,
    selected: Boolean,
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(
                if (selected) {
                    MaterialTheme.colorScheme.primary
                } else {
                    MaterialTheme.colorScheme.surfaceContainerHigh
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            modifier = Modifier.size(20.dp),
            imageVector = icon,
            contentDescription = contentDescription,
            tint = if (selected) {
                MaterialTheme.colorScheme.onPrimary
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        )
    }
}
