package com.ojhdtapp.parabox.ui.setting.detail

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Translate
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.PopupProperties
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.domain.service.translation.MessageTextPreprocessor
import com.ojhdtapp.parabox.domain.service.translation.TranslationModelManager
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import com.ojhdtapp.parabox.ui.message.chat.contents_layout.ExpressiveShapeLoadingIndicator
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import kotlinx.coroutines.launch
import me.saket.cascade.CascadeDropdownMenu
import java.util.Locale

private val POPULAR_TRANSLATION_LANGUAGES = listOf(
    "zh", "en", "ja", "ko", "es", "fr", "de", "ru", "pt", "ar", "it", "th", "vi",
)

@Composable
fun ExperimentalSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    SettingDetailScaffold(
        modifier = modifier,
        title = stringResource(R.string.setting_category_experimental),
        layoutType = layoutType,
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        Content(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                top = innerPadding.calculateTopPadding() + 12.dp,
                bottom = innerPadding.calculateBottomPadding() + 24.dp,
            ),
            state = state,
            mainSharedState = mainSharedState,
            layoutType = layoutType,
            onEvent = onEvent,
            onMainSharedEvent = onMainSharedEvent,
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
) {
    val ds = mainSharedState.datastore
    var showDisplayModeMenu by remember { mutableStateOf(false) }
    var showEngineMenu by remember { mutableStateOf(false) }
    var showTargetLangMenu by remember { mutableStateOf(false) }
    var showIgnoredLangsDialog by remember { mutableStateOf(false) }
    var showModelsDialog by remember { mutableStateOf(false) }

    if (showIgnoredLangsDialog) {
        IgnoredLanguagesDialog(
            ignoredLangs = ds.translationIgnoredLangs,
            onRemove = { lang ->
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingStringSet(
                        DataStoreKeys.SETTINGS_TRANSLATION_IGNORED_LANGS,
                        ds.translationIgnoredLangs - lang,
                    )
                )
            },
            onDismiss = { showIgnoredLangsDialog = false },
        )
    }

    if (showModelsDialog) {
        OfflineTranslationModelsDialog(
            requireWifi = ds.translationWifiOnlyDownload,
            onDismiss = { showModelsDialog = false },
        )
    }

    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        item {
            SettingHeader(text = stringResource(R.string.entity_extraction_title))
        }

        item {
            SettingItem(
                title = stringResource(R.string.entity_extraction_title),
                subTitle = stringResource(R.string.setting_experimental_entity_extraction_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.SINGLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (ds.enableEntityExtraction) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = ds.enableEntityExtraction,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ML_KIT_ENTITY_EXTRACTION,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ML_KIT_ENTITY_EXTRACTION,
                        !ds.enableEntityExtraction,
                    )
                )
            }
        }

        item {
            SettingHeader(text = stringResource(R.string.setting_translation_section_title))
        }

        item {
            SettingItem(
                title = stringResource(R.string.setting_translation_enable_title),
                subTitle = stringResource(R.string.setting_translation_enable_subtitle),
                selected = false,
                layoutType = layoutType,
                position = if (ds.enableTranslation) SettingGroupPosition.TOP else SettingGroupPosition.SINGLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (ds.enableTranslation) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = ds.enableTranslation,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ML_KIT_TRANSLATION,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ML_KIT_TRANSLATION,
                        !ds.enableTranslation,
                    )
                )
            }
        }

        item {
            AnimatedVisibility(
                visible = ds.enableTranslation,
                enter = expandVertically(),
                exit = shrinkVertically(),
            ) {
                Column {
                    // Auto-translate incoming messages
                    SettingItem(
                        title = stringResource(R.string.setting_translation_auto_title),
                        subTitle = stringResource(R.string.setting_translation_auto_subtitle),
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.MIDDLE,
                        trailingIcon = {
                            Switch(
                                thumbContent = {
                                    if (ds.autoTranslateIncoming) {
                                        Icon(
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "check",
                                        )
                                    }
                                },
                                checked = ds.autoTranslateIncoming,
                                onCheckedChange = {
                                    onMainSharedEvent(
                                        MainSharedEvent.UpdateSettingSwitch(
                                            DataStoreKeys.SETTINGS_TRANSLATION_AUTO_TRIGGER,
                                            it,
                                        )
                                    )
                                },
                            )
                        },
                    ) {
                        onMainSharedEvent(
                            MainSharedEvent.UpdateSettingSwitch(
                                DataStoreKeys.SETTINGS_TRANSLATION_AUTO_TRIGGER,
                                !ds.autoTranslateIncoming,
                            )
                        )
                    }

                    // Display mode
                    Box {
                        val displayModeLabel = when (ds.translationDisplayMode) {
                            DataStoreKeys.TranslationDisplayMode.INLINE_BILINGUAL ->
                                stringResource(R.string.setting_translation_display_inline)
                            DataStoreKeys.TranslationDisplayMode.REPLACE_ORIGINAL ->
                                stringResource(R.string.setting_translation_display_replace)
                        }
                        SettingItem(
                            title = stringResource(R.string.setting_translation_display_mode_title),
                            subTitle = displayModeLabel,
                            selected = false,
                            layoutType = layoutType,
                            position = SettingGroupPosition.MIDDLE,
                        ) {
                            showDisplayModeMenu = true
                        }
                        CascadeDropdownMenu(
                            expanded = showDisplayModeMenu,
                            onDismissRequest = { showDisplayModeMenu = false },
                            offset = DpOffset(24.dp, 0.dp),
                            properties = PopupProperties(focusable = true),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            DataStoreKeys.TranslationDisplayMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    DataStoreKeys.TranslationDisplayMode.INLINE_BILINGUAL ->
                                        stringResource(R.string.setting_translation_display_inline)
                                    DataStoreKeys.TranslationDisplayMode.REPLACE_ORIGINAL ->
                                        stringResource(R.string.setting_translation_display_replace)
                                }
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    trailingIcon = if (ds.translationDisplayMode == mode) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null) }
                                    } else null,
                                    onClick = {
                                        onMainSharedEvent(
                                            MainSharedEvent.UpdateSettingMenu(
                                                DataStoreKeys.SETTINGS_TRANSLATION_DISPLAY_MODE,
                                                mode.ordinal,
                                            )
                                        )
                                        showDisplayModeMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Translation engine
                    Box {
                        val engineLabel = when (ds.translationEngineMode) {
                            DataStoreKeys.TranslationEngineMode.HYBRID_ON_DEVICE_FIRST ->
                                stringResource(R.string.setting_translation_engine_hybrid)
                            DataStoreKeys.TranslationEngineMode.ON_DEVICE_ONLY ->
                                stringResource(R.string.setting_translation_engine_on_device)
                            DataStoreKeys.TranslationEngineMode.CLOUD_GEMINI ->
                                stringResource(R.string.setting_translation_engine_cloud)
                        }
                        SettingItem(
                            title = stringResource(R.string.setting_translation_engine_title),
                            subTitle = engineLabel,
                            selected = false,
                            layoutType = layoutType,
                            position = SettingGroupPosition.MIDDLE,
                        ) {
                            showEngineMenu = true
                        }
                        CascadeDropdownMenu(
                            expanded = showEngineMenu,
                            onDismissRequest = { showEngineMenu = false },
                            offset = DpOffset(24.dp, 0.dp),
                            properties = PopupProperties(focusable = true),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            DataStoreKeys.TranslationEngineMode.entries.forEach { mode ->
                                val label = when (mode) {
                                    DataStoreKeys.TranslationEngineMode.HYBRID_ON_DEVICE_FIRST ->
                                        stringResource(R.string.setting_translation_engine_hybrid)
                                    DataStoreKeys.TranslationEngineMode.ON_DEVICE_ONLY ->
                                        stringResource(R.string.setting_translation_engine_on_device)
                                    DataStoreKeys.TranslationEngineMode.CLOUD_GEMINI ->
                                        stringResource(R.string.setting_translation_engine_cloud)
                                }
                                DropdownMenuItem(
                                    text = { Text(label) },
                                    trailingIcon = if (ds.translationEngineMode == mode) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null) }
                                    } else null,
                                    onClick = {
                                        onMainSharedEvent(
                                            MainSharedEvent.UpdateSettingMenu(
                                                DataStoreKeys.SETTINGS_TRANSLATION_ENGINE,
                                                mode.ordinal,
                                            )
                                        )
                                        showEngineMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Target language
                    Box {
                        val systemLangDisplay = MessageTextPreprocessor.displayLanguageName(Locale.getDefault().language)
                        val targetLabel = if (ds.translationTargetLang.isBlank()) {
                            stringResource(R.string.setting_translation_target_lang_system, systemLangDisplay)
                        } else {
                            MessageTextPreprocessor.displayLanguageName(ds.translationTargetLang)
                        }
                        SettingItem(
                            title = stringResource(R.string.setting_translation_target_lang_title),
                            subTitle = targetLabel,
                            selected = false,
                            layoutType = layoutType,
                            position = SettingGroupPosition.MIDDLE,
                        ) {
                            showTargetLangMenu = true
                        }
                        CascadeDropdownMenu(
                            expanded = showTargetLangMenu,
                            onDismissRequest = { showTargetLangMenu = false },
                            offset = DpOffset(24.dp, 0.dp),
                            properties = PopupProperties(focusable = true),
                            shape = MaterialTheme.shapes.medium,
                        ) {
                            DropdownMenuItem(
                                text = {
                                    Text(stringResource(R.string.setting_translation_target_lang_system, systemLangDisplay))
                                },
                                trailingIcon = if (ds.translationTargetLang.isBlank()) {
                                    { Icon(Icons.Outlined.Check, contentDescription = null) }
                                } else null,
                                onClick = {
                                    onMainSharedEvent(
                                        MainSharedEvent.UpdateSettingString(
                                            DataStoreKeys.SETTINGS_TRANSLATION_TARGET_LANG,
                                            "",
                                        )
                                    )
                                    showTargetLangMenu = false
                                },
                            )
                            POPULAR_TRANSLATION_LANGUAGES.forEach { code ->
                                DropdownMenuItem(
                                    text = { Text(MessageTextPreprocessor.displayLanguageName(code)) },
                                    trailingIcon = if (ds.translationTargetLang == code) {
                                        { Icon(Icons.Outlined.Check, contentDescription = null) }
                                    } else null,
                                    onClick = {
                                        onMainSharedEvent(
                                            MainSharedEvent.UpdateSettingString(
                                                DataStoreKeys.SETTINGS_TRANSLATION_TARGET_LANG,
                                                code,
                                            )
                                        )
                                        showTargetLangMenu = false
                                    },
                                )
                            }
                        }
                    }

                    // Wi-Fi only model download
                    SettingItem(
                        title = stringResource(R.string.setting_translation_wifi_only_title),
                        subTitle = stringResource(R.string.setting_translation_wifi_only_subtitle),
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.MIDDLE,
                        trailingIcon = {
                            Switch(
                                thumbContent = {
                                    if (ds.translationWifiOnlyDownload) {
                                        Icon(
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "check",
                                        )
                                    }
                                },
                                checked = ds.translationWifiOnlyDownload,
                                onCheckedChange = {
                                    onMainSharedEvent(
                                        MainSharedEvent.UpdateSettingSwitch(
                                            DataStoreKeys.SETTINGS_TRANSLATION_WIFI_ONLY_DOWNLOAD,
                                            it,
                                        )
                                    )
                                },
                            )
                        },
                    ) {
                        onMainSharedEvent(
                            MainSharedEvent.UpdateSettingSwitch(
                                DataStoreKeys.SETTINGS_TRANSLATION_WIFI_ONLY_DOWNLOAD,
                                !ds.translationWifiOnlyDownload,
                            )
                        )
                    }

                    // Ignored languages
                    val ignoredSubtitle = if (ds.translationIgnoredLangs.isEmpty()) {
                        stringResource(R.string.setting_translation_ignored_langs_empty)
                    } else {
                        ds.translationIgnoredLangs
                            .sorted()
                            .joinToString(", ") { MessageTextPreprocessor.displayLanguageName(it) }
                    }
                    SettingItem(
                        title = stringResource(R.string.setting_translation_ignored_langs_title),
                        subTitle = ignoredSubtitle,
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.MIDDLE,
                    ) {
                        showIgnoredLangsDialog = true
                    }

                    // Offline language packs manager
                    SettingItem(
                        title = stringResource(R.string.setting_translation_models_title),
                        subTitle = stringResource(R.string.setting_translation_models_subtitle),
                        selected = false,
                        layoutType = layoutType,
                        position = SettingGroupPosition.BOTTOM,
                    ) {
                        showModelsDialog = true
                    }
                }
            }
        }
    }
}

