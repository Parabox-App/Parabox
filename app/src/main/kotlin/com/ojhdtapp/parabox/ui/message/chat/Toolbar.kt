package com.ojhdtapp.parabox.ui.message.chat

import android.Manifest
import android.net.Uri
import android.os.Build
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.Crossfade
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Delete
import androidx.compose.material.icons.outlined.Face
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.KeyboardArrowDown
import androidx.compose.material.icons.outlined.KeyboardVoice
import androidx.compose.material.icons.outlined.LocationOn
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.Place
import com.ojhdtapp.parabox.ui.common.ParaboxAlertDialog
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.carousel.CarouselState
import androidx.compose.material3.carousel.HorizontalMultiBrowseCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.getTextAfterSelection
import androidx.compose.ui.text.input.getTextBeforeSelection
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil.ImageLoader
import coil.compose.AsyncImage
import coil.decode.GifDecoder
import coil.decode.ImageDecoderDecoder
import coil.request.CachePolicy
import coil.request.ImageRequest
import com.google.accompanist.permissions.ExperimentalPermissionsApi
import com.google.accompanist.permissions.rememberMultiplePermissionsState
import com.google.accompanist.permissions.rememberPermissionState
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.FileUtil
import com.ojhdtapp.parabox.core.util.buildFileName
import com.ojhdtapp.parabox.core.util.launchLocationSetting
import com.ojhdtapp.parabox.core.util.launchSetting
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState

