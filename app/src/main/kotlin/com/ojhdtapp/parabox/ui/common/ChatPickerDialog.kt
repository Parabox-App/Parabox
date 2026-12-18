package com.ojhdtapp.parabox.ui.common

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.core.util.LoadState
import com.ojhdtapp.parabox.domain.model.Chat
import kotlinx.coroutines.CancellationException

@OptIn(ExperimentalMaterial3Api::class, ExperimentalComposeUiApi::class)
@Composable
fun ChatPickerDialog(
    modifier: Modifier = Modifier,
    openDialog: Boolean,
    data: List<Chat>,
    query: String,
    onQueryChange: (query: String) -> Unit,
    loadState: LoadState,
    onConfirm: (chat: Chat) -> Unit,
    onDismiss: () -> Unit,
) {
    val focusRequester = remember { FocusRequester() }
    val keyboardController = LocalSoftwareKeyboardController.current
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    // Snapshot dialog content while open so resetting ViewModel state on dismiss
    // never flashes a loading spinner or empty list during the exit animation.
    var displayData by remember { mutableStateOf(data) }
    var displayLoadState by remember { mutableStateOf(loadState) }
    var displayQuery by remember { mutableStateOf(query) }
    if (openDialog) {
        displayData = data
        displayLoadState = loadState
        displayQuery = query
    }

    // Reset backProgress only when opening; keep committed progress during exit animation to avoid flicker.
    LaunchedEffect(openDialog) {
        if (openDialog) {
            backProgress.snapTo(0f)
        }
    }

    // Register PredictiveBackHandler only while visible so it sits at the top of the LIFO stack.
    if (openDialog) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                keyboardController?.hide()
                onDismiss()
            } catch (e: CancellationException) {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = openDialog,
        modifier = modifier
            .fillMaxSize()
            .zIndex(30f),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val currentProgress = backProgress.value
        val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val scrimAlpha = lerp(0.48f, 0.14f, currentProgress)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(tween(180)),
                        exit = fadeOut(tween(150)),
                    )
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {
                            keyboardController?.hide()
                            onDismiss()
                        },
                    ),
            )
            Surface(
                modifier = Modifier
                    .animateEnterExit(
                        enter = fadeIn(tween(180)) + scaleIn(
                            initialScale = 0.94f,
                            animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                        ),
                        exit = fadeOut(tween(150)) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = tween(150),
                        ),
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .widthIn(max = 460.dp)
                    .fillMaxWidth()
                    .heightIn(max = 600.dp)
                    .graphicsLayer {
                        val scale = lerp(1f, PredictiveBackDefaults.DialogMinScale, currentProgress)
                        scaleX = scale
                        scaleY = scale
                        translationX = direction * PredictiveBackDefaults.DialogMaxShift.toPx() * currentProgress
                        alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentProgress)
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                tonalElevation = AlertDialogDefaults.TonalElevation,
                shadowElevation = 8.dp,
            ) {
                Column(
                    modifier = Modifier
                        .padding(24.dp)
                        .fillMaxWidth()
                ) {
                    Text(
                        text = stringResource(R.string.contact_list),
                        style = MaterialTheme.typography.headlineSmall,
                        modifier = Modifier.padding(bottom = 16.dp)
                    )
                    Surface(
                        shape = SearchBarDefaults.inputFieldShape,
                        tonalElevation = SearchBarDefaults.TonalElevation,
                        shadowElevation = SearchBarDefaults.ShadowElevation,
                        color = MaterialTheme.colorScheme.secondaryContainer
                    ) {
                        Row(
                            modifier = Modifier.height(SearchBarDefaults.InputFieldHeight),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                imageVector = Icons.Outlined.Search,
                                contentDescription = "search"
                            )
                            BasicTextField(
                                modifier = Modifier
                                    .weight(1f)
                                    .focusRequester(focusRequester)
                                    .clearFocusOnKeyboardDismiss(),
                                value = displayQuery,
                                onValueChange = onQueryChange,
                                enabled = true,
                                textStyle = MaterialTheme.typography.bodyLarge.merge(TextStyle(color = MaterialTheme.colorScheme.onSurface)),
                                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                keyboardActions = KeyboardActions(
                                    onDone = { keyboardController?.hide() }),
                                singleLine = true,
                                decorationBox = { innerTextField ->
                                    if (displayQuery.isEmpty()) {
                                        Text(
                                            text = stringResource(R.string.contact_search_bar_placeholder),
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    innerTextField()
                                },
                                cursorBrush = SolidColor(value = MaterialTheme.colorScheme.primary)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(16.dp))
                    LazyColumn(
                        modifier = Modifier
                            .heightIn(0.dp, 400.dp)
                            .clip(MaterialTheme.shapes.extraLarge),
                        verticalArrangement = Arrangement.spacedBy(3.dp)
                    ) {
                        when (displayLoadState) {
                            LoadState.LOADING -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(176.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        CircularProgressIndicator()
                                    }
                                }
                            }

                            LoadState.ERROR -> {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(176.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(text = stringResource(R.string.msg_error_occurred))
                                    }
                                }
                            }

                            LoadState.SUCCESS -> {
                                item {
                                    if (displayData.isEmpty()) {
                                        Box(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .height(176.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(text = stringResource(R.string.no_contact))
                                        }
                                    }
                                }
                                itemsIndexed(items = displayData, key = { _, chat -> chat.chatId }) { _, chat ->
                                    PickerItem(avatarModel = chat.avatar.getModel(), title = chat.name, onClick = {
                                        keyboardController?.hide()
                                        onConfirm(chat)
                                    })
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
