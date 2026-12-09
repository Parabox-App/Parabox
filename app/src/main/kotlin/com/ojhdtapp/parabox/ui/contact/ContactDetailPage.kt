package com.ojhdtapp.parabox.ui.contact

import android.annotation.SuppressLint
import android.graphics.drawable.BitmapDrawable
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import com.ojhdtapp.parabox.ui.theme.LocalDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Message
import androidx.compose.material.icons.outlined.Groups
import androidx.compose.material.icons.outlined.LibraryAdd
import androidx.compose.material.icons.outlined.PersonAddAlt
import androidx.compose.material.icons.outlined.PersonOutline
import androidx.compose.material3.Card
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PlainTooltip
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TooltipBox
import androidx.compose.material3.TooltipDefaults
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberTooltipState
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import app.cash.molecule.launchMolecule
import coil.compose.AsyncImage
import coil.request.ImageRequest
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.ImageUtil
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.Chat
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.BlurTransformation
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.common.LocalSystemUiController
import com.ojhdtapp.parabox.ui.common.SystemUiController
import com.ojhdtapp.parabox.ui.common.placeholder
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
    onMainSharedEvent: (MainSharedEvent) -> Unit
) {
    val state by viewModel.uiState.collectAsState()
    val systemUiController = LocalSystemUiController.current
    if (layoutType == LayoutType.SPLIT) {
        Surface(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp)
        ) {
            Crossfade(targetState = state.contactDetail.contactWithExtensionInfo == null, label = "") {
                if (it) {
                    ContactDetailPlaceholder(
                        modifier = modifier,
                        withStatusBarPadding = false,
                    )
                } else {
                    ContactDetailPageContent(
                        state = state,
                        systemUiController = systemUiController,
                        mainSharedState = mainSharedState,
                        layoutType = layoutType,
                        onNavigateBack = onNavigateBack,
                        onMainSharedEvent = onMainSharedEvent
                    )
                }
            }
        }
    } else {
        ContactDetailPageContent(
            state = state,
            systemUiController = systemUiController,
            mainSharedState = mainSharedState,
            layoutType = layoutType,
            onNavigateBack = onNavigateBack,
            onMainSharedEvent = onMainSharedEvent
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
    mainSharedState: MainSharedState,
    layoutType: LayoutType,
    onNavigateBack: () -> Unit,
    onMainSharedEvent: (MainSharedEvent) -> Unit
) {
    val coroutineScope = rememberCoroutineScope()
    val scrollState = rememberScrollState()
    val backgroundHeightPx = with(LocalDensity.current) { 108.dp.toPx() }
    val isScrolled by remember {
        derivedStateOf { scrollState.value > backgroundHeightPx }
    }
    var isBackgroundLight by remember { mutableStateOf(true) }
    var navigationIconTint =
        if (isBackgroundLight xor LocalDarkTheme.current) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.inverseOnSurface
    val navigationContentColor by animateColorAsState(targetValue = if (isScrolled) MaterialTheme.colorScheme.onSurface else navigationIconTint)
    LaunchedEffect(isScrolled) {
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
    Scaffold(
        topBar = {
            TopAppBar(
                title = {},
                navigationIcon = {
                    if (layoutType == LayoutType.NORMAL) {
                        IconButton(
                            onClick = {
                                systemUiController.reset()
                                onNavigateBack()
                            }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                                contentDescription = "back",
                                tint = navigationContentColor
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color.Transparent)
            )
        },
        containerColor = MaterialTheme.colorScheme.surfaceContainer
    ) { innerPadding ->
        Box(modifier = Modifier.fillMaxSize()) {
            val density = LocalDensity.current
            val offsetDp by remember {
                derivedStateOf {
                    with(density) {
                        -(scrollState.value / 3).toDp()
                    }
                }
            }
            AsyncImage(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(240.dp)
                    .offset(y = offsetDp),
                model = ImageRequest.Builder(LocalContext.current)
                    .data(state.contactDetail.contactWithExtensionInfo?.contact?.avatar?.getModel())
                    .transformations(BlurTransformation(LocalContext.current))
                    .build(),
                contentDescription = "avatar_bg", contentScale = ContentScale.Crop,
                onSuccess = {
                    if (layoutType == LayoutType.NORMAL) {
                        (it.result.drawable as? BitmapDrawable)?.bitmap?.also { bitmap ->
                            isBackgroundLight = ImageUtil.checkBitmapLight(bitmap)
                            systemUiController.setStatusBarColor(isBackgroundLight)
                        }
                    }
                }
            )
            Column(
                modifier = Modifier.verticalScroll(scrollState),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(240.dp), contentAlignment = Alignment.BottomCenter
                ) {
                    Surface(
                        shape = RoundedCornerShape(
                            topStart = 28.dp,
                            topEnd = 28.dp,
                            bottomStart = 0.dp,
                            bottomEnd = 0.dp
                        ),
                        color = if (layoutType == LayoutType.NORMAL) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer,
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(49.dp)
                        )
                    }
                    Box(
                        modifier = Modifier
                            .clip(CircleShape)
                            .size(96.dp)
                            .border(2.dp, MaterialTheme.colorScheme.primary, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        CommonAvatar(
                            modifier = Modifier.background(MaterialTheme.colorScheme.primaryContainer).fillMaxSize(),
                            model = CommonAvatarModel(
                                model = state.contactDetail.contactWithExtensionInfo?.contact?.avatar?.getModel(),
                                name = state.contactDetail.contactWithExtensionInfo?.contact?.name ?: "null"
                            )
                        )
                    }
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(
                            if (layoutType == LayoutType.NORMAL) MaterialTheme.colorScheme.surface else MaterialTheme.colorScheme.surfaceContainer,
                        ),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        modifier = Modifier.padding(16.dp),
                        text = state.contactDetail.contactWithExtensionInfo?.contact?.name ?: "null",
                        style = MaterialTheme.typography.titleLarge,
                        maxLines = 1
                    )
                    Row {
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text(stringResource(R.string.new_contact))
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                onClick = {}
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Outlined.Message,
                                        contentDescription = "message"
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))
                        TooltipBox(
                            positionProvider = TooltipDefaults.rememberPlainTooltipPositionProvider(),
                            tooltip = {
                                PlainTooltip {
                                    Text(stringResource(R.string.msg_add_to_contacts))
                                }
                            },
                            state = rememberTooltipState()
                        ) {
                            Surface(
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.secondaryContainer,
                                onClick = {}
                            ) {
                                Box(modifier = Modifier.size(48.dp), contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Outlined.PersonAddAlt,
                                        contentDescription = "add_contact"
                                    )
                                }
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(24.dp))

                    Card(
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                modifier = Modifier.padding(16.dp),
                                imageVector = Icons.Outlined.LibraryAdd,
                                contentDescription = "extension source"
                            )
                            Text(text = stringResource(R.string.msg_source_info), style = MaterialTheme.typography.titleMedium)
                        }
                        Row(
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text(
                                    text = state.contactDetail.contactWithExtensionInfo?.connectionInfo?.name ?: "",
                                    maxLines = 1
                                )
                                Spacer(modifier = Modifier.height(2.dp))
                                Text(
                                    text = state.contactDetail.contactWithExtensionInfo?.connectionInfo?.pkg ?: "",
                                    maxLines = 1,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Spacer(modifier = Modifier.weight(1f))
                            Surface(color = MaterialTheme.colorScheme.primary, shape = CircleShape) {
                                Text(
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    text = state.contactDetail.contactWithExtensionInfo?.connectionInfo?.alias ?: "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onPrimary,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Card(
                        onClick = {},
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp)
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                modifier = Modifier.padding(16.dp),
                                imageVector = Icons.Outlined.Groups,
                                contentDescription = "extension source"
                            )
                            Text(text = stringResource(R.string.msg_joined_groups), style = MaterialTheme.typography.titleMedium)
                        }

                        when (state.contactDetail.relativeChatState.loadState) {
                            LoadState.LOADING -> {
                                repeat(2) {
                                    EmptyRelativeChatItem()
                                }
                            }

                            LoadState.ERROR -> {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(48.dp), contentAlignment = Alignment.Center
                                ) {
                                    Text(text = stringResource(R.string.msg_load_error_retry))
                                }
                            }

                            LoadState.SUCCESS -> {
                                Column {
                                    state.contactDetail.relativeChatState.chatList.forEach {
                                        RelativeChatItem(chat = it) {
                                            onMainSharedEvent(MainSharedEvent.LoadMessage(it))
                                        }
                                    }
                                }
                            }
                        }

                    }
                    Spacer(
                        modifier = Modifier
                            .navigationBarsPadding()
                            .height(32.dp)
                    )
                }
            }
        }
    }
}

