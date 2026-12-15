package com.ojhdtapp.parabox.ui.setting.detail

import android.content.Context
import android.os.PowerManager
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Icon
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.requestIgnoringBatteryOptimizationSetting
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState

@Composable
fun GeneralSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onOpenGuide: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    SettingDetailScaffold(
        modifier = modifier,
        title = stringResource(R.string.setting_category_general),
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
            onOpenGuide = onOpenGuide,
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
    onOpenGuide: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) =
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        item {
            SettingHeader(
                text = stringResource(R.string.setting_header_chat_list),
                isFirst = true,
            )
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_general_swipe_to_dismiss_title),
                subTitle = stringResource(R.string.setting_general_swipe_to_dismiss_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.SINGLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableSwipeToDismiss) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableSwipeToDismiss,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_SWIPE_TO_DISMISS,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_SWIPE_TO_DISMISS,
                        !mainSharedState.datastore.enableSwipeToDismiss,
                    )
                )
            }
        }
        item {
            SettingHeader(text = stringResource(R.string.setting_header_chat_window))
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_general_send_via_enter_title),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.sendViaEnter) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.sendViaEnter,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_SEND_VIA_ENTER,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_SEND_VIA_ENTER,
                        !mainSharedState.datastore.sendViaEnter,
                    )
                )
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_general_history_gap_heal_title),
                subTitle = stringResource(R.string.setting_general_history_gap_heal_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.MIDDLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableHistoryGapHeal) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableHistoryGapHeal,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_HISTORY_GAP_HEAL,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_HISTORY_GAP_HEAL,
                        !mainSharedState.datastore.enableHistoryGapHeal,
                    )
                )
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_general_image_stack_title),
                subTitle = stringResource(R.string.setting_general_image_stack_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.MIDDLE,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableImageStack) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableImageStack,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_IMAGE_STACK,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_IMAGE_STACK,
                        !mainSharedState.datastore.enableImageStack,
                    )
                )
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_general_video_file_as_video_title),
                subTitle = stringResource(R.string.setting_general_video_file_as_video_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.BOTTOM,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.displayVideoFileAsVideo) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.displayVideoFileAsVideo,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_DISPLAY_VIDEO_FILE_AS_VIDEO,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_DISPLAY_VIDEO_FILE_AS_VIDEO,
                        !mainSharedState.datastore.displayVideoFileAsVideo,
                    )
                )
            }
        }
        item {
            SettingHeader(text = stringResource(R.string.setting_header_global))
        }
        item {
            SettingItem(
                title = stringResource(R.string.setting_general_inner_browser_title),
                subTitle = stringResource(R.string.setting_general_inner_browser_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.TOP,
                trailingIcon = {
                    Switch(
                        thumbContent = {
                            if (mainSharedState.datastore.enableInnerBrowser) {
                                Icon(
                                    modifier = Modifier.size(SwitchDefaults.IconSize),
                                    imageVector = Icons.Outlined.Check,
                                    contentDescription = "check",
                                )
                            }
                        },
                        checked = mainSharedState.datastore.enableInnerBrowser,
                        onCheckedChange = {
                            onMainSharedEvent(
                                MainSharedEvent.UpdateSettingSwitch(
                                    DataStoreKeys.SETTINGS_ENABLE_INNER_BROWSER,
                                    it,
                                )
                            )
                        },
                    )
                },
            ) {
                onMainSharedEvent(
                    MainSharedEvent.UpdateSettingSwitch(
                        DataStoreKeys.SETTINGS_ENABLE_INNER_BROWSER,
                        !mainSharedState.datastore.enableInnerBrowser,
                    )
                )
            }
        }
        item {
            val context = LocalContext.current
            val pm = remember {
                context.getSystemService(Context.POWER_SERVICE) as? PowerManager
            }
            SettingItem(
                title = stringResource(R.string.setting_general_battery_optimization_title),
                subTitle = stringResource(R.string.setting_general_battery_optimization_subtitle),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.MIDDLE,
                disabled = pm?.isIgnoringBatteryOptimizations(context.packageName) ?: false,
            ) {
                context.requestIgnoringBatteryOptimizationSetting()
            }
        }
        item {
            SettingItem(
                title = stringResource(R.string.setup_replay),
                selected = false,
                layoutType = layoutType,
                position = SettingGroupPosition.BOTTOM,
                clickableOnly = true,
                onClick = onOpenGuide,
            )
        }
    }
