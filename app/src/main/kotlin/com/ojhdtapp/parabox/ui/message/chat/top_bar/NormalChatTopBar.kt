package com.ojhdtapp.parabox.ui.message.chat.top_bar

import androidx.compose.ui.res.stringResource

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.ExperimentalAnimationApi
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.graphics.ExperimentalAnimationGraphicsApi
import androidx.compose.animation.graphics.res.animatedVectorResource
import androidx.compose.animation.graphics.res.rememberAnimatedVectorPainter
import androidx.compose.animation.graphics.vector.AnimatedImageVector
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.Forward
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.ui.common.CommonAvatar
import com.ojhdtapp.parabox.ui.common.CommonAvatarModel
import com.ojhdtapp.parabox.ui.theme.LocalAvatarShape
import com.ojhdtapp.parabox.ui.common.LayoutType
import com.ojhdtapp.parabox.ui.message.MessagePageEvent
import com.ojhdtapp.parabox.ui.message.MessagePageState
import dev.chrisbanes.haze.ExperimentalHazeApi
import dev.chrisbanes.haze.HazeInputScale
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.HazeStyle
import dev.chrisbanes.haze.HazeTint
import dev.chrisbanes.haze.hazeEffect

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalAnimationGraphicsApi::class,
    ExperimentalAnimationApi::class,
    ExperimentalHazeApi::class,
)
@Composable
fun NormalChatTopBar(
    modifier: Modifier = Modifier,
    chatDetail: MessagePageState.ChatDetail,
    shouldDisplayAvatar: Boolean,
    layoutType: LayoutType,
    useTransparentBlur: Boolean = false,
    useLightContentOnBlur: Boolean? = null,
    hazeState: HazeState? = null,
    onNavigateBack: () -> Unit,
    onToggleInfoArea: () -> Unit = { },
    onEvent: (MessagePageEvent) -> Unit,
) {
    val searchState = chatDetail.chatSearchState
    val isSearchActive = searchState.isActive
    val keyboardController = LocalSoftwareKeyboardController.current
    val searchFocusRequester = remember { FocusRequester() }

    LaunchedEffect(isSearchActive) {
        if (isSearchActive) {
            runCatching { searchFocusRequester.requestFocus() }
        }
    }

    val navigationIconPainter = rememberAnimatedVectorPainter(
        animatedImageVector = AnimatedImageVector.animatedVectorResource(
            id = R.drawable.avd_pathmorph_drawer_arrow_to_cross
        ), atEnd = chatDetail.selectedMessageList.isNotEmpty()
    )

    val barSurfaceColor = MaterialTheme.colorScheme.surfaceContainer
    val applyBlur = useTransparentBlur && !isSearchActive && hazeState != null
    val adaptiveContentColor = when {
        applyBlur && useLightContentOnBlur == true -> Color.White
        applyBlur && useLightContentOnBlur == false -> Color(0xFF1C1B1F)
        else -> MaterialTheme.colorScheme.onSurface
    }
    val topBarModifier = if (applyBlur && hazeState != null) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val blurStyle = remember(barSurfaceColor) {
                HazeStyle(
                    backgroundColor = barSurfaceColor,
                    blurRadius = 20.dp,
                    noiseFactor = 0f,
                    tint = HazeTint(barSurfaceColor.copy(alpha = 0.32f)),
                )
            }
            modifier.hazeEffect(state = hazeState, style = blurStyle) {
                this.inputScale = HazeInputScale.Fixed(0.5f)
            }
        } else {
            modifier.background(barSurfaceColor.copy(alpha = 0.62f))
        }
    } else {
        modifier
    }

    TopAppBar(
        modifier = topBarModifier,
        title = {
            AnimatedContent(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp),
                targetState = isSearchActive,
                contentAlignment = Alignment.CenterStart,
                transitionSpec = {
                    val slideSpec = tween<androidx.compose.ui.unit.IntOffset>(280, easing = FastOutSlowInEasing)
                    val fadeSpec = tween<Float>(220, easing = FastOutSlowInEasing)
                    if (targetState) {
                        // Enter search: old elements slide left & fade out; new elements slide left (from right) & fade in.
                        (slideInHorizontally(slideSpec) { it / 4 } + fadeIn(fadeSpec))
                            .togetherWith(slideOutHorizontally(slideSpec) { -it / 4 } + fadeOut(fadeSpec))
                    } else {
                        // Exit search: opposite direction (slide right).
                        (slideInHorizontally(slideSpec) { -it / 4 } + fadeIn(fadeSpec))
                            .togetherWith(slideOutHorizontally(slideSpec) { it / 4 } + fadeOut(fadeSpec))
                    }.using(SizeTransform(clip = true))
                },
                label = "chat_topbar_search_morph",
            ) { searching ->
                if (searching) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.weight(1f),
                            contentAlignment = Alignment.CenterStart,
                        ) {
                            BasicTextField(
                                value = searchState.query,
                                onValueChange = { onEvent(MessagePageEvent.UpdateChatSearchQuery(it)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(searchFocusRequester),
                                singleLine = true,
                                textStyle = MaterialTheme.typography.bodyLarge.copy(
                                    color = MaterialTheme.colorScheme.onSurface,
                                ),
                                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                                keyboardActions = KeyboardActions(
                                    onSearch = {
                                        onEvent(MessagePageEvent.SubmitChatSearch)
                                        keyboardController?.hide()
                                    },
                                ),
                                decorationBox = { innerTextField ->
                                    if (searchState.query.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.msg_search_in_current_chat),
                                            style = MaterialTheme.typography.bodyLarge,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    innerTextField()
                                },
                            )
                        }
                        AnimatedVisibility(
                            visible = searchState.query.isNotEmpty(),
                            enter = fadeIn(tween(150)),
                            exit = fadeOut(tween(150)),
                        ) {
                            IconButton(onClick = { onEvent(MessagePageEvent.UpdateChatSearchQuery("")) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Close,
                                    contentDescription = "clear_search",
                                )
                            }
                        }
                    }
                } else {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .padding(end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        AnimatedContent(
                            modifier = Modifier
                                .weight(1f)
                                .padding(start = 8.dp),
                            targetState = chatDetail.selectedMessageList.size,
                            transitionSpec = {
                                if (targetState > initialState) {
                                    (slideInVertically { height -> height } + fadeIn())
                                        .togetherWith(slideOutVertically { height -> -height } + fadeOut())
                                } else {
                                    (slideInVertically { height -> -height } + fadeIn())
                                        .togetherWith(slideOutVertically { height -> height } + fadeOut())
                                }.using(SizeTransform(clip = false))
                            },
                            label = "chat_topbar_title_selection",
                        ) { num ->
                            if (num > 0) {
                                Text(text = num.toString(), maxLines = 1, overflow = TextOverflow.Ellipsis)
                            } else {
                                Text(
                                    text = chatDetail.chat?.name ?: "",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                        if (chatDetail.selectedMessageList.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    onEvent(
                                        MessagePageEvent.BatchFavoriteMessages(
                                            messages = chatDetail.selectedMessageList,
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.BookmarkAdd,
                                    contentDescription = stringResource(R.string.favorite_action_batch_save),
                                )
                            }
                            IconButton(
                                onClick = {
                                    onEvent(
                                        MessagePageEvent.StartForwardMessages(
                                            messages = chatDetail.selectedMessageList,
                                            askModeIfMultiple = true,
                                        )
                                    )
                                }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Outlined.Forward,
                                    contentDescription = "forward",
                                )
                            }
                        } else {
                            IconButton(onClick = { onEvent(MessagePageEvent.ToggleChatSearch(true)) }) {
                                Icon(
                                    imageVector = Icons.Outlined.Search,
                                    contentDescription = "search",
                                )
                            }
                            IconButton(onClick = { onToggleInfoArea() }) {
                                if (shouldDisplayAvatar) {
                                    CommonAvatar(
                                        modifier = Modifier
                                            .size(24.dp)
                                            .clip(LocalAvatarShape.current),
                                        model = CommonAvatarModel(
                                            model = chatDetail.chat?.avatar?.getModel(),
                                            name = chatDetail.chat?.name ?: "",
                                        ),
                                    )
                                } else {
                                    Icon(imageVector = Icons.Outlined.MoreVert, contentDescription = "more")
                                }
                            }
                        }
                    }
                }
            }
        },
        navigationIcon = {
            if (isSearchActive) {
                IconButton(
                    onClick = {
                        keyboardController?.hide()
                        onEvent(MessagePageEvent.ToggleChatSearch(false))
                    },
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Outlined.ArrowBack,
                        contentDescription = "close_search",
                    )
                }
            } else if (layoutType == LayoutType.NORMAL) {
                IconButton(onClick = onNavigateBack) {
                    Icon(
                        modifier = Modifier.size(24.dp),
                        painter = navigationIconPainter,
                        contentDescription = "navigation_icon",
                    )
                }
            }
        },
        colors = TopAppBarDefaults.topAppBarColors(
            containerColor = if (applyBlur) Color.Transparent else barSurfaceColor,
            navigationIconContentColor = adaptiveContentColor,
            titleContentColor = adaptiveContentColor,
            actionIconContentColor = adaptiveContentColor,
        ),
    )
}
