package com.ojhdtapp.parabox.ui.setting.detail

import android.app.LocaleManager
import android.net.Uri
import android.os.Build
import android.os.LocaleList
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.shrinkOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.RestartAlt
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import androidx.core.os.LocaleListCompat
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.setting.Setting
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.parabox.ui.theme.Theme
import com.ojhdtapp.parabox.ui.theme.applyAppNightMode
import kotlinx.coroutines.launch
import me.saket.cascade.CascadeDropdownMenu

@OptIn(ExperimentalMaterial3Api::class)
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
    val coroutineScope = rememberCoroutineScope()
    if (layoutType == LayoutType.SPLIT) {
        Surface(
            modifier = modifier
                .fillMaxSize()
                .systemBarsPadding(),
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(24.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 32.dp),
                        color = MaterialTheme.colorScheme.onSurface,
                        text = "界面",
                        style = MaterialTheme.typography.headlineMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Content(
                    modifier = Modifier.weight(1f),
                    state = state,
                    mainSharedState = mainSharedState,
                    layoutType = layoutType,
                    onEvent = onEvent,
                    onMainSharedEvent = onMainSharedEvent,
                    onRequestCropBackground = onRequestCropBackground,
                )
            }
        }
    } else {
        Scaffold(
            modifier = modifier,
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            modifier = Modifier.padding(start = 8.dp),
                            text = "界面",
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    },
                    navigationIcon = {
                        IconButton(onClick = onNavigateBack) {
                            Icon(imageVector = Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "back")
                        }
                    },
                )
            }
        ) { innerPadding ->
            Content(
                modifier = Modifier.padding(innerPadding),
                state = state,
                mainSharedState = mainSharedState,
                layoutType = layoutType,
                onEvent = onEvent,
                onMainSharedEvent = onMainSharedEvent,
                onRequestCropBackground = onRequestCropBackground,
            )
        }
    }
}

