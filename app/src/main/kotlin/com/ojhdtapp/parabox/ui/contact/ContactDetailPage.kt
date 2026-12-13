package com.ojhdtapp.parabox.ui.contact

import android.annotation.SuppressLint
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.LocalSystemUiController
import com.ojhdtapp.parabox.ui.common.SystemUiController
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
fun ContactDetailPage(
    modifier: Modifier = Modifier,
    viewModel: ContactPageViewModel,
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val state by viewModel.uiState.collectAsState()
    val systemUiController = LocalSystemUiController.current
    if (layoutType == LayoutType.SPLIT) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
        ) {
            Crossfade(
                targetState = state.contactDetail.contactWithExtensionInfo,
                label = "contact_detail_split_crossfade",
            ) { contactInfo ->
                if (contactInfo == null) {
                    ContactDetailPlaceholder(
                        modifier = modifier,
                        withStatusBarPadding = false,
                    )
                } else {
                    ContactDetailPageContent(
                        state = state,
                        systemUiController = systemUiController,
                        layoutType = layoutType,
                        onNavigateBack = onNavigateBack,
                        onMainSharedEvent = onMainSharedEvent,
                    )
                }
            }
        }
    } else {
        ContactDetailPageContent(
            state = state,
            systemUiController = systemUiController,
            layoutType = layoutType,
            onNavigateBack = onNavigateBack,
            onMainSharedEvent = onMainSharedEvent,
        )
    }
}

@Composable
fun ContactDetailPlaceholder(
    modifier: Modifier = Modifier,
    withStatusBarPadding: Boolean = true,
) {
    Surface(
        modifier = modifier
            .fillMaxSize()
            .then(if (withStatusBarPadding) Modifier.statusBarsPadding() else Modifier),
        color = MaterialTheme.colorScheme.surfaceContainer,
        shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Surface(
                modifier = Modifier.size(64.dp),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Outlined.PersonOutline,
                        contentDescription = null,
                        modifier = Modifier.size(30.dp),
                    )
                }
            }
            Spacer(modifier = Modifier.height(16.dp))
            Text(
                text = stringResource(R.string.msg_select_contact),
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = stringResource(R.string.msg_select_contact_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@SuppressLint("UnusedMaterial3ScaffoldPaddingParameter")
@Composable
private fun ContactDetailPageContent(
    modifier: Modifier = Modifier,
    state: ContactPageState,
    systemUiController: SystemUiController,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit,
) {
    val contactWithExtensionInfo = state.contactDetail.contactWithExtensionInfo ?: return
    val scrollState = rememberScrollState(0)
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()
    val collapseThresholdPx = with(LocalDensity.current) { 148.dp.toPx() }
    val isScrolled by remember {
        derivedStateOf { scrollState.value > collapseThresholdPx }
    }
    var isBackgroundLight by remember(contactWithExtensionInfo.contact.contactId) {
        mutableStateOf(true)
    }

    LaunchedEffect(isScrolled, isBackgroundLight, layoutType) {
        if (layoutType == LayoutType.NORMAL) {
            if (isScrolled) {
                systemUiController.reset()
            } else {
                systemUiController.setStatusBarColor(isBackgroundLight)
            }
        }
    }
    DisposableEffect(layoutType) {
        onDispose {
            if (layoutType == LayoutType.NORMAL) {
                systemUiController.reset()
            }
        }
    }

    val topBarContainerColor by animateColorAsState(
        targetValue = if (isScrolled) {
            MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(durationMillis = 200),
        label = "contact_detail_topbar_bg",
    )

    val presentation = if (layoutType == LayoutType.SPLIT) {
        ContactDetailPresentation.PAGE_SPLIT
    } else {
        ContactDetailPresentation.PAGE_NORMAL
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        },
        topBar = {
            if (layoutType != LayoutType.SPLIT) {
                TopAppBar(
                    title = {
                        if (isScrolled) {
                            Text(
                                text = contactWithExtensionInfo.contact.name,
                                style = MaterialTheme.typography.titleMedium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    },
                    navigationIcon = {
                        FilledTonalIconButton(
                            modifier = Modifier.padding(start = 8.dp),
                            colors = IconButtonDefaults.filledTonalIconButtonColors(
                                containerColor = if (isScrolled) {
                                    Color.Transparent
                                } else {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.76f)
                                },
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ),
                            onClick = {
                                systemUiController.reset()
                                onNavigateBack()
                            },
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "back",
                            )
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = topBarContainerColor,
                    ),
                )
            }
        },
        containerColor = if (layoutType == LayoutType.SPLIT) {
            MaterialTheme.colorScheme.surfaceContainer
        } else {
            MaterialTheme.colorScheme.surface
        },
    ) {
        ContactDetailExpressiveBody(
            contactWithExtensionInfo = contactWithExtensionInfo,
            relativeChatList = state.contactDetail.relativeChatState.chatList,
            relativeChatLoadState = state.contactDetail.relativeChatState.loadState,
            presentation = presentation,
            scrollState = scrollState,
            onBannerLuminanceResolved = { isLight ->
                if (layoutType == LayoutType.NORMAL) {
                    isBackgroundLight = isLight
                }
            },
            onStartChat = {
                onMainSharedEvent(
                    MainSharedEvent.SubmitStartChat(
                        contacts = listOf(contactWithExtensionInfo.contact),
                        groupName = null,
                        onSuccess = { chat ->
                            onMainSharedEvent(MainSharedEvent.LoadMessage(chat))
                        },
                        onError = { errMsg ->
                            coroutineScope.launch {
                                snackbarHostState.currentSnackbarData?.dismiss()
                                snackbarHostState.showSnackbar(errMsg)
                            }
                        },
                    )
                )
            },
            onOpenRelativeChat = { chat ->
                onMainSharedEvent(MainSharedEvent.LoadMessage(chat))
            },
            modifier = Modifier.fillMaxSize(),
        )
    }
}
