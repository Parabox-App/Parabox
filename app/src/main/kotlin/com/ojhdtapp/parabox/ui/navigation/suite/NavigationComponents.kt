package com.ojhdtapp.parabox.ui.navigation.suite

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.automirrored.outlined.MenuOpen
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Work
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Bookmarks
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.WorkOutline
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.ShortNavigationBar
import androidx.compose.material3.ShortNavigationBarDefaults
import androidx.compose.material3.ShortNavigationBarItem
import androidx.compose.material3.Text
import androidx.compose.material3.WideNavigationRail
import androidx.compose.material3.WideNavigationRailDefaults
import androidx.compose.material3.WideNavigationRailItem
import androidx.compose.material3.WideNavigationRailValue
import androidx.compose.material3.rememberWideNavigationRailState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.rememberCoroutineScope
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.menu.MenuNavigationType
import com.ojhdtapp.parabox.ui.menu.MenuPageEvent
import com.ojhdtapp.parabox.ui.navigation.MenuTab

internal val ClassicBottomBarHeight = 80.dp

internal fun MenuTab.labelResId(): Int = when (this) {
    MenuTab.Message -> R.string.conversation
    MenuTab.File -> R.string.work
    MenuTab.Contact -> R.string.contact_person
}

internal fun MenuTab.icon(selected: Boolean) = when (this) {
    MenuTab.Message -> if (selected) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat
    MenuTab.File -> if (selected) Icons.Filled.Work else Icons.Outlined.WorkOutline
    MenuTab.Contact -> if (selected) Icons.Filled.Contacts else Icons.Outlined.Contacts
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ClassicMenuNavigationBar(
    currentTab: MenuTab,
    unreadCount: Int,
    enabled: Boolean,
    onSelectTab: (MenuTab) -> Unit,
    onEvent: (MenuPageEvent) -> Unit,
) {
    ShortNavigationBar(
        containerColor = MaterialTheme.colorScheme.surfaceContainer,
        windowInsets = ShortNavigationBarDefaults.windowInsets.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
        ),
    ) {
        MenuTab.entries.forEach { tab ->
            val selected = currentTab == tab
            val title = stringResource(tab.labelResId())
            ShortNavigationBarItem(
                selected = selected,
                enabled = enabled,
                onClick = {
                    onEvent(MenuPageEvent.OnBarItemClicked(selected))
                    onSelectTab(tab)
                },
                icon = {
                    BadgedBox(badge = {
                        if (tab == MenuTab.Message && unreadCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ) { Text(if (unreadCount > 99) "99+" else unreadCount.toString()) }
                        }
                    }) {
                        Icon(tab.icon(selected), contentDescription = title)
                    }
                },
                label = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    )
                },
            )
        }
    }
}