@Composable
private fun IgnoredLanguagesDialog(
    ignoredLangs: Set<String>,
    onRemove: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Translate, contentDescription = null) },
        title = { Text(stringResource(R.string.setting_translation_ignored_langs_title)) },
        text = {
            if (ignoredLangs.isEmpty()) {
                Text(
                    text = stringResource(R.string.setting_translation_ignored_langs_empty),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            } else {
                LazyColumn(modifier = Modifier.heightIn(max = 280.dp)) {
                    items(ignoredLangs.sorted()) { code ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = MessageTextPreprocessor.displayLanguageName(code),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            IconButton(onClick = { onRemove(code) }) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.setting_translation_models_delete),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.confirm))
            }
        },
    )
}

@Composable
private fun OfflineTranslationModelsDialog(
    requireWifi: Boolean,
    onDismiss: () -> Unit,
) {
    val modelManager = remember { TranslationModelManager() }
    val coroutineScope = rememberCoroutineScope()
    var downloaded by remember { mutableStateOf<Set<String>>(emptySet()) }
    var busyLangs by remember { mutableStateOf<Set<String>>(emptySet()) }

    LaunchedEffect(Unit) {
        downloaded = modelManager.getDownloadedLanguages()
    }

    val displayList = remember(downloaded) {
        (downloaded.sorted() + POPULAR_TRANSLATION_LANGUAGES).distinct()
    }

    ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(Icons.Outlined.Translate, contentDescription = null) },
        title = { Text(stringResource(R.string.setting_translation_models_title)) },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 340.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                items(displayList, key = { it }) { code ->
                    val isDownloaded = code in downloaded
                    val isBusy = code in busyLangs
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = MessageTextPreprocessor.displayLanguageName(code),
                                style = MaterialTheme.typography.bodyLarge,
                            )
                            Text(
                                text = when {
                                    isBusy -> stringResource(R.string.setting_translation_models_downloading)
                                    isDownloaded -> stringResource(R.string.setting_translation_models_downloaded)
                                    else -> stringResource(R.string.setting_translation_models_not_downloaded)
                                },
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        if (isBusy) {
                            ExpressiveShapeLoadingIndicator(modifier = Modifier.padding(12.dp))
                        } else if (isDownloaded) {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        busyLangs = busyLangs + code
                                        modelManager.deleteLanguageModel(code)
                                        downloaded = modelManager.getDownloadedLanguages()
                                        busyLangs = busyLangs - code
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.DeleteOutline,
                                    contentDescription = stringResource(R.string.setting_translation_models_delete),
                                )
                            }
                        } else {
                            IconButton(
                                onClick = {
                                    coroutineScope.launch {
                                        busyLangs = busyLangs + code
                                        // Explicit user-initiated download in settings: allow cellular
                                        // so it never hangs silently waiting for Wi-Fi.
                                        modelManager.downloadLanguageModel(code, requireWifi = false)
                                        downloaded = modelManager.getDownloadedLanguages()
                                        busyLangs = busyLangs - code
                                    }
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Download,
                                    contentDescription = stringResource(R.string.setting_translation_models_download),
                                )
                            }
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.confirm))
            }
        },
    )
}
