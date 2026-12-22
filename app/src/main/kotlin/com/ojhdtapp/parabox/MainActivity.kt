package com.ojhdtapp.parabox

import com.ojhdtapp.parabox.ui.common.paneFocusAnchor

import com.ojhdtapp.parabox.ui.file.FilePage
import android.animation.AnimatorSet
import android.animation.ObjectAnimator
import android.animation.ValueAnimator
import android.app.UiModeManager
import android.content.Context
import android.content.Intent
import com.ojhdtapp.parabox.ui.guide.GuideHost
import com.ojhdtapp.parabox.ui.guide.GuideViewModel
import android.os.Build
import android.os.Bundle
import android.util.Log
import android.view.View
import android.view.WindowManager
import android.view.animation.PathInterpolator
import androidx.core.animation.doOnCancel
import androidx.core.animation.doOnEnd
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.result.ActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material3.LocalMinimumInteractiveComponentSize
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.adaptive.currentWindowAdaptiveInfo
import androidx.compose.material3.adaptive.navigation.BackNavigationBehavior
import androidx.compose.material3.adaptive.navigation3.ListDetailSceneStrategy
import androidx.compose.material3.adaptive.navigation3.rememberListDetailSceneStrategy
import androidx.window.core.layout.WindowSizeClass
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.animation.core.Animatable
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.flowWithLifecycle
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.ui.NavDisplay
import androidx.navigationevent.compose.LocalNavigationEventDispatcherOwner
import androidx.navigationevent.setViewTreeNavigationEventDispatcherOwner
import androidx.paging.compose.collectAsLazyPagingItems
import com.google.android.play.core.install.InstallStateUpdatedListener
import com.google.android.play.core.install.model.InstallStatus
import com.google.android.play.core.ktx.installStatus
import com.ojhdtapp.parabox.core.util.CacheUtil
import com.ojhdtapp.parabox.core.util.DataStoreKeys
import com.ojhdtapp.parabox.core.util.DeviceUtil
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.LocalCacheUtil
import com.ojhdtapp.parabox.core.util.LocalFileUtil
import com.ojhdtapp.parabox.core.util.LocalPlayAppUpdateUtil
import com.ojhdtapp.parabox.core.util.NotificationUtil
import com.ojhdtapp.parabox.core.util.PlayAppUpdateUtil
import com.ojhdtapp.parabox.core.util.audio.AudioPlayer
import com.ojhdtapp.parabox.core.util.audio.AudioRecorder
import com.ojhdtapp.parabox.core.util.audio.LocalAudioPlayer
import com.ojhdtapp.parabox.core.util.audio.LocalAudioRecorder
import com.ojhdtapp.parabox.data.local.AppDatabase
import com.ojhdtapp.parabox.domain.cloud.LocalCloudService
import com.ojhdtapp.parabox.domain.service.ExtensionServiceConnection
import com.ojhdtapp.parabox.domain.service.extension.ExtensionManager
import com.ojhdtapp.parabox.protocol.v2.LifecycleEventProto
import com.ojhdtapp.parabox.ui.MainSharedEffect
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedViewModel
import com.ojhdtapp.parabox.ui.RootNavigateTarget
import com.ojhdtapp.parabox.ui.common.ChangeLogBottomSheet
import com.ojhdtapp.parabox.ui.common.ChatPickerDialog
import com.ojhdtapp.parabox.ui.common.ContactPickerDialog
import com.ojhdtapp.parabox.ui.common.DateRangePickerDialog
import com.ojhdtapp.parabox.ui.common.FixedInsets
import com.ojhdtapp.parabox.ui.common.AccountStatusPanelOverlay
import com.ojhdtapp.parabox.ui.common.LocalAccountPanelSharedTransitionScope
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.LocalWindowOverlayRegistry
import com.ojhdtapp.parabox.ui.common.NewChatBottomSheet
import com.ojhdtapp.parabox.ui.common.WindowOverlayHost
import com.ojhdtapp.parabox.ui.common.WindowOverlayRegistry
import com.ojhdtapp.parabox.ui.common.LocalFixedInsets
import com.ojhdtapp.parabox.ui.common.LocalSystemUiController
import com.ojhdtapp.parabox.ui.common.StatusBarProgressiveBlurOverlay
import com.ojhdtapp.parabox.ui.common.SystemUiController
import dev.chrisbanes.haze.hazeSource
import dev.chrisbanes.haze.rememberHazeState
import com.ojhdtapp.parabox.ui.common.enableTransparentNavigationBar
import com.ojhdtapp.parabox.ui.contact.ContactDetailPage
import com.ojhdtapp.parabox.ui.contact.ContactDetailPlaceholder
import com.ojhdtapp.parabox.ui.contact.ContactPage
import com.ojhdtapp.parabox.ui.contact.ContactPageViewModel
import com.ojhdtapp.parabox.ui.file.FileOverlaysHost
import com.ojhdtapp.parabox.ui.file.FilePageEvent
import com.ojhdtapp.parabox.ui.file.FilePageViewModel
import com.ojhdtapp.parabox.ui.message.ContactDetailDialog
import com.ojhdtapp.parabox.ui.message.MessageDialogsHost
import com.ojhdtapp.parabox.ui.message.MessagePage
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageViewModel
import com.ojhdtapp.parabox.ui.message.chat.ChatImagePreviewerEffectHost
import com.ojhdtapp.parabox.ui.message.chat.ChatInfoExtraPane
import com.ojhdtapp.parabox.ui.message.chat.ChatPage
import com.ojhdtapp.parabox.ui.message.chat.EmptyChatPage
import com.ojhdtapp.parabox.ui.message.chat.LocationPreviewer
import com.ojhdtapp.parabox.ui.message.chat.MyImagePreviewer
import com.ojhdtapp.parabox.ui.message.chat.rememberChatImagePreviewerState
import com.ojhdtapp.parabox.ui.navigation.AppNavTransitions
import com.ojhdtapp.parabox.ui.navigation.MenuRoute
import com.ojhdtapp.parabox.ui.navigation.MenuTab
import com.ojhdtapp.parabox.ui.navigation.RootRoute
import com.ojhdtapp.parabox.ui.navigation.SceneKeys
import com.ojhdtapp.parabox.ui.navigation.rememberAppPaneScaffoldDirective
import com.ojhdtapp.parabox.ui.navigation.suite.NavigationSuite
import com.ojhdtapp.parabox.ui.navigation.toLayoutType
import com.ojhdtapp.parabox.ui.navigation.toSetting
import com.ojhdtapp.parabox.ui.navigation.toTopLevelRoute
import com.ojhdtapp.parabox.ui.setting.SettingPageViewModel
import com.ojhdtapp.parabox.ui.setting.SettingPageWrapperUi
import com.ojhdtapp.parabox.ui.theme.AppTheme
import com.ojhdtapp.parabox.ui.theme.FontSize
import com.ojhdtapp.parabox.ui.theme.LocalFontSize
import com.ojhdtapp.parabox.ui.theme.isDarkTheme
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxCloudService
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.withContext
import javax.inject.Inject