@Composable
fun MenuNavigationDrawerContent(
    modifier: Modifier = Modifier,
    currentTab: MenuTab,
    unreadCount: Int,
    favoriteCount: Int = 0,
    navigationType: MenuNavigationType,
    onSelectTab: (MenuTab) -> Unit,
    onOpenFavorites: () -> Unit = {},
    onOpenSettings: () -> Unit,
    onEvent: (event: MenuPageEvent) -> Unit,
) {
    val drawerItemColors = NavigationDrawerItemDefaults.colors(
        selectedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
        unselectedContainerColor = Color.Transparent,
        selectedIconColor = MaterialTheme.colorScheme.onSecondaryContainer,
        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedTextColor = MaterialTheme.colorScheme.onSecondaryContainer,
        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant,
        selectedBadgeColor = MaterialTheme.colorScheme.onSecondaryContainer,
        unselectedBadgeColor = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    Row(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 24.dp, end = 12.dp, top = 16.dp, bottom = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = stringResource(id = R.string.app_name),
            style = MaterialTheme.typography.titleLarge.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
        FilledTonalIconButton(
            modifier = Modifier.size(40.dp),
            shape = CircleShape,
            colors = IconButtonDefaults.filledTonalIconButtonColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            ),
            onClick = { onEvent(MenuPageEvent.OnMenuClick) },
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Outlined.MenuOpen,
                contentDescription = "menu_open",
                modifier = Modifier.size(20.dp),
            )
        }
    }

    ExtendedFloatingActionButton(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp)
            .height(56.dp),
        shape = RoundedCornerShape(20.dp),
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        onClick = { onEvent(MenuPageEvent.OnFABClicked) },
        elevation = FloatingActionButtonDefaults.elevation(
            defaultElevation = 0.dp,
            pressedElevation = 0.dp,
            focusedElevation = 0.dp,
            hoveredElevation = 0.dp,
        ),
    ) {
        Icon(
            imageVector = Icons.Outlined.Add,
            contentDescription = "add",
            modifier = Modifier.size(20.dp),
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = stringResource(id = R.string.new_contact),
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }

    Spacer(modifier = Modifier.height(20.dp))
    MenuTab.entries.forEach { tab ->
        val selected = currentTab == tab
        val title = stringResource(tab.labelResId())
        NavigationDrawerItem(
            modifier = Modifier
                .padding(horizontal = 12.dp, vertical = 2.dp)
                .height(56.dp),
            selected = selected,
            shape = CircleShape,
            colors = drawerItemColors,
            onClick = {
                onSelectTab(tab)
                onEvent(MenuPageEvent.OnDrawerItemClicked(false))
            },
            icon = {
                Icon(
                    imageVector = tab.icon(selected),
                    contentDescription = title,
                )
            },
            label = {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge.copy(
                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            badge = if (tab == MenuTab.Message && unreadCount > 0) {
                {
                    Badge(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                    ) {
                        Text(
                            text = if (unreadCount > 99) "99+" else "$unreadCount",
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            } else {
                null
            },
        )
    }

    HorizontalDivider(
        modifier = Modifier.padding(horizontal = 24.dp, vertical = 12.dp),
        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
    )
    NavigationDrawerItem(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .height(56.dp),
        shape = CircleShape,
        colors = drawerItemColors,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Bookmarks,
                contentDescription = stringResource(id = R.string.favorites_title),
            )
        },
        label = {
            Text(
                text = stringResource(id = R.string.favorites_title),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        badge = if (favoriteCount > 0) {
            {
                Badge(
                    containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                ) {
                    Text(
                        text = if (favoriteCount > 99) "99+" else "$favoriteCount",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.padding(horizontal = 4.dp),
                    )
                }
            }
        } else {
            null
        },
        selected = false,
        onClick = {
            onEvent(MenuPageEvent.OnDrawerItemClicked(false))
            onOpenFavorites()
        },
    )
    NavigationDrawerItem(
        modifier = Modifier
            .padding(horizontal = 12.dp, vertical = 2.dp)
            .height(56.dp),
        shape = CircleShape,
        colors = drawerItemColors,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Settings,
                contentDescription = stringResource(id = R.string.settings),
            )
        },
        label = {
            Text(
                text = stringResource(id = R.string.settings),
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        selected = false,
        onClick = {
            onEvent(MenuPageEvent.OnDrawerItemClicked(false))
            onOpenSettings()
        },
    )
    Spacer(modifier = Modifier.height(16.dp))
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun MenuNavigationRail(
    modifier: Modifier = Modifier,
    currentTab: MenuTab,
    unreadCount: Int,
    favoriteCount: Int = 0,
    onSelectTab: (MenuTab) -> Unit,
    onOpenFavorites: () -> Unit = {},
    onEvent: (event: MenuPageEvent) -> Unit,
) {
    val railState = rememberWideNavigationRailState()
    val coroutineScope = rememberCoroutineScope()
    val railExpanded = railState.targetValue == WideNavigationRailValue.Expanded

    WideNavigationRail(
        modifier = modifier,
        state = railState,
        windowInsets = WideNavigationRailDefaults.windowInsets.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Start),
        ),
        header = {
            androidx.compose.foundation.layout.Column(
                modifier = Modifier.padding(start = 16.dp, end = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
                horizontalAlignment = Alignment.Start,
            ) {
                IconButton(
                    modifier = Modifier.statusBarsPadding(),
                    onClick = {
                        coroutineScope.launch {
                            if (railExpanded) {
                                railState.collapse()
                            } else {
                                railState.expand()
                            }
                        }
                    },
                ) {
                    Icon(
                        imageVector = if (railExpanded) {
                            Icons.AutoMirrored.Outlined.MenuOpen
                        } else {
                            Icons.Outlined.Menu
                        },
                        contentDescription = "menu",
                    )
                }
                ExtendedFloatingActionButton(
                    expanded = railExpanded,
                    onClick = { onEvent(MenuPageEvent.OnFABClicked) },
                    icon = { Icon(imageVector = Icons.Outlined.Add, contentDescription = "add") },
                    text = {
                        Text(
                            text = stringResource(id = R.string.new_contact),
                            style = MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    },
                    elevation = FloatingActionButtonDefaults.elevation(
                        defaultElevation = 0.dp,
                        pressedElevation = 0.dp,
                    ),
                )
            }
        },
    ) {
        Spacer(modifier = Modifier.height(16.dp))
        MenuTab.entries.forEach { tab ->
            val selected = currentTab == tab
            val title = stringResource(tab.labelResId())
            WideNavigationRailItem(
                railExpanded = railExpanded,
                selected = selected,
                onClick = { onSelectTab(tab) },
                icon = {
                    BadgedBox(badge = {
                        if (tab == MenuTab.Message && unreadCount > 0) {
                            Badge(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ) {
                                Text(text = if (unreadCount > 99) "99+" else "$unreadCount")
                            }
                        }
                    }) {
                        Icon(
                            imageVector = tab.icon(selected),
                            contentDescription = title,
                        )
                    }
                },
                label = {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    )
                },
            )
        }
        Spacer(modifier = Modifier.height(8.dp))
        HorizontalDivider(
            modifier = Modifier.padding(horizontal = 24.dp),
            color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f),
        )
        Spacer(modifier = Modifier.height(8.dp))
        WideNavigationRailItem(
            railExpanded = railExpanded,
            selected = false,
            onClick = onOpenFavorites,
            icon = {
                BadgedBox(badge = {
                    if (favoriteCount > 0) {
                        Badge(
                            containerColor = MaterialTheme.colorScheme.tertiaryContainer,
                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                        ) {
                            Text(text = if (favoriteCount > 99) "99+" else "$favoriteCount")
                        }
                    }
                }) {
                    Icon(
                        imageVector = Icons.Outlined.Bookmarks,
                        contentDescription = stringResource(id = R.string.favorites_title),
                    )
                }
            },
            label = {
                Text(
                    text = stringResource(id = R.string.favorites_title),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
        )
    }
}