@Composable
fun EmptyRelativeChatItem(modifier: Modifier = Modifier) {
    Surface(color = MaterialTheme.colorScheme.surfaceContainerLow) {
        Row(
            modifier = modifier.padding(vertical = 16.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .clip(CircleShape)
                    .size(24.dp)
                    .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                modifier = Modifier.placeholder(
                    isLoading = true
                ),
                text = "chat_name",
                maxLines = 1
            )
        }
    }
}

@Composable
fun RelativeChatItem(modifier: Modifier = Modifier, chat: Chat, onClick: () -> Unit) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        onClick = onClick
    ) {
        Row(
            modifier = modifier.padding(16.dp),
            horizontalArrangement = Arrangement.Start,
            verticalAlignment = Alignment.CenterVertically
        ) {
            CommonAvatar(
                modifier = Modifier
                    .clip(CircleShape)
                    .size(24.dp),
                backgroundColor = MaterialTheme.colorScheme.secondaryContainer,
                textColor = MaterialTheme.colorScheme.onSecondaryContainer,
                model = CommonAvatarModel(
                    model = chat.avatar.getModel(),
                    name = chat.name
                )
            )
            Spacer(modifier = Modifier.width(16.dp))
            Text(
                text = chat.name,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(modifier = Modifier.width(16.dp))
        }
    }
}