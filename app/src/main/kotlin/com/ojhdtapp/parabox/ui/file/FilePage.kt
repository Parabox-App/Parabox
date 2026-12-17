package com.ojhdtapp.parabox.ui.file

import android.app.Activity
import android.content.Intent
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.InsertDriveFile
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.CheckCircle
import androidx.compose.material.icons.outlined.Clear
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Cloud
import androidx.compose.material.icons.outlined.CloudDone
import androidx.compose.material.icons.outlined.CloudUpload
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DownloadDone
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Forum
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Upload
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.adaptive.ExperimentalMaterial3AdaptiveApi
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ContainedLoadingIndicator
import androidx.compose.material3.DockedSearchBar
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.ScaffoldDefaults
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.TonalToggleButton
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.splitKeeping
import com.ojhdtapp.parabox.core.util.toFormattedTime
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferDirection
import com.ojhdtapp.parabox.data.local.entity.TransferMediaType
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.data.local.entity.TransferTaskEntity
import com.ojhdtapp.parabox.domain.cloud.GoogleDriveAccountState
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.ChatPickerDialog
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.MyFilterChip
import com.ojhdtapp.parabox.ui.common.SearchBarAccountAvatarButton
import com.ojhdtapp.parabox.ui.common.clearFocusOnKeyboardDismiss
import com.ojhdtapp.parabox.ui.message.chat.video.VideoPlayerActivity
import com.ojhdtapp.parabox.ui.navigation.rememberAppPaneScaffoldDirective
import com.ojhdtapp.parabox.ui.navigation.suite.LocalBottomBarClearance
import com.ojhdtapp.parabox.ui.navigation.suite.LocalDrawerEnabled
import com.ojhdtapp.parabox.ui.navigation.suite.snackbarBottomBarPadding
import com.ojhdtapp.parabox.ui.navigation.suite.withBottomBarClearance
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.coroutines.flow.collectLatest
import me.saket.cascade.CascadeDropdownMenu

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalAnimationGraphicsApi::class,
    ExperimentalMaterial3AdaptiveApi::class,
)
@Composable
fun FilePage(
    modifier: Modifier = Modifier,
    viewModel: FilePageViewModel,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onOpenCloudSettings: () -> Unit = {},
    onOpenCloudDetail: (com.ojhdtapp.parabox.domain.cloud.CloudProviderType) -> Unit = {},
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val context = LocalContext.current
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val listState = rememberLazyListState()
    val rightListState = rememberLazyListState()
    val paneDirective = rememberAppPaneScaffoldDirective()
    val isSplitLayout = layoutType == LayoutType.SPLIT
    val horizontalPadding = if (isSplitLayout) 2.dp else 16.dp

    LaunchedEffect(Unit) {
        viewModel.uiEffect.collectLatest { effect ->
            when (effect) {
                is FilePageUiEvent.ShowSnackBar -> {
                    snackbarHostState.showSnackbar(effect.message)
                }
            }
        }
    }

    val googleSignInLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult(),
    ) { result ->
        val parsed = com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager.parseSignInIntentResult(result.data)
        parsed.onSuccess { account ->
            viewModel.onEvent(FilePageEvent.OnGoogleSignInResult(account))
        }.onFailure { err ->
            val msg = if (result.resultCode == Activity.RESULT_CANCELED && result.data == null) {
                context.getString(R.string.file_gdrive_sign_in_cancelled)
            } else {
                com.ojhdtapp.parabox.domain.cloud.GoogleDriveManager.formatSignInError(err)
            }
            viewModel.onEvent(FilePageEvent.OnGoogleSignInResult(null, msg))
        }
    }

    val launchGoogleSignIn: () -> Unit = {
        val intent: Intent = viewModel.buildGoogleSignInClient(context).signInIntent
        googleSignInLauncher.launch(intent)
    }

    state.detailItem?.let { detail ->
        WorkMediaItemDetailDialog(
            item = detail,
            downloadTask = state.tasksByResourceKey[detail.localDownloadResourceKey],
            driveUploadTask = state.tasksByResourceKey[detail.driveUploadResourceKey],
            onDismiss = { viewModel.onEvent(FilePageEvent.ShowItemDetail(null)) },
        )
    }

    state.detailTask?.let { task ->
        TransferTaskDetailDialog(
            task = task,
            onDismiss = { viewModel.onEvent(FilePageEvent.ShowTaskDetail(null)) },
        )
    }

    state.editingAutomationRule?.let { draft ->
        AutomationRuleEditorSheet(
            draft = draft,
            state = state,
            onUpdateDraft = { viewModel.onEvent(FilePageEvent.UpdateAutomationRuleDraft(it)) },
            onOpenChatPicker = {
                viewModel.onEvent(FilePageEvent.OpenChatPickerDialog(true, ChatPickerTarget.AUTOMATION_RULE))
            },
            onRemoveChat = { chatId -> viewModel.onEvent(FilePageEvent.RemoveAutomationRuleChat(chatId)) },
            onSave = { viewModel.onEvent(FilePageEvent.SaveAutomationRule) },
            onDismiss = { viewModel.onEvent(FilePageEvent.DismissAutomationRuleEditor) },
        )
    }

    state.detailAutomationRule?.let { rule ->
        AutomationRuleDetailDialog(
            rule = rule,
            state = state,
            onToggle = { enabled -> viewModel.onEvent(FilePageEvent.ToggleAutomationRule(rule.ruleId, enabled)) },
            onEdit = { viewModel.onEvent(FilePageEvent.OpenEditAutomationRule(rule)) },
            onDelete = { viewModel.onEvent(FilePageEvent.DeleteAutomationRule(rule.ruleId)) },
            onDismiss = { viewModel.onEvent(FilePageEvent.ShowAutomationRuleDetail(null)) },
        )
    }

    if (state.showAutomationLogsSheet) {
        AutomationLogsSheet(
            state = state,
            onSelectFilter = { viewModel.onEvent(FilePageEvent.SelectAutomationLogFilter(it)) },
            onClearLogs = { viewModel.onEvent(FilePageEvent.ClearAutomationLogs) },
            onDismiss = { viewModel.onEvent(FilePageEvent.OpenAutomationLogs(false)) },
        )
    }

    val motionScheme = MaterialTheme.motionScheme
    val shouldHoverSearchBar by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 12 }
    }
    val rawSearchBarShadowElevation by animateDpAsState(
        targetValue = if (shouldHoverSearchBar) 3.dp else 0.dp,
        animationSpec = motionScheme.defaultEffectsSpec(),
        label = "work_searchbar_shadow",
    )
    val searchBarShadowElevation = rawSearchBarShadowElevation.coerceAtLeast(0.dp)
    val rawSearchBarPadding by animateDpAsState(
        targetValue = if (state.isSearchActive || layoutType == LayoutType.SPLIT) 0.dp else 16.dp,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "work_searchbar_padding",
    )
    val searchBarPadding = rawSearchBarPadding.coerceAtLeast(0.dp)
    val showWorkBusyIndicator = !state.isSearchActive && (
        state.activeTransferCount > 0 ||
            state.googleDrive.isRefreshing ||
            state.oneDrive.isRefreshing
        )
    val menuPainter = rememberAnimatedVectorPainter(
        animatedImageVector = AnimatedImageVector.animatedVectorResource(
            id = R.drawable.avd_pathmorph_drawer_hamburger_to_arrow,
        ),
        atEnd = state.isSearchActive,
    )

    val searchBarInputField: @Composable () -> Unit = {
        SearchBarDefaults.InputField(
            modifier = Modifier.fillMaxWidth(),
            query = state.searchQuery,
            onQueryChange = { viewModel.onEvent(FilePageEvent.UpdateSearchQuery(it)) },
            onSearch = {},
            expanded = state.isSearchActive,
            onExpandedChange = { viewModel.onEvent(FilePageEvent.SetSearchActive(it)) },
            placeholder = {
                Text(
                    text = stringResource(R.string.file_search_placeholder),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingIcon = {
                val drawerEnabled = LocalDrawerEnabled.current
                IconButton(
                    onClick = {
                        if (state.isSearchActive) {
                            viewModel.onEvent(FilePageEvent.SetSearchActive(false))
                        } else if (drawerEnabled) {
                            onMainSharedEvent(MainSharedEvent.OpenDrawer(!mainSharedState.openDrawer.open))
                        } else {
                            viewModel.onEvent(FilePageEvent.SetSearchActive(true))
                        }
                    }
                ) {
                    if (drawerEnabled) {
                        Image(
                            painter = menuPainter,
                            contentDescription = stringResource(R.string.file_cd_drawer),
                            contentScale = ContentScale.FillBounds,
                        )
                    } else {
                        Icon(
                            imageVector = if (state.isSearchActive) {
                                Icons.AutoMirrored.Outlined.ArrowBack
                            } else {
                                Icons.Outlined.Search
                            },
                            contentDescription = if (state.isSearchActive) "back" else "search",
                        )
                    }
                }
            },
            trailingIcon = {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    AnimatedVisibility(
                        visible = state.isSearchActive && state.searchQuery.isNotEmpty(),
                        enter = scaleIn(
                            initialScale = 0.7f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                        exit = scaleOut(
                            targetScale = 0.7f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                    ) {
                        IconButton(
                            onClick = { viewModel.onEvent(FilePageEvent.UpdateSearchQuery("")) },
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Clear,
                                contentDescription = stringResource(R.string.file_cd_clear),
                            )
                        }
                    }
                    AnimatedVisibility(
                        visible = !state.isSearchActive,
                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            AnimatedVisibility(
                                visible = showWorkBusyIndicator,
                                enter = scaleIn(
                                    initialScale = 0.6f,
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                exit = scaleOut(
                                    targetScale = 0.6f,
                                    animationSpec = motionScheme.fastSpatialSpec(),
                                ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                            ) {
                                ContainedLoadingIndicator(
                                    modifier = Modifier.size(28.dp),
                                    containerColor = MaterialTheme.colorScheme.secondaryContainer,
                                    indicatorColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                )
                            }
                            SearchBarAccountAvatarButton(
                                mainSharedState = mainSharedState,
                                avatarSize = 36.dp,
                                onClick = { onMainSharedEvent(MainSharedEvent.SearchAvatarClicked) },
                            )
                        }
                    }
                }
            },
        )
    }

    val transferTasks = state.filteredTransferTasks
    val maxCollapsedTransfers = 4
    val visibleTransferTasks = if (state.transferBlockExpanded) transferTasks else transferTasks.take(maxCollapsedTransfers)
    val recentItems = state.filteredRecentItems.take(50)
    val mediaItemByResourceKey = remember(state.recentItems) {
        buildMap<String, WorkMediaItem> {
            state.recentItems.forEach { item ->
                putIfAbsent(item.localDownloadResourceKey, item)
                putIfAbsent(item.driveUploadResourceKey, item)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
    Scaffold(
        modifier = Modifier.fillMaxSize(),
        containerColor = Color.Transparent,
        snackbarHost = {
            SnackbarHost(
                modifier = Modifier.snackbarBottomBarPadding(),
                hostState = snackbarHostState,
            )
        },
        contentWindowInsets = ScaffoldDefaults.contentWindowInsets.union(
            WindowInsets.displayCutout.only(WindowInsetsSides.Bottom)
        ),
        topBar = {
            if (!isSplitLayout) {
                SearchBar(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = searchBarPadding)
                        .clearFocusOnKeyboardDismiss(),
                    inputField = searchBarInputField,
                    expanded = state.isSearchActive,
                    onExpandedChange = { viewModel.onEvent(FilePageEvent.SetSearchActive(it)) },
                    shape = SearchBarDefaults.inputFieldShape,
                    colors = SearchBarDefaults.colors(dividerColor = Color.Transparent),
                    tonalElevation = SearchBarDefaults.TonalElevation,
                    shadowElevation = searchBarShadowElevation,
                    windowInsets = SearchBarDefaults.windowInsets.union(
                        WindowInsets.displayCutout.only(WindowInsetsSides.Top)
                    ),
                ) {
                    WorkSearchContent(
                        state = state,
                        horizontalPadding = horizontalPadding,
                        onEvent = viewModel::onEvent,
                    )
                }
            }
        },
    ) { scaffoldPadding ->
        val contentPadding = scaffoldPadding.withBottomBarClearance(LocalBottomBarClearance.current)
        if (isSplitLayout) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.spacedBy(paneDirective.horizontalPartitionSpacerSize),
            ) {
                // Left pane: Search bar + 最近接收 (matches MessagePage / ContactPage list pane width)
                Scaffold(
                    modifier = Modifier
                        .width(paneDirective.defaultPanePreferredWidth)
                        .fillMaxHeight(),
                    containerColor = Color.Transparent,
                    contentWindowInsets = WindowInsets(0, 0, 0, 0),
                    topBar = {
                        DockedSearchBar(
                            modifier = Modifier
                                .fillMaxWidth()
                                .windowInsetsPadding(
                                    WindowInsets.statusBars.union(WindowInsets.displayCutout)
                                        .only(WindowInsetsSides.Top)
                                )
                                .padding(start = 2.dp, end = 2.dp, top = 8.dp)
                                .clearFocusOnKeyboardDismiss(),
                            inputField = searchBarInputField,
                            expanded = state.isSearchActive,
                            onExpandedChange = { viewModel.onEvent(FilePageEvent.SetSearchActive(it)) },
                            shape = SearchBarDefaults.dockedShape,
                            colors = SearchBarDefaults.colors(dividerColor = Color.Transparent),
                            tonalElevation = SearchBarDefaults.TonalElevation,
                            shadowElevation = searchBarShadowElevation,
                        ) {
                            WorkSearchContent(
                                state = state,
                                horizontalPadding = 16.dp,
                                onEvent = viewModel::onEvent,
                            )
                        }
                    },
                ) { leftScaffoldPadding ->
                    val leftCardColor = MaterialTheme.colorScheme.surfaceContainer
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = listState,
                        contentPadding = PaddingValues(
                            top = leftScaffoldPadding.calculateTopPadding(),
                            bottom = contentPadding.calculateBottomPadding() + 16.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        workRecentSection(
                            state = state,
                            recentItems = recentItems,
                            horizontalPadding = horizontalPadding,
                            cardColor = leftCardColor,
                            onEvent = viewModel::onEvent,
                        )
                    }
                }

                // Right half: 云服务 + 传输管理 inside a Material Design You elevated sheet pane
                Surface(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight()
                        .windowInsetsPadding(
                            WindowInsets.statusBars.union(WindowInsets.displayCutout)
                                .only(WindowInsetsSides.Top)
                        ),
                    color = MaterialTheme.colorScheme.surfaceContainerLow,
                    shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
                ) {
                    val rightCardColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        state = rightListState,
                        contentPadding = PaddingValues(
                            top = 4.dp,
                            bottom = contentPadding.calculateBottomPadding() + 16.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        workCloudSection(
                            state = state,
                            horizontalPadding = 16.dp,
                            cardColor = rightCardColor,
                            onOpenCloudSettings = onOpenCloudSettings,
                            onOpenCloudDetail = onOpenCloudDetail,
                            onEvent = viewModel::onEvent,
                        )
                        workTransferSection(
                            state = state,
                            transferTasks = transferTasks,
                            visibleTransferTasks = visibleTransferTasks,
                            maxCollapsedTransfers = maxCollapsedTransfers,
                            mediaItemByResourceKey = mediaItemByResourceKey,
                            horizontalPadding = 16.dp,
                            cardColor = rightCardColor,
                            onEvent = viewModel::onEvent,
                        )
                        workAutomationSection(
                            state = state,
                            horizontalPadding = 16.dp,
                            cardColor = rightCardColor,
                            onEvent = viewModel::onEvent,
                        )
                    }
                }
            }
        } else {
            val cardColor = MaterialTheme.colorScheme.surfaceContainer
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                state = listState,
                contentPadding = PaddingValues(
                    top = contentPadding.calculateTopPadding(),
                    bottom = contentPadding.calculateBottomPadding() + 16.dp,
                ),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                workCloudSection(
                    state = state,
                    horizontalPadding = horizontalPadding,
                    cardColor = cardColor,
                    onOpenCloudSettings = onOpenCloudSettings,
                    onOpenCloudDetail = onOpenCloudDetail,
                    onEvent = viewModel::onEvent,
                )
                workTransferSection(
                    state = state,
                    transferTasks = transferTasks,
                    visibleTransferTasks = visibleTransferTasks,
                    maxCollapsedTransfers = maxCollapsedTransfers,
                    mediaItemByResourceKey = mediaItemByResourceKey,
                    horizontalPadding = horizontalPadding,
                    cardColor = cardColor,
                    onEvent = viewModel::onEvent,
                )
                workAutomationSection(
                    state = state,
                    horizontalPadding = horizontalPadding,
                    cardColor = cardColor,
                    onEvent = viewModel::onEvent,
                )
                workRecentSection(
                    state = state,
                    recentItems = recentItems,
                    horizontalPadding = horizontalPadding,
                    cardColor = cardColor,
                    onEvent = viewModel::onEvent,
                )
            }
        }
    }

    ChatPickerDialog(
        openDialog = state.openChatPickerDialog,
        data = state.filteredPickerChats,
        query = state.chatPickerQuery,
        onQueryChange = { viewModel.onEvent(FilePageEvent.UpdateChatPickerQuery(it)) },
        loadState = state.chatPickerLoadState,
        onConfirm = { chat ->
            when (state.chatPickerTarget) {
                ChatPickerTarget.SEARCH -> viewModel.onEvent(FilePageEvent.SelectSearchChat(chat))
                ChatPickerTarget.RECENT -> viewModel.onEvent(FilePageEvent.SelectRecentChat(chat))
                ChatPickerTarget.AUTOMATION_RULE -> viewModel.onEvent(FilePageEvent.AddAutomationRuleChat(chat))
            }
        },
        onDismiss = { viewModel.onEvent(FilePageEvent.OpenChatPickerDialog(false)) },
    )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.workCloudSection(
    state: FilePageState,
    horizontalPadding: Dp,
    cardColor: Color,
    onOpenCloudSettings: () -> Unit,
    onOpenCloudDetail: (com.ojhdtapp.parabox.domain.cloud.CloudProviderType) -> Unit,
    onEvent: (FilePageEvent) -> Unit,
) {
    item(key = "section_cloud_header") {
        WorkSectionHeader(
            title = stringResource(R.string.file_cloud_section_title),
            horizontalPadding = horizontalPadding,
        )
    }
    if (!state.hasAnyCloudService) {
        item(key = "section_cloud_empty") {
            val motionScheme = MaterialTheme.motionScheme
            val interactionSource = remember { MutableInteractionSource() }
            val isPressed by interactionSource.collectIsPressedAsState()
            val pressScale by animateFloatAsState(
                targetValue = if (isPressed) 0.985f else 1f,
                animationSpec = motionScheme.fastSpatialSpec(),
                label = "cloud_empty_press_scale",
            )
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding)
                    .graphicsLayer {
                        scaleX = pressScale
                        scaleY = pressScale
                    },
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
                interactionSource = interactionSource,
                onClick = onOpenCloudSettings,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(16.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(50.dp)
                            .clip(MaterialShapes.SoftBurst.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Cloud,
                            contentDescription = stringResource(R.string.file_cloud_section_title),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.file_cloud_not_added_title),
                            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = stringResource(R.string.file_cloud_not_added_subtitle),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    FilledTonalButton(
                        onClick = onOpenCloudSettings,
                        shape = CircleShape,
                    ) {
                        Text(stringResource(R.string.file_cloud_go_to_settings))
                    }
                }
            }
        }
    } else {
        val connectedClouds = buildList {
            if (state.googleDrive.isSignedIn) add("gdrive")
            if (state.oneDrive.isSignedIn) add("onedrive")
        }
        connectedClouds.forEachIndexed { idx, provider ->
            val topRadius = if (idx == 0) 24.dp else 4.dp
            val bottomRadius = if (idx == connectedClouds.lastIndex) 24.dp else 4.dp
            val cardShape = RoundedCornerShape(
                topStart = topRadius,
                topEnd = topRadius,
                bottomStart = bottomRadius,
                bottomEnd = bottomRadius,
            )
            if (provider == "gdrive") {
                item(key = "section_cloud_gdrive") {
                    WorkCloudStatusCard(
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        shape = cardShape,
                        containerColor = cardColor,
                        serviceName = stringResource(R.string.file_cloud_provider_google_drive),
                        accountName = state.googleDrive.displayName,
                        accountEmail = state.googleDrive.email,
                        avatarUrl = state.googleDrive.avatarUrl,
                        totalSpace = state.googleDrive.totalSpace,
                        usedSpace = state.googleDrive.usedSpace,
                        remainingSpace = state.googleDrive.remainingSpace,
                        appUsedSpace = state.googleDrive.appUsedSpace,
                        isRefreshing = state.googleDrive.isRefreshing,
                        errorMessage = state.googleDrive.errorMessage,
                        onRefreshClick = { onEvent(FilePageEvent.RefreshGoogleDrive) },
                        onCardClick = { onOpenCloudDetail(com.ojhdtapp.parabox.domain.cloud.CloudProviderType.GOOGLE_DRIVE) },
                    )
                }
            } else {
                item(key = "section_cloud_onedrive") {
                    WorkCloudStatusCard(
                        modifier = Modifier.padding(horizontal = horizontalPadding),
                        shape = cardShape,
                        containerColor = cardColor,
                        serviceName = stringResource(R.string.file_cloud_provider_onedrive),
                        accountName = state.oneDrive.displayName,
                        accountEmail = state.oneDrive.email,
                        avatarUrl = null,
                        totalSpace = state.oneDrive.totalSpace,
                        usedSpace = state.oneDrive.usedSpace,
                        remainingSpace = state.oneDrive.remainingSpace,
                        appUsedSpace = state.oneDrive.appUsedSpace,
                        isRefreshing = state.oneDrive.isRefreshing,
                        errorMessage = state.oneDrive.errorMessage,
                        onRefreshClick = { onEvent(FilePageEvent.RefreshOneDrive) },
                        onCardClick = { onOpenCloudDetail(com.ojhdtapp.parabox.domain.cloud.CloudProviderType.ONEDRIVE) },
                    )
                }
            }
        }
        item(key = "section_cloud_footer") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(onClick = onOpenCloudSettings) {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = Icons.Outlined.Cloud,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.file_cloud_manage))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.workTransferSection(
    state: FilePageState,
    transferTasks: List<TransferTaskEntity>,
    visibleTransferTasks: List<TransferTaskEntity>,
    maxCollapsedTransfers: Int,
    mediaItemByResourceKey: Map<String, WorkMediaItem>,
    horizontalPadding: Dp,
    cardColor: Color,
    onEvent: (FilePageEvent) -> Unit,
) {
    item(key = "section_transfer_header") {
        WorkSectionHeader(
            title = stringResource(R.string.file_transfer_header),
            badgeText = state.activeTransferCount.takeIf { it > 0 }?.let { if (it > 99) "99+" else "$it" },
            horizontalPadding = horizontalPadding,
        )
    }
    item(key = "section_transfer_chips") {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(start = horizontalPadding, end = horizontalPadding, bottom = 10.dp),
            horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween),
        ) {
            val tabs = TransferFilterTab.entries
            tabs.forEachIndexed { index, tab ->
                val selected = state.transferFilter == tab
                val shapes = when (index) {
                    0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
                    tabs.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
                    else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
                }
                TonalToggleButton(
                    checked = selected,
                    onCheckedChange = { onEvent(FilePageEvent.SelectTransferFilter(tab)) },
                    shapes = shapes,
                    colors = ToggleButtonDefaults.tonalToggleButtonColors(
                        containerColor = cardColor,
                        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                        checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                        checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    ),
                    contentPadding = PaddingValues(horizontal = 8.dp, vertical = 0.dp),
                    modifier = Modifier
                        .weight(1f)
                        .height(38.dp),
                ) {
                    Text(
                        text = stringResource(tab.labelRes),
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }
    }
    if (visibleTransferTasks.isEmpty()) {
        item(key = "section_transfer_empty") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(MaterialShapes.Clover4Leaf.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.DownloadDone,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.file_transfer_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    } else {
        itemsIndexed(
            items = visibleTransferTasks,
            key = { _, task -> "transfer_${task.taskId}" },
        ) { index, task ->
            val motionScheme = MaterialTheme.motionScheme
            val topRadius = if (index == 0) 24.dp else 4.dp
            val bottomRadius = if (index == visibleTransferTasks.lastIndex && transferTasks.size <= maxCollapsedTransfers) 24.dp else 4.dp
            val matchedMedia = mediaItemByResourceKey[task.resourceKey]
            val thumbModel: Any? = remember(task.mediaType, task.localUri, task.resourceInfo, matchedMedia) {
                if (task.mediaType == TransferMediaType.VIDEO) {
                    matchedMedia?.thumbnailResourceInfo?.getModel()
                        ?: task.localUri?.takeIf { it.isNotBlank() }?.let { android.net.Uri.parse(it) }
                        ?: when (val res = task.resourceInfo) {
                            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> res.uri
                            is ParaboxResourceInfo.ParaboxSyncedInfo ->
                                (res.local as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                            else -> null
                        }
                } else null
            }
            TransferTaskItem(
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .clip(
                        RoundedCornerShape(
                            topStart = topRadius,
                            topEnd = topRadius,
                            bottomEnd = bottomRadius,
                            bottomStart = bottomRadius,
                        )
                    )
                    .animateItem(
                        fadeInSpec = motionScheme.fastEffectsSpec(),
                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                        placementSpec = motionScheme.defaultSpatialSpec(),
                    ),
                task = task,
                containerColor = cardColor,
                videoThumbnailModel = thumbModel,
                onPause = { onEvent(FilePageEvent.PauseTransfer(task.taskId)) },
                onResume = { onEvent(FilePageEvent.ResumeTransfer(task.taskId)) },
                onCancel = { onEvent(FilePageEvent.CancelTransfer(task.taskId)) },
                onDelete = { onEvent(FilePageEvent.DeleteTransfer(task.taskId)) },
                onOpen = { onEvent(FilePageEvent.OpenCompletedTask(task)) },
                onShare = { onEvent(FilePageEvent.ShareCompletedTask(task)) },
                onShowDetail = { onEvent(FilePageEvent.ShowTaskDetail(task)) },
            )
        }
        if (transferTasks.size > maxCollapsedTransfers) {
            item(key = "section_transfer_expand_toggle") {
                Surface(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = horizontalPadding)
                        .clip(
                            RoundedCornerShape(
                                topStart = 3.dp,
                                topEnd = 3.dp,
                                bottomStart = 24.dp,
                                bottomEnd = 24.dp,
                            )
                        ),
                    color = cardColor,
                    onClick = { onEvent(FilePageEvent.SetTransferBlockExpanded(!state.transferBlockExpanded)) },
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = if (state.transferBlockExpanded) {
                                stringResource(R.string.file_action_collapse)
                            } else {
                                stringResource(R.string.file_action_view_all_count, transferTasks.size)
                            },
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary,
                        )
                    }
                }
            }
        }
    }
    if (state.transferTasks.any { it.status == TransferStatus.COMPLETED || it.status == TransferStatus.CANCELLED }) {
        item(key = "section_transfer_footer") {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding, vertical = 4.dp),
                horizontalArrangement = Arrangement.Center,
            ) {
                TextButton(onClick = { onEvent(FilePageEvent.ClearCompletedTransfers) }) {
                    Icon(
                        modifier = Modifier.size(18.dp),
                        imageVector = Icons.Outlined.DeleteOutline,
                        contentDescription = null,
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(R.string.file_transfer_clear_completed))
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
private fun LazyListScope.workRecentSection(
    state: FilePageState,
    recentItems: List<WorkMediaItem>,
    horizontalPadding: Dp,
    cardColor: Color,
    onEvent: (FilePageEvent) -> Unit,
) {
    item(key = "section_recent_header") {
        WorkSectionHeader(
            title = stringResource(R.string.file_recent_section_title),
            horizontalPadding = horizontalPadding,
        )
    }
    item(key = "section_recent_chips") {
        LazyRow(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, bottom = 10.dp),
        ) {
            item(key = "chip_recent_pick_chat") {
                val selectedChat = state.recentChat
                WorkFilterTogglePill(
                    label = if (selectedChat == null) {
                        stringResource(R.string.file_select_chat)
                    } else {
                        stringResource(R.string.file_selected_chat_chip, selectedChat.name)
                    },
                    selected = selectedChat != null,
                    leadingIcon = if (selectedChat == null) Icons.Outlined.Forum else null,
                    onClick = {
                        if (selectedChat != null) {
                            onEvent(FilePageEvent.SelectRecentChat(null))
                        } else {
                            onEvent(FilePageEvent.OpenChatPickerDialog(true, ChatPickerTarget.RECENT))
                        }
                    },
                )
            }
            items(WorkFileCategory.entries) { category ->
                WorkFilterTogglePill(
                    label = stringResource(category.labelRes),
                    selected = state.recentCategory == category,
                    onClick = { onEvent(FilePageEvent.SelectRecentCategory(category)) },
                )
            }
        }
    }

    if (recentItems.isEmpty()) {
        item(key = "section_recent_empty") {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = horizontalPadding),
                shape = RoundedCornerShape(24.dp),
                color = cardColor,
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(MaterialShapes.SoftBurst.toShape())
                            .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Outlined.InsertDriveFile,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    Text(
                        text = stringResource(R.string.file_recent_empty),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    } else {
        itemsIndexed(
            items = recentItems,
            key = { _, item -> item.id },
        ) { index, item ->
            val motionScheme = MaterialTheme.motionScheme
            val topRadius = if (index == 0) 24.dp else 4.dp
            val bottomRadius = if (index == recentItems.lastIndex) 24.dp else 4.dp
            WorkMediaItemRow(
                modifier = Modifier
                    .padding(horizontal = horizontalPadding)
                    .clip(
                        RoundedCornerShape(
                            topStart = topRadius,
                            topEnd = topRadius,
                            bottomEnd = bottomRadius,
                            bottomStart = bottomRadius,
                        )
                    )
                    .animateItem(
                        fadeInSpec = motionScheme.fastEffectsSpec(),
                        fadeOutSpec = motionScheme.fastEffectsSpec(),
                        placementSpec = motionScheme.defaultSpatialSpec(),
                    ),
                item = item,
                containerColor = cardColor,
                downloadTask = state.tasksByResourceKey[item.localDownloadResourceKey],
                driveUploadTask = state.tasksByResourceKey[item.driveUploadResourceKey],
                isDriveSignedIn = state.googleDrive.isSignedIn,
                onDownloadClick = { onEvent(FilePageEvent.DownloadItem(item)) },
                onUploadToDriveClick = { onEvent(FilePageEvent.UploadItemToGoogleDrive(item)) },
                onOpenCompletedTask = { task -> onEvent(FilePageEvent.OpenCompletedTask(task)) },
                onShareCompletedTask = { task -> onEvent(FilePageEvent.ShareCompletedTask(task)) },
                onDeleteTask = { taskId -> onEvent(FilePageEvent.DeleteTransfer(taskId)) },
                onPauseTask = { taskId -> onEvent(FilePageEvent.PauseTransfer(taskId)) },
                onResumeTask = { taskId -> onEvent(FilePageEvent.ResumeTransfer(taskId)) },
                onShowDetail = { onEvent(FilePageEvent.ShowItemDetail(item)) },
            )
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WorkSectionHeader(
    title: String,
    horizontalPadding: Dp,
    badgeText: String? = null,
    badgeContainerColor: Color = MaterialTheme.colorScheme.primaryContainer,
    badgeContentColor: Color = MaterialTheme.colorScheme.onPrimaryContainer,
    trailingAction: (@Composable () -> Unit)? = null,
) {
    val motionScheme = MaterialTheme.motionScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = horizontalPadding,
                end = horizontalPadding,
                top = 18.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.primary,
        )
        AnimatedVisibility(
            visible = !badgeText.isNullOrBlank(),
            enter = scaleIn(
                initialScale = 0.7f,
                animationSpec = motionScheme.fastSpatialSpec(),
            ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = scaleOut(
                targetScale = 0.7f,
                animationSpec = motionScheme.fastSpatialSpec(),
            ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
        ) {
            Surface(
                shape = CircleShape,
                color = badgeContainerColor,
                contentColor = badgeContentColor,
            ) {
                AnimatedContent(
                    targetState = badgeText.orEmpty(),
                    transitionSpec = {
                        fadeIn(animationSpec = motionScheme.fastEffectsSpec()) togetherWith
                            fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                    },
                    label = "work_section_badge",
                ) { text ->
                    Text(
                        text = text,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.SemiBold,
                        ),
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                    )
                }
            }
        }
        if (trailingAction != null) {
            Spacer(modifier = Modifier.weight(1f))
            trailingAction()
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WorkFilterTogglePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    leadingIcon: ImageVector? = null,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
) {
    val motionScheme = MaterialTheme.motionScheme
    TonalToggleButton(
        checked = selected,
        onCheckedChange = { onClick() },
        shapes = ToggleButtonDefaults.shapes(
            shape = RoundedCornerShape(14.dp),
            pressedShape = RoundedCornerShape(10.dp),
            checkedShape = CircleShape,
        ),
        colors = ToggleButtonDefaults.tonalToggleButtonColors(
            containerColor = containerColor,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
        modifier = modifier.height(38.dp),
    ) {
        if (leadingIcon != null && !selected) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
        }
        AnimatedVisibility(
            visible = selected,
            enter = expandHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
            exit = shrinkHorizontally(animationSpec = motionScheme.fastSpatialSpec()) +
                fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    imageVector = Icons.Outlined.Done,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WorkSearchContent(
    state: FilePageState,
    horizontalPadding: Dp,
    onEvent: (FilePageEvent) -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val results = state.searchResults
    val hasActiveFilters = state.searchCategory != WorkFileCategory.ALL ||
        state.searchConnectionId != null ||
        state.searchChat != null

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .navigationBarsPadding()
            .imePadding(),
        contentPadding = PaddingValues(bottom = 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        item(key = "search_category_header") {
            WorkSectionHeader(
                title = stringResource(R.string.file_filter_type),
                horizontalPadding = horizontalPadding,
                trailingAction = if (hasActiveFilters) {
                    {
                        TextButton(
                            onClick = {
                                onEvent(FilePageEvent.SelectSearchCategory(WorkFileCategory.ALL))
                                if (state.searchConnectionId != null) {
                                    onEvent(FilePageEvent.SelectSearchConnection(state.searchConnectionId))
                                }
                                if (state.searchChat != null) {
                                    onEvent(FilePageEvent.SelectSearchChat(null))
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                            modifier = Modifier.height(28.dp),
                        ) {
                            Text(
                                text = stringResource(R.string.file_cd_clear),
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                } else {
                    null
                },
            )
        }
        item(key = "search_category_chips") {
            LazyRow(
                contentPadding = PaddingValues(horizontal = horizontalPadding),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                items(WorkFileCategory.entries) { cat ->
                    WorkFilterTogglePill(
                        label = stringResource(cat.labelRes),
                        selected = state.searchCategory == cat,
                        onClick = { onEvent(FilePageEvent.SelectSearchCategory(cat)) },
                    )
                }
            }
        }

        item(key = "search_source_header") {
            WorkSectionHeader(
                title = stringResource(R.string.file_filter_source),
                horizontalPadding = horizontalPadding,
            )
        }
        item(key = "search_source_chips") {
            LazyRow(
                contentPadding = PaddingValues(start = horizontalPadding, end = horizontalPadding, bottom = 10.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                item(key = "chip_pick_chat") {
                    val selectedChat = state.searchChat
                    WorkFilterTogglePill(
                        label = if (selectedChat == null) {
                            stringResource(R.string.file_select_chat)
                        } else {
                            stringResource(R.string.file_selected_chat_chip, selectedChat.name)
                        },
                        selected = selectedChat != null,
                        leadingIcon = if (selectedChat == null) Icons.Outlined.Forum else null,
                        onClick = {
                            if (selectedChat != null) {
                                onEvent(FilePageEvent.SelectSearchChat(null))
                            } else {
                                onEvent(FilePageEvent.OpenChatPickerDialog(true, ChatPickerTarget.SEARCH))
                            }
                        },
                    )
                }
                items(state.availableConnections, key = { "conn_${it.connectionId}" }) { conn ->
                    WorkFilterTogglePill(
                        label = conn.name,
                        selected = state.searchConnectionId == conn.connectionId,
                        onClick = { onEvent(FilePageEvent.SelectSearchConnection(conn.connectionId)) },
                    )
                }
            }
        }

        if (results.isEmpty()) {
            item(key = "search_empty") {
                WorkSearchEmptyState(
                    message = stringResource(R.string.file_search_empty),
                )
            }
        } else {
            item(key = "search_results_header") {
                WorkSectionHeader(
                    title = stringResource(R.string.file_recent_section_title),
                    badgeText = if (results.size > 99) "99+" else "${results.size}",
                    badgeContainerColor = MaterialTheme.colorScheme.secondaryContainer,
                    badgeContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                    horizontalPadding = horizontalPadding,
                )
            }
            itemsIndexed(
                items = results,
                key = { _, item -> "search_${item.id}" },
            ) { index, item ->
                val topRadius = if (index == 0) 24.dp else 4.dp
                val bottomRadius = if (index == results.lastIndex) 24.dp else 4.dp
                WorkMediaItemRow(
                    modifier = Modifier
                        .padding(horizontal = horizontalPadding)
                        .clip(
                            RoundedCornerShape(
                                topStart = topRadius,
                                topEnd = topRadius,
                                bottomEnd = bottomRadius,
                                bottomStart = bottomRadius,
                            )
                        )
                        .animateItem(
                            fadeInSpec = motionScheme.fastEffectsSpec(),
                            fadeOutSpec = motionScheme.fastEffectsSpec(),
                            placementSpec = motionScheme.defaultSpatialSpec(),
                        ),
                    item = item,
                    highlightQuery = state.searchQuery.trim(),
                    downloadTask = state.tasksByResourceKey[item.localDownloadResourceKey],
                    driveUploadTask = state.tasksByResourceKey[item.driveUploadResourceKey],
                    isDriveSignedIn = state.googleDrive.isSignedIn,
                    onDownloadClick = { onEvent(FilePageEvent.DownloadItem(item)) },
                    onUploadToDriveClick = { onEvent(FilePageEvent.UploadItemToGoogleDrive(item)) },
                    onOpenCompletedTask = { task -> onEvent(FilePageEvent.OpenCompletedTask(task)) },
                    onShareCompletedTask = { task -> onEvent(FilePageEvent.ShareCompletedTask(task)) },
                    onDeleteTask = { taskId -> onEvent(FilePageEvent.DeleteTransfer(taskId)) },
                    onPauseTask = { taskId -> onEvent(FilePageEvent.PauseTransfer(taskId)) },
                    onResumeTask = { taskId -> onEvent(FilePageEvent.ResumeTransfer(taskId)) },
                    onShowDetail = { onEvent(FilePageEvent.ShowItemDetail(item)) },
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WorkSearchEmptyState(
    message: String,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "work_search_empty_shape")
    val rotation by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 24000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "work_search_empty_rotation",
    )

    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(vertical = 44.dp, horizontal = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier.size(72.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { rotationZ = rotation }
                    .clip(MaterialShapes.SoftBurst.toShape())
                    .background(MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.65f)),
            )
            Icon(
                imageVector = Icons.Outlined.Search,
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(28.dp),
            )
        }
        Spacer(modifier = Modifier.height(16.dp))
        Text(
            text = message,
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun WorkCloudStatusCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    serviceName: String,
    accountName: String?,
    accountEmail: String?,
    avatarUrl: String?,
    totalSpace: Long,
    usedSpace: Long,
    remainingSpace: Long,
    appUsedSpace: Long,
    isRefreshing: Boolean,
    errorMessage: String?,
    onRefreshClick: () -> Unit,
    onCardClick: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "cloud_card_press_scale",
    )
    val usedFraction = if (totalSpace > 0L) {
        (usedSpace.toFloat() / totalSpace.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedUsedFraction by animateFloatAsState(
        targetValue = usedFraction,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "cloud_storage_fraction",
    )
    Surface(
        shape = shape,
        color = containerColor,
        interactionSource = interactionSource,
        onClick = onCardClick,
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            },
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (!avatarUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = avatarUrl,
                        contentDescription = serviceName,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(LocalAvatarShape.current),
                    )
                } else {
                    Box(
                        modifier = Modifier
                            .size(48.dp)
                            .clip(MaterialShapes.SoftBurst.toShape())
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.CloudDone,
                            contentDescription = serviceName,
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        )
                    }
                }
                Spacer(modifier = Modifier.width(16.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = serviceName,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.SemiBold),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    val identity = listOfNotNull(
                        accountName?.takeIf { it.isNotBlank() && it != serviceName },
                        accountEmail?.takeIf { it.isNotBlank() },
                    ).joinToString(" · ")
                    if (identity.isNotBlank()) {
                        Text(
                            text = identity,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
                if (isRefreshing) {
                    LoadingIndicator(
                        modifier = Modifier
                            .padding(6.dp)
                            .size(24.dp),
                        color = MaterialTheme.colorScheme.primary,
                    )
                } else {
                    FilledTonalIconButton(
                        onClick = onRefreshClick,
                        shapes = IconButtonDefaults.shapes(
                            shape = RoundedCornerShape(14.dp),
                            pressedShape = CircleShape,
                        ),
                        modifier = Modifier.size(36.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Refresh,
                            contentDescription = stringResource(R.string.file_cd_refresh_storage),
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            LinearProgressIndicator(
                progress = { animatedUsedFraction.coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(8.dp)
                    .clip(CircleShape),
                strokeCap = StrokeCap.Round,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = if (totalSpace > 0L) {
                        stringResource(
                            R.string.file_cloud_remaining_of_total,
                            FileUtil.formatFileSize(remainingSpace),
                            FileUtil.formatFileSize(totalSpace),
                        )
                    } else {
                        stringResource(
                            R.string.file_cloud_used_space,
                            FileUtil.formatFileSize(usedSpace),
                        )
                    },
                    style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum"),
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (appUsedSpace > 0L) {
                    Text(
                        text = stringResource(
                            R.string.file_cloud_parabox_used_space,
                            FileUtil.formatFileSize(appUsedSpace),
                        ),
                        style = MaterialTheme.typography.labelSmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }

            if (!errorMessage.isNullOrBlank()) {
                Text(
                    text = errorMessage,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.error,
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun TransferTaskItem(
    modifier: Modifier = Modifier,
    task: TransferTaskEntity,
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    videoThumbnailModel: Any? = null,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onCancel: () -> Unit,
    onDelete: () -> Unit,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onShowDetail: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "transfer_item_press_scale",
    )
    var menuExpanded by rememberSaveable("transfer_menu_${task.taskId}") { mutableStateOf(false) }

    val isUpload = task.direction == TransferDirection.UPLOAD
    val isGoogleDrive = task.destination == TransferDestination.GOOGLE_DRIVE ||
        task.destination == TransferDestination.ONEDRIVE
    val isActive = TransferStatus.isActive(task.status)
    val isPaused = task.status == TransferStatus.PAUSED
    val isCompleted = task.status == TransferStatus.COMPLETED
    val hasLocalFile = !task.localUri.isNullOrBlank()
    val rawProgress = if (task.totalBytes > 0L) {
        (task.transferredBytes.toFloat() / task.totalBytes.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }
    val animatedProgress by animateFloatAsState(
        targetValue = rawProgress,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "transfer_ring_progress",
    )

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    if (isCompleted && hasLocalFile) {
                        onOpen()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuExpanded = true
                },
            ),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Circular avatar with ring progress around it (matching WorkMediaItemRow)
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (isActive || isPaused) {
                    CircularProgressIndicator(
                        progress = { animatedProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = if (isGoogleDrive) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                    )
                }

                if (task.mediaType == TransferMediaType.VIDEO) {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF23272F), Color(0xFF14171C)))
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (videoThumbnailModel != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(videoThumbnailModel)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = task.fileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                if (isGoogleDrive) MaterialTheme.colorScheme.tertiaryContainer
                                else MaterialTheme.colorScheme.primaryContainer
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = fileIconForExtension(task.extension),
                            contentDescription = null,
                            tint = if (isGoogleDrive) MaterialTheme.colorScheme.onTertiaryContainer
                            else MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = task.fileName,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                ) {
                    val directionIcon = when {
                        isUpload && isGoogleDrive -> Icons.Outlined.CloudUpload
                        isUpload -> Icons.Outlined.Upload
                        else -> Icons.Outlined.Download
                    }
                    Icon(
                        imageVector = directionIcon,
                        contentDescription = null,
                        tint = if (task.status == TransferStatus.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        modifier = Modifier.size(14.dp),
                    )
                    val subtitle = buildString {
                        when (task.status) {
                            TransferStatus.RUNNING, TransferStatus.PENDING -> {
                                append(FileUtil.formatFileSize(task.transferredBytes))
                                if (task.totalBytes > 0L) {
                                    append(" / ${FileUtil.formatFileSize(task.totalBytes)}")
                                }
                                if (task.speedBytesPerSec > 0L) {
                                    append(" · ${FileUtil.formatFileSize(task.speedBytesPerSec)}/s")
                                }
                            }
                            TransferStatus.PAUSED -> {
                                append(context.getString(R.string.file_status_paused))
                                if (task.totalBytes > 0L) {
                                    val pct = ((task.transferredBytes * 100L) / task.totalBytes).coerceIn(0, 100)
                                    append(" ($pct%)")
                                }
                            }
                            TransferStatus.COMPLETED -> {
                                append(if (task.totalBytes > 0L) FileUtil.formatFileSize(task.totalBytes) else context.getString(R.string.file_transfer_tab_completed))
                                if (isGoogleDrive) {
                                    val providerName = context.getString(
                                        if (task.destination == TransferDestination.ONEDRIVE) {
                                            R.string.file_cloud_provider_onedrive
                                        } else {
                                            R.string.file_cloud_provider_google_drive
                                        }
                                    )
                                    append(" · $providerName")
                                }
                            }
                            TransferStatus.FAILED -> {
                                append(
                                    context.getString(
                                        R.string.file_transfer_failed_reason,
                                        task.errorMessage ?: context.getString(R.string.file_unknown_error),
                                    )
                                )
                            }
                            TransferStatus.CANCELLED -> append(context.getString(R.string.file_status_cancelled))
                        }
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = if (task.status == TransferStatus.FAILED) {
                            MaterialTheme.colorScheme.error
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Spacer(modifier = Modifier.width(8.dp))

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                when (task.status) {
                    TransferStatus.RUNNING, TransferStatus.PENDING -> {
                        if (!isUpload) {
                            FilledTonalIconButton(
                                onClick = onPause,
                                shapes = IconButtonDefaults.shapes(
                                    shape = RoundedCornerShape(12.dp),
                                    pressedShape = CircleShape,
                                ),
                                modifier = Modifier.size(34.dp),
                            ) {
                                Icon(Icons.Outlined.Pause, contentDescription = stringResource(R.string.file_action_pause), modifier = Modifier.size(18.dp))
                            }
                        }
                        FilledTonalIconButton(
                            onClick = onCancel,
                            shapes = IconButtonDefaults.shapes(
                                shape = RoundedCornerShape(12.dp),
                                pressedShape = CircleShape,
                            ),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(Icons.Outlined.Close, contentDescription = stringResource(R.string.file_action_cancel), modifier = Modifier.size(18.dp))
                        }
                    }
                    TransferStatus.PAUSED, TransferStatus.FAILED, TransferStatus.CANCELLED -> {
                        FilledTonalIconButton(
                            onClick = onResume,
                            shapes = IconButtonDefaults.shapes(
                                shape = RoundedCornerShape(12.dp),
                                pressedShape = CircleShape,
                            ),
                            modifier = Modifier.size(34.dp),
                        ) {
                            Icon(
                                imageVector = if (task.status == TransferStatus.PAUSED) Icons.Outlined.PlayArrow else Icons.Outlined.Refresh,
                                contentDescription = stringResource(R.string.file_cd_resume_or_retry),
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                    TransferStatus.COMPLETED -> Unit
                }

                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(34.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.file_cd_more_actions),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    CascadeDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        if (isCompleted && hasLocalFile) {
                            DropdownMenuItem(
                                text = { Text(stringResource(R.string.file_action_share)) },
                                leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                onClick = {
                                    menuExpanded = false
                                    onShare()
                                },
                            )
                        }
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.file_action_delete)) },
                            leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onDelete()
                            },
                        )
                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.file_action_details)) },
                            leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShowDetail()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TransferTaskDetailDialog(
    task: TransferTaskEntity,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isUpload = task.direction == TransferDirection.UPLOAD
    val isGoogleDrive = task.destination == TransferDestination.GOOGLE_DRIVE
    val isOneDrive = task.destination == TransferDestination.ONEDRIVE
    val rows = buildList<Pair<String, String>> {
        add(context.getString(R.string.file_detail_file_name) to task.fileName)
        add(context.getString(R.string.file_detail_mime) to task.mimeType)
        add(context.getString(R.string.file_detail_size) to if (task.totalBytes > 0L) FileUtil.formatFileSize(task.totalBytes) else FileUtil.formatFileSize(task.transferredBytes))
        add(
            context.getString(R.string.file_detail_direction) to when {
                isUpload && isGoogleDrive -> context.getString(R.string.file_direction_upload_gdrive)
                isUpload && isOneDrive -> context.getString(R.string.file_direction_upload_onedrive)
                isUpload -> context.getString(R.string.file_direction_send_to_chat)
                else -> context.getString(R.string.file_action_download_to_local)
            }
        )
        add(
            context.getString(R.string.file_detail_status) to when (task.status) {
                TransferStatus.RUNNING, TransferStatus.PENDING -> context.getString(
                    R.string.file_status_in_progress_bytes,
                    FileUtil.formatFileSize(task.transferredBytes),
                )
                TransferStatus.PAUSED -> context.getString(
                    R.string.file_status_paused_bytes,
                    FileUtil.formatFileSize(task.transferredBytes),
                )
                TransferStatus.COMPLETED -> context.getString(R.string.file_transfer_tab_completed)
                TransferStatus.FAILED -> context.getString(
                    R.string.file_transfer_failed_reason,
                    task.errorMessage ?: context.getString(R.string.file_unknown_error),
                )
                TransferStatus.CANCELLED -> context.getString(R.string.file_status_cancelled)
                else -> context.getString(R.string.file_unknown)
            }
        )
        task.connectionName?.takeIf { it.isNotBlank() }?.let { add(context.getString(R.string.file_detail_source_connection) to it) }
        task.chatName?.takeIf { it.isNotBlank() }?.let { add(context.getString(R.string.file_detail_source_chat) to it) }
        add(context.getString(R.string.file_detail_created_at) to task.createdAt.toFormattedTime(context))
    }

    com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        icon = { Icon(imageVector = Icons.Outlined.Info, contentDescription = null) },
        title = { Text(stringResource(R.string.file_action_details)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(68.dp),
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.file_action_close))
            }
        },
    )
}

/**
 * Material Design You wavy linear progress indicator with smooth progress animation.
 * Renders a flowing sine wave while [isRunning] is true and smoothly flattens when paused.
 */
@Composable
internal fun MaterialYouWavyProgressIndicator(
    progress: Float,
    isRunning: Boolean,
    activeColor: Color = MaterialTheme.colorScheme.primary,
    trackColor: Color = MaterialTheme.colorScheme.surfaceContainerHighest,
    modifier: Modifier = Modifier,
) {
    val animatedProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "wavy_progress_value",
    )
    val waveAmplitudeScale by animateFloatAsState(
        targetValue = if (isRunning) 1f else 0f,
        animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
        label = "wavy_progress_amplitude",
    )
    val infiniteTransition = rememberInfiniteTransition(label = "wavy_progress_phase_transition")
    val wavePhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2.0 * kotlin.math.PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1100, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "wavy_progress_phase",
    )

    Canvas(
        modifier = modifier.height(10.dp),
    ) {
        val centerY = size.height / 2f
        val strokePx = 3.5.dp.toPx()
        val pad = strokePx / 2f
        val usableWidth = (size.width - pad * 2f).coerceAtLeast(1f)
        val activeEnd = pad + usableWidth * animatedProgress
        val gapPx = 5.dp.toPx()

        // Inactive track
        val inactiveStart = if (animatedProgress > 0.005f) {
            (activeEnd + gapPx).coerceAtMost(size.width - pad)
        } else {
            pad
        }
        if (inactiveStart < size.width - pad) {
            drawLine(
                color = trackColor,
                start = Offset(inactiveStart, centerY),
                end = Offset(size.width - pad, centerY),
                strokeWidth = strokePx,
                cap = StrokeCap.Round,
            )
        }

        // Active wavy track
        if (activeEnd > pad + 1f) {
            val maxAmpPx = 2.4.dp.toPx() * waveAmplitudeScale
            if (maxAmpPx < 0.25f) {
                drawLine(
                    color = activeColor,
                    start = Offset(pad, centerY),
                    end = Offset(activeEnd, centerY),
                    strokeWidth = strokePx,
                    cap = StrokeCap.Round,
                )
            } else {
                val wavelengthPx = 22.dp.toPx()
                val stepPx = 3.dp.toPx()
                val path = Path()
                var x = pad
                var first = true
                while (x <= activeEnd) {
                    val distFromEnd = minOf(x - pad, activeEnd - x)
                    val taper = (distFromEnd / 10.dp.toPx()).coerceIn(0f, 1f)
                    val angle = ((x - pad) / wavelengthPx) * (2.0 * kotlin.math.PI).toFloat() - wavePhase
                    val y = centerY + kotlin.math.sin(angle) * maxAmpPx * taper
                    if (first) {
                        path.moveTo(x, y)
                        first = false
                    } else {
                        path.lineTo(x, y)
                    }
                    if (x == activeEnd) break
                    x = (x + stepPx).coerceAtMost(activeEnd)
                }
                drawPath(
                    path = path,
                    color = activeColor,
                    style = Stroke(
                        width = strokePx,
                        cap = StrokeCap.Round,
                        join = StrokeJoin.Round,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
internal fun WorkMediaItemRow(
    modifier: Modifier = Modifier,
    item: WorkMediaItem,
    highlightQuery: String = "",
    containerColor: Color = MaterialTheme.colorScheme.surfaceContainer,
    downloadTask: TransferTaskEntity?,
    driveUploadTask: TransferTaskEntity?,
    isDriveSignedIn: Boolean,
    onDownloadClick: () -> Unit,
    onUploadToDriveClick: () -> Unit,
    onOpenCompletedTask: (TransferTaskEntity) -> Unit,
    onShareCompletedTask: (TransferTaskEntity) -> Unit = {},
    onDeleteTask: (String) -> Unit = {},
    onPauseTask: (String) -> Unit,
    onResumeTask: (String) -> Unit,
    onShowDetail: () -> Unit = {},
) {
    val context = LocalContext.current
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val interactionSource = remember { MutableInteractionSource() }
    val isPressed by interactionSource.collectIsPressedAsState()
    val pressScale by animateFloatAsState(
        targetValue = if (isPressed) 0.985f else 1f,
        animationSpec = motionScheme.fastSpatialSpec(),
        label = "work_item_press_scale",
    )
    var menuExpanded by rememberSaveable(item.id) { mutableStateOf(false) }

    val dlStatus = downloadTask?.status
    val driveStatus = driveUploadTask?.status
    val isDownloadCompleted = dlStatus == TransferStatus.COMPLETED && !downloadTask?.localUri.isNullOrBlank()
    val activeTask = when {
        dlStatus == TransferStatus.RUNNING || dlStatus == TransferStatus.PENDING || dlStatus == TransferStatus.PAUSED -> downloadTask
        driveStatus == TransferStatus.RUNNING || driveStatus == TransferStatus.PENDING -> driveUploadTask
        else -> null
    }
    val rawRingProgress: Float? = activeTask?.let { task ->
        if (task.totalBytes > 0L) {
            (task.transferredBytes.toFloat() / task.totalBytes.toFloat()).coerceIn(0f, 1f)
        } else {
            0f
        }
    }
    val animatedRingProgress by animateFloatAsState(
        targetValue = rawRingProgress ?: 0f,
        animationSpec = motionScheme.defaultSpatialSpec(),
        label = "work_item_ring_progress",
    )
    val secondaryTextColor = MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                scaleX = pressScale
                scaleY = pressScale
            }
            .combinedClickable(
                interactionSource = interactionSource,
                indication = LocalIndication.current,
                onClick = {
                    when {
                        isDownloadCompleted -> onOpenCompletedTask(downloadTask!!)
                        item.isVideo && item.videoElement != null ->
                            VideoPlayerActivity.launch(context, item.videoElement, view, null)
                        else -> onDownloadClick()
                    }
                },
                onLongClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                    menuExpanded = true
                },
            ),
        color = containerColor,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            // Circular 48.dp thumbnail/icon with smoothly animated determinate progress ring wrapping around it
            Box(
                modifier = Modifier.size(54.dp),
                contentAlignment = Alignment.Center,
            ) {
                if (rawRingProgress != null) {
                    CircularProgressIndicator(
                        progress = { animatedRingProgress },
                        modifier = Modifier.fillMaxSize(),
                        color = if (activeTask?.destination == TransferDestination.GOOGLE_DRIVE) {
                            MaterialTheme.colorScheme.tertiary
                        } else {
                            MaterialTheme.colorScheme.primary
                        },
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                        strokeWidth = 3.dp,
                        strokeCap = StrokeCap.Round,
                    )
                }

                if (item.isVideo) {
                    val thumbModel: Any? = remember(item.thumbnailResourceInfo, item.resourceInfo) {
                        item.thumbnailResourceInfo?.getModel() ?: when (val res = item.resourceInfo) {
                            is ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo -> res.uri
                            is ParaboxResourceInfo.ParaboxSyncedInfo ->
                                (res.local as? ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo)?.uri
                            else -> null
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(
                                Brush.verticalGradient(listOf(Color(0xFF23272F), Color(0xFF14171C)))
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (thumbModel != null) {
                            AsyncImage(
                                model = ImageRequest.Builder(context)
                                    .data(thumbModel)
                                    .crossfade(true)
                                    .build(),
                                contentDescription = item.fileName,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .clip(CircleShape)
                                .background(Color.Black.copy(alpha = 0.52f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.PlayArrow,
                                contentDescription = stringResource(R.string.file_cd_play),
                                tint = Color.White,
                                modifier = Modifier.size(14.dp),
                            )
                        }
                    }
                } else {
                    Box(
                        modifier = Modifier
                            .size(46.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primaryContainer),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = fileIconForExtension(item.extension),
                            contentDescription = stringResource(item.category.labelRes),
                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                            modifier = Modifier.size(22.dp),
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(12.dp))

            // Middle: filename + prioritized [connection tag] + [type & size] + ellipsized [chat name]
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                val primaryHighlight = MaterialTheme.colorScheme.primary
                val highlightBg = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                Text(
                    text = if (highlightQuery.isBlank()) {
                        buildAnnotatedString { append(item.fileName) }
                    } else {
                        buildAnnotatedString {
                            item.fileName.splitKeeping(highlightQuery).forEach { seg ->
                                if (seg.equals(highlightQuery, ignoreCase = true)) {
                                    withStyle(
                                        SpanStyle(
                                            fontWeight = FontWeight.SemiBold,
                                            color = primaryHighlight,
                                            background = highlightBg,
                                        )
                                    ) {
                                        append(seg)
                                    }
                                } else {
                                    append(seg)
                                }
                            }
                        }
                    },
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    // Source extension tag
                    Surface(
                        shape = RoundedCornerShape(6.dp),
                        color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.78f),
                    ) {
                        Text(
                            text = item.connectionName,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer,
                            maxLines = 1,
                            softWrap = false,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 1.dp),
                        )
                    }
                    // Prioritize type & size so they are never truncated by long group names
                    val typeAndSize = buildString {
                        append(context.getString(item.category.labelRes))
                        if (item.fileSize > 0L) {
                            append(" · ")
                            append(FileUtil.formatFileSize(item.fileSize))
                        }
                    }
                    Text(
                        text = typeAndSize,
                        style = MaterialTheme.typography.bodySmall.copy(fontFeatureSettings = "tnum"),
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        softWrap = false,
                    )
                    // Ellipsized source chat name takes remaining space
                    Text(
                        text = "· ${item.chatName}",
                        style = MaterialTheme.typography.bodySmall,
                        color = secondaryTextColor,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                }
            }

            Spacer(modifier = Modifier.width(6.dp))

            // Trailing: timestamp + MoreVert menu button (no spinning indicator)
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = item.timestamp.toFormattedTime(context),
                    style = MaterialTheme.typography.labelSmall,
                    color = secondaryTextColor,
                    maxLines = 1,
                )
                Box {
                    IconButton(
                        onClick = { menuExpanded = true },
                        modifier = Modifier.size(32.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.MoreVert,
                            contentDescription = stringResource(R.string.file_cd_more_actions),
                            tint = secondaryTextColor,
                            modifier = Modifier.size(20.dp),
                        )
                    }

                    CascadeDropdownMenu(
                        expanded = menuExpanded,
                        onDismissRequest = { menuExpanded = false },
                        shape = RoundedCornerShape(22.dp),
                    ) {
                        when (dlStatus) {
                            TransferStatus.RUNNING, TransferStatus.PENDING -> {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.file_action_pause_download)) },
                                    leadingIcon = { Icon(Icons.Outlined.Pause, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        downloadTask?.let { onPauseTask(it.taskId) }
                                    },
                                )
                            }
                            TransferStatus.PAUSED -> {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.file_action_resume_download)) },
                                    leadingIcon = { Icon(Icons.Outlined.PlayArrow, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        downloadTask?.let { onResumeTask(it.taskId) }
                                    },
                                )
                            }
                            TransferStatus.COMPLETED -> {
                                if (!downloadTask?.localUri.isNullOrBlank()) {
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.file_action_share)) },
                                        leadingIcon = { Icon(Icons.Outlined.Share, contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            onShareCompletedTask(downloadTask!!)
                                        },
                                    )
                                }
                                downloadTask?.let { t ->
                                    DropdownMenuItem(
                                        text = { Text(stringResource(R.string.file_action_delete)) },
                                        leadingIcon = { Icon(Icons.Outlined.DeleteOutline, contentDescription = null) },
                                        onClick = {
                                            menuExpanded = false
                                            onDeleteTask(t.taskId)
                                        },
                                    )
                                }
                            }
                            else -> {
                                DropdownMenuItem(
                                    text = { Text(stringResource(R.string.file_action_download_to_local)) },
                                    leadingIcon = { Icon(Icons.Outlined.Download, contentDescription = null) },
                                    onClick = {
                                        menuExpanded = false
                                        onDownloadClick()
                                    },
                                )
                            }
                        }

                        if (isDriveSignedIn) {
                            DropdownMenuItem(
                                text = {
                                    Text(
                                        if (driveStatus == TransferStatus.COMPLETED) {
                                            stringResource(R.string.file_action_reupload_gdrive)
                                        } else {
                                            stringResource(R.string.file_action_upload_gdrive)
                                        }
                                    )
                                },
                                leadingIcon = {
                                    Icon(
                                        imageVector = if (driveStatus == TransferStatus.COMPLETED) {
                                            Icons.Outlined.CheckCircle
                                        } else {
                                            Icons.Outlined.CloudUpload
                                        },
                                        contentDescription = null,
                                    )
                                },
                                onClick = {
                                    menuExpanded = false
                                    onUploadToDriveClick()
                                },
                            )
                        }

                        DropdownMenuItem(
                            text = { Text(stringResource(R.string.file_action_details)) },
                            leadingIcon = { Icon(Icons.Outlined.Info, contentDescription = null) },
                            onClick = {
                                menuExpanded = false
                                onShowDetail()
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WorkMediaItemDetailDialog(
    item: WorkMediaItem,
    downloadTask: TransferTaskEntity?,
    driveUploadTask: TransferTaskEntity?,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val rows = buildList<Pair<String, String>> {
        add(context.getString(R.string.file_detail_file_name) to item.fileName)
        val typeText = buildString {
            append(context.getString(item.category.labelRes))
            if (item.extension.isNotBlank()) append(" (${item.extension.uppercase()})")
        }
        add(context.getString(R.string.file_filter_type) to typeText)
        add(context.getString(R.string.file_detail_mime) to item.mimeType)
        add(context.getString(R.string.file_detail_size) to if (item.fileSize > 0L) FileUtil.formatFileSize(item.fileSize) else context.getString(R.string.file_unknown))
        if (item.isVideo && item.durationMs > 0L) {
            add(context.getString(R.string.file_detail_duration) to com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil.formatDuration(item.durationMs))
        }
        if (item.isVideo && item.width > 0 && item.height > 0) {
            add(context.getString(R.string.file_detail_resolution) to "${item.width} × ${item.height}")
        }
        add(context.getString(R.string.file_detail_source_connection) to item.connectionName)
        add(context.getString(R.string.file_detail_source_chat) to item.chatName)
        add(context.getString(R.string.file_detail_received_at) to item.timestamp.toFormattedTime(context))
        val downloadStatusText = when (downloadTask?.status) {
            TransferStatus.RUNNING, TransferStatus.PENDING -> context.getString(
                R.string.file_status_downloading_bytes,
                FileUtil.formatFileSize(downloadTask.transferredBytes),
            )
            TransferStatus.PAUSED -> context.getString(
                R.string.file_status_paused_bytes,
                FileUtil.formatFileSize(downloadTask.transferredBytes),
            )
            TransferStatus.COMPLETED -> context.getString(R.string.file_status_downloaded_to_local)
            TransferStatus.FAILED -> context.getString(
                R.string.file_status_download_failed_reason,
                downloadTask.errorMessage ?: context.getString(R.string.file_unknown_error),
            )
            else -> context.getString(R.string.file_status_not_downloaded)
        }
        add(context.getString(R.string.file_detail_local_status) to downloadStatusText)
        if (driveUploadTask != null) {
            val driveText = when (driveUploadTask.status) {
                TransferStatus.RUNNING, TransferStatus.PENDING -> context.getString(R.string.file_status_uploading)
                TransferStatus.COMPLETED -> context.getString(R.string.file_status_backed_up_gdrive)
                TransferStatus.FAILED -> context.getString(
                    R.string.file_status_upload_failed_reason,
                    driveUploadTask.errorMessage ?: context.getString(R.string.file_unknown_error),
                )
                else -> context.getString(R.string.file_status_not_uploaded)
            }
            add(context.getString(R.string.file_detail_cloud_status) to driveText)
        }
    }

    com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Outlined.Info,
                contentDescription = null,
            )
        },
        title = { Text(stringResource(R.string.file_action_details)) },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                rows.forEach { (label, value) ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.width(68.dp),
                        )
                        Text(
                            text = value,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text(stringResource(R.string.file_action_close))
            }
        },
    )
}

internal fun fileIconForExtension(extension: String): ImageVector {
    return when (extension.lowercase()) {
        "mp4", "m4v", "mkv", "webm", "mov", "avi" -> Icons.Outlined.VideoFile
        "pdf", "doc", "docx", "xls", "xlsx", "ppt", "pptx", "txt", "md", "csv" -> Icons.Outlined.Description
        "zip", "rar", "7z", "tar", "gz", "apk" -> Icons.Outlined.FolderZip
        "mp3", "wav", "m4a", "flac", "ogg", "opus", "aac" -> Icons.Outlined.AudioFile
        else -> Icons.AutoMirrored.Outlined.InsertDriveFile
    }
}
