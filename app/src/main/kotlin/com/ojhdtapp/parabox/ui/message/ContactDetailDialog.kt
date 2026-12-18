package com.ojhdtapp.parabox.ui.message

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ojhdtapp.parabox.ui.MainSharedEvent
import com.ojhdtapp.parabox.ui.MainSharedState
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import com.ojhdtapp.parabox.ui.contact.ContactDetailExpressiveBody
import com.ojhdtapp.parabox.ui.contact.ContactDetailPresentation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

/**
 * In-window Contact Detail modal overlay with native Android Predictive Back support
 * and inline [SnackbarHost] for action error feedback.
 */
@Composable
fun ContactDetailDialog(
    modifier: Modifier = Modifier,
    contactDetailDialogState: MainSharedState.ContactDetailDialogState,
    onEvent: (MainSharedEvent) -> Unit,
) {
    val isVisible = contactDetailDialogState.contactWithExtensionInfo != null
    // Preserve last non-null state during exit animation so the card doesn't vanish abruptly
    var lastState by remember { mutableStateOf(contactDetailDialogState) }
    if (isVisible) {
        lastState = contactDetailDialogState
    }

    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableIntStateOf(BackEventCompat.EDGE_LEFT) }
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    LaunchedEffect(isVisible) {
        if (isVisible) {
            backProgress.snapTo(0f)
        } else {
            snackbarHostState.currentSnackbarData?.dismiss()
        }
    }

    // Register PredictiveBackHandler only while visible so it sits at the top of the
    // OnBackPressedDispatcher LIFO stack above NavDisplay / ChatDetail back handlers.
    if (isVisible) {
        PredictiveBackHandler(enabled = true) { backEvents ->
            try {
                backEvents.collect { event ->
                    swipeEdge = event.swipeEdge
                    backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
                }
                // Keep backProgress at its committed value so AnimatedVisibility's exit
                // fades out seamlessly without snapping back to scale=1 / alpha=1.
                onEvent(MainSharedEvent.DismissContactDetailDialog)
            } catch (e: CancellationException) {
                backProgress.animateTo(
                    targetValue = 0f,
                    animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
                )
            }
        }
    }

    AnimatedVisibility(
        visible = isVisible,
        modifier = modifier.fillMaxSize(),
        enter = EnterTransition.None,
        exit = ExitTransition.None,
    ) {
        val displayState = lastState
        val contactWithExtensionInfo = displayState.contactWithExtensionInfo ?: return@AnimatedVisibility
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
                        onClick = { onEvent(MainSharedEvent.DismissContactDetailDialog) },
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
                    .padding(horizontal = 24.dp, vertical = 16.dp)
                    .widthIn(max = 420.dp)
                    .fillMaxWidth()
                    .heightIn(max = 560.dp)
                    .graphicsLayer {
                        val scale = lerp(1f, PredictiveBackDefaults.DialogMinScale, currentProgress)
                        scaleX = scale
                        scaleY = scale
                        translationX = direction * PredictiveBackDefaults.DialogMaxShift.toPx() * currentProgress
                        alpha = lerp(1f, PredictiveBackDefaults.DialogMinAlpha, currentProgress)
                    }
                    // Consume taps inside the card so they don't dismiss the overlay
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {},
                    ),
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 6.dp,
                shadowElevation = 8.dp,
            ) {
                Box(modifier = Modifier.fillMaxWidth()) {
                    ContactDetailExpressiveBody(
                        contactWithExtensionInfo = contactWithExtensionInfo,
                        relativeChatList = displayState.relativeChatList,
                        relativeChatLoadState = displayState.loadState,
                        presentation = ContactDetailPresentation.DIALOG,
                        scrollState = rememberScrollState(),
                        onStartChat = {
                            val contact = contactWithExtensionInfo.contact
                            onEvent(
                                MainSharedEvent.SubmitStartChat(
                                    contacts = listOf(contact),
                                    groupName = null,
                                    onSuccess = { chat ->
                                        onEvent(MainSharedEvent.DismissContactDetailDialog)
                                        onEvent(MainSharedEvent.TriggerSearchBar(false))
                                        onEvent(MainSharedEvent.LoadMessage(chat))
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
                            onEvent(MainSharedEvent.DismissContactDetailDialog)
                            onEvent(MainSharedEvent.TriggerSearchBar(false))
                            onEvent(MainSharedEvent.LoadMessage(chat))
                        },
                    )

                    FilledTonalIconButton(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                            .size(36.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(
                            containerColor = MaterialTheme.colorScheme.surfaceContainerLow.copy(alpha = 0.82f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                        ),
                        onClick = {
                            onEvent(MainSharedEvent.DismissContactDetailDialog)
                        },
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Close,
                            contentDescription = "close",
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }

            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
            )
        }
    }
}