@AndroidEntryPoint
class MainActivity : AppCompatActivity() {
    @Inject
    lateinit var fileUtil: FileUtil

    @Inject
    lateinit var notificationUtil: NotificationUtil

    @Inject
    lateinit var appDatabase: AppDatabase

    @Inject
    lateinit var cloudService: ParaboxCloudService

    @Inject
    lateinit var audioPlayer: AudioPlayer

    @Inject
    lateinit var extensionManager: ExtensionManager

    private lateinit var extensionServiceConnection: ExtensionServiceConnection
    private lateinit var playAppUpdateUtil: PlayAppUpdateUtil

    private sealed interface PendingChatLaunch {
        val token: Long

        data class ByChatId(
            val chatId: Long,
            override val token: Long = System.nanoTime(),
        ) : PendingChatLaunch

        data class ByPlatformKey(
            val pkg: String,
            val connectionId: Long,
            val chatUid: String,
            override val token: Long = System.nanoTime(),
        ) : PendingChatLaunch
    }

    private val pendingChatLaunch = MutableStateFlow<PendingChatLaunch?>(null)

    private fun extractPendingChatLaunch(intent: Intent?): PendingChatLaunch? {
        if (intent == null) return null
        val data = intent.data
        if (data?.scheme == "parabox" && data.host == "chat") {
            val chatId = data.lastPathSegment?.toLongOrNull()
            if (chatId != null && chatId > 0L) {
                return PendingChatLaunch.ByChatId(chatId)
            }
        }
        val extraChatId = intent.getLongExtra(NotificationUtil.EXTRA_CHAT_ID, -1L)
        if (extraChatId > 0L) {
            return PendingChatLaunch.ByChatId(extraChatId)
        }
        val pkg = intent.getStringExtra(NotificationUtil.EXTRA_CHAT_PKG).orEmpty()
        val connectionId = intent.getLongExtra(NotificationUtil.EXTRA_CONNECTION_ID, -1L)
        val chatUid = intent.getStringExtra(NotificationUtil.EXTRA_CHAT_UID).orEmpty()
        if (pkg.isNotBlank() && connectionId > 0L && chatUid.isNotBlank()) {
            return PendingChatLaunch.ByPlatformKey(pkg, connectionId, chatUid)
        }
        return null
    }

    private fun consumeNotificationIntent(intent: Intent?) {
        extractPendingChatLaunch(intent)?.let { request ->
            pendingChatLaunch.value = request
        }
    }

