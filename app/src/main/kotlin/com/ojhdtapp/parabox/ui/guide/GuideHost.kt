package com.ojhdtapp.parabox.ui.guide

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.progressSemantics
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.ui.NavDisplay
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.requestIgnoringBatteryOptimizationSetting
import com.ojhdtapp.parabox.domain.model.Connection
import com.ojhdtapp.parabox.domain.model.Extension
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.message.chat.image_editor.EditorTool
import com.ojhdtapp.parabox.ui.message.chat.image_editor.ImageEditorOverlay
import com.ojhdtapp.parabox.ui.setting.SettingPageEvent
import com.ojhdtapp.parabox.ui.setting.SettingPageState
import com.ojhdtapp.parabox.ui.setting.detail.*
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

// At the midpoint PagerState switches the nearest page and flips the offset sign.
// Their sum is continuous in both directions, including when a gesture is reversed.
internal fun guidePosition(page: Int, offset: Float) =
    (page + offset).coerceIn(0f, guideSteps.lastIndex.toFloat())

private val PagerState.position get() = guidePosition(currentPage, currentPageOffsetFraction)

private fun pageTransition(direction: Int) =
    (slideInHorizontally(spring(.82f, 420f)) { direction * it / 4 } + fadeIn()) togetherWith
        (slideOutHorizontally(spring(.95f, 520f)) { -direction * it / 5 } + fadeOut())

internal val GuideHeaderHeight = 60.dp

