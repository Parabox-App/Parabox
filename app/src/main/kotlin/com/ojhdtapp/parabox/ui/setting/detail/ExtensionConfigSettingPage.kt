package com.ojhdtapp.parabox.ui.setting.detail

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.optBooleanOrNull
import com.ojhdtapp.parabox.core.util.optStringOrNull
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import com.ojhdtapp.parabox.ui.common.PredictiveBackGuardContainer
import com.ojhdtapp.parabox.ui.common.TextInputDialog
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingGroupPosition
import com.ojhdtapp.parabox.ui.setting.SettingHeader
import com.ojhdtapp.parabox.ui.setting.SettingItem
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.paraboxdevelopmentkit.model.ParaboxResult
import com.ojhdtapp.paraboxdevelopmentkit.model.config_item.ParaboxConfigItem
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitActionResult

@Composable
fun ExtensionConfigSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    var showConfirmDialogIfModified by remember { mutableStateOf(false) }
    val handleBack = {
        if (state.configState.modified) {
            showConfirmDialogIfModified = true
        } else {
            onNavigateBack()
        }
    }
    if (showConfirmDialogIfModified) {
        ParaboxAlertDialog(
            onDismissRequest = { showConfirmDialogIfModified = false },
            title = {
                Text(text = stringResource(R.string.setting_config_unsaved_title))
            },
            text = {
                Text(text = stringResource(R.string.setting_config_unsaved_message))
            },
            confirmButton = {
                TextButton(onClick = {
                    showConfirmDialogIfModified = false
                    onEvent(SettingPageEvent.SubmitConnectionConfig)
                    onNavigateBack()
                }) {
                    Text(text = stringResource(R.string.save_and_exit))
                }
            },
            dismissButton = {
                TextButton(onClick = {
                    showConfirmDialogIfModified = false
                    onNavigateBack()
                }) {
                    Text(text = stringResource(R.string.setting_config_discard_changes))
                }
            },
        )
    }
    PredictiveBackGuardContainer(
        enabled = state.configState.modified,
        onIntercepted = { showConfirmDialogIfModified = true },
    ) {
        SettingDetailScaffold(
            modifier = modifier,
            title = state.configState.originalConnection?.name ?: stringResource(R.string.connection),
            layoutType = layoutType,
            showBackInSplit = true,
            onNavigateBack = handleBack,
            actions = {
                FilledTonalButton(
                    modifier = Modifier.padding(end = 12.dp),
                    onClick = {
                        onEvent(SettingPageEvent.SubmitConnectionConfig)
                        Toast.makeText(
                            context,
                            context.getString(R.string.setting_config_changes_applied),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(text = stringResource(R.string.save))
                }
            },
            splitActions = {
                Button(
                    onClick = {
                        onEvent(SettingPageEvent.SubmitConnectionConfig)
                        Toast.makeText(
                            context,
                            context.getString(R.string.setting_config_changes_applied),
                            Toast.LENGTH_SHORT,
                        ).show()
                    },
                ) {
                    Text(text = stringResource(R.string.save))
                }
            },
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
            )
        }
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
    val configList = state.configState.configList
    LazyColumn(
        modifier = modifier,
        contentPadding = contentPadding,
    ) {
        itemsIndexed(items = configList) { index, paraboxConfig ->
            val prevIsItem = index > 0 && configList[index - 1] !is ParaboxConfigItem.Category
            val nextIsItem = index < configList.lastIndex && configList[index + 1] !is ParaboxConfigItem.Category
            val position = when {
                prevIsItem && nextIsItem -> SettingGroupPosition.MIDDLE
                prevIsItem -> SettingGroupPosition.BOTTOM
                nextIsItem -> SettingGroupPosition.TOP
                else -> SettingGroupPosition.SINGLE
            }
            when (paraboxConfig) {
                is ParaboxConfigItem.Category -> {
                    SettingHeader(
                        text = paraboxConfig.title,
                        isFirst = index == 0,
                    )
                }

                is ParaboxConfigItem.TextInputConfigItem -> {
                    var openDialog by remember { mutableStateOf(false) }
                    val defaultValue =
                        state.configState.originalConnection?.extra?.optStringOrNull(paraboxConfig.key)
                            ?: paraboxConfig.defaultValue
                    var errMsg by remember {
                        mutableStateOf<String?>(null)
                    }
                    TextInputDialog(
                        openDialog = openDialog,
                        title = paraboxConfig.title,
                        description = paraboxConfig.description,
                        defaultValue = defaultValue,
                        label = paraboxConfig.label,
                        keyboardType = paraboxConfig.type.toComposeKeyboardType(),
                        errMsg = errMsg,
                        onConfirm = { value ->
                            onEvent(
                                SettingPageEvent.ValidateConnectionConfigItem(paraboxConfig, value) { result ->
                                    if (result is ParaboxInitActionResult.Error) {
                                        errMsg = result.message
                                    } else {
                                        errMsg = null
                                        onEvent(SettingPageEvent.WriteConnectionConfigCache(paraboxConfig, value))
                                        openDialog = false
                                    }
                                }
                            )
                        },
                        onDismiss = {
                            openDialog = false
                        },
                    )
                    SettingItem(
                        title = paraboxConfig.title,
                        subTitle = state.configState.cacheExtra?.optStringOrNull(paraboxConfig.key)?.takeIf { it.isNotBlank() }
                            ?: paraboxConfig.description.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.setting_config_empty_value),
                        selected = false,
                        layoutType = layoutType,
                        position = position,
                    ) {
                        openDialog = true
                    }
                }

                is ParaboxConfigItem.SwitchConfigItem -> {
                    var checked by remember {
                        mutableStateOf(
                            state.configState.originalConnection?.extra?.optBooleanOrNull(paraboxConfig.key)
                                ?: paraboxConfig.defaultValue
                        )
                    }
                    SettingItem(
                        title = paraboxConfig.title,
                        subTitle = paraboxConfig.description,
                        selected = false,
                        layoutType = layoutType,
                        position = position,
                        trailingIcon = {
                            Switch(
                                thumbContent = {
                                    if (checked) {
                                        Icon(
                                            modifier = Modifier.size(SwitchDefaults.IconSize),
                                            imageVector = Icons.Outlined.Check,
                                            contentDescription = "check",
                                        )
                                    }
                                },
                                checked = checked,
                                onCheckedChange = {
                                    checked = it
                                    onEvent(SettingPageEvent.WriteConnectionConfigCache(paraboxConfig, it))
                                },
                            )
                        },
                    ) {
                        checked = !checked
                        onEvent(
                            SettingPageEvent.WriteConnectionConfigCache(
                                paraboxConfig,
                                checked,
                            )
                        )
                    }
                }

                is ParaboxConfigItem.SelectConfigItem -> {
                    var openDialog by remember { mutableStateOf(false) }
                    val currentValue = state.configState.cacheExtra?.optStringOrNull(paraboxConfig.key)
                        ?: paraboxConfig.defaultValue?.let { paraboxConfig.options.getOrNull(it) }
                        ?: paraboxConfig.options.firstOrNull().orEmpty()
                    if (openDialog) {
                        ParaboxAlertDialog(
                            onDismissRequest = { openDialog = false },
                            title = { Text(text = paraboxConfig.title) },
                            text = {
                                Column {
                                    paraboxConfig.options.forEach { option ->
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onEvent(
                                                        SettingPageEvent.WriteConnectionConfigCache(
                                                            paraboxConfig,
                                                            option,
                                                        )
                                                    )
                                                    openDialog = false
                                                }
                                                .padding(vertical = 4.dp),
                                        ) {
                                            RadioButton(
                                                selected = currentValue == option,
                                                onClick = {
                                                    onEvent(
                                                        SettingPageEvent.WriteConnectionConfigCache(
                                                            paraboxConfig,
                                                            option,
                                                        )
                                                    )
                                                    openDialog = false
                                                },
                                            )
                                            Spacer(modifier = Modifier.width(8.dp))
                                            Text(text = option)
                                        }
                                    }
                                }
                            },
                            confirmButton = {
                                TextButton(onClick = { openDialog = false }) {
                                    Text(stringResource(R.string.setting_close))
                                }
                            },
                        )
                    }
                    SettingItem(
                        title = paraboxConfig.title,
                        subTitle = currentValue.ifBlank { paraboxConfig.description },
                        selected = false,
                        layoutType = layoutType,
                        position = position,
                    ) {
                        openDialog = true
                    }
                }

                is ParaboxConfigItem.ActionConfigItem -> {
                    val actionContext = LocalContext.current
                    var openConfirm by remember { mutableStateOf(false) }
                    val executeAction = {
                        onEvent(
                            SettingPageEvent.ExecuteConnectionConfigAction(paraboxConfig) { res ->
                                val msg = if (res.code == ParaboxResult.SUCCESS) {
                                    res.message.ifBlank { actionContext.getString(R.string.setting_action_success) }
                                } else {
                                    actionContext.getString(R.string.setting_action_failed, res.message)
                                }
                                Toast.makeText(actionContext, msg, Toast.LENGTH_SHORT).show()
                            }
                        )
                    }
                    val confirmModel = paraboxConfig.confirmModel
                    if (openConfirm && confirmModel != null) {
                        ParaboxAlertDialog(
                            onDismissRequest = { openConfirm = false },
                            title = { Text(text = confirmModel.title) },
                            text = { Text(text = confirmModel.description) },
                            confirmButton = {
                                TextButton(onClick = {
                                    openConfirm = false
                                    executeAction()
                                }) {
                                    Text(text = confirmModel.confirmText.ifBlank { stringResource(R.string.confirm) })
                                }
                            },
                            dismissButton = {
                                TextButton(onClick = { openConfirm = false }) {
                                    Text(text = confirmModel.cancelText.ifBlank { stringResource(R.string.cancel) })
                                }
                            },
                        )
                    }
                    SettingItem(
                        title = paraboxConfig.title,
                        subTitle = paraboxConfig.description,
                        selected = false,
                        layoutType = layoutType,
                        position = position,
                    ) {
                        if (confirmModel != null) {
                            openConfirm = true
                        } else {
                            executeAction()
                        }
                    }
                }
            }
        }
    }
}