@Composable
private fun Content(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
    onRequestCropBackground: (Uri) -> Unit,
) {
    val backgroundPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onRequestCropBackground(uri)
        }
    }
    val hasCustomBackground = mainSharedState.datastore.chatBackgroundUri.isNotBlank()
    LazyColumn(modifier = modifier) {
        item {
            SettingHeader(text = "主题")
        }
        item {
            SettingItem(
                title = stringResource(R.string.user_interface_monet_title),
                subTitle = stringResource(R.string.user_interface_monet_subtitle_off),
                selected = false,
                layoutType = layoutType,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableDynamicColor) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check"
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableDynamicColor,
                        onCheckedChange = {
                        onMainSharedEvent(
                            MainSharedEvent.UpdateSettingSwitch(
                                DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR,
                                it
                            )
                        )
                    })
                }) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_DYNAMIC_COLOR,
                        !mainSharedState.datastore.enableDynamicColor
                    )
                )
            }
        }
        item {
            AnimatedVisibility(
                visible = !mainSharedState.datastore.enableDynamicColor,
                enter = expandVertically(),
                exit = shrinkVertically()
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
                            focusable = true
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
                                            it.ordinal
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
                                }
                            )
                        }
                    }
                    SettingItem(
                        title = stringResource(id = R.string.user_interface_color),
                        subTitle = stringResource(id = mainSharedState.datastore.theme.nameResId),
                        selected = false,
                        layoutType = layoutType,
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
                        focusable = true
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
                                        it.ordinal
                                    )
                                )
                                applyAppNightMode(context, it)
                                isMenuVisible = false
                            }
                        )
                    }
                }
                SettingItem(
                    title = stringResource(id = R.string.darkmode),
                    subTitle = stringResource(id = mainSharedState.datastore.darkMode.nameResId),
                    selected = false,
                    layoutType = layoutType,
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
                ) {
                    showNavigationStyleMenu = true
                }
            }
        }
        item {
            val enableStatusBarBlur = mainSharedState.datastore.enableStatusBarBlur
            SettingItem(
                title = stringResource(R.string.status_bar_blur_title),
                subTitle = stringResource(R.string.status_bar_blur_subtitle),
                selected = false,
                layoutType = layoutType,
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
            SettingHeader(text = "语言")
        }
        item {
            Box {
                val context = LocalContext.current
                val languageSelectionMap = remember {
                    mapOf("zh-Hans" to "简体中文", "en" to "English", "ja" to "日本語")
//                    zh-Hans-CN
//                    en-US
//                    ja-JP
                }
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
                        focusable = true
                    ),
                    shape = MaterialTheme.shapes.medium,
                ) {
                    androidx.compose.material3.DropdownMenuItem(
                        text = { Text("系统默认设置") },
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
                        }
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
                            }
                        )
                    }
                }
                SettingItem(
                    title = stringResource(id = R.string.language),
                    subTitle = AppCompatDelegate.getApplicationLocales()[0]?.toLanguageTag()?.let {
                        Log.d("AppearanceSettingPage", "languageTag: $it")
                        languageSelectionMap.firstNotNullOfOrNull { entry ->
                            if (it.contains(entry.key)) entry.value else null
                        }
                    } ?: "系统默认设置",
                    selected = false,
                    layoutType = layoutType,
                ) {
                    isMenuVisible = true
                }
            }
        }
        item {
            SettingHeader(text = "消息列表")
        }
        item {
            SettingItem(
                title = "滚动名称",
                subTitle = "在会话名称超出屏幕宽度时滚动展示",
                selected = false,
                layoutType = layoutType,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableMarqueeEffectOnChatName) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check"
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableMarqueeEffectOnChatName,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_MARQUEE_EFFECT_ON_CHAT_NAME,
                                    it
                                )
                            )
                        }
                    )
                }
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_MARQUEE_EFFECT_ON_CHAT_NAME,
                        !mainSharedState.datastore.enableMarqueeEffectOnChatName
                    )
                )
            }
        }
        item {
            SettingHeader(text = "对话窗口")
        }
        item {
            SettingItem(
                title = "展示头像",
                subTitle = "在顶栏展示当前会话头像",
                selected = false,
                layoutType = layoutType,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.displayAvatarOnTopAppBar) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check"
                                )
                            }
                        },
                        checked = mainSharedState.datastore.displayAvatarOnTopAppBar,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_DISPLAY_AVATAR_ON_TOP_APPBAR,
                                    it
                                )
                            )
                        }
                    )
                }
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_DISPLAY_AVATAR_ON_TOP_APPBAR,
                        !mainSharedState.datastore.displayAvatarOnTopAppBar
                    )
                )
            }
        }
        item {
            SettingItem(
                title = "展示消息接收时间",
                subTitle = "在每条消息上展示接收时间",
                selected = false,
                layoutType = layoutType,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.displayTimeOnEachMsg) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check"
                                )
                            }
                        },
                        checked = mainSharedState.datastore.displayTimeOnEachMsg,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_DISPLAY_TIME_ON_EACH_MSG,
                                    it
                                )
                            )
                        }
                    )
                }
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_DISPLAY_TIME_ON_EACH_MSG,
                        !mainSharedState.datastore.displayTimeOnEachMsg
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
                        text = { Text("更换背景图片") },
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
                        text = { Text("恢复默认背景") },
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
                    title = "自定义聊天背景",
                    subTitle = if (hasCustomBackground) {
                        "已设置自定义背景，点击更换或恢复默认"
                    } else {
                        "选择并裁剪图片作为聊天页背景"
                    },
                    selected = false,
                    layoutType = layoutType,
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
                                    .clip(RoundedCornerShape(10.dp))
                                    .border(
                                        width = 1.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = RoundedCornerShape(10.dp),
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
                        title = "背景图 Monet 主题色",
                        subTitle = "根据选择的背景图片生成并应用 Monet 动态主题色",
                        selected = false,
                        layoutType = layoutType,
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
                        title = "标题栏与输入栏透明模糊",
                        subTitle = "在自定义背景下对聊天页顶栏和输入栏应用毛玻璃效果",
                        selected = false,
                        layoutType = layoutType,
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