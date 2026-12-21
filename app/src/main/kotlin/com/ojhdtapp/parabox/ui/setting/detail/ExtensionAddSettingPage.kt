package com.ojhdtapp.parabox.ui.setting.detail

import android.app.Activity
import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.SwitchAccount
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.setting.SettingDetailScaffold
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxInitAction
import com.ojhdtapp.paraboxdevelopmentkit.model.init_actions.ParaboxSavedAccount
import com.ojhdtapp.paraboxdevelopmentkit.v2.ParaboxExtensionConstants

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExtensionAddSettingPage(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    var finishedSuccessfully by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        onDispose {
            if (!finishedSuccessfully) {
                onEvent(SettingPageEvent.InitNewExtensionConnectionDone(false))
            }
        }
    }
    SettingDetailScaffold(
        modifier = modifier,
        title = state.initActionState.name ?: stringResource(R.string.extension),
        layoutType = layoutType,
        showBackInSplit = true,
        onNavigateBack = onNavigateBack,
    ) { innerPadding ->
        ExtensionWizardSteps(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            state = state,
            onFinish = {
                finishedSuccessfully = true
                onEvent(SettingPageEvent.InitNewExtensionConnectionDone(true))
                onNavigateBack()
            },
            onEvent = onEvent,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun ExtensionWizardSteps(
    modifier: Modifier = Modifier,
    state: SettingPageState,
    onFinish: () -> Unit,
    onEvent: (SettingPageEvent) -> Unit,
) {
    val initState = state.initActionState

    LaunchedEffect(initState.quickAddCompleted) {
        if (initState.quickAddCompleted) {
            onFinish()
        }
    }

    // When user switched from saved-accounts picker into step 0 of new-account wizard,
    // back returns smoothly to the saved-accounts picker.
    BackHandler(
        enabled = !initState.showSavedAccountsPicker &&
            initState.savedAccounts.isNotEmpty() &&
            initState.currentIndex <= 0,
    ) {
        onEvent(SettingPageEvent.SwitchToSavedAccountsPicker)
    }

    val enterSpec = MaterialTheme.motionScheme.defaultEffectsSpec<Float>()
    val exitSpec = MaterialTheme.motionScheme.fastEffectsSpec<Float>()

    AnimatedContent(
        targetState = initState.showSavedAccountsPicker,
        modifier = modifier.imePadding(),
        transitionSpec = {
            fadeIn(enterSpec) togetherWith fadeOut(exitSpec)
        },
        label = "extension_add_mode",
    ) { showPicker ->
        if (showPicker && initState.savedAccounts.isNotEmpty()) {
            SavedAccountsQuickAddContent(
                modifier = Modifier.fillMaxSize(),
                savedAccounts = initState.savedAccounts,
                isQuickAdding = initState.isQuickAdding,
                onConfirmSelection = { selections ->
                    onEvent(SettingPageEvent.AddSavedExtensionAccounts(selections))
                },
                onAddNewAccount = {
                    onEvent(SettingPageEvent.SwitchToNewAccountWizard)
                },
            )
        } else if (initState.isLoading && initState.actionList.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center,
            ) {
                ContainedLoadingIndicator()
            }
        } else {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                if (initState.savedAccounts.isNotEmpty()) {
                    item(key = "back_to_saved_accounts") {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            FilledTonalButton(
                                onClick = { onEvent(SettingPageEvent.SwitchToSavedAccountsPicker) },
                                shape = CircleShape,
                                modifier = Modifier
                                    .widthIn(max = 600.dp)
                                    .fillMaxWidth(),
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = stringResource(
                                        R.string.extension_saved_accounts_back_to_picker,
                                        initState.savedAccounts.size,
                                    )
                                )
                            }
                        }
                    }
                }
                if (initState.failed) {
                    item { Text(stringResource(R.string.setup_login_error), Modifier.padding(16.dp)) }
                }
                item {
                    Column(
                        modifier = Modifier.padding(horizontal = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        state.initActionState.actionList.forEachIndexed { index, paraboxInitAction ->
                    Row() {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.secondary
                        ) {
                            Box(
                                modifier = Modifier.size(24.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(text = "${index + 1}", color = MaterialTheme.colorScheme.onSecondary)
                            }
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(24.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                Text(
                                    text = paraboxInitAction.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))
                            AnimatedVisibility(visible = state.initActionState.currentIndex == index) {
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    if (paraboxInitAction.description.isNotEmpty()) {
                                        Text(
                                            text = paraboxInitAction.description,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                    when (paraboxInitAction) {
                                        is ParaboxInitAction.InfoAction -> {
                                            if (paraboxInitAction.errMsg.isNotEmpty()) {
                                                Text(
                                                    text = paraboxInitAction.errMsg,
                                                    color = MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                            WizardStepButtons(
                                                currentIndex = state.initActionState.currentIndex,
                                                totalSteps = state.initActionState.actionList.size,
                                                isLoading = state.initActionState.isLoading,
                                                onRevert = { onEvent(SettingPageEvent.RevertExtensionInitAction) },
                                                onSubmit = { onEvent(SettingPageEvent.SubmitExtensionInitActionResult("ok")) },
                                            )
                                        }

                                        is ParaboxInitAction.TextInputAction -> {
                                            var text by remember(paraboxInitAction.key) {
                                                mutableStateOf(paraboxInitAction.defaultValue.orEmpty())
                                            }
                                            OutlinedTextField(
                                                value = text,
                                                onValueChange = { text = it },
                                                label = { Text(text = paraboxInitAction.label) },
                                                isError = paraboxInitAction.errMsg.isNotEmpty(),
                                                supportingText = {
                                                    AnimatedVisibility(visible = paraboxInitAction.errMsg.isNotEmpty()) {
                                                        Text(text = paraboxInitAction.errMsg, style = MaterialTheme.typography.bodySmall)
                                                    }
                                                },
                                                keyboardOptions = KeyboardOptions.Default.copy(
                                                    keyboardType = paraboxInitAction.type.toComposeKeyboardType(),
                                                    imeAction = ImeAction.Done
                                                ),
                                                keyboardActions = KeyboardActions(
                                                    onDone = {
                                                        if (!state.initActionState.isLoading) {
                                                            onEvent(SettingPageEvent.SubmitExtensionInitActionResult(text))
                                                        }
                                                    }
                                                ),
                                            )
                                            WizardStepButtons(
                                                currentIndex = state.initActionState.currentIndex,
                                                totalSteps = state.initActionState.actionList.size,
                                                isLoading = state.initActionState.isLoading,
                                                onRevert = { onEvent(SettingPageEvent.RevertExtensionInitAction) },
                                                onSubmit = { onEvent(SettingPageEvent.SubmitExtensionInitActionResult(text)) },
                                            )
                                        }

                                        is ParaboxInitAction.TextInputWithImageAction -> {
                                            var text by remember(paraboxInitAction.key) {
                                                mutableStateOf(paraboxInitAction.defaultValue.orEmpty())
                                            }
                                            AsyncImage(
                                                model = paraboxInitAction.image.getModel(),
                                                contentDescription = paraboxInitAction.title,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .height(140.dp),
                                            )
                                            OutlinedTextField(
                                                value = text,
                                                onValueChange = { text = it },
                                                label = { Text(text = paraboxInitAction.label) },
                                                isError = paraboxInitAction.errMsg.isNotEmpty(),
                                                supportingText = {
                                                    AnimatedVisibility(visible = paraboxInitAction.errMsg.isNotEmpty()) {
                                                        Text(text = paraboxInitAction.errMsg, style = MaterialTheme.typography.bodySmall)
                                                    }
                                                },
                                                keyboardOptions = KeyboardOptions.Default.copy(
                                                    keyboardType = paraboxInitAction.type.toComposeKeyboardType(),
                                                    imeAction = ImeAction.Done
                                                ),
                                            )
                                            WizardStepButtons(
                                                currentIndex = state.initActionState.currentIndex,
                                                totalSteps = state.initActionState.actionList.size,
                                                isLoading = state.initActionState.isLoading,
                                                onRevert = { onEvent(SettingPageEvent.RevertExtensionInitAction) },
                                                onSubmit = { onEvent(SettingPageEvent.SubmitExtensionInitActionResult(text)) },
                                            )
                                        }

                                        is ParaboxInitAction.SelectAction -> {
                                            var selectedIndex by remember(paraboxInitAction.key) {
                                                mutableIntStateOf(paraboxInitAction.defaultValue ?: 0)
                                            }
                                            Column {
                                                paraboxInitAction.options.forEachIndexed { optIdx, option ->
                                                    Row(
                                                        verticalAlignment = Alignment.CenterVertically,
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .clickable { selectedIndex = optIdx }
                                                            .padding(vertical = 4.dp),
                                                    ) {
                                                        RadioButton(
                                                            selected = selectedIndex == optIdx,
                                                            onClick = { selectedIndex = optIdx },
                                                        )
                                                        Spacer(modifier = Modifier.width(8.dp))
                                                        Text(text = option, style = MaterialTheme.typography.bodyMedium)
                                                    }
                                                }
                                            }
                                            if (paraboxInitAction.errMsg.isNotEmpty()) {
                                                Text(
                                                    text = paraboxInitAction.errMsg,
                                                    color = MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                            WizardStepButtons(
                                                currentIndex = state.initActionState.currentIndex,
                                                totalSteps = state.initActionState.actionList.size,
                                                isLoading = state.initActionState.isLoading,
                                                onRevert = { onEvent(SettingPageEvent.RevertExtensionInitAction) },
                                                onSubmit = { onEvent(SettingPageEvent.SubmitExtensionInitActionResult(selectedIndex)) },
                                            )
                                        }

                                        is ParaboxInitAction.SwitchAction -> {
                                            var checked by remember(paraboxInitAction.key) {
                                                mutableStateOf(paraboxInitAction.defaultValue)
                                            }
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                            ) {
                                                Switch(checked = checked, onCheckedChange = { checked = it })
                                                Text(
                                                    text = if (checked) stringResource(R.string.setting_switch_on) else stringResource(R.string.setting_switch_off),
                                                    style = MaterialTheme.typography.bodyMedium,
                                                )
                                            }
                                            if (paraboxInitAction.errMsg.isNotEmpty()) {
                                                Text(
                                                    text = paraboxInitAction.errMsg,
                                                    color = MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                            WizardStepButtons(
                                                currentIndex = state.initActionState.currentIndex,
                                                totalSteps = state.initActionState.actionList.size,
                                                isLoading = state.initActionState.isLoading,
                                                onRevert = { onEvent(SettingPageEvent.RevertExtensionInitAction) },
                                                onSubmit = { onEvent(SettingPageEvent.SubmitExtensionInitActionResult(checked)) },
                                            )
                                        }

                                        is ParaboxInitAction.ExternalAuthAction -> {
                                            val context = LocalContext.current
                                            val launcher = rememberLauncherForActivityResult(
                                                contract = ActivityResultContracts.StartActivityForResult()
                                            ) { res ->
                                                if (res.resultCode == Activity.RESULT_OK) {
                                                    val payload = res.data?.getStringExtra(
                                                        ParaboxExtensionConstants.EXTRA_AUTH_RESULT_KEY
                                                    ) ?: res.data?.dataString.orEmpty()
                                                    onEvent(SettingPageEvent.SubmitExtensionInitActionResult(payload))
                                                }
                                            }
                                            Button(
                                                enabled = !state.initActionState.isLoading,
                                                onClick = {
                                                    val intent = when {
                                                        paraboxInitAction.activityAction.isNotBlank() -> Intent(
                                                            paraboxInitAction.activityAction
                                                        ).apply {
                                                            if (paraboxInitAction.targetPackage.isNotBlank()) {
                                                                setPackage(paraboxInitAction.targetPackage)
                                                            }
                                                        }
                                                        paraboxInitAction.authUrl.isNotBlank() -> Intent(
                                                            Intent.ACTION_VIEW,
                                                            Uri.parse(paraboxInitAction.authUrl),
                                                        )
                                                        else -> null
                                                    }
                                                    if (intent != null && intent.resolveActivity(context.packageManager) != null) {
                                                        launcher.launch(intent)
                                                    }
                                                }
                                            ) {
                                                Text(text = paraboxInitAction.buttonLabel.ifBlank { stringResource(R.string.setting_go_to_auth) })
                                            }
                                            if (paraboxInitAction.errMsg.isNotEmpty()) {
                                                Text(
                                                    text = paraboxInitAction.errMsg,
                                                    color = MaterialTheme.colorScheme.error,
                                                    style = MaterialTheme.typography.bodySmall,
                                                )
                                            }
                                            if (state.initActionState.currentIndex > 0) {
                                                OutlinedButton(onClick = {
                                                    onEvent(SettingPageEvent.RevertExtensionInitAction)
                                                }) {
                                                    Text(text = stringResource(R.string.last_step))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                Row() {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.secondary
                    ) {
                        Box(
                            modifier = Modifier.size(24.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(text = "${state.initActionState.actionList.size + 1}", color = MaterialTheme.colorScheme.onSecondary)
                        }
                    }
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(24.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            Text(
                                text = stringResource(R.string.finish),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        AnimatedVisibility(visible = state.initActionState.currentIndex == state.initActionState.actionList.size) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = stringResource(R.string.setting_extension_add_completed_des),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Row() {
                                    if (state.initActionState.currentIndex > 0) {
                                        OutlinedButton(onClick = {
                                            onEvent(SettingPageEvent.RevertExtensionInitAction)
                                        }) {
                                            Text(text = stringResource(R.string.last_step))
                                        }
                                        Spacer(modifier = Modifier.width(8.dp))
                                    }
                                    Button(onClick = onFinish) {
                                        Text(text = stringResource(R.string.finish))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SavedAccountsQuickAddContent(
    modifier: Modifier = Modifier,
    savedAccounts: List<ParaboxSavedAccount>,
    isQuickAdding: Boolean,
    onConfirmSelection: (List<Pair<ParaboxSavedAccount, String>>) -> Unit,
    onAddNewAccount: () -> Unit,
) {
    var selectedIds by remember(savedAccounts) {
        mutableStateOf(
            savedAccounts.firstOrNull()?.accountId?.let { setOf(it) } ?: emptySet()
        )
    }
    val aliasMap = remember(savedAccounts) {
        mutableStateMapOf<String, String>().apply {
            savedAccounts.forEach { acct ->
                put(acct.accountId, acct.suggestedAlias.ifBlank { acct.displayName })
            }
        }
    }

    LazyColumn(
        modifier = modifier.navigationBarsPadding(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        item(key = "saved_accounts_hero") {
            Card(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(28.dp),
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(RoundedCornerShape(16.dp))
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SwitchAccount,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Text(
                            text = stringResource(
                                R.string.extension_saved_accounts_title,
                                savedAccounts.size,
                            ),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Text(
                            text = stringResource(R.string.extension_saved_accounts_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }

        item(key = "saved_accounts_list") {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                savedAccounts.forEachIndexed { index, account ->
                    val isSelected = account.accountId in selectedIds
                    SavedAccountSelectableCard(
                        account = account,
                        isSelected = isSelected,
                        isFirst = index == 0,
                        isLast = index == savedAccounts.lastIndex,
                        alias = aliasMap[account.accountId].orEmpty(),
                        onAliasChange = { aliasMap[account.accountId] = it },
                        onToggle = {
                            selectedIds = if (isSelected) {
                                selectedIds - account.accountId
                            } else {
                                selectedIds + account.accountId
                            }
                        },
                    )
                }
            }
            Spacer(modifier = Modifier.height(24.dp))
        }

        item(key = "saved_accounts_actions") {
            Column(
                modifier = Modifier
                    .widthIn(max = 600.dp)
                    .fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Button(
                    enabled = selectedIds.isNotEmpty() && !isQuickAdding,
                    onClick = {
                        val selections = savedAccounts
                            .filter { it.accountId in selectedIds }
                            .map { acct ->
                                acct to (aliasMap[acct.accountId]?.trim().orEmpty())
                            }
                        onConfirmSelection(selections)
                    },
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 15.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    if (isQuickAdding) {
                        LoadingIndicator(modifier = Modifier.size(22.dp))
                    } else {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = stringResource(
                                R.string.extension_saved_accounts_add_selected,
                                selectedIds.size,
                            ),
                            style = MaterialTheme.typography.labelLarge,
                        )
                    }
                }

                FilledTonalButton(
                    enabled = !isQuickAdding,
                    onClick = onAddNewAccount,
                    shape = CircleShape,
                    contentPadding = PaddingValues(vertical = 14.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = Icons.Rounded.PersonAdd,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.extension_saved_accounts_add_new),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun SavedAccountSelectableCard(
    account: ParaboxSavedAccount,
    isSelected: Boolean,
    isFirst: Boolean,
    isLast: Boolean,
    alias: String,
    onAliasChange: (String) -> Unit,
    onToggle: () -> Unit,
) {
    val topCorner by animateDpAsState(
        targetValue = when {
            isSelected -> 22.dp
            isFirst -> 24.dp
            else -> 6.dp
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "saved_card_top_corner",
    )
    val bottomCorner by animateDpAsState(
        targetValue = when {
            isSelected -> 22.dp
            isLast -> 24.dp
            else -> 6.dp
        },
        animationSpec = MaterialTheme.motionScheme.fastSpatialSpec(),
        label = "saved_card_bottom_corner",
    )
    val shape = RoundedCornerShape(
        topStart = topCorner,
        topEnd = topCorner,
        bottomStart = bottomCorner,
        bottomEnd = bottomCorner,
    )

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .clickable(onClick = onToggle),
        shape = shape,
        colors = CardDefaults.cardColors(
            containerColor = if (isSelected) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.42f)
            } else {
                MaterialTheme.colorScheme.surfaceContainer
            },
        ),
        border = if (isSelected) {
            BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.7f))
        } else {
            null
        },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(44.dp)
                        .clip(CircleShape)
                        .background(
                            if (isSelected) MaterialTheme.colorScheme.primary
                            else MaterialTheme.colorScheme.secondaryContainer
                        ),
                    contentAlignment = Alignment.Center,
                ) {
                    val initial = account.displayName.trim().firstOrNull()?.uppercaseChar()?.toString() ?: "?"
                    Text(
                        text = initial,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = if (isSelected) {
                            MaterialTheme.colorScheme.onPrimary
                        } else {
                            MaterialTheme.colorScheme.onSecondaryContainer
                        },
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = account.displayName.ifBlank { account.accountId },
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (account.subtitle.isNotBlank()) {
                        Text(
                            text = account.subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }

                Surface(
                    modifier = Modifier.size(26.dp),
                    shape = CircleShape,
                    color = if (isSelected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerHigh
                    },
                    border = if (isSelected) null else BorderStroke(1.5.dp, MaterialTheme.colorScheme.outline),
                ) {
                    if (isSelected) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(visible = isSelected) {
                OutlinedTextField(
                    value = alias,
                    onValueChange = onAliasChange,
                    singleLine = true,
                    shape = RoundedCornerShape(16.dp),
                    label = { Text(stringResource(R.string.extension_saved_accounts_alias_label)) },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun WizardStepButtons(
    currentIndex: Int,
    totalSteps: Int,
    isLoading: Boolean,
    onRevert: () -> Unit,
    onSubmit: () -> Unit,
) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        if (currentIndex > 0) {
            OutlinedButton(enabled = !isLoading, onClick = onRevert) {
                Text(text = stringResource(R.string.last_step))
            }
            Spacer(modifier = Modifier.width(8.dp))
        }
        if (currentIndex <= totalSteps - 1) {
            Button(enabled = !isLoading, onClick = onSubmit) {
                if (isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                    Spacer(modifier = Modifier.width(8.dp))
                }
                Text(text = stringResource(R.string.next_step))
            }
        }
    }
}

fun ParaboxInitAction.KeyboardType.toComposeKeyboardType(): KeyboardType {
    return when (this) {
        ParaboxInitAction.KeyboardType.TEXT -> KeyboardType.Text
        ParaboxInitAction.KeyboardType.NUMBER ->KeyboardType.Number
        ParaboxInitAction.KeyboardType.EMAIL -> KeyboardType.Email
        ParaboxInitAction.KeyboardType.PASSWORD -> KeyboardType.Password
    }
}