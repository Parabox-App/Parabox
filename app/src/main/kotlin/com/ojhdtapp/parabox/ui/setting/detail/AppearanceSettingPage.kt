package com.ojhdtapp.parabox.ui.setting.detail

import android.app.LocaleManager
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.util.Log
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Group
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.window.PopupProperties
import androidx.core.os.LocaleListCompat
import androidx.graphics.shapes.Morph
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.parabox.ui.theme.AppFont
import com.ojhdtapp.parabox.ui.theme.AvatarShape
import com.ojhdtapp.parabox.ui.theme.ChineseFont
import com.ojhdtapp.parabox.ui.theme.FlavorFonts
import com.ojhdtapp.parabox.ui.theme.MorphPolygonShape
import com.ojhdtapp.parabox.ui.theme.Theme
import com.ojhdtapp.parabox.ui.theme.applyAppNightMode
import com.ojhdtapp.parabox.ui.theme.isTraditionalChineseHk
import me.saket.cascade.CascadeDropdownMenu

@Composable
fun AppearanceSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
    onRequestCropBackground: (Uri) -> Unit = {},
) {
    var showAvatarShapeSheet by remember { mutableStateOf(false) }
    Box(modifier = modifier.fillMaxSize()) {
        SettingDetailScaffold(
            modifier = Modifier.fillMaxSize(),
            title = stringResource(R.string.setting_category_appearance),
            layoutType = layoutType,
            onNavigateBack = onNavigateBack,
        ) { innerPadding ->
            Content(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    top = innerPadding.calculateTopPadding(),
                    bottom = innerPadding.calculateBottomPadding() + 24.dp,
                ),
                state = state,
                mainSharedState = mainSharedState,
                layoutType = layoutType,
                onEvent = onEvent,
                onMainSharedEvent = onMainSharedEvent,
                onRequestCropBackground = onRequestCropBackground,
                onOpenAvatarShapeSheet = { showAvatarShapeSheet = true },
            )
        }
        AvatarShapePickerOverlay(
            visible = showAvatarShapeSheet,
            selectedShape = mainSharedState.datastore.avatarShape,
            localAvatarUri = mainSharedState.datastore.localAvatarUri,
            localName = mainSharedState.datastore.localName,
            layoutType = layoutType,
            onSelect = { shape ->
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingString(
                        DataStoreKeys.SETTINGS_AVATAR_SHAPE,
                        shape.key,
                    )
                )
            },
            onDismiss = { showAvatarShapeSheet = false },
        )
    }
}

@Composable
private fun Content(
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
    onRequestCropBackground: (Uri) -> Unit,
    onOpenAvatarShapeSheet: () -> Unit,
) {
    val backgroundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onRequestCropBackground(uri)
        }
    }
    val hasCustomBackground = mainSharedState.datastore.chatBackgroundUri.isNotBlank()
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        item {
            SettingHeader(
                text = stringResource(R.string.user_interface_theme),
                isFirst = true,
            )
        }
        item {
            SettingItem(
                title = stringResource(R.string.user_interface_monet_title),
                subTitle = stringResource(R.string.user_interface_monet_subtitle_off),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableDynamicColor) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableDynamicColor,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR,
                        !mainSharedState.datastore.enableDynamicColor,
                    )
                )
            }
        }
        item {
            AnimatedVisibility(
                visible = !mainSharedState.datastore.enableDynamicColor,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Box {
                    var isMenuVisible by remember {
                        mutableStateOf(false)
                    }
                    CascadeDropdownMenu(
                        expanded = isMenuVisible,
                        onDismissRequest = { isMenuVisible = false },
                        offset = DpOffset(16.dp, 0.dp),
                        properties = PopupProperties(
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                            focusable = true,
                        ),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        Theme.entries.forEach {
                            androidx.compose.material3.DropdownMenuItem(
                                text = { Text(stringResource(id = it.nameResId)) },
                                onClick = {
                                    onMainSharedEvent(
                                        MainSharedEvent.UpdateSettingMenu(
                                            DataStoreKeys.SETTINGS_THEME,
                                            it.ordinal,
                                        )
                                    )
                                    isMenuVisible = false
                                },
                                leadingIcon = {
                                    Box(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(it.primaryColor)
                                    )
                                },
                            )
                        }
                    }
                    SettingItem(
                        title = stringResource(id = R.string.user_interface_color),
                        subTitle = stringResource(id = mainSharedState.datastore.theme.nameResId),
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.MIDDLE,
                    ) {
                        isMenuVisible = true
                    }
                }
            }
        }
        item {
            Box {
                val context = LocalContext.current
                var isMenuVisible by remember {
                    mutableStateOf(false)
                }
                CascadeDropdownMenu(
                    expanded = isMenuVisible,
                    onDismissRequest = { isMenuVisible = false },
                    offset = DpOffset(16.dp, 0.dp),
                    properties = PopupProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                        focusable = true,
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    DataStoreKeys.DarkMode.entries.forEach {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(stringResource(id = it.nameResId)) },
                            onClick = {
                                onMainSharedEvent(
                                    MainSharedEvent.UpdateSettingMenu(
                                        DataStoreKeys.SETTINGS_DARK_MODE,
                                        it.ordinal,
                                    )
                                )
                                applyAppNightMode(context, it)
                                isMenuVisible = false
                            },
                        )
                    }
                }
                SettingItem(
                    title = stringResource(id = R.string.darkmode),
                    subTitle = stringResource(id = mainSharedState.datastore.darkMode.nameResId),
                    selected = false,
                    layoutType = layoutType,
                    position = SettingGroupPosition.MIDDLE,
                ) {
                    isMenuVisible = true
                }
            }
        }
        item {
            Box {
                var showNavigationStyleMenu by remember { mutableStateOf(false) }
                val useFloatingNavigation = mainSharedState.datastore.useFloatingNavigation
                CascadeDropdownMenu(
                    expanded = showNavigationStyleMenu,
                    onDismissRequest = { showNavigationStyleMenu = false },
                    offset = DpOffset(16.dp, 0.dp),
                    properties = PopupProperties(focusable = true),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    listOf(
                        R.string.navigation_bar_classic to false,
                        R.string.navigation_bar_floating to true,
                    ).forEach { (label, useFloating) ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(stringResource(label)) },
                            trailingIcon = {
                                if (useFloating == useFloatingNavigation) {
                                    Icon(Icons.Outlined.Check, contentDescription = null)
                                }
                            },
                            onClick = {
                                onMainSharedEvent(
                                    MainSharedEvent.UpdateSettingSwitch(
                                        DataStoreKeys.SETTINGS_USE_FLOATING_NAVIGATION,
                                        useFloating,
                                    ),
                                )
                                showNavigationStyleMenu = false
                            },
                        )
                    }
                }
                SettingItem(
                    title = stringResource(R.string.navigation_bar_style),
                    subTitle = stringResource(
                        if (useFloatingNavigation) R.string.navigation_bar_floating
                        else R.string.navigation_bar_classic,
                    ),
                    selected = false,
                    layoutType = layoutType,
                    position = SettingGroupPosition.MIDDLE,
                ) {
                    showNavigationStyleMenu = true
                }
            }
        }
        item {
            val disableCompactDrawer = mainSharedState.datastore.disableCompactDrawer
            SettingItem(
                title = stringResource(R.string.disable_compact_drawer_title),
                subTitle = stringResource(R.string.disable_compact_drawer_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.MIDDLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (disableCompactDrawer) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = disableCompactDrawer,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_DISABLE_COMPACT_DRAWER,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_DISABLE_COMPACT_DRAWER,
                        !disableCompactDrawer,
                    )
                )
            }
        }
        item {
            val enableStatusBarBlur = mainSharedState.datastore.enableStatusBarBlur
            SettingItem(
                title = stringResource(R.string.status_bar_blur_title),
                subTitle = stringResource(R.string.status_bar_blur_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.MIDDLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (enableStatusBarBlur) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = enableStatusBarBlur,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_STATUS_BAR_BLUR,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_STATUS_BAR_BLUR,
                        !enableStatusBarBlur,
                    )
                )
            }
        }
        item {
            val currentAvatarShape = mainSharedState.datastore.avatarShape
            val previewShape = currentAvatarShape.toComposeShape()
            SettingItem(
                title = stringResource(R.string.setting_avatar_shape_title),
                subTitle = stringResource(currentAvatarShape.nameResId),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.BOTTOM,
                trailingIcon = {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(previewShape)
                            .background(MaterialTheme.colorScheme.primaryContainer)
                            .border(
                                width = 1.dp,
                                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.4f),
                                shape = previewShape,
                            ),
                    )
                },
            ) {
                onOpenAvatarShapeSheet()
            }
        }
        item {
            SettingHeader(text = stringResource(R.string.setting_header_language_and_font))
        }
        item {
            Box {
                val context = LocalContext.current
                val languageSelectionMap = remember {
                    linkedMapOf(
                        "zh-Hans" to "简体中文",
                        "zh-HK" to "繁體中文（香港）",
                        "en" to "English",
                        "ja" to "日本語",
                    )
                }
                val currentLanguageLabel = AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()?.let { tag ->
                    Log.d("AppearanceSettingPage", "languageTag: $tag")
                    when {
                        tag.equals("zh-HK", ignoreCase = true) ||
                            tag.startsWith("zh-Hant-HK", ignoreCase = true) ||
                            tag.startsWith("zh-Hant", ignoreCase = true) -> languageSelectionMap["zh-HK"]
                        tag.startsWith("zh-Hans", ignoreCase = true) ||
                            tag.equals("zh-CN", ignoreCase = true) ||
                            tag.startsWith("zh-CN", ignoreCase = true) -> languageSelectionMap["zh-Hans"]
                        else -> languageSelectionMap.firstNotNullOfOrNull { entry ->
                            if (tag.startsWith(entry.key, ignoreCase = true)) entry.value else null
                        }
                    }
                } ?: stringResource(R.string.setting_language_system_default)
                var isMenuVisible by remember {
                    mutableStateOf(false)
                }
                CascadeDropdownMenu(
                    expanded = isMenuVisible,
                    onDismissRequest = { isMenuVisible = false },
                    offset = DpOffset(16.dp, 0.dp),
                    properties = PopupProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                        focusable = true,
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.setting_language_system_default)) },
                        onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                context.getSystemService(LocaleManager::class.java).applicationLocales =
                                    LocaleList.getEmptyLocaleList()
                            } else {
                                AppCompatDelegate.setApplicationLocales(
                                    LocaleListCompat.getEmptyLocaleList()
                                )
                            }
                            isMenuVisible = false
                        },
                    )
                    languageSelectionMap.forEach {
                        androidx.compose.material3.DropdownMenuItem(
                            text = { Text(it.value) },
                            onClick = {
                                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                                    context.getSystemService(LocaleManager::class.java).applicationLocales =
                                        LocaleList.forLanguageTags(it.key)
                                } else {
                                    AppCompatDelegate.setApplicationLocales(
                                        LocaleListCompat.forLanguageTags(it.key)
                                    )
                                }
                                isMenuVisible = false
                            },
                        )
                    }
                }
                SettingItem(
                    title = stringResource(id = R.string.language),
                    subTitle = currentLanguageLabel,
                    selected = false,
                    layoutType = layoutType,
                    position = SettingGroupPosition.TOP,
                ) {
                    isMenuVisible = true
                }
            }
        }
        item {
            val showChineseFontOption = FlavorFonts.isMtrSungSupported &&
                LocalConfiguration.current.isTraditionalChineseHk()
            Box {
                var showFontMenu by remember { mutableStateOf(false) }
                val currentFont = mainSharedState.datastore.appFont
                CascadeDropdownMenu(
                    expanded = showFontMenu,
                    onDismissRequest = { showFontMenu = false },
                    offset = DpOffset(16.dp, 0.dp),
                    properties = PopupProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                        focusable = true,
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    AppFont.entries.forEach { font ->
                        androidx.compose.material3.DropdownMenuItem(
                            text = {
                                Text(
                                    text = stringResource(id = font.nameResId),
                                    fontFamily = font.fontFamily,
                                )
                            },
                            trailingIcon = {
                                if (font == currentFont) {
                                    Icon(Icons.Outlined.Check, contentDescription = null)
                                }
                            },
                            onClick = {
                                onMainSharedEvent(
                                    MainSharedEvent.UpdateSettingString(
                                        DataStoreKeys.SETTINGS_FONT_FAMILY,
                                        font.key,
                                    )
                                )
                                showFontMenu = false
                            },
                        )
                    }
                }
                SettingItem(
                    title = stringResource(id = R.string.setting_font_title),
                    subTitle = stringResource(id = currentFont.nameResId),
                    selected = false,
                    layoutType = layoutType,
                    position = if (showChineseFontOption) SettingGroupPosition.MIDDLE else SettingGroupPosition.BOTTOM,
                ) {
                    showFontMenu = true
                }
            }
        }
        item {
            val showChineseFontOption = FlavorFonts.isMtrSungSupported &&
                LocalConfiguration.current.isTraditionalChineseHk()
            AnimatedVisibility(
                visible = showChineseFontOption,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Box {
                    var showChineseFontMenu by remember { mutableStateOf(false) }
                    val currentChineseFont = mainSharedState.datastore.chineseFont
                    CascadeDropdownMenu(
                        expanded = showChineseFontMenu,
                        onDismissRequest = { showChineseFontMenu = false },
                        offset = DpOffset(16.dp, 0.dp),
                        properties = PopupProperties(
                            dismissOnBackPress = true,
                            dismissOnClickOutside = true,
                            focusable = true,
                        ),
                        shape = MaterialTheme.shapes.medium,
                    ) {
                        ChineseFont.entries.forEach { font ->
                            androidx.compose.material3.DropdownMenuItem(
                                text = {
                                    Text(
                                        text = stringResource(id = font.nameResId),
                                        fontFamily = font.previewFontFamily,
                                    )
                                },
                                trailingIcon = {
                                    if (font == currentChineseFont) {
                                        Icon(Icons.Outlined.Check, contentDescription = null)
                                    }
                                },
                                onClick = {
                                    onMainSharedEvent(
                                        MainSharedEvent.UpdateSettingString(
                                            DataStoreKeys.SETTINGS_CHINESE_FONT_FAMILY,
                                            font.key,
                                        )
                                    )
                                    showChineseFontMenu = false
                                },
                            )
                        }
                    }
                    SettingItem(
                        title = stringResource(id = R.string.setting_chinese_font_title),
                        subTitle = stringResource(id = currentChineseFont.nameResId),
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.BOTTOM,
                    ) {
                        showChineseFontMenu = true
                    }
                }
            }
        }
        item {
            SettingHeader(text = stringResource(R.string.setting_header_chat_list))
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_marquee_chat_name_title),
                subTitle = stringResource(R.string.setting_marquee_chat_name_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.SINGLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableMarqueeEffectOnChatName) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableMarqueeEffectOnChatName,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_MARQUEE_EFFECT_ON_CHAT_NAME,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_MARQUEE_EFFECT_ON_CHAT_NAME,
                        !mainSharedState.datastore.enableMarqueeEffectOnChatName,
                    )
                )
            }
        }
        item {
            SettingHeader(text = stringResource(R.string.setting_header_chat_window))
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_display_avatar_title),
                subTitle = stringResource(R.string.setting_display_avatar_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.displayAvatarOnTopAppBar) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.displayAvatarOnTopAppBar,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_DISPLAY_AVATAR_ON_TOP_APPBAR,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_DISPLAY_AVATAR_ON_TOP_APPBAR,
                        !mainSharedState.datastore.displayAvatarOnTopAppBar,
                    )
                )
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_display_msg_time_title),
                subTitle = stringResource(R.string.setting_display_msg_time_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.MIDDLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.displayTimeOnEachMsg) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.displayTimeOnEachMsg,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_DISPLAY_TIME_ON_EACH_MSG,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_DISPLAY_TIME_ON_EACH_MSG,
                        !mainSharedState.datastore.displayTimeOnEachMsg,
                    )
                )
            }
        }
        item {
            Box {
                val context = LocalContext.current
                var isBackgroundMenuVisible by remember { mutableStateOf(false) }
                CascadeDropdownMenu(
                    expanded = isBackgroundMenuVisible,
                    onDismissRequest = { isBackgroundMenuVisible = false },
                    offset = DpOffset(16.dp, 0.dp),
                    properties = PopupProperties(
                        dismissOnBackPress = true,
                        dismissOnClickOutside = true,
                        focusable = true,
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.setting_chat_background_change)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.Image,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            isBackgroundMenuVisible = false
                            backgroundPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                            )
                        },
                    )
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text(stringResource(R.string.setting_chat_background_reset)) },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Outlined.DeleteOutline,
                                contentDescription = null,
                            )
                        },
                        onClick = {
                            isBackgroundMenuVisible = false
                            onMainSharedEvent(MainSharedEvent.ClearChatBackground)
                        },
                    )
                }
                SettingItem(
                    title = stringResource(R.string.setting_chat_background_title),
                    subTitle = if (hasCustomBackground) {
                        stringResource(R.string.setting_chat_background_subtitle_set)
                    } else {
                        stringResource(R.string.setting_chat_background_subtitle_unset)
                    },
                    selected = false,
                    layoutType = layoutType,
                    position = if (hasCustomBackground) SettingGroupPosition.MIDDLE else SettingGroupPosition.BOTTOM,
                    trailingIcon = if (hasCustomBackground) {
                        {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(mainSharedState.datastore.chatBackgroundUri)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = "chat_background_preview",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(44.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(12.dp),
                                    ),
                            )
                        }
                    } else {
                        null
                    },
                ) {
                    if (hasCustomBackground) {
                        isBackgroundMenuVisible = true
                    } else {
                        backgroundPickerLauncher.launch(
                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                        )
                    }
                }
            }
        }
        item {
            AnimatedVisibility(
                visible = hasCustomBackground,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Column {
                    val enableBgMonet = mainSharedState.datastore.enableChatBackgroundMonet
                    SettingItem(
                        title = stringResource(R.string.setting_chat_background_monet_title),
                        subTitle = stringResource(R.string.setting_chat_background_monet_subtitle),
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.MIDDLE,
                        trailingIcon = {
                            Switch(
                                thumbContent = {
                                    if (enableBgMonet) {
                                        Icon(
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "check",
                                        )
                                    }
                                },
                                checked = enableBgMonet,
                                onCheckedChange = {
                                    onMainSharedEvent(
                                        MainSharedEvent.UpdateSettingSwitch(
                                            DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET,
                                            it,
                                        )
                                    )
                                },
                            )
                        },
                    ) {
                        onMainSharedEvent(
                            MainSharedEvent.UpdateSettingSwitch(
                                DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_MONET,
                                !enableBgMonet,
                            )
                        )
                    }
                    val enableBgBlur = mainSharedState.datastore.enableChatBackgroundBlur
                    SettingItem(
                        title = stringResource(R.string.setting_chat_background_blur_title),
                        subTitle = stringResource(R.string.setting_chat_background_blur_subtitle),
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.BOTTOM,
                        trailingIcon = {
                            Switch(
                                thumbContent = {
                                    if (enableBgBlur) {
                                        Icon(
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "check",
                                        )
                                    }
                                },
                                checked = enableBgBlur,
                                onCheckedChange = {
                                    onMainSharedEvent(
                                        MainSharedEvent.UpdateSettingSwitch(
                                            DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_BLUR,
                                            it,
                                        )
                                    )
                                },
                            )
                        },
                    ) {
                        onMainSharedEvent(
                            MainSharedEvent.UpdateSettingSwitch(
                                DataStoreKeys.SETTINGS_CHAT_BACKGROUND_ENABLE_BLUR,
                                !enableBgBlur,
                            )
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AvatarShapePickerOverlay(
    visible: Boolean,
    selectedShape: AvatarShape,
    localAvatarUri: Uri,
    localName: String,
    layoutType: LayoutType,
    onSelect: (AvatarShape) -> Unit,
    onDismiss: () -> Unit,
) {
    com.ojhdtapp.parabox.ui.common.WindowOverlay(zIndex = 25f) {
    val backProgress = remember { Animatable(0f) }
    val dragOffsetY = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val coroutineScope = rememberCoroutineScope()
    val dismissThresholdPx = with(LocalDensity.current) { 120.dp.toPx() }

    LaunchedEffect(visible) {
        if (visible) {
            backProgress.snapTo(0f)
            dragOffsetY.snapTo(0f)
        }
    }

    // Register PredictiveBackHandler only while visible inside the Activity window
    // so it sits at the top of the OnBackPressedDispatcher LIFO stack.
    if (visible) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                onDismiss()
            } catch (e: CancellationException) {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        modifier = Modifier.fillMaxSize(),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val currentProgress = backProgress.value
        val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val scrimAlpha = lerp(0.48f, 0.14f, currentProgress)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = if (layoutType == LayoutType.SPLIT) Alignment.Center else Alignment.BottomCenter,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(tween(200)),
                        exit = fadeOut(tween(180)),
                    )
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            if (layoutType == LayoutType.SPLIT) {
                Surface(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = fadeIn(tween(180)) + scaleIn(
                                initialScale = 0.94f,
                                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                            ),
                            exit = fadeOut(tween(150)) + scaleOut(
                                targetScale = 0.94f,
                                animationSpec = tween(150),
                            ),
                        )
                        .statusBarsPadding()
                        .navigationBarsPadding()
                        .padding(horizontal = 24.dp, vertical = 24.dp)
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            val scale = lerp(1f, PredictiveBackDefaults.DialogMinScale, currentProgress)
                            scaleX = scale
                            scaleY = scale
                            translationX = direction * PredictiveBackDefaults.DialogMaxShift.toPx() * currentProgress
                            alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentProgress)
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RoundedCornerShape(28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                ) {
                    AvatarShapePickerContent(
                        modifier = Modifier
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(horizontal = 24.dp, vertical = 20.dp),
                        selectedShape = selectedShape,
                        localAvatarUri = localAvatarUri,
                        localName = localName,
                        columns = 6,
                        showCloseButton = true,
                        onSelect = onSelect,
                        onDismiss = onDismiss,
                    )
                }
            } else {
                val dragState = rememberDraggableState { delta ->
                    coroutineScope.launch {
                        dragOffsetY.snapTo((dragOffsetY.value + delta).coerceAtLeast(0f))
                    }
                }
                Surface(
                    modifier = Modifier
                        .animateEnterExit(
                            enter = slideInVertically(
                                animationSpec = spring(dampingRatio = 0.85f, stiffness = 400f),
                            ) { it },
                            exit = slideOutVertically(
                                animationSpec = tween(180),
                            ) { it },
                        )
                        .widthIn(max = 560.dp)
                        .fillMaxWidth()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            val scale = lerp(1f, 0.92f, currentProgress)
                            scaleX = scale
                            scaleY = scale
                            translationY = 56.dp.toPx() * currentProgress + dragOffsetY.value
                            alpha = lerp(1f, 0.85f, currentProgress)
                        }
                        .draggable(
                            state = dragState,
                            orientation = Orientation.Vertical,
                            onDragStopped = { velocity ->
                                if (dragOffsetY.value > dismissThresholdPx || velocity > 900f) {
                                    onDismiss()
                                } else {
                                    coroutineScope.launch {
                                        dragOffsetY.animateTo(
                                            targetValue = 0f,
                                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                                        )
                                    }
                                }
                            },
                        )
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {},
                        ),
                    shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    tonalElevation = 6.dp,
                    shadowElevation = 8.dp,
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .navigationBarsPadding(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        // Material 3 drag handle
                        Box(
                            modifier = Modifier
                                .padding(top = 12.dp, bottom = 8.dp)
                                .size(width = 32.dp, height = 4.dp)
                                .clip(CircleShape)
                                .background(MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)),
                        )
                        AvatarShapePickerContent(
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 20.dp)
                                .padding(top = 4.dp, bottom = 24.dp),
                            selectedShape = selectedShape,
                            localAvatarUri = localAvatarUri,
                            localName = localName,
                            columns = 4,
                            showCloseButton = false,
                            onSelect = onSelect,
                            onDismiss = onDismiss,
                        )
                    }
                }
            }
        }
    }
    }
}

@Composable
private fun AvatarShapePickerContent(
    modifier: Modifier = Modifier,
    selectedShape: AvatarShape,
    localAvatarUri: Uri,
    localName: String,
    columns: Int,
    showCloseButton: Boolean,
    onSelect: (AvatarShape) -> Unit,
    onDismiss: () -> Unit,
) {
    var fromShape by remember { mutableStateOf(selectedShape) }
    var toShape by remember { mutableStateOf(selectedShape) }
    val morphProgress = remember { Animatable(1f) }

    LaunchedEffect(selectedShape) {
        if (selectedShape != toShape) {
            fromShape = toShape
            toShape = selectedShape
            morphProgress.snapTo(0f)
            morphProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(
                    durationMillis = 360,
                    easing = FastOutSlowInEasing,
                ),
            )
        }
    }

    val morph = remember(fromShape, toShape) {
        Morph(start = fromShape.morphPolygon, end = toShape.morphPolygon)
    }
    val previewShape = if (fromShape == toShape || morphProgress.value >= 1f) {
        toShape.toComposeShape()
    } else {
        remember(morph, morphProgress.value) {
            MorphPolygonShape(morph = morph, percentage = morphProgress.value)
        }
    }

    Column(modifier = modifier) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = stringResource(R.string.setting_avatar_shape_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = stringResource(R.string.setting_avatar_shape_sheet_subtitle),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            if (showCloseButton) {
                IconButton(onClick = onDismiss) {
                    Icon(
                        imageVector = Icons.Outlined.Close,
                        contentDescription = stringResource(R.string.back),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(16.dp))

        // Live preview card with morphing transition
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(24.dp),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    CommonAvatar(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(previewShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        model = CommonAvatarModel(
                            model = localAvatarUri.takeIf { it != Uri.EMPTY },
                            name = localName,
                        ),
                        backgroundColor = MaterialTheme.colorScheme.primaryContainer,
                        textColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.setting_avatar_shape_preview_contact),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Box(
                        modifier = Modifier
                            .size(56.dp)
                            .clip(previewShape)
                            .background(MaterialTheme.colorScheme.tertiaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Group,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onTertiaryContainer,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Text(
                        text = stringResource(R.string.setting_avatar_shape_preview_group),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        // Adaptive grid of Material 3 Expressive shapes
        val rows = remember(columns) { AvatarShape.entries.chunked(columns) }
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            rows.forEach { rowShapes ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowShapes.forEach { shapeOption ->
                        val isSelected = shapeOption == selectedShape
                        val shapeName = stringResource(shapeOption.nameResId)
                        val cardContainerColor = if (isSelected) {
                            MaterialTheme.colorScheme.primaryContainer
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        }
                        val cardBorderModifier = if (isSelected) {
                            Modifier.border(
                                width = 1.5.dp,
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(18.dp),
                            )
                        } else {
                            Modifier
                        }
                        Surface(
                            modifier = Modifier
                                .weight(1f)
                                .semantics { contentDescription = shapeName }
                                .then(cardBorderModifier)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onSelect(shapeOption) },
                            shape = RoundedCornerShape(18.dp),
                            color = cardContainerColor,
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(shapeOption.toComposeShape())
                                        .background(
                                            if (isSelected) {
                                                MaterialTheme.colorScheme.primary
                                            } else {
                                                MaterialTheme.colorScheme.secondaryContainer
                                            }
                                        ),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    if (isSelected) {
                                        Icon(
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimary,
                                            modifier = Modifier.size(22.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                    repeat(columns - rowShapes.size) {
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
            }
        }
    }
}