@OptIn(
    ExperimentalFoundationApi::class, ExperimentalAnimationApi::class, ExperimentalPermissionsApi::class,
    ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class,
)
@Composable
fun Toolbar(
    modifier: Modifier = Modifier,
    state: MessagePageState.EditAreaState,
    panelHeight: Dp,
    onEvent: (MessagePageEvent) -> Unit,
) {
    val context = LocalContext.current
    val hapticFeedback = LocalHapticFeedback.current
    val motionScheme = MaterialTheme.motionScheme
    val compactPanel = panelHeight < 112.dp
    val coroutineScope = rememberCoroutineScope()
    val fileUtil = remember {
        FileUtil(context)
    }
    val chooseImageLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach {
                    onEvent(MessagePageEvent.ChooseImageUri(it))
                }
            } else {
                Log.d("PhotoPicker", "No media selected")
            }
        }
    val addMemeLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.PickMultipleVisualMedia(10)) { uris ->
            if (uris.isNotEmpty()) {
                uris.forEach {
                    onEvent(MessagePageEvent.AddMeme(it, {
                        Log.d("PhotoPicker", "${it.name} saved")
                    }, {
                        Log.d("PhotoPicker", "Save failed")
                    }))
                }
            } else {
                Log.d("PhotoPicker", "No media selected")
            }
        }
    var tempCameraUri by remember {
        mutableStateOf<Uri>(Uri.EMPTY)
    }
    val cameraLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.TakePicture()) {
            if (it) {
                onEvent(MessagePageEvent.ChooseImageUri(tempCameraUri))
                tempCameraUri = Uri.EMPTY
            }
        }
    val filePickerLauncher =
        rememberLauncherForActivityResult(contract = ActivityResultContracts.OpenDocument()) {
            if (it != null) {
                runCatching {
                    context.contentResolver.takePersistableUriPermission(
                        it,
                        android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
                val size = context.contentResolver.openFileDescriptor(it, "r")?.use {
                    it.statSize
                } ?: 0
                val name = fileUtil.getFileName(it) ?: ""
                onEvent(MessagePageEvent.SendFileMessage(fileUri = it, size = size, name = name))
            }
        }
    val locationPermissionState =
        rememberMultiplePermissionsState(
            permissions = listOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
        )
    if (state.showLocationPermissionDeniedDialog) {
        ParaboxAlertDialog(
            onDismissRequest = {
                onEvent(MessagePageEvent.ShowLocationPermissionDeniedDialog(false))
            },
            icon = { Icon(Icons.Outlined.LocationOn, contentDescription = null) },
            title = {
                Text(text = stringResource(R.string.request_permission))
            },
            text = {
                Text(
                    stringResource(id = R.string.location_permission_text)
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        onEvent(MessagePageEvent.ShowLocationPermissionDeniedDialog(false))
                        locationPermissionState.launchMultiplePermissionRequest()
                    }
                ) {
                    Text(stringResource(R.string.try_request_permission))
                }
            },
            dismissButton = {
                TextButton(
                    onClick = {
                        onEvent(MessagePageEvent.ShowLocationPermissionDeniedDialog(false))
                        context.launchLocationSetting()
                    }
                ) {
                    Text(stringResource(R.string.redirect_to_setting))
                }
            }
        )
    }

    AnimatedContent(
        modifier = modifier,
        targetState = state.toolbarState,
        transitionSpec = {
            if (targetState == ToolbarState.Emoji) {
                (slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.Start,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec())) togetherWith
                    (slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.Start,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()))
            } else {
                (slideIntoContainer(
                    AnimatedContentTransitionScope.SlideDirection.End,
                    animationSpec = motionScheme.fastSpatialSpec(),
                ) + fadeIn(animationSpec = motionScheme.fastEffectsSpec())) togetherWith
                    (slideOutOfContainer(
                        AnimatedContentTransitionScope.SlideDirection.End,
                        animationSpec = motionScheme.fastSpatialSpec(),
                    ) + fadeOut(animationSpec = motionScheme.fastEffectsSpec()))
            }
        }, label = "toolbar"
    ) {
        when (it) {
            ToolbarState.Emoji -> {
                var memeState by remember {
                    mutableStateOf(true)
                }
                var pendingDeleteMemeKey by remember(state.memePanelExpanded, memeState) {
                    mutableStateOf<String?>(null)
                }
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(bottom = 4.dp)
                        .clickable(
                            enabled = pendingDeleteMemeKey != null,
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {
                            pendingDeleteMemeKey = null
                        }
                ) {
                    Spacer(modifier = Modifier.width(14.dp))
                    val categories: @Composable (Modifier) -> Unit = { itemModifier ->
                        val isMemeExpanded = memeState && state.memePanelExpanded
                        val isEmojiExpanded = !memeState && state.memePanelExpanded
                        EmojiCategoryButton(
                            modifier = itemModifier,
                            selected = memeState,
                            expanded = isMemeExpanded,
                            icon = if (isMemeExpanded) {
                                Icons.Outlined.KeyboardArrowDown
                            } else {
                                Icons.Outlined.FavoriteBorder
                            },
                            description = if (isMemeExpanded) {
                                stringResource(R.string.cancel)
                            } else {
                                stringResource(R.string.expand_memes)
                            },
                            onClick = {
                                pendingDeleteMemeKey = null
                                if (memeState) {
                                    if (state.memeList.isNotEmpty() || state.memePanelExpanded) {
                                        hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        onEvent(MessagePageEvent.SetMemePanelExpanded(!state.memePanelExpanded))
                                    }
                                } else {
                                    memeState = true
                                    if (state.memePanelExpanded) {
                                        onEvent(MessagePageEvent.SetMemePanelExpanded(false))
                                    }
                                }
                            },
                        )
                        EmojiCategoryButton(
                            modifier = itemModifier,
                            selected = !memeState,
                            expanded = isEmojiExpanded,
                            icon = if (isEmojiExpanded) {
                                Icons.Outlined.KeyboardArrowDown
                            } else {
                                Icons.Outlined.Face
                            },
                            description = "face",
                            onClick = {
                                pendingDeleteMemeKey = null
                                if (!memeState) {
                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onEvent(MessagePageEvent.SetMemePanelExpanded(!state.memePanelExpanded))
                                } else {
                                    memeState = false
                                    if (state.memePanelExpanded) {
                                        onEvent(MessagePageEvent.SetMemePanelExpanded(false))
                                    }
                                }
                            },
                        )
                    }
                    if (compactPanel && !state.memePanelExpanded) {
                        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                            categories(Modifier.width(48.dp).fillMaxHeight())
                        }
                    } else {
                        Column(
                            modifier = Modifier.width(56.dp).fillMaxHeight(),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            categories(Modifier.weight(1f).fillMaxWidth())
                        }
                    }
                    AnimatedContent(
                        modifier = Modifier
                            .fillMaxHeight()
                            .weight(1f), targetState = memeState, label = "meme_favorite"
                    ) {
                        if (it) {
                            Crossfade(targetState = state.memeList.isEmpty(), label = "meme_empty_crossfade") { isEmpty ->
                                if (isEmpty) {
                                    Column(
                                        modifier = Modifier.fillMaxSize(),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Text(
                                            text = stringResource(R.string.no_meme),
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                        TextButton(onClick = {
                                            addMemeLauncher.launch(
                                                PickVisualMediaRequest(
                                                    ActivityResultContracts.PickVisualMedia.ImageOnly
                                                )
                                            )
                                        }) {
                                            Text(text = stringResource(R.string.add_meme_by_hand))
                                        }
                                    }
                                } else {
                                    AnimatedContent(
                                        targetState = state.memePanelExpanded,
                                        modifier = Modifier.fillMaxSize(),
                                        transitionSpec = {
                                            (fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                                                scaleIn(
                                                    initialScale = 0.96f,
                                                    animationSpec = motionScheme.defaultSpatialSpec(),
                                                )) togetherWith
                                                fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                                        },
                                        label = "meme_expand_layout",
                                    ) { expanded ->
                                        if (expanded) {
                                            LazyVerticalGrid(
                                                columns = GridCells.Adaptive(minSize = 76.dp),
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clickable(
                                                        enabled = pendingDeleteMemeKey != null,
                                                        interactionSource = remember { MutableInteractionSource() },
                                                        indication = null,
                                                    ) {
                                                        pendingDeleteMemeKey = null
                                                    },
                                                contentPadding = PaddingValues(
                                                    start = 12.dp,
                                                    end = 14.dp,
                                                    top = 2.dp,
                                                    bottom = 8.dp,
                                                ),
                                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                                verticalArrangement = Arrangement.spacedBy(8.dp),
                                            ) {
                                                items(
                                                    items = state.memeList,
                                                    key = { uri -> uri.toString() },
                                                ) { memeUri ->
                                                    val memeKey = memeUri.toString()
                                                    val isPendingDelete = pendingDeleteMemeKey == memeKey
                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(1f)
                                                            .animateItem(
                                                                fadeInSpec = motionScheme.fastEffectsSpec(),
                                                                fadeOutSpec = motionScheme.fastEffectsSpec(),
                                                                placementSpec = motionScheme.defaultSpatialSpec(),
                                                            ),
                                                        shape = RoundedCornerShape(20.dp),
                                                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                                    ) {
                                                        Box(modifier = Modifier.fillMaxSize()) {
                                                            AsyncImage(
                                                                model = ImageRequest.Builder(context)
                                                                    .data(memeUri)
                                                                    .crossfade(true)
                                                                    .build(),
                                                                contentDescription = "meme",
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .combinedClickable(
                                                                        onClick = {
                                                                            when {
                                                                                isPendingDelete -> {
                                                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                                    onEvent(MessagePageEvent.RemoveMeme(memeUri, {}, {}))
                                                                                    pendingDeleteMemeKey = null
                                                                                }
                                                                                pendingDeleteMemeKey != null -> {
                                                                                    pendingDeleteMemeKey = null
                                                                                }
                                                                                else -> {
                                                                                    hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                                    onEvent(MessagePageEvent.SendMemeMessage(memeUri))
                                                                                }
                                                                            }
                                                                        },
                                                                        onLongClick = {
                                                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                            pendingDeleteMemeKey = memeKey
                                                                        },
                                                                    ),
                                                            )
                                                            androidx.compose.animation.AnimatedVisibility(
                                                                visible = isPendingDelete,
                                                                modifier = Modifier.fillMaxSize(),
                                                                enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                                                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(Color.Black.copy(alpha = 0.42f))
                                                                        .clickable {
                                                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                            onEvent(MessagePageEvent.RemoveMeme(memeUri, {}, {}))
                                                                            pendingDeleteMemeKey = null
                                                                        },
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    Surface(
                                                                        shape = CircleShape,
                                                                        color = MaterialTheme.colorScheme.errorContainer,
                                                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                                        modifier = Modifier.size(40.dp),
                                                                    ) {
                                                                        Box(contentAlignment = Alignment.Center) {
                                                                            Icon(
                                                                                imageVector = Icons.Outlined.Delete,
                                                                                contentDescription = "delete",
                                                                                modifier = Modifier.size(20.dp),
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                                item(key = "add_meme_tile") {
                                                    Surface(
                                                        modifier = Modifier
                                                            .fillMaxWidth()
                                                            .aspectRatio(1f),
                                                        shape = RoundedCornerShape(20.dp),
                                                        color = MaterialTheme.colorScheme.primaryContainer,
                                                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                        onClick = {
                                                            if (pendingDeleteMemeKey != null) {
                                                                pendingDeleteMemeKey = null
                                                            } else {
                                                                addMemeLauncher.launch(
                                                                    PickVisualMediaRequest(
                                                                        ActivityResultContracts.PickVisualMedia.ImageOnly
                                                                    )
                                                                )
                                                            }
                                                        },
                                                    ) {
                                                        Box(contentAlignment = Alignment.Center) {
                                                            Icon(
                                                                imageVector = Icons.Outlined.Add,
                                                                contentDescription = stringResource(R.string.add_meme_by_hand),
                                                                modifier = Modifier.size(28.dp),
                                                            )
                                                        }
                                                    }
                                                }
                                            }
                                        } else {
                                            key(state.memeList.size) {
                                                val carouselState = rememberCarouselState {
                                                    state.memeList.size + 1
                                                }
                                                HorizontalMultiBrowseCarousel(
                                                    state = carouselState,
                                                    preferredItemWidth = 144.dp,
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clickable(
                                                            enabled = pendingDeleteMemeKey != null,
                                                            interactionSource = remember { MutableInteractionSource() },
                                                            indication = null,
                                                        ) {
                                                            pendingDeleteMemeKey = null
                                                        },
                                                    itemSpacing = 8.dp,
                                                    contentPadding = PaddingValues(start = 12.dp, end = 16.dp),
                                                ) { index ->
                                                    if (index == state.memeList.lastIndex + 1) {
                                                        Column(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .maskClip(MaterialTheme.shapes.extraLarge)
                                                                .graphicsLayer {
                                                                    alpha = if (carouselItemDrawInfo.maxSize > 0f) {
                                                                        (carouselItemDrawInfo.size / carouselItemDrawInfo.maxSize).coerceIn(0f, 1f)
                                                                    } else 1f
                                                                },
                                                            horizontalAlignment = Alignment.CenterHorizontally,
                                                            verticalArrangement = Arrangement.Center
                                                        ) {
                                                            SmallFloatingActionButton(
                                                                onClick = {
                                                                    if (pendingDeleteMemeKey != null) {
                                                                        pendingDeleteMemeKey = null
                                                                    } else {
                                                                        addMemeLauncher.launch(
                                                                            PickVisualMediaRequest(
                                                                                ActivityResultContracts.PickVisualMedia.ImageOnly
                                                                            )
                                                                        )
                                                                    }
                                                                },
                                                                shape = CircleShape,
                                                                elevation = FloatingActionButtonDefaults.elevation(
                                                                    defaultElevation = 0.dp,
                                                                    pressedElevation = 0.dp
                                                                )
                                                            ) {
                                                                Icon(
                                                                    imageVector = Icons.Outlined.Add,
                                                                    contentDescription = "add"
                                                                )
                                                            }
                                                        }
                                                    } else {
                                                        val memeUri = state.memeList.getOrNull(index)
                                                        val memeKey = memeUri?.toString()
                                                        val isPendingDelete = memeKey != null && pendingDeleteMemeKey == memeKey
                                                        Box(
                                                            modifier = Modifier
                                                                .fillMaxSize()
                                                                .maskClip(MaterialTheme.shapes.extraLarge)
                                                                .graphicsLayer {
                                                                    alpha = if (carouselItemDrawInfo.maxSize > 0f) {
                                                                        (carouselItemDrawInfo.size / carouselItemDrawInfo.maxSize).coerceIn(0f, 1f)
                                                                    } else 1f
                                                                },
                                                        ) {
                                                            AsyncImage(
                                                                model = ImageRequest.Builder(
                                                                    LocalContext.current
                                                                )
                                                                    .data(memeUri)
                                                                    .crossfade(true)
                                                                    .build(),
                                                                contentDescription = "meme",
                                                                contentScale = ContentScale.Crop,
                                                                modifier = Modifier
                                                                    .fillMaxSize()
                                                                    .combinedClickable(onClick = {
                                                                        when {
                                                                            isPendingDelete -> {
                                                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                                memeUri?.let { uri ->
                                                                                    onEvent(MessagePageEvent.RemoveMeme(uri, {}, {}))
                                                                                }
                                                                                pendingDeleteMemeKey = null
                                                                            }
                                                                            pendingDeleteMemeKey != null -> {
                                                                                pendingDeleteMemeKey = null
                                                                            }
                                                                            memeUri != null -> {
                                                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                                onEvent(MessagePageEvent.SendMemeMessage(memeUri))
                                                                            }
                                                                        }
                                                                    }, onLongClick = {
                                                                        if (memeKey != null) {
                                                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                            pendingDeleteMemeKey = memeKey
                                                                        }
                                                                    }),
                                                            )
                                                            androidx.compose.animation.AnimatedVisibility(
                                                                modifier = Modifier.fillMaxSize(),
                                                                visible = isPendingDelete,
                                                                enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                                                                exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                                                            ) {
                                                                Box(
                                                                    modifier = Modifier
                                                                        .fillMaxSize()
                                                                        .background(Color.Black.copy(alpha = 0.42f))
                                                                        .clickable {
                                                                            if (memeUri != null) {
                                                                                hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                                                onEvent(MessagePageEvent.RemoveMeme(memeUri, {}, {}))
                                                                            }
                                                                            pendingDeleteMemeKey = null
                                                                        },
                                                                    contentAlignment = Alignment.Center,
                                                                ) {
                                                                    Surface(
                                                                        shape = CircleShape,
                                                                        color = MaterialTheme.colorScheme.errorContainer,
                                                                        contentColor = MaterialTheme.colorScheme.onErrorContainer,
                                                                        modifier = Modifier.size(44.dp),
                                                                    ) {
                                                                        Box(contentAlignment = Alignment.Center) {
                                                                            Icon(
                                                                                imageVector = Icons.Outlined.Delete,
                                                                                contentDescription = "delete",
                                                                                modifier = Modifier.size(22.dp),
                                                                            )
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
                        } else {
                            AnimatedContent(
                                targetState = state.memePanelExpanded,
                                modifier = Modifier.fillMaxSize(),
                                transitionSpec = {
                                    (fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                                        scaleIn(
                                            initialScale = 0.96f,
                                            animationSpec = motionScheme.defaultSpatialSpec(),
                                        )) togetherWith
                                        fadeOut(animationSpec = motionScheme.fastEffectsSpec())
                                },
                                label = "emoji_expand_layout",
                            ) { expanded ->
                                if (expanded) {
                                    LazyVerticalGrid(
                                        columns = GridCells.Adaptive(minSize = 48.dp),
                                        modifier = Modifier.fillMaxSize(),
                                        contentPadding = PaddingValues(
                                            start = 12.dp,
                                            end = 14.dp,
                                            top = 2.dp,
                                            bottom = 8.dp,
                                        ),
                                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                                        verticalArrangement = Arrangement.spacedBy(4.dp),
                                    ) {
                                        items(items = DEFAULT_EMOJI_LIST) { emoji ->
                                            Surface(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .aspectRatio(1f),
                                                color = Color.Transparent,
                                                tonalElevation = 0.dp,
                                                shape = RoundedCornerShape(16.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clickable {
                                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onEvent(MessagePageEvent.AppendEditAreaInput(emoji))
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(text = emoji, fontSize = 24.sp)
                                                }
                                            }
                                        }
                                    }
                                } else {
                                    LazyHorizontalGrid(
                                        rows = GridCells.Fixed(if (compactPanel) 1 else 2),
                                        contentPadding = PaddingValues(horizontal = 16.dp),
                                    ) {
                                        items(items = DEFAULT_EMOJI_LIST) { emoji ->
                                            Surface(
                                                modifier = Modifier.width(48.dp),
                                                color = Color.Transparent,
                                                tonalElevation = 0.dp,
                                                shape = RoundedCornerShape(16.dp),
                                            ) {
                                                Box(
                                                    modifier = Modifier
                                                        .fillMaxSize()
                                                        .clickable {
                                                            hapticFeedback.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                                            onEvent(MessagePageEvent.AppendEditAreaInput(emoji))
                                                        },
                                                    contentAlignment = Alignment.Center,
                                                ) {
                                                    Text(text = emoji, fontSize = 22.sp)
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

            ToolbarState.Tools -> {
                BoxWithConstraints(Modifier.fillMaxSize()) {
                    val tileWidth = ((maxWidth - 32.dp) / 4).coerceAtLeast(72.dp)
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                            .padding(bottom = 4.dp)
                    ) {
                        Spacer(modifier = Modifier.width(16.dp))
                        Surface(
                            modifier = Modifier
                                .width(tileWidth)
                                .padding(horizontal = 2.dp)
                                .fillMaxHeight(),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            tonalElevation = 3.dp,
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                chooseImageLauncher.launch(
                                    PickVisualMediaRequest(
                                        ActivityResultContracts.PickVisualMedia.ImageAndVideo
                                    )
                                )
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    modifier = Modifier.padding(bottom = if (compactPanel) 0.dp else 8.dp),
                                    imageVector = Icons.Outlined.Image,
                                    contentDescription = "image",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.gallery),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .width(tileWidth)
                                .padding(horizontal = 2.dp)
                                .fillMaxHeight(),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            tonalElevation = 3.dp,
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                val fileName =
                                    buildFileName(FileUtil.EXTERNAL_FILES_DIR_CAMERA, FileUtil.DEFAULT_IMAGE_EXTENSION)
                                val path =
                                    fileUtil.createPathOnExternalFilesDir(FileUtil.EXTERNAL_FILES_DIR_CAMERA, fileName)
                                fileUtil.getUriForFile(path)?.let {
                                    tempCameraUri = it
                                    cameraLauncher.launch(it)
                                } ?: kotlin.run {
                                    Log.d("parabox", "tempCameraUri is null")
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    modifier = Modifier.padding(bottom = if (compactPanel) 0.dp else 8.dp),
                                    imageVector = Icons.Outlined.PhotoCamera,
                                    contentDescription = "camera",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.take_photos),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .width(tileWidth)
                                .padding(horizontal = 2.dp)
                                .fillMaxHeight(),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            tonalElevation = 3.dp,
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                filePickerLauncher.launch(arrayOf("*/*"))
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    modifier = Modifier.padding(bottom = if (compactPanel) 0.dp else 8.dp),
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = "file",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.file),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }

                        Surface(
                            modifier = Modifier
                                .width(tileWidth)
                                .padding(horizontal = 2.dp)
                                .fillMaxHeight(),
                            color = MaterialTheme.colorScheme.secondaryContainer,
                            tonalElevation = 3.dp,
                            shape = RoundedCornerShape(24.dp),
                            onClick = {
                                if (locationPermissionState.allPermissionsGranted) {
                                    onEvent(MessagePageEvent.UpdateEditAreaMode(EditAreaMode.LOCATION_PICKER))
                                } else {
                                    onEvent(MessagePageEvent.ShowLocationPermissionDeniedDialog(true))
                                }
                            }
                        ) {
                            Column(
                                modifier = Modifier
                                    .fillMaxSize(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.Center
                            ) {
                                Icon(
                                    modifier = Modifier.padding(bottom = if (compactPanel) 0.dp else 8.dp),
                                    imageVector = Icons.Outlined.Place,
                                    contentDescription = "location",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Text(
                                    text = stringResource(R.string.location),
                                    style = MaterialTheme.typography.labelLarge
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(16.dp))

                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun EmojiCategoryButton(
    modifier: Modifier,
    selected: Boolean,
    expanded: Boolean = false,
    icon: ImageVector,
    description: String,
    onClick: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val containerColor by animateColorAsState(
        targetValue = when {
            expanded -> MaterialTheme.colorScheme.primaryContainer
            selected -> MaterialTheme.colorScheme.secondaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerLow
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "emoji_category_container_color",
    )
    val contentColor by animateColorAsState(
        targetValue = when {
            expanded -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.primary
        },
        animationSpec = motionScheme.fastEffectsSpec(),
        label = "emoji_category_content_color",
    )
    Surface(
        modifier = modifier,
        color = containerColor,
        tonalElevation = 3.dp,
        shape = RoundedCornerShape(16.dp),
        onClick = onClick,
    ) {
        Box(contentAlignment = Alignment.Center) {
            AnimatedContent(
                targetState = icon,
                transitionSpec = {
                    (fadeIn(animationSpec = motionScheme.fastEffectsSpec()) +
                        scaleIn(initialScale = 0.8f, animationSpec = motionScheme.fastSpatialSpec())) togetherWith
                        (fadeOut(animationSpec = motionScheme.fastEffectsSpec()) +
                            scaleOut(targetScale = 0.8f, animationSpec = motionScheme.fastSpatialSpec()))
                },
                label = "emoji_category_icon",
            ) { currentIcon ->
                Icon(currentIcon, contentDescription = description, tint = contentColor)
            }
        }
    }
}

private val DEFAULT_EMOJI_LIST = listOf(
    // Smileys & Emotions
    "🤤", "🤓", "😅", "😂", "🤣", "😭", "🥰", "😋", "🤗", "😓",
    "🥺", "🤔", "😉", "😙", "😍", "😝", "🫣", "😱", "😡", "😎",
    "😀", "😃", "😄", "😁", "😆", "😊", "😇", "🙂", "🙃", "😌",
    "🤩", "😘", "😗", "😚", "🥲", "😜", "🤪", "🤨", "🧐", "🥳",
    "😏", "😒", "😞", "😔", "😟", "😕", "🙁", "😣", "😖", "😫",
    "😩", "😤", "😠", "🤬", "🤯", "😳", "🥵", "🥶", "😨", "😰",
    "😥", "🫡", "🤭", "🫢", "🤫", "🤥", "😶", "😐", "😑", "😬",
    "🫠", "🙄", "😯", "😦", "😧", "😮", "😲", "🥱", "😴", "😪",
    "😵", "🤐", "🥴", "🤢", "🤮", "🤧", "😷", "🤒", "🤕", "🤑",
    "🤠", "😈", "👿", "🤡", "👻", "💀", "👽", "🤖", "💩", "😺",
    "😸", "😹", "😻", "😼", "😽", "🙀", "😿", "😾",
    // Gestures & People
    "👍", "👎", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟", "🤘",
    "🤙", "👈", "👉", "👆", "👇", "☝️", "👋", "🤚", "🖐️", "✋",
    "🖖", "👏", "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "💪", "👀",
    // Hearts & Symbols
    "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍", "🤎", "💔",
    "❤️‍🔥", "💕", "💞", "💓", "💗", "💖", "💘", "💝", "✨", "🔥",
    "💥", "💫", "💦", "💨", "🎉", "🎊", "🎈", "🎁", "🏆", "🎯",
    "💯", "💢", "💤", "💬", "🎵", "🎶", "✅", "❌", "❓", "❗",
    // Animals & Nature
    "🐮", "🐴", "🐭", "🐰", "🐸", "🐢", "🐵", "🐷", "🐶", "🐱",
    "🦊", "🐻", "🐼", "🐨", "🐯", "🦁", "🐥", "🐧", "🦉", "🦄",
    "🐝", "🦋", "🐙", "🐳", "🐬", "🌸", "🌺", "🌻", "🌹", "🍀",
    "🌵", "🌴", "🌈", "☀️", "🌙", "⭐", "☁️", "⚡", "❄️", "💧", "☔",
    // Food & Drink
    "🍎", "🍉", "🍓", "🍑", "🍒", "🍋", "🥑", "🍔", "🍟", "🍕",
    "🌭", "🍜", "🍣", "🥟", "🍰", "🧁", "🍩", "🍪", "🍫", "🍿",
    "☕", "🧋", "🍵", "🍺", "🥂", "🍷", "🍹", "🥤",
)
