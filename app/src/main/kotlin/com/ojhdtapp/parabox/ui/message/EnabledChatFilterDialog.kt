package com.ojhdtapp.parabox.ui.message

import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Done
import androidx.compose.material.icons.outlined.FilterList
import androidx.compose.material.icons.outlined.NewLabel
import androidx.compose.material3.AlertDialogDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.FilledTonalToggleButton
import androidx.compose.material3.FilledTonalToggleButtonDefaults
import androidx.compose.material3.ToggleButtonShapes
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.ExperimentalComposeUiApi
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import androidx.compose.ui.zIndex
import com.ojhdtapp.parabox.R
import com.ojhdtapp.parabox.domain.model.filter.ChatFilter
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.common.clearFocusOnKeyboardDismiss
import kotlinx.coroutines.CancellationException

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalLayoutApi::class,
)
@Composable
fun EnabledChatFilterDialog(
    modifier: Modifier = Modifier,
    openDialog: Boolean,
    enabledList: List<ChatFilter>,
    availableConnectionFilters: List<ChatFilter.Connection> = emptyList(),
    onConfirm: (List<ChatFilter>) -> Unit,
    onDismiss: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    var openCustomTagFilterDialog by remember { mutableStateOf(false) }
    val selectedList = remember { mutableStateListOf<ChatFilter>() }
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    LaunchedEffect(openDialog, enabledList) {
        if (openDialog) {
            backProgress.snapTo(0f)
            selectedList.clear()
            selectedList.addAll(enabledList)
        } else {
            openCustomTagFilterDialog = false
        }
    }

    // Register PredictiveBackHandler inside the Activity window only while visible
    // so it sits at the top of the OnBackPressedDispatcher LIFO stack.
    if (openDialog && !openCustomTagFilterDialog) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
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
        modifier = Modifier
            .fillMaxSize()
            .zIndex(25f),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val currentProgress = backProgress.value
        val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val scrimAlpha = lerp(0.42f, 0.12f, currentProgress)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                    )
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Surface(
                modifier = modifier
                    .animateEnterExit(
                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + scaleIn(
                            initialScale = 0.94f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = motionScheme.fastEffectsSpec(),
                        ),
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .widthIn(min = 280.dp, max = 560.dp)
                    .fillMaxWidth()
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
                color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.FilterList,
                        contentDescription = "enable filter",
                        tint = AlertDialogDefaults.iconContentColor,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp),
                    )
                    Text(
                        text = stringResource(R.string.msg_edit_groups),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 16.dp),
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(weight = 1f, fill = false)
                            .heightIn(max = 420.dp)
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            ChatFilter.allFilterList.forEach { filter ->
                                val isSelected = filter in selectedList
                                ExpressiveFilterTogglePill(
                                    label = stringResource(id = filter.labelResId),
                                    selected = isSelected,
                                    onToggle = {
                                        if (selectedList.contains(filter)) {
                                            selectedList.remove(filter)
                                        } else {
                                            selectedList.add(filter)
                                        }
                                    },
                                )
                            }
                            selectedList.filterIsInstance<ChatFilter.Tag>().forEach { tagFilter ->
                                ExpressiveFilterTogglePill(
                                    label = tagFilter.label,
                                    selected = true,
                                    onToggle = {
                                        selectedList.remove(tagFilter)
                                    },
                                )
                            }
                            FilledTonalIconButton(
                                onClick = { openCustomTagFilterDialog = true },
                                shapes = IconButtonDefaults.shapes(
                                    shape = RoundedCornerShape(14.dp),
                                    pressedShape = CircleShape,
                                ),
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
                                    contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                ),
                                modifier = Modifier.size(38.dp),
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Add,
                                    contentDescription = "new tag filter",
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (availableConnectionFilters.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text(
                                    text = stringResource(id = R.string.chat_filter_by_connection),
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                                FlowRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    availableConnectionFilters.forEach { connFilter ->
                                        val isSelected = connFilter in selectedList
                                        ExpressiveFilterTogglePill(
                                            label = connFilter.label,
                                            selected = isSelected,
                                            onToggle = {
                                                if (isSelected) {
                                                    selectedList.remove(connFilter)
                                                } else {
                                                    selectedList.add(connFilter)
                                                }
                                            },
                                        )
                                    }
                                }
                            }
                        }
                        Text(
                            text = stringResource(R.string.msg_enabled_filters_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(text = stringResource(id = R.string.cancel))
                        }
                        Button(
                            onClick = { onConfirm(selectedList.toList()) },
                            shape = CircleShape,
                        ) {
                            Text(text = stringResource(id = R.string.confirm))
                        }
                    }
                }
            }
        }
    }

    NewChatFilterDialog(
        openDialog = openDialog && openCustomTagFilterDialog,
        onConfirm = {
            selectedList.add(ChatFilter.Tag(it.trim()))
            openCustomTagFilterDialog = false
        },
        onDismiss = { openCustomTagFilterDialog = false },
    )
}

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
private fun ExpressiveFilterTogglePill(
    label: String,
    selected: Boolean,
    onToggle: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    FilledTonalToggleButton(
        checked = selected,
        onCheckedChange = { onToggle() },
        shapes = ToggleButtonShapes(
            shape = RoundedCornerShape(14.dp),
            pressedShape = RoundedCornerShape(10.dp),
            checkedShape = CircleShape,
        ),
        colors = FilledTonalToggleButtonDefaults.colors(
            containerColor = MaterialTheme.colorScheme.surfaceContainerHighest,
            contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
            checkedContainerColor = MaterialTheme.colorScheme.secondaryContainer,
            checkedContentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        ),
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
        modifier = Modifier.height(38.dp),
    ) {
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
        )
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalComposeUiApi::class,
)
@Composable
fun NewChatFilterDialog(
    modifier: Modifier = Modifier,
    openDialog: Boolean,
    onConfirm: (text: String) -> Unit,
    onDismiss: () -> Unit,
) {
    val motionScheme = MaterialTheme.motionScheme
    val keyboardController = LocalSoftwareKeyboardController.current
    val focusManager = LocalFocusManager.current
    var text by remember { mutableStateOf("") }
    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }

    LaunchedEffect(openDialog) {
        if (openDialog) {
            text = ""
            backProgress.snapTo(0f)
        }
    }

    if (openDialog) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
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
        modifier = Modifier
            .fillMaxSize()
            .zIndex(26f),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val currentProgress = backProgress.value
        val direction = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f
        val scrimAlpha = lerp(0.42f, 0.12f, currentProgress)

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .animateEnterExit(
                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()),
                    )
                    .background(Color.Black.copy(alpha = scrimAlpha))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onDismiss,
                    ),
            )
            Surface(
                modifier = modifier
                    .animateEnterExit(
                        enter = fadeIn(animationSpec = motionScheme.fastEffectsSpec()) + scaleIn(
                            initialScale = 0.94f,
                            animationSpec = motionScheme.fastSpatialSpec(),
                        ),
                        exit = fadeOut(animationSpec = motionScheme.fastEffectsSpec()) + scaleOut(
                            targetScale = 0.94f,
                            animationSpec = motionScheme.fastEffectsSpec(),
                        ),
                    )
                    .statusBarsPadding()
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(horizontal = 24.dp, vertical = 20.dp)
                    .widthIn(min = 280.dp, max = 520.dp)
                    .fillMaxWidth()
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
                color = AlertDialogDefaults.containerColor,
                tonalElevation = AlertDialogDefaults.TonalElevation,
                shadowElevation = 6.dp,
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                ) {
                    Icon(
                        imageVector = Icons.Outlined.NewLabel,
                        contentDescription = "new label",
                        tint = AlertDialogDefaults.iconContentColor,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 12.dp),
                    )
                    Text(
                        text = stringResource(R.string.msg_add_tag_filter),
                        style = MaterialTheme.typography.headlineSmall,
                        color = AlertDialogDefaults.titleContentColor,
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .padding(bottom = 16.dp),
                    )
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        OutlinedTextField(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clearFocusOnKeyboardDismiss(),
                            value = text,
                            onValueChange = { text = it },
                            label = { Text(stringResource(R.string.msg_custom_tag_label)) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(
                                onDone = {
                                    focusManager.clearFocus()
                                    keyboardController?.hide()
                                    if (text.isBlank()) {
                                        onDismiss()
                                    } else {
                                        onConfirm(text)
                                    }
                                }
                            ),
                        )
                        Text(
                            text = stringResource(R.string.msg_add_tag_filter_desc),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        TextButton(onClick = onDismiss) {
                            Text(text = stringResource(id = R.string.cancel))
                        }
                        Button(
                            onClick = {
                                if (text.isBlank()) {
                                    onDismiss()
                                } else {
                                    onConfirm(text)
                                }
                            },
                            shape = CircleShape,
                        ) {
                            Text(text = stringResource(id = R.string.confirm))
                        }
                    }
                }
            }
        }
    }
}