    @OptIn(ExperimentalMaterial3AdaptiveApi::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        val splashScreen = installSplashScreen()
        super.onCreate(savedInstanceState)
        if (savedInstanceState == null || savedInstanceState.getBoolean("pendingChat")) {
            consumeNotificationIntent(intent)
        }
        extensionServiceConnection = ExtensionServiceConnection(baseContext)
        lifecycle.addObserver(extensionServiceConnection)
        lifecycle.addObserver(notificationUtil)
        lifecycle.addObserver(object : DefaultLifecycleObserver {
            override fun onResume(owner: LifecycleOwner) {
                extensionManager.dispatchHostLifecycle(LifecycleEventProto.LIFECYCLE_RESUME)
            }

            override fun onPause(owner: LifecycleOwner) {
                extensionManager.dispatchHostLifecycle(LifecycleEventProto.LIFECYCLE_PAUSE)
            }
        })

        if (DeviceUtil.isMIUI(this)) {
            window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS)
            window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_STATUS)
            window.addFlags(WindowManager.LayoutParams.FLAG_TRANSLUCENT_NAVIGATION)
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            val lp = window.attributes
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES
            window.attributes = lp
        }

        val appUpdateActivityResultLauncher =
            registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { result: ActivityResult ->
                if (result.resultCode != RESULT_OK) {
                    Log.d("parabox", "Update flow failed! Result code: ${result.resultCode}")
                }
            }
        val installStateUpdatedListener = InstallStateUpdatedListener { state ->
            when (state.installStatus) {
                InstallStatus.DOWNLOADING -> {
                    val bytesDownloaded = state.bytesDownloaded()
                    val totalBytesToDownload = state.totalBytesToDownload()
                    notificationUtil.sendPlayUpdateNotification(bytesDownloaded.toInt(), totalBytesToDownload.toInt())
                }
                InstallStatus.DOWNLOADED -> notificationUtil.sendPlayUpdateResultNotification(true)
                InstallStatus.FAILED -> notificationUtil.sendPlayUpdateResultNotification(false)
                InstallStatus.CANCELED -> notificationUtil.sendPlayUpdateResultNotification(false)
            }
        }
        playAppUpdateUtil = PlayAppUpdateUtil(
            this,
            appUpdateActivityResultLauncher,
            installStateUpdatedListener,
        )

        window.decorView.setViewTreeNavigationEventDispatcherOwner(this)

        val guideModel = androidx.lifecycle.ViewModelProvider(this)[GuideViewModel::class.java]
        splashScreen.setKeepOnScreenCondition { guideModel.state.value.loading }
        splashScreen.setOnExitAnimationListener { splashScreenView ->
            var removed = false
            fun removeOnce() {
                if (!removed) {
                    removed = true
                    runCatching { splashScreenView.remove() }
                }
            }
            if (!ValueAnimator.areAnimatorsEnabled() || pendingChatLaunch.value != null) {
                removeOnce()
                return@setOnExitAnimationListener
            }
            runCatching {
                val iconStart = splashScreenView.iconAnimationStartMillis
                val iconDuration = splashScreenView.iconAnimationDurationMillis
                val remainingMs = if (iconStart > 0L && iconDuration > 0L) {
                    (iconStart + iconDuration - System.currentTimeMillis()).coerceIn(0L, 680L)
                } else {
                    0L
                }
                val interpolator = PathInterpolator(0.2f, 0f, 0f, 1f)
                val animators = mutableListOf<android.animation.Animator>(
                    ObjectAnimator.ofFloat(splashScreenView.view, View.ALPHA, 1f, 0f).apply {
                        duration = 220L
                        this.interpolator = interpolator
                    }
                )
                val iconView = runCatching { splashScreenView.iconView }.getOrNull()
                if (iconView != null) {
                    val liftPx = -12f * resources.displayMetrics.density
                    animators += ObjectAnimator.ofFloat(iconView, View.SCALE_X, 1f, 1.16f).apply {
                        duration = 200L
                        this.interpolator = interpolator
                    }
                    animators += ObjectAnimator.ofFloat(iconView, View.SCALE_Y, 1f, 1.16f).apply {
                        duration = 200L
                        this.interpolator = interpolator
                    }
                    animators += ObjectAnimator.ofFloat(iconView, View.TRANSLATION_Y, 0f, liftPx).apply {
                        duration = 200L
                        this.interpolator = interpolator
                    }
                    animators += ObjectAnimator.ofFloat(iconView, View.ALPHA, 1f, 0f).apply {
                        duration = 180L
                        this.interpolator = interpolator
                    }
                }
                AnimatorSet().apply {
                    playTogether(animators)
                    startDelay = remainingMs
                    doOnEnd { removeOnce() }
                    doOnCancel { removeOnce() }
                    start()
                }
            }.onFailure {
                removeOnce()
            }
        }
        setContent {
            val mainSharedViewModel = hiltViewModel<MainSharedViewModel>()
            val messagePageViewModel = hiltViewModel<MessagePageViewModel>()
            val filePageViewModel = hiltViewModel<FilePageViewModel>()
            val contactPageViewModel = hiltViewModel<ContactPageViewModel>()
            val settingPageViewModel = hiltViewModel<SettingPageViewModel>()

            val mainSharedState by mainSharedViewModel.uiState.collectAsStateWithLifecycle()
            val messageState by messagePageViewModel.uiState.collectAsStateWithLifecycle()

            val darkTheme = mainSharedState.datastore.darkMode.isDarkTheme()
            DisposableEffect(darkTheme) {
                enableTransparentNavigationBar(
                    statusBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                    navigationBarStyle = SystemBarStyle.auto(
                        android.graphics.Color.TRANSPARENT,
                        android.graphics.Color.TRANSPARENT,
                    ) { darkTheme },
                )
                onDispose {}
            }

            val systemBarsPadding = WindowInsets.systemBars.asPaddingValues()
            val fixedInsets = remember {
                FixedInsets(
                    statusBarHeight = systemBarsPadding.calculateTopPadding(),
                    navigationBarHeight = systemBarsPadding.calculateBottomPadding(),
                )
            }

            AppTheme(useDarkTheme = darkTheme) {
                CompositionLocalProvider(
                    values = arrayOf(
                        LocalNavigationEventDispatcherOwner provides this,
                        LocalFixedInsets provides fixedInsets,
                        LocalFileUtil provides fileUtil,
                        LocalAudioRecorder provides AudioRecorder,
                        LocalAudioPlayer provides audioPlayer,
                        LocalSystemUiController provides SystemUiController(this),
                        LocalMinimumInteractiveComponentSize provides 32.dp,
                        LocalFontSize provides FontSize(),
                        LocalCacheUtil provides CacheUtil(applicationContext),
                        LocalPlayAppUpdateUtil provides playAppUpdateUtil,
                        LocalCloudService provides cloudService,
                    ),
                ) {
                    val guide by guideModel.state.collectAsStateWithLifecycle()
                    if (guide.loading) return@CompositionLocalProvider
                    val homeAlpha = remember { Animatable(if (guide.stack.isEmpty()) 1f else 0f) }
                    val navigationState = rememberSaveableStateHolder()
                    if (guide.stack.isNotEmpty()) {
                        val settings by settingPageViewModel.uiState.collectAsStateWithLifecycle()
                        GuideHost(guideModel, guide, settings, mainSharedState,
                            settingPageViewModel::sendEvent, mainSharedViewModel::sendEvent)
                        return@CompositionLocalProvider
                    }
                    LaunchedEffect(homeAlpha) {
                        if (homeAlpha.value < 1f) homeAlpha.animateTo(1f)
                    }
                    // Keep the settings destination, scroll position and menu stack during a replay.
                    navigationState.SaveableStateProvider("appNavigation") {
                    val rootBackStack = rememberNavBackStack(RootRoute.Main)
                    val menuBackStack = rememberNavBackStack(MenuRoute.MessageList)
                    val lifecycleOwner = LocalLifecycleOwner.current

                    fun selectMenuTab(tab: MenuTab) {
                        val target = tab.toTopLevelRoute()
                        if (menuBackStack.size == 1 && menuBackStack.lastOrNull() == target) return
                        menuBackStack.clear()
                        menuBackStack.add(target)
                    }

                    fun openChatDetail() {
                        if (menuBackStack.firstOrNull() != MenuRoute.MessageList) {
                            menuBackStack.clear()
                            menuBackStack.add(MenuRoute.MessageList)
                        }
                        while (menuBackStack.size > 1 && menuBackStack.lastOrNull() != MenuRoute.ChatDetail) {
                            menuBackStack.removeLastOrNull()
                        }
                        if (menuBackStack.lastOrNull() != MenuRoute.ChatDetail) {
                            menuBackStack.add(MenuRoute.ChatDetail)
                        }
                    }

                    fun toggleChatInfo() {
                        if (menuBackStack.lastOrNull() == MenuRoute.ChatInfo) {
                            menuBackStack.removeLastOrNull()
                        } else {
                            openChatDetail()
                            menuBackStack.add(MenuRoute.ChatInfo)
                        }
                    }

                    fun closeChatInfo() {
                        if (menuBackStack.lastOrNull() == MenuRoute.ChatInfo) {
                            menuBackStack.removeLastOrNull()
                        }
                    }

                    fun openContactDetail() {
                        if (menuBackStack.firstOrNull() != MenuRoute.ContactList) {
                            menuBackStack.clear()
                            menuBackStack.add(MenuRoute.ContactList)
                        }
                        if (menuBackStack.lastOrNull() != MenuRoute.ContactDetail) {
                            menuBackStack.add(MenuRoute.ContactDetail)
                        }
                    }

                    fun openCloudDetail(provider: com.ojhdtapp.parabox.domain.cloud.CloudProviderType) {
                        if (menuBackStack.firstOrNull() != MenuRoute.FileList) {
                            menuBackStack.clear()
                            menuBackStack.add(MenuRoute.FileList)
                        }
                        val target = MenuRoute.CloudDetail(provider)
                        if (menuBackStack.lastOrNull() != target) {
                            if (menuBackStack.lastOrNull() is MenuRoute.CloudDetail) {
                                menuBackStack.removeLastOrNull()
                            }
                            menuBackStack.add(target)
                        }
                    }

                    fun popMenuBack() {
                        if (menuBackStack.size > 1) {
                            menuBackStack.removeLastOrNull()
                        }
                    }

                    fun openSettings(initialCategory: com.ojhdtapp.parabox.ui.setting.Setting? = null) {
                        if (rootBackStack.lastOrNull() !is RootRoute.Settings) {
                            rootBackStack.add(RootRoute.Settings(initialCategory))
                        }
                    }

                    fun openFavorites(
                        initialCategory: String? = null,
                        initialTagId: Long? = null,
                        initialChatId: Long? = null,
                    ) {
                        val target = RootRoute.Favorites(
                            initialCategory = initialCategory,
                            initialTagId = initialTagId,
                            initialChatId = initialChatId,
                        )
                        if (rootBackStack.lastOrNull() != target) {
                            if (rootBackStack.lastOrNull() is RootRoute.Favorites) {
                                rootBackStack.removeLastOrNull()
                            }
                            rootBackStack.add(target)
                        }
                    }

                    fun exitSettings() {
                        if (rootBackStack.size > 1) {
                            rootBackStack.removeLastOrNull()
                        }
                    }

                    // Keep ViewModel infoAreaState in sync with Navigation 3 extraPane stack (including predictive back)
                    val isChatInfoActive = menuBackStack.lastOrNull() == MenuRoute.ChatInfo
                    LaunchedEffect(isChatInfoActive) {
                        if (messageState.chatDetail.infoAreaState.expanded != isChatInfoActive) {
                            messagePageViewModel.sendEvent(MessagePageEvent.OpenInfoArea(isChatInfoActive))
                        }
                    }

                    // Handle notification / shortcut deep-links into a specific conversation
                    LaunchedEffect(Unit) {
                        pendingChatLaunch.filterNotNull().collect { request ->
                            pendingChatLaunch.value = null
                            val chatEntity = withContext(Dispatchers.IO) {
                                when (request) {
                                    is PendingChatLaunch.ByChatId -> {
                                        appDatabase.chatDao.getChatByIdWithoutObserve(request.chatId)
                                    }
                                    is PendingChatLaunch.ByPlatformKey -> {
                                        val resolvedId = appDatabase.chatDao.checkChat(
                                            pkg = request.pkg,
                                            extensionId = request.connectionId,
                                            uid = request.chatUid,
                                        )
                                        resolvedId?.let { appDatabase.chatDao.getChatByIdWithoutObserve(it) }
                                    }
                                }
                            }
                            if (chatEntity != null) {
                                val chat = chatEntity.toChat()
                                if (mainSharedState.search.isActive) {
                                    mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(false))
                                }
                                if (filePageViewModel.isSearchActive.value) {
                                    filePageViewModel.onEvent(FilePageEvent.SetSearchActive(false))
                                }
                                while (rootBackStack.size > 1) {
                                    rootBackStack.removeLastOrNull()
                                }
                                notificationUtil.clearNotification(chat.chatId.toInt())
                                messagePageViewModel.sendEvent(MessagePageEvent.LoadMessage(chat))
                                openChatDetail()
                            }
                        }
                    }

                    // Global shared navigation effects
                    LaunchedEffect(Unit) {
                        mainSharedViewModel.uiEffect
                            .flowWithLifecycle(lifecycleOwner.lifecycle, Lifecycle.State.STARTED)
                            .collect { effect ->
                                when (effect) {
                                    is MainSharedEffect.LoadMessage -> {
                                        while (rootBackStack.size > 1) {
                                            rootBackStack.removeLastOrNull()
                                        }
                                        messagePageViewModel.sendEvent(
                                            MessagePageEvent.LoadMessage(effect.chat, effect.scrollToMessageId)
                                        )
                                        openChatDetail()
                                    }
                                    is MainSharedEffect.MenuNavigate -> {
                                        while (rootBackStack.size > 1) {
                                            rootBackStack.removeLastOrNull()
                                        }
                                        val target = effect.target.toTopLevelRoute()
                                        menuBackStack.clear()
                                        menuBackStack.add(target)
                                    }
                                    is MainSharedEffect.RootNavigate -> {
                                        when (effect.target) {
                                            RootNavigateTarget.Menu -> {
                                                while (rootBackStack.size > 1) {
                                                    rootBackStack.removeLastOrNull()
                                                }
                                            }
                                            RootNavigateTarget.Setting -> openSettings()
                                        }
                                    }
                                    is MainSharedEffect.SettingNavigate -> {
                                        openSettings(effect.target.toSetting())
                                    }
                                    else -> Unit
                                }
                            }
                    }

                    // Global Predictive Back Dialogs & M3 ModalBottomSheet
                    ContactPickerDialog(
                        openDialog = mainSharedState.contactPicker.showDialog,
                        data = mainSharedState.contactPicker.result,
                        query = mainSharedState.contactPicker.query,
                        onQueryChange = { mainSharedViewModel.sendEvent(MainSharedEvent.PickContactQueryInput(it)) },
                        loadState = mainSharedState.contactPicker.loadState,
                        onConfirm = { mainSharedViewModel.sendEvent(MainSharedEvent.PickContactDone(it)) },
                        onDismiss = { mainSharedViewModel.sendEvent(MainSharedEvent.PickContactDone(null)) },
                    )
                    DateRangePickerDialog(
                        openDialog = mainSharedState.openDateRangePicker,
                        onConfirm = { start, end -> mainSharedViewModel.sendEvent(MainSharedEvent.PickDateRangeDone(start to end)) },
                        onDismiss = { mainSharedViewModel.sendEvent(MainSharedEvent.PickDateRangeDone(null)) },
                    )

                    val statusBarHazeState = rememberHazeState()
                    var suppressStatusBarBlur by remember { mutableStateOf(false) }
                    val showStatusBarBlur = mainSharedState.datastore.enableStatusBarBlur && !suppressStatusBarBlur
                    val windowOverlayRegistry = remember { WindowOverlayRegistry() }

                    // Unified Root Navigation 3 NavDisplay (Main <-> Settings with M3 Predictive Back)
                    CompositionLocalProvider(
                        LocalWindowOverlayRegistry provides windowOverlayRegistry,
                    ) {
                    Box(modifier = Modifier.fillMaxSize().graphicsLayer { alpha = homeAlpha.value }) {
                    NavDisplay(
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (showStatusBarBlur) Modifier.hazeSource(statusBarHazeState)
                                else Modifier
                            ),
                        backStack = rootBackStack,
                        onBack = { exitSettings() },
                        transitionSpec = { AppNavTransitions.forwardTransition() },
                        popTransitionSpec = { AppNavTransitions.popTransition() },
                        predictivePopTransitionSpec = { swipeEdge -> AppNavTransitions.predictivePopTransition(swipeEdge) },
                        entryProvider = entryProvider {
                            entry<RootRoute.Main> {
                                val currentRoute = menuBackStack.lastOrNull() as? MenuRoute ?: MenuRoute.MessageList
                                val isCompactWidth = !currentWindowAdaptiveInfo().windowSizeClass
                                    .isWidthAtLeastBreakpoint(WindowSizeClass.WIDTH_DP_MEDIUM_LOWER_BOUND)
                                val paneDirective = rememberAppPaneScaffoldDirective()
                                val layoutType = paneDirective.toLayoutType()
                                val listDetailStrategy = rememberListDetailSceneStrategy<NavKey>(
                                    backNavigationBehavior = BackNavigationBehavior.PopUntilScaffoldValueChange,
                                    directive = paneDirective,
                                )
                                val previewerState = rememberChatImagePreviewerState(messageState)
                                val messageLazyPagingItems = messagePageViewModel.messagePagingDataFlow.collectAsLazyPagingItems()
                                LaunchedEffect(previewerState.canClose) {
                                    suppressStatusBarBlur = previewerState.canClose
                                }
                                DisposableEffect(Unit) {
                                    onDispose { suppressStatusBarBlur = false }
                                }

                                MessageDialogsHost(
                                    mainSharedViewModel = mainSharedViewModel,
                                    viewModel = messagePageViewModel,
                                )
                                ChatImagePreviewerEffectHost(
                                    viewModel = messagePageViewModel,
                                    state = messageState,
                                    layoutType = layoutType,
                                    previewerState = previewerState,
                                    messageLazyPagingItems = messageLazyPagingItems,
                                    onEvent = messagePageViewModel::sendEvent,
                                )

                                @OptIn(ExperimentalSharedTransitionApi::class)
                                SharedTransitionLayout(modifier = Modifier.fillMaxSize()) {
                                    CompositionLocalProvider(
                                        LocalAccountPanelSharedTransitionScope provides this
                                    ) {
                                        val isFileSearchActive by filePageViewModel.isSearchActive.collectAsStateWithLifecycle()
                                        val isCurrentTabSearchActive = if (currentRoute.tab == MenuTab.File) {
                                            isFileSearchActive
                                        } else {
                                            mainSharedState.search.isActive
                                        }
                                        Box(modifier = Modifier.fillMaxSize()) {
                                            NavigationSuite(
                                        mainSharedViewModel = mainSharedViewModel,
                                        currentTab = currentRoute.tab,
                                        isAtTopLevel = currentRoute.isTopLevel,
                                        isSearchActive = isCurrentTabSearchActive,
                                        onSelectTab = ::selectMenuTab,
                                        onOpenSearch = {
                                            if (currentRoute.tab == MenuTab.File) {
                                                filePageViewModel.onEvent(FilePageEvent.SetSearchActive(true))
                                            } else {
                                                mainSharedViewModel.sendEvent(MainSharedEvent.TriggerSearchBar(true))
                                            }
                                        },
                                        onOpenFavorites = { openFavorites() },
                                        onOpenSettings = { openSettings() },
                                    ) {
                                        NavDisplay(
                                            modifier = Modifier
                                                .fillMaxSize()
                                                .windowInsetsPadding(
                                                    WindowInsets.systemBars
                                                        .union(WindowInsets.displayCutout)
                                                        .only(WindowInsetsSides.Horizontal),
                                                )
                                                .padding(horizontal = if (layoutType == LayoutType.NORMAL) 0.dp else 16.dp),
                                            backStack = menuBackStack,
                                            sceneStrategy = listDetailStrategy,
                                            onBack = { popMenuBack() },
                                            transitionSpec = {
                                                val initialTab = initialState.entries.lastOrNull()
                                                    ?.metadata?.get(AppNavTransitions.MENU_TAB_METADATA_KEY) as? MenuTab
                                                val targetTab = targetState.entries.lastOrNull()
                                                    ?.metadata?.get(AppNavTransitions.MENU_TAB_METADATA_KEY) as? MenuTab
                                                if (initialTab != null && targetTab != null && initialTab != targetTab) {
                                                    AppNavTransitions.topLevelTabTransition(initialTab, targetTab, isCompactWidth)
                                                } else {
                                                    AppNavTransitions.forwardTransition()
                                                }
                                            },
                                            popTransitionSpec = {
                                                val initialTab = initialState.entries.lastOrNull()
                                                    ?.metadata?.get(AppNavTransitions.MENU_TAB_METADATA_KEY) as? MenuTab
                                                val targetTab = targetState.entries.lastOrNull()
                                                    ?.metadata?.get(AppNavTransitions.MENU_TAB_METADATA_KEY) as? MenuTab
                                                if (initialTab != null && targetTab != null && initialTab != targetTab) {
                                                    AppNavTransitions.topLevelTabTransition(initialTab, targetTab, isCompactWidth)
                                                } else {
                                                    AppNavTransitions.popTransition()
                                                }
                                            },
                                            predictivePopTransitionSpec = { swipeEdge -> AppNavTransitions.predictivePopTransition(swipeEdge) },
                                            entryProvider = entryProvider {
                                                entry<MenuRoute.MessageList>(
                                                    metadata = ListDetailSceneStrategy.listPane(
                                                        sceneKey = SceneKeys.MESSAGE,
                                                        detailPlaceholder = {
                                                            EmptyChatPage(layoutType = layoutType)
                                                        },
                                                    ) + AppNavTransitions.menuTabMetadata(MenuTab.Message),
                                                ) {
                                                    MessagePage(
                                                        modifier = Modifier.paneFocusAnchor(),
                                                        viewModel = messagePageViewModel,
                                                        mainSharedViewModel = mainSharedViewModel,
                                                        layoutType = layoutType,
                                                        onOpenChat = ::openChatDetail,
                                                    )
                                                }

                                                entry<MenuRoute.ChatDetail>(
                                                    metadata = ListDetailSceneStrategy.detailPane(
                                                        sceneKey = SceneKeys.MESSAGE,
                                                    ) + AppNavTransitions.menuTabMetadata(MenuTab.Message),
                                                ) {
                                                    ChatPage(
                                                        modifier = Modifier.paneFocusAnchor(),
                                                        viewModel = messagePageViewModel,
                                                        state = messageState,
                                                        mainSharedState = mainSharedState,
                                                        layoutType = layoutType,
                                                        previewerState = previewerState,
                                                        messageLazyPagingItems = messageLazyPagingItems,
                                                        onNavigateBack = ::popMenuBack,
                                                        onToggleInfoArea = ::toggleChatInfo,
                                                        onEvent = messagePageViewModel::sendEvent,
                                                        onMainSharedEvent = mainSharedViewModel::sendEvent,
                                                    )
                                                }

                                                entry<MenuRoute.ChatInfo>(
                                                    metadata = ListDetailSceneStrategy.extraPane(
                                                        sceneKey = SceneKeys.MESSAGE,
                                                    ) + AppNavTransitions.menuTabMetadata(MenuTab.Message),
                                                ) {
                                                    ChatInfoExtraPane(
                                                        modifier = Modifier.paneFocusAnchor(),
                                                        viewModel = messagePageViewModel,
                                                        state = messageState,
                                                        layoutType = layoutType,
                                                        previewerState = previewerState,
                                                        messageLazyPagingItems = messageLazyPagingItems,
                                                        onOpenChatFavorites = { chatId ->
                                                            openFavorites(initialChatId = chatId)
                                                        },
                                                        onClose = ::closeChatInfo,
                                                        onEvent = messagePageViewModel::sendEvent,
                                                        onMainSharedEvent = mainSharedViewModel::sendEvent,
                                                    )
                                                }

                                                entry<MenuRoute.FileList>(
                                                    metadata = AppNavTransitions.menuTabMetadata(MenuTab.File),
                                                ) {
                                                    FilePage(
                                                        modifier = Modifier.fillMaxSize(),
                                                        viewModel = filePageViewModel,
                                                        mainSharedState = mainSharedState,
                                                        layoutType = layoutType,
                                                        onOpenCloudSettings = { openSettings(com.ojhdtapp.parabox.ui.setting.Setting.CLOUD) },
                                                        onOpenCloudDetail = ::openCloudDetail,
                                                        onMainSharedEvent = mainSharedViewModel::sendEvent,
                                                    )
                                                }

                                                entry<MenuRoute.CloudDetail>(
                                                    metadata = AppNavTransitions.menuTabMetadata(MenuTab.File),
                                                ) { key ->
                                                    com.ojhdtapp.parabox.ui.cloud.CloudServiceDetailPage(
                                                        modifier = Modifier.fillMaxSize(),
                                                        provider = key.provider,
                                                        layoutType = LayoutType.NORMAL,
                                                        onNavigateBack = ::popMenuBack,
                                                    )
                                                }

                                                entry<MenuRoute.ContactList>(
                                                    metadata = ListDetailSceneStrategy.listPane(
                                                        sceneKey = SceneKeys.CONTACT,
                                                        detailPlaceholder = {
                                                            ContactDetailPlaceholder()
                                                        },
                                                    ) + AppNavTransitions.menuTabMetadata(MenuTab.Contact),
                                                ) {
                                                    ContactPage(
                                                        modifier = Modifier.paneFocusAnchor(),
                                                        viewModel = contactPageViewModel,
                                                        mainSharedState = mainSharedState,
                                                        layoutType = layoutType,
                                                        onOpenContactDetail = ::openContactDetail,
                                                        onMainSharedEvent = mainSharedViewModel::sendEvent,
                                                    )
                                                }

                                                entry<MenuRoute.ContactDetail>(
                                                    metadata = ListDetailSceneStrategy.detailPane(
                                                        sceneKey = SceneKeys.CONTACT,
                                                    ) + AppNavTransitions.menuTabMetadata(MenuTab.Contact),
                                                ) {
                                                    ContactDetailPage(
                                                        modifier = Modifier.paneFocusAnchor(),
                                                        viewModel = contactPageViewModel,
                                                        mainSharedState = mainSharedState,
                                                        layoutType = layoutType,
                                                        onNavigateBack = ::popMenuBack,
                                                        onMainSharedEvent = mainSharedViewModel::sendEvent,
                                                    )
                                                }
                                            },
                                        )
                                    }

                                            // In-window merged forward viewer overlay (below media/location previewers)
                                            com.ojhdtapp.parabox.ui.message.chat.ForwardViewerOverlay(
                                                state = messageState.chatDetail,
                                                layoutType = layoutType,
                                                previewerState = previewerState,
                                                displayVideoFileAsVideo = mainSharedState.datastore.displayVideoFileAsVideo,
                                                onEvent = messagePageViewModel::sendEvent,
                                            )

                                            // Fullscreen media previewer with Google-spec predictive back overlay
                                            MyImagePreviewer(
                                                previewerState = previewerState,
                                                state = messageState.chatDetail,
                                                layoutType = layoutType,
                                                onEvent = messagePageViewModel::sendEvent,
                                            )

                                            // Fullscreen Material Design 3 Expressive lightweight image editor
                                            com.ojhdtapp.parabox.ui.message.chat.image_editor.ImageEditorOverlay(
                                                visible = messageState.chatDetail.imageEditorState.visible,
                                                targetUri = messageState.chatDetail.imageEditorState.targetUri,
                                                onDismiss = {
                                                    messagePageViewModel.sendEvent(MessagePageEvent.CloseImageEditor)
                                                },
                                                onApply = { oldUri, newUri ->
                                                    messagePageViewModel.sendEvent(
                                                        MessagePageEvent.ReplaceChosenImageUri(oldUri, newUri)
                                                    )
                                                },
                                            )

                                            // Fullscreen location previewer with predictive back overlay
                                            LocationPreviewer(
                                                state = messageState.chatDetail,
                                                onEvent = messagePageViewModel::sendEvent,
                                            )

                                            // Material You account & connection status popup panel
                                            AccountStatusPanelOverlay(
                                                mainSharedState = mainSharedState,
                                                onEvent = mainSharedViewModel::sendEvent,
                                                onOpenExtensionSettings = { openSettings(com.ojhdtapp.parabox.ui.setting.Setting.ADDONS) },
                                            )

                                            // Material You New Chat / Compile Chat BottomSheet
                                            NewChatBottomSheet(
                                                state = mainSharedState.newChatSheet,
                                                onEvent = mainSharedViewModel::sendEvent,
                                                onChatReady = { chat ->
                                                    messagePageViewModel.sendEvent(MessagePageEvent.LoadMessage(chat))
                                                    openChatDetail()
                                                },
                                            )

                                            // Work / File page in-window overlays above NavigationSuite
                                            FileOverlaysHost(
                                                viewModel = filePageViewModel,
                                            )
                                        }
                                    }
                                }
                            }

                            entry<RootRoute.Settings> { key ->
                                SettingPageWrapperUi(
                                    modifier = Modifier.fillMaxSize(),
                                    initialCategory = key.initialCategory,
                                    mainSharedViewModel = mainSharedViewModel,
                                    viewModel = settingPageViewModel,
                                    onExitSettings = ::exitSettings,
                                    onOpenGuide = guideModel::replay,
                                )
                            }

                            entry<RootRoute.Favorites> { key ->
                                val paneDirective = rememberAppPaneScaffoldDirective()
                                val favLayoutType = paneDirective.toLayoutType()
                                com.ojhdtapp.parabox.ui.favorite.FavoritePage(
                                    modifier = Modifier.fillMaxSize(),
                                    initialCategory = key.initialCategory,
                                    initialTagId = key.initialTagId,
                                    initialChatId = key.initialChatId,
                                    layoutType = favLayoutType,
                                    onNavigateBack = ::exitSettings,
                                    onJumpToOriginal = { target ->
                                        mainSharedViewModel.sendEvent(
                                            MainSharedEvent.LoadMessage(
                                                chat = target.chat,
                                                scrollToMessageId = target.messageId,
                                            )
                                        )
                                    },
                                )
                            }
                        },
                    )
                    StatusBarProgressiveBlurOverlay(
                        hazeState = statusBarHazeState,
                        enabled = showStatusBarBlur,
                        modifier = Modifier.align(Alignment.TopCenter),
                    )
                    ContactDetailDialog(
                        contactDetailDialogState = mainSharedState.contactDetailDialogState,
                        onEvent = mainSharedViewModel::sendEvent,
                    )
                    ChatPickerDialog(
                        openDialog = mainSharedState.chatPicker.showDialog,
                        data = mainSharedState.chatPicker.result,
                        query = mainSharedState.chatPicker.query,
                        onQueryChange = { mainSharedViewModel.sendEvent(MainSharedEvent.PickChatQueryInput(it)) },
                        loadState = mainSharedState.chatPicker.loadState,
                        onConfirm = { mainSharedViewModel.sendEvent(MainSharedEvent.PickChatDone(it)) },
                        onDismiss = { mainSharedViewModel.sendEvent(MainSharedEvent.PickChatDone(null)) },
                    )
                    ChangeLogBottomSheet(
                        changeLogBottomSheetState = mainSharedState.changeLogBottomSheetState,
                        onEvent = mainSharedViewModel::sendEvent,
                    )
                    WindowOverlayHost(registry = windowOverlayRegistry)
                    }
                    }
                    }
                }
            }
        }
    }

    override fun onSaveInstanceState(outState: Bundle) {
        outState.putBoolean("pendingChat", pendingChatLaunch.value != null)
        super.onSaveInstanceState(outState)
    }

    override fun onStop() {
        super.onStop()
        if (::audioPlayer.isInitialized) {
            audioPlayer.pause()
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        lifecycle.removeObserver(extensionServiceConnection)
        lifecycle.removeObserver(notificationUtil)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        if (intent.data?.host == "update") {
            playAppUpdateUtil.completeUpdate()
            return
        }
        consumeNotificationIntent(intent)
    }

}