@Composable
fun GuideHost(
    model: GuideActions,
    state: GuideUiState,
    settings: SettingPageState,
    main: MainSharedState,
    event: (SettingPageEvent) -> Unit,
    update: (MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    val current = state.stack.last()
    var navigating by remember(current) { mutableStateOf(false) }
    var cropUri by rememberSaveable { mutableStateOf<Uri?>(null) }
    var windowRatio by remember { mutableStateOf<Float?>(null) }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) cropUri = uri
    }
    var asked by rememberSaveable { mutableStateOf(false) }
    val request = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
        asked = true
        model.refresh()
    }
    LifecycleResumeEffect(Unit) {
        model.refresh()
        onPauseOrDispose {}
    }
    val login = current == GuideRoute.Login
    val scope = rememberCoroutineScope()
    val pager = remember { PagerState(currentPage = current.stepIndex) { guideSteps.size } }
    val latestModel by rememberUpdatedState(model)
    LaunchedEffect(pager) {
        snapshotFlow { pager.settledPage }.collect { latestModel.settle(guideSteps[it]) }
    }
    LaunchedEffect(current) {
        if (current == GuideRoute.Extensions) event(SettingPageEvent.ReloadExtension)
    }

    // Check the live pager rather than an entry callback captured before the last recomposition.
    fun isSettled(page: GuideRoute) = !login && !state.saving &&
        !pager.isScrollInProgress && pager.settledPage == page.stepIndex

    fun turn(delta: Int) {
        if (login || state.saving || pager.isScrollInProgress) return
        val target = pager.settledPage + delta
        if (target in guideSteps.indices) scope.launch { pager.animateScrollToPage(target) }
    }

    fun exitLogin(done: Boolean) {
        if (navigating || !login) return
        navigating = true
        event(SettingPageEvent.InitNewExtensionConnectionDone(done))
        model.back()
    }

    BackHandler(enabled = state.replaying && current == GuideRoute.Welcome, onBack = model::finish)
    PredictiveBackHandler(enabled = !login && current != GuideRoute.Welcome && !state.saving && cropUri == null) { events ->
        val start = pager.settledPage
        if (start > 0) {
            try {
                pager.scroll {
                    events.collect { gesture ->
                        scrollBy((start - gesture.progress - pager.position) * pager.layoutInfo.pageSize)
                    }
                }
                pager.animateScrollToPage(start - 1)
            } catch (cancel: CancellationException) {
                scope.launch { pager.animateScrollToPage(start) }
                throw cancel
            }
        }
    }

    val openSettings = asked || Build.VERSION.SDK_INT < 33
    fun primary(page: GuideRoute, granted: Boolean) {
        if (!isSettled(page)) return
        if (granted) return turn(1)
        when (page) {
            GuideRoute.Notifications, GuideRoute.Battery -> try {
                when {
                    page == GuideRoute.Battery -> context.requestIgnoringBatteryOptimizationSetting()
                    openSettings -> context.startActivity(
                        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    )
                    else -> request.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
            } catch (_: RuntimeException) {
                runCatching {
                    context.startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS,
                        Uri.fromParts("package", context.packageName, null)))
                }.onFailure {
                    Toast.makeText(context, R.string.setup_unavailable, Toast.LENGTH_SHORT).show()
                }
            }
            GuideRoute.Finish -> model.finish()
            else -> turn(1)
        }
    }

    CompositionLocalProvider(LocalMinimumInteractiveComponentSize provides 48.dp) {
        Surface(Modifier.fillMaxSize()) {
            Box(Modifier.fillMaxSize().onSizeChanged { size ->
                if (size.width > 0 && size.height > 0) windowRatio = size.width.toFloat() / size.height
            }) {
                // Keep login outside the pager so forms cannot be dismissed by swiping.
                NavDisplay(
                    modifier = Modifier.fillMaxSize(),
                    backStack = if (login) listOf(GuideRoute.Welcome, GuideRoute.Login) else listOf(GuideRoute.Welcome),
                    onBack = { exitLogin(false) },
                    transitionSpec = { pageTransition(1) },
                    popTransitionSpec = { pageTransition(-1) },
                    predictivePopTransitionSpec = { pageTransition(-1) },
                    entryProvider = entryProvider {
                        entry<GuideRoute> { route ->
                            if (route == GuideRoute.Login) {
                                GuidePage(route, 0, false, false, main.datastore, {}, {}, {}) {
                                    val init = settings.initActionState
                                    when {
                                        init.failed -> Text(stringResource(R.string.setup_login_error))
                                        init.actionList.isEmpty() -> CircularProgressIndicator()
                                        else -> ExtensionWizardSteps(
                                            state = settings,
                                            onFinish = { exitLogin(true) },
                                            onEvent = event,
                                        )
                                    }
                                }
                            } else {
                                HorizontalPager(
                                    state = pager,
                                    modifier = Modifier.fillMaxSize().testTag("guidePager"),
                                    userScrollEnabled = !state.saving && !login && cropUri == null,
                                    key = { guideSteps[it].name },
                                ) { index ->
                                    val page = guideSteps[index]
                                    val granted = when (page) {
                                        GuideRoute.Notifications -> state.notificationsEnabled
                                        GuideRoute.Battery -> state.unrestricted
                                        else -> false
                                    }
                                    GuidePage(
                                        page, settings.connectionList.distinctBy { it.key }.size,
                                        openSettings, state.writeFailed, main.datastore,
                                        granted = granted,
                                        replaying = state.replaying,
                                        finish = { if (isSettled(page)) model.finish() },
                                        next = { if (isSettled(page)) turn(1) },
                                        primary = { primary(page, granted) },
                                    ) {
                                        when (page) {
                                            GuideRoute.Extensions -> ExtensionOptions(settings, event) {
                                                if (isSettled(page) && !navigating) {
                                                    navigating = true
                                                    model.login()
                                                    event(SettingPageEvent.InitNewConnection(it))
                                                }
                                            }
                                            GuideRoute.Appearance -> {
                                                AppearanceOptions(main.datastore, update)
                                                ChatBackgroundOptions(main.datastore, update) {
                                                    picker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                                }
                                            }
                                            else -> Unit
                                        }
                                    }
                                }
                            }
                        }
                    },
                )
                // Overlay the controls without clipping the welcome artwork to the content area.
                GuideHeader(current, pager) { if (login) exitLogin(false) else turn(-1) }
                if (cropUri != null) {
                    ImageEditorOverlay(
                        visible = true,
                        targetUri = cropUri,
                        availableTools = listOf(EditorTool.CROP, EditorTool.ROTATE),
                        allowApplyWithoutChanges = true,
                        fixedCropAspectRatio = main.chatViewportAspectRatio ?: windowRatio,
                        onDismiss = { cropUri = null },
                        onApply = { _, result ->
                            cropUri = null
                            update(MainSharedEvent.SaveChatBackground(result))
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun GuideHeader(page: GuideRoute, pager: PagerState, back: () -> Unit) {
    val colors = MaterialTheme.colorScheme
    val position = pager.position
    Row(Modifier.fillMaxWidth()
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Top))
        .height(GuideHeaderHeight).padding(start = 12.dp, end = 26.dp),
        verticalAlignment = Alignment.CenterVertically) {
        if (page != GuideRoute.Welcome) {
            IconButton(onClick = back) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, stringResource(R.string.back))
            }
        }
        Spacer(Modifier.weight(1f))
        Canvas(Modifier.size(108.dp, 8.dp).testTag("guideProgress").progressSemantics(
            position + 1f, 1f..guideSteps.size.toFloat()
        )) {
            val stride = size.width / guideSteps.size
            repeat(guideSteps.size) {
                drawCircle(colors.outlineVariant, size.height * .38f, Offset((it + .5f) * stride, center.y))
            }
            val stretch = kotlin.math.abs(pager.currentPageOffsetFraction) * 2 * stride
            val width = stride + stretch
            drawRoundRect(colors.primary, Offset((position + .5f) * stride - width / 2, 0f),
                Size(width, size.height), CornerRadius(size.height / 2))
        }
    }
}

@Composable
private fun ExtensionOptions(
    settings: SettingPageState,
    event: (SettingPageEvent) -> Unit,
    add: (Extension.Success) -> Unit,
) {
    var pending by remember { mutableStateOf<Extension.Untrusted?>(null) }
    pending?.let { item ->
        TrustExtensionDialog(item, { pending = null }) {
            pending = null
            event(SettingPageEvent.TrustExtension(item.pkg, item.signatureSha256))
        }
    }
    if (settings.connectionList.isNotEmpty()) {
        ExpressiveSectionHeader(stringResource(R.string.setting_extension_section_connections),
            settings.connectionList.size.toString())
        val context = LocalContext.current
        settings.connectionList.forEachIndexed { index, connection ->
            key(connection.connectionId) {
                val status = if (connection is Connection.ConnectionSuccess)
                    connection.getStatus().collectAsState().value.toDisplayStatus(context)
                else connection.currentDisplayStatus(context)
                ConnectionListItem(
                    modifier = Modifier.padding(bottom = 2.dp),
                    connection = connection,
                    extensionIcon = settings.extensionList.find { it.key == connection.key }?.icon,
                    status = status,
                    shape = groupedCardShape(index, settings.connectionList.size),
                )
            }
        }
        ExpressiveSectionHeader(stringResource(R.string.setting_extension_section_available))
    }
    if (settings.extensionList.isEmpty()) Text(stringResource(R.string.setup_empty))
    settings.extensionList.forEachIndexed { index, item ->
        ExtensionListItem(Modifier.padding(bottom = 2.dp), item, groupedCardShape(index, settings.extensionList.size)) {
            when (item) {
                is Extension.Success -> add(item)
                is Extension.Untrusted -> pending = item
                is Extension.Error -> Unit
            }
        }
    }
    TextButton(onClick = { event(SettingPageEvent.ReloadExtension) }) { Text(stringResource(R.string.refresh)) }
}

@Composable
internal fun GuidePage(
    page: GuideRoute,
    count: Int,
    openSettings: Boolean,
    failed: Boolean,
    preferences: MainSharedState.DataStore,
    finish: () -> Unit,
    next: () -> Unit,
    primary: () -> Unit,
    replaying: Boolean = false,
    granted: Boolean = false,
    options: @Composable () -> Unit,
) {
    var confirmSkip by rememberSaveable { mutableStateOf(false) }
    if (confirmSkip) {
        AlertDialog(
            onDismissRequest = { confirmSkip = false },
            title = { Text(stringResource(R.string.setup_skip)) },
            text = { Text(stringResource(R.string.setup_skip_body)) },
            confirmButton = { TextButton(onClick = { confirmSkip = false; finish() }) { Text(stringResource(R.string.confirm)) } },
            dismissButton = { TextButton(onClick = { confirmSkip = false }) { Text(stringResource(R.string.cancel)) } },
        )
    }
    if (page == GuideRoute.Welcome) {
        GuideWelcomePage(replaying, failed, primary) {
            if (replaying) finish() else confirmSkip = true
        }
        return
    }
    val title = when (page) {
        GuideRoute.Welcome -> R.string.setup_welcome
        GuideRoute.Extensions -> R.string.setup_extensions
        GuideRoute.Notifications -> R.string.setup_notify
        GuideRoute.Battery -> R.string.setup_battery
        GuideRoute.Appearance -> R.string.setup_appearance
        GuideRoute.Finish -> R.string.setup_finish
        GuideRoute.Login -> R.string.extension
    }
    val description = when (page) {
        GuideRoute.Welcome -> stringResource(R.string.setup_intro)
        GuideRoute.Extensions -> stringResource(R.string.setup_ext_body)
        GuideRoute.Notifications -> stringResource(R.string.setup_notify_body)
        GuideRoute.Battery -> stringResource(R.string.setup_battery_body)
        GuideRoute.Finish -> if (count == 0) stringResource(R.string.setup_none) else stringResource(R.string.setup_count, count)
        else -> null
    }
    val action = if (granted) R.string.next_step else when (page) {
        GuideRoute.Welcome -> R.string.setup_start
        GuideRoute.Notifications -> if (openSettings) R.string.setup_settings else R.string.setup_allow
        GuideRoute.Battery -> R.string.setup_power
        GuideRoute.Finish -> if (replaying) R.string.setup_return else R.string.setup_enter
        GuideRoute.Extensions -> if (count == 0) R.string.setup_later else R.string.next_step
        else -> R.string.next_step
    }
    val colors = MaterialTheme.colorScheme
    BoxWithConstraints(Modifier.fillMaxSize().safeDrawingPadding().imePadding().padding(top = GuideHeaderHeight)) {
        val wide = maxWidth >= 640.dp && maxHeight >= 300.dp && page != GuideRoute.Login
        Row(Modifier.fillMaxSize(), verticalAlignment = Alignment.CenterVertically) {
            if (wide) GuideArt(page, preferences, Modifier.weight(1f).heightIn(max = 420.dp).fillMaxHeight())
            Column(Modifier.weight(1f).fillMaxHeight().padding(horizontal = 24.dp)) {
                if (page == GuideRoute.Login) {
                    Text(stringResource(title), style = MaterialTheme.typography.headlineMedium,
                        modifier = Modifier.padding(bottom = 20.dp))
                    options()
                    return@Column
                }
                BoxWithConstraints(Modifier.weight(1f).fillMaxWidth()) {
                    val available = maxHeight
                    Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).heightIn(min = available)) {
                        Text(stringResource(title), style = MaterialTheme.typography.displaySmall,
                            modifier = Modifier.padding(top = 12.dp, bottom = 12.dp))
                        if (description != null) Text(description, style = MaterialTheme.typography.bodyLarge,
                            color = colors.onSurfaceVariant)
                        if (!wide) {
                            val height = when (page) {
                                GuideRoute.Extensions -> 152.dp
                                GuideRoute.Appearance -> 224.dp
                                else -> (available * .64f).coerceIn(190.dp, 390.dp)
                            }
                            GuideArt(page, preferences, Modifier.fillMaxWidth().height(height))
                        } else Spacer(Modifier.height(24.dp))
                        if (granted) {
                            Row(Modifier.background(colors.primaryContainer, CircleShape).padding(horizontal = 18.dp, vertical = 12.dp),
                                verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Outlined.CheckCircle, null, tint = colors.onPrimaryContainer)
                                Spacer(Modifier.width(8.dp))
                                Text(stringResource(if (page == GuideRoute.Notifications) R.string.setup_notify_on else R.string.setup_power_on),
                                    color = colors.onPrimaryContainer, style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        options()
                    }
                }
                if (failed) Text(stringResource(R.string.setup_failed), color = colors.error)
                FlowRow(
                    Modifier.fillMaxWidth().padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    itemVerticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!granted && (page == GuideRoute.Battery || page == GuideRoute.Notifications)) {
                        TextButton(onClick = next) { Text(stringResource(R.string.setup_later)) }
                    } else Spacer(Modifier.width(1.dp))
                    Button(onClick = primary, modifier = Modifier.heightIn(min = 56.dp),
                        contentPadding = PaddingValues(horizontal = 26.dp, vertical = 12.dp)) {
                        Text(stringResource(action), style = MaterialTheme.typography.titleMedium)
                    }
                }
            }
        }
    }
}
