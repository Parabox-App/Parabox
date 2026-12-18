package com.ojhdtapp.parabox.ui.message.chat.image_editor

import androidx.compose.ui.res.stringResource
import com.ojhdtapp.parabox.R

import android.graphics.Bitmap
import android.graphics.BitmapShader
import android.graphics.Paint
import android.graphics.Shader
import android.net.Uri
import android.widget.Toast
import androidx.activity.BackEventCompat
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Redo
import androidx.compose.material.icons.automirrored.rounded.RotateLeft
import androidx.compose.material.icons.automirrored.rounded.RotateRight
import androidx.compose.material.icons.automirrored.rounded.Undo
import androidx.compose.material.icons.rounded.BlurOn
import androidx.compose.material.icons.rounded.Brush
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Crop
import androidx.compose.material.icons.rounded.CropRotate
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.rememberSliderState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.ojhdtapp.parabox.ui.common.LocalSystemUiController
import com.ojhdtapp.parabox.ui.common.PredictiveBackDefaults
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.min
import kotlin.math.roundToInt

private val EditorCanvasBg = Color(0xFF0E0F12)
private val EditorSurfaceTonal = Color(0xFF1D1F25)
private val EditorSurfaceElevated = Color(0xFF282B33)

private val ExpressiveDrawPalette = listOf(
    Color(0xFFFFFFFF),
    Color(0xFFFF4D4F),
    Color(0xFFFFB300),
    Color(0xFF34C759),
    Color(0xFF389BFF),
    Color(0xFFAF52DE),
    Color(0xFF141518),
)

private enum class CropDragHandle {
    TOP_LEFT,
    TOP_RIGHT,
    BOTTOM_LEFT,
    BOTTOM_RIGHT,
    LEFT,
    RIGHT,
    TOP,
    BOTTOM,
    MOVE,
}

@Composable
fun ImageEditorOverlay(
    visible: Boolean,
    targetUri: Uri?,
    availableTools: List<EditorTool> = EditorTool.entries,
    allowApplyWithoutChanges: Boolean = false,
    fixedCropAspectRatio: Float? = null,
    onDismiss: () -> Unit,
    onApply: (oldUri: Uri, newUri: Uri) -> Unit,
) {
    val systemUiController = LocalSystemUiController.current

    AnimatedVisibility(
        visible = visible && targetUri != null,
        enter = fadeIn(tween(180)) + scaleIn(
            initialScale = 0.96f,
            animationSpec = spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessMediumLow),
        ),
        exit = fadeOut(tween(160)) + scaleOut(
            targetScale = 0.96f,
            animationSpec = tween(160),
        ),
    ) {
        val uri = targetUri ?: return@AnimatedVisibility
        DisposableEffect(Unit) {
            systemUiController.setStatusBarColor(false)
            onDispose {
                systemUiController.reset()
            }
        }
        ImageEditorContent(
            targetUri = uri,
            availableTools = availableTools.ifEmpty { EditorTool.entries },
            allowApplyWithoutChanges = allowApplyWithoutChanges,
            fixedCropAspectRatio = fixedCropAspectRatio?.takeIf { it > 0f },
            onDismiss = onDismiss,
            onApply = { newUri -> onApply(uri, newUri) },
        )
    }
}

@Composable
private fun ImageEditorContent(
    targetUri: Uri,
    availableTools: List<EditorTool>,
    allowApplyWithoutChanges: Boolean,
    fixedCropAspectRatio: Float?,
    onDismiss: () -> Unit,
    onApply: (Uri) -> Unit,
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    val coroutineScope = rememberCoroutineScope()

    var sourceBitmap by remember(targetUri) { mutableStateOf<Bitmap?>(null) }
    var isLoading by remember(targetUri) { mutableStateOf(true) }
    var isExporting by remember(targetUri) { mutableStateOf(false) }
    val mosaicCache = remember(targetUri) { mutableStateMapOf<MosaicGrain, Bitmap>() }

    var history by remember(targetUri) { mutableStateOf(ImageEditorHistory()) }
    var activeTool by remember(targetUri, availableTools) { mutableStateOf(availableTools.first()) }
    var selectedAspect by remember(targetUri) { mutableStateOf(CropAspectRatio.FREE) }
    var selectedColor by remember(targetUri) { mutableStateOf(ExpressiveDrawPalette[1]) }
    var selectedDrawThickness by remember(targetUri) { mutableStateOf(BrushThickness.MEDIUM) }
    var selectedMosaicThickness by remember(targetUri) { mutableStateOf(BrushThickness.MEDIUM) }
    var selectedMosaicGrain by remember(targetUri) { mutableStateOf(MosaicGrain.MEDIUM) }

    var activeStroke by remember(targetUri) { mutableStateOf<EditorStroke?>(null) }
    var draftCropRect by remember(targetUri) { mutableStateOf<NormalizedRect?>(null) }
    var isDraggingCrop by remember(targetUri) { mutableStateOf(false) }

    val backProgress = remember { Animatable(0f) }
    var swipeEdge by remember { mutableStateOf(BackEventCompat.EDGE_LEFT) }

    PredictiveBackHandler(enabled = !isExporting) { backEvents ->
        try {
            backEvents.collect { event ->
                swipeEdge = event.swipeEdge
                backProgress.snapTo(PredictiveBackDefaults.Easing.transform(event.progress))
            }
            onDismiss()
            backProgress.snapTo(0f)
        } catch (_: CancellationException) {
            backProgress.animateTo(
                targetValue = 0f,
                animationSpec = spring(stiffness = Spring.StiffnessMediumLow),
            )
        }
    }

    val isCropSizeLocked = fixedCropAspectRatio != null
    fun lockedCropRectFor(bmp: Bitmap?, quarterTurns: Int): NormalizedRect {
        val targetAspect = fixedCropAspectRatio ?: return NormalizedRect.FULL
        if (bmp == null) return NormalizedRect.FULL
        val turns = ((quarterTurns % 4) + 4) % 4
        val rw = if (turns % 2 == 0) bmp.width.toFloat() else bmp.height.toFloat()
        val rh = if (turns % 2 == 0) bmp.height.toFloat() else bmp.width.toFloat()
        return ImageEditorMath.fitAspectRatioRect(rw / rh.coerceAtLeast(1f), targetAspect)
    }

    LaunchedEffect(targetUri, fixedCropAspectRatio) {
        isLoading = true
        val decoded = ImageEditorEngine.decodeBitmapForEditing(context, targetUri)
        sourceBitmap = decoded
        isLoading = false
        if (decoded != null) {
            if (isCropSizeLocked) {
                history = ImageEditorHistory(
                    current = ImageEditorSnapshot(cropRect = lockedCropRectFor(decoded, 0)),
                )
            }
            if (EditorTool.MOSAIC in availableTools) {
                val defaultMosaic = withContext(Dispatchers.Default) {
                    ImageEditorEngine.buildMosaicBitmap(decoded, MosaicGrain.MEDIUM)
                }
                mosaicCache[MosaicGrain.MEDIUM] = defaultMosaic
            }
        } else {
            Toast.makeText(context, context.getString(R.string.msg_editor_load_image_failed), Toast.LENGTH_SHORT).show()
            onDismiss()
        }
    }

    LaunchedEffect(sourceBitmap, selectedMosaicGrain, activeTool) {
        val bmp = sourceBitmap ?: return@LaunchedEffect
        if (activeTool == EditorTool.MOSAIC && !mosaicCache.containsKey(selectedMosaicGrain)) {
            val generated = withContext(Dispatchers.Default) {
                ImageEditorEngine.buildMosaicBitmap(bmp, selectedMosaicGrain)
            }
            mosaicCache[selectedMosaicGrain] = generated
        }
    }

    DisposableEffect(targetUri) {
        onDispose {
            mosaicCache.values.forEach { if (!it.isRecycled) it.recycle() }
            mosaicCache.clear()
            sourceBitmap?.let { if (!it.isRecycled) it.recycle() }
            sourceBitmap = null
        }
    }

    val snapshot = history.current
    val currentCropRect = draftCropRect ?: snapshot.cropRect
    val currentProgress = backProgress.value
    val backDirection = if (swipeEdge == BackEventCompat.EDGE_LEFT) 1f else -1f

    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                if (currentProgress > 0f) {
                    val scale = lerp(1f, PredictiveBackDefaults.MediaMinScale, currentProgress)
                    scaleX = scale
                    scaleY = scale
                    translationX = backDirection * 24.dp.toPx() * currentProgress
                    val cornerPx = lerp(0f, PredictiveBackDefaults.MediaMaxCornerRadius.toPx(), currentProgress)
                    shape = RoundedCornerShape(cornerPx)
                    clip = true
                    alpha = lerp(1f, 0.55f, currentProgress)
                }
            }
            .background(EditorCanvasBg),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .navigationBarsPadding(),
        ) {
            // Top Expressive Floating Bar
            EditorTopBar(
                canUndo = history.canUndo && !isExporting,
                canRedo = history.canRedo && !isExporting,
                hasChanges = snapshot.hasChanges && !isExporting,
                isExporting = isExporting,
                onClose = { if (!isExporting) onDismiss() },
                onUndo = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    draftCropRect = null
                    history = history.undo()
                },
                onRedo = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    draftCropRect = null
                    history = history.redo()
                },
                onReset = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    draftCropRect = null
                    selectedAspect = CropAspectRatio.FREE
                    history = if (isCropSizeLocked) {
                        history.commit(ImageEditorSnapshot(cropRect = lockedCropRectFor(sourceBitmap, 0)))
                    } else {
                        history.reset()
                    }
                },
                onDone = {
                    val bmp = sourceBitmap ?: return@EditorTopBar
                    if (isExporting) return@EditorTopBar
                    if (!snapshot.hasChanges) {
                        if (allowApplyWithoutChanges) {
                            onApply(targetUri)
                        } else {
                            onDismiss()
                        }
                        return@EditorTopBar
                    }
                    isExporting = true
                    coroutineScope.launch {
                        val exportedUri = ImageEditorEngine.exportEditedImage(
                            context = context,
                            source = bmp,
                            snapshot = snapshot,
                            mosaicCache = mosaicCache.toMap(),
                        )
                        isExporting = false
                        if (exportedUri != null) {
                            onApply(exportedUri)
                        } else {
                            Toast.makeText(context, context.getString(R.string.msg_editor_save_image_failed), Toast.LENGTH_SHORT).show()
                        }
                    }
                },
            )

            // Main Interactive Viewport
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                val bmp = sourceBitmap
                if (isLoading || bmp == null) {
                    CircularProgressIndicator(
                        color = MaterialTheme.colorScheme.primary,
                        strokeWidth = 3.dp,
                    )
                } else {
                    EditorInteractiveViewport(
                        sourceBitmap = bmp,
                        snapshot = snapshot,
                        cropRect = currentCropRect,
                        activeTool = activeTool,
                        selectedAspectRatio = selectedAspect,
                        fixedCropAspectRatio = fixedCropAspectRatio,
                        selectedColor = selectedColor,
                        selectedDrawThickness = selectedDrawThickness,
                        selectedMosaicThickness = selectedMosaicThickness,
                        selectedMosaicGrain = selectedMosaicGrain,
                        mosaicCache = mosaicCache,
                        activeStroke = activeStroke,
                        isDraggingCrop = isDraggingCrop,
                        onActiveStrokeChange = { activeStroke = it },
                        onStrokeCommit = { stroke ->
                            activeStroke = null
                            if (stroke.points.isNotEmpty()) {
                                history = history.commit(
                                    snapshot.copy(strokes = snapshot.strokes + stroke),
                                )
                            }
                        },
                        onCropDragStart = { isDraggingCrop = true },
                        onCropDraftChange = { draftCropRect = it },
                        onCropCommit = { finalRect ->
                            isDraggingCrop = false
                            draftCropRect = null
                            history = history.commit(snapshot.copy(cropRect = finalRect.clamped()))
                        },
                    )
                }
            }

            // Contextual Tool Sub-Panel (M3 Expressive spring transitions)
            AnimatedContent(
                targetState = activeTool,
                transitionSpec = {
                    (fadeIn(tween(180)) + scaleIn(
                        initialScale = 0.94f,
                        animationSpec = spring(dampingRatio = 0.78f, stiffness = 400f),
                    )) togetherWith (fadeOut(tween(120)) + scaleOut(targetScale = 0.96f, animationSpec = tween(120)))
                },
                label = "editor_sub_panel",
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
            ) { tool ->
                when (tool) {
                    EditorTool.CROP -> {
                        if (!isCropSizeLocked) {
                            CropSubPanel(
                                selectedAspect = selectedAspect,
                                onSelectAspect = { aspect ->
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    selectedAspect = aspect
                                    val bmp = sourceBitmap ?: return@CropSubPanel
                                    val rotatedW = if (snapshot.normalizedTurns % 2 == 0) bmp.width else bmp.height
                                    val rotatedH = if (snapshot.normalizedTurns % 2 == 0) bmp.height else bmp.width
                                    val imageAspect = rotatedW.toFloat() / rotatedH.toFloat().coerceAtLeast(1f)
                                    val nextCrop = aspect.ratio?.let { targetRatio ->
                                        ImageEditorMath.fitAspectRatioRect(imageAspect, targetRatio)
                                    } ?: NormalizedRect.FULL
                                    draftCropRect = null
                                    history = history.commit(snapshot.copy(cropRect = nextCrop))
                                },
                            )
                        }
                    }

                    EditorTool.ROTATE -> {
                        RotateSubPanel(
                            angleDegrees = snapshot.normalizedTurns * 90,
                            onRotateLeft = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextTurns = (snapshot.normalizedTurns + 3) % 4
                                val nextCrop = if (isCropSizeLocked) {
                                    lockedCropRectFor(sourceBitmap, nextTurns)
                                } else {
                                    ImageEditorMath.rotateCropRect(snapshot.cropRect, 3)
                                }
                                history = history.commit(
                                    snapshot.copy(rotationQuarterTurns = nextTurns, cropRect = nextCrop),
                                )
                            },
                            onRotateRight = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                val nextTurns = (snapshot.normalizedTurns + 1) % 4
                                val nextCrop = if (isCropSizeLocked) {
                                    lockedCropRectFor(sourceBitmap, nextTurns)
                                } else {
                                    ImageEditorMath.rotateCropRect(snapshot.cropRect, 1)
                                }
                                history = history.commit(
                                    snapshot.copy(rotationQuarterTurns = nextTurns, cropRect = nextCrop),
                                )
                            },
                        )
                    }

                    EditorTool.MOSAIC -> {
                        MosaicSubPanel(
                            selectedThickness = selectedMosaicThickness,
                            selectedGrain = selectedMosaicGrain,
                            onSelectThickness = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedMosaicThickness = it
                            },
                            onSelectGrain = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedMosaicGrain = it
                            },
                        )
                    }

                    EditorTool.DRAW -> {
                        DrawSubPanel(
                            selectedColor = selectedColor,
                            selectedThickness = selectedDrawThickness,
                            onSelectColor = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedColor = it
                            },
                            onSelectThickness = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedDrawThickness = it
                            },
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Bottom M3 Expressive Floating Toolbar
            ExpressiveFloatingToolBar(
                tools = availableTools,
                activeTool = activeTool,
                onSelectTool = { tool ->
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    activeTool = tool
                },
                modifier = Modifier
                    .align(Alignment.CenterHorizontally)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }
    }
}

@Composable
private fun EditorTopBar(
    canUndo: Boolean,
    canRedo: Boolean,
    hasChanges: Boolean,
    isExporting: Boolean,
    onClose: () -> Unit,
    onUndo: () -> Unit,
    onRedo: () -> Unit,
    onReset: () -> Unit,
    onDone: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Surface(
            shape = CircleShape,
            color = EditorSurfaceTonal,
        ) {
            IconButton(
                onClick = onClose,
                modifier = Modifier.size(42.dp),
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = stringResource(R.string.msg_editor_cancel),
                    tint = Color.White,
                )
            }
        }

        // Connected tonal pill group for Undo / Redo / Reset
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = EditorSurfaceTonal,
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(
                        onClick = onUndo,
                        enabled = canUndo,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Undo,
                            contentDescription = stringResource(R.string.msg_editor_undo),
                            tint = if (canUndo) Color.White else Color.White.copy(alpha = 0.28f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                    IconButton(
                        onClick = onRedo,
                        enabled = canRedo,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Redo,
                            contentDescription = stringResource(R.string.msg_editor_redo),
                            tint = if (canRedo) Color.White else Color.White.copy(alpha = 0.28f),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }

            AnimatedVisibility(
                visible = hasChanges,
                enter = fadeIn(tween(150)) + scaleIn(
                    initialScale = 0.85f,
                    animationSpec = spring(dampingRatio = 0.72f, stiffness = 420f),
                ),
                exit = fadeOut(tween(120)) + scaleOut(targetScale = 0.85f, animationSpec = tween(120)),
            ) {
                Surface(
                    shape = CircleShape,
                    color = EditorSurfaceTonal,
                ) {
                    IconButton(
                        onClick = onReset,
                        modifier = Modifier.size(40.dp),
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.RestartAlt,
                            contentDescription = stringResource(R.string.msg_editor_reset),
                            tint = Color.White,
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }
            }
        }

        Button(
            onClick = onDone,
            enabled = !isExporting,
            shape = CircleShape,
            contentPadding = PaddingValues(horizontal = 18.dp, vertical = 10.dp),
            colors = ButtonDefaults.buttonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
        ) {
            if (isExporting) {
                CircularProgressIndicator(
                    modifier = Modifier.size(16.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(R.string.finish),
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            }
        }
    }
}

@Composable
private fun EditorInteractiveViewport(
    sourceBitmap: Bitmap,
    snapshot: ImageEditorSnapshot,
    cropRect: NormalizedRect,
    activeTool: EditorTool,
    selectedAspectRatio: CropAspectRatio,
    fixedCropAspectRatio: Float?,
    selectedColor: Color,
    selectedDrawThickness: BrushThickness,
    selectedMosaicThickness: BrushThickness,
    selectedMosaicGrain: MosaicGrain,
    mosaicCache: Map<MosaicGrain, Bitmap>,
    activeStroke: EditorStroke?,
    isDraggingCrop: Boolean,
    onActiveStrokeChange: (EditorStroke?) -> Unit,
    onStrokeCommit: (EditorStroke) -> Unit,
    onCropDragStart: () -> Unit,
    onCropDraftChange: (NormalizedRect) -> Unit,
    onCropCommit: (NormalizedRect) -> Unit,
) {
    val density = LocalDensity.current
    val handleHitRadiusPx = with(density) { 26.dp.toPx() }
    val gridAlpha by animateFloatAsState(
        targetValue = if (activeTool == EditorTool.CROP && isDraggingCrop) 0.72f else if (activeTool == EditorTool.CROP) 0.25f else 0f,
        animationSpec = tween(160),
        label = "crop_grid_alpha",
    )

    BoxWithConstraints(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center,
    ) {
        val viewportW = constraints.maxWidth.toFloat().coerceAtLeast(1f)
        val viewportH = constraints.maxHeight.toFloat().coerceAtLeast(1f)
        // Leave generous safe insets around the full image frame so crop corner/edge handles
        // stay well clear of system edge-back gesture zones on all four sides.
        val horizontalInsetPx = with(density) { 26.dp.toPx() }
        val verticalInsetPx = with(density) { 22.dp.toPx() }
        val availableW = (viewportW - horizontalInsetPx * 2f).coerceAtLeast(1f)
        val availableH = (viewportH - verticalInsetPx * 2f).coerceAtLeast(1f)

        val turns = snapshot.normalizedTurns
        val rotatedW = if (turns % 2 == 0) sourceBitmap.width.toFloat() else sourceBitmap.height.toFloat()
        val rotatedH = if (turns % 2 == 0) sourceBitmap.height.toFloat() else sourceBitmap.width.toFloat()
        val imageAspect = rotatedW / rotatedH.coerceAtLeast(1f)

        val fitScale = min(availableW / rotatedW.coerceAtLeast(1f), availableH / rotatedH.coerceAtLeast(1f))
        val drawW = rotatedW * fitScale
        val drawH = rotatedH * fitScale
        val imageLeft = (viewportW - drawW) * 0.5f
        val imageTop = (viewportH - drawH) * 0.5f
        val imageRect = Rect(imageLeft, imageTop, imageLeft + drawW, imageTop + drawH)

        // Reuse Paint objects for smooth 60fps Canvas drawing
        val bitmapPaint = remember { Paint(Paint.FILTER_BITMAP_FLAG) }
        val drawPaint = remember {
            Paint(Paint.ANTI_ALIAS_FLAG).apply {
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
        }
        val mosaicPaint = remember {
            Paint().apply {
                isAntiAlias = true
                isFilterBitmap = false
                style = Paint.Style.STROKE
                strokeCap = Paint.Cap.ROUND
                strokeJoin = Paint.Join.ROUND
            }
        }

        val gestureModifier = when (activeTool) {
            EditorTool.DRAW, EditorTool.MOSAIC -> {
                Modifier.pointerInput(
                    activeTool,
                    turns,
                    imageRect,
                    selectedColor,
                    selectedDrawThickness,
                    selectedMosaicThickness,
                    selectedMosaicGrain,
                ) {
                    var currentPoints = mutableListOf<NormalizedPoint>()
                    fun createStroke(pts: List<NormalizedPoint>): EditorStroke {
                        return if (activeTool == EditorTool.DRAW) {
                            EditorStroke.Draw(
                                points = pts,
                                colorArgb = selectedColor.toArgb(),
                                widthNorm = selectedDrawThickness.drawNorm,
                            )
                        } else {
                            EditorStroke.Mosaic(
                                points = pts,
                                widthNorm = selectedMosaicThickness.mosaicNorm,
                                grain = selectedMosaicGrain,
                            )
                        }
                    }

                    fun toSourcePoint(offset: Offset): NormalizedPoint? {
                        if (imageRect.width <= 0f || imageRect.height <= 0f) return null
                        val rx = ((offset.x - imageRect.left) / imageRect.width).coerceIn(0f, 1f)
                        val ry = ((offset.y - imageRect.top) / imageRect.height).coerceIn(0f, 1f)
                        return ImageEditorMath.rotatedToSource(NormalizedPoint(rx, ry), turns)
                    }

                    detectDragGestures(
                        onDragStart = { startOffset ->
                            if (!imageRect.contains(startOffset)) return@detectDragGestures
                            val pt = toSourcePoint(startOffset) ?: return@detectDragGestures
                            currentPoints = mutableListOf(pt)
                            onActiveStrokeChange(createStroke(currentPoints.toList()))
                        },
                        onDrag = { change, _ ->
                            if (currentPoints.isEmpty()) return@detectDragGestures
                            change.consume()
                            val pt = toSourcePoint(change.position) ?: return@detectDragGestures
                            val last = currentPoints.last()
                            if (hypot(pt.x - last.x, pt.y - last.y) >= 0.002f) {
                                currentPoints.add(pt)
                                onActiveStrokeChange(createStroke(currentPoints.toList()))
                            }
                        },
                        onDragEnd = {
                            if (currentPoints.isNotEmpty()) {
                                onStrokeCommit(createStroke(currentPoints.toList()))
                                currentPoints = mutableListOf()
                            }
                        },
                        onDragCancel = {
                            currentPoints = mutableListOf()
                            onActiveStrokeChange(null)
                        },
                    )
                }
            }

            EditorTool.CROP -> {
                val effectiveAspectRatio = fixedCropAspectRatio ?: selectedAspectRatio.ratio
                val cornersOnly = fixedCropAspectRatio != null
                Modifier.pointerInput(imageRect, effectiveAspectRatio, cornersOnly, imageAspect, snapshot.cropRect) {
                    var activeHandle: CropDragHandle? = null
                    var workingRect = snapshot.cropRect

                    detectDragGestures(
                        onDragStart = { startOffset ->
                            workingRect = snapshot.cropRect
                            val cropPx = Rect(
                                left = imageRect.left + workingRect.left * imageRect.width,
                                top = imageRect.top + workingRect.top * imageRect.height,
                                right = imageRect.left + workingRect.right * imageRect.width,
                                bottom = imageRect.top + workingRect.bottom * imageRect.height,
                            )
                            activeHandle = detectCropHandle(
                                touch = startOffset,
                                cropPx = cropPx,
                                hitRadius = handleHitRadiusPx,
                                cornersOnly = cornersOnly,
                            )
                            if (activeHandle != null) {
                                onCropDragStart()
                                onCropDraftChange(workingRect)
                            }
                        },
                        onDrag = { change, dragAmount ->
                            val handle = activeHandle ?: return@detectDragGestures
                            change.consume()
                            if (imageRect.width <= 0f || imageRect.height <= 0f) return@detectDragGestures
                            val dx = dragAmount.x / imageRect.width
                            val dy = dragAmount.y / imageRect.height
                            workingRect = updateCropRectForDrag(
                                current = workingRect,
                                handle = handle,
                                dx = dx,
                                dy = dy,
                                targetAspect = effectiveAspectRatio,
                                imageAspect = imageAspect,
                            )
                            onCropDraftChange(workingRect)
                        },
                        onDragEnd = {
                            if (activeHandle != null) {
                                onCropCommit(workingRect)
                                activeHandle = null
                            }
                        },
                        onDragCancel = {
                            if (activeHandle != null) {
                                onCropCommit(snapshot.cropRect)
                                activeHandle = null
                            }
                        },
                    )
                }
            }

            EditorTool.ROTATE -> Modifier
        }

        Canvas(
            modifier = Modifier
                .fillMaxSize()
                .then(gestureModifier),
        ) {
            // 1. Draw rotated image + mosaic & freehand strokes in source bitmap space
            drawIntoCanvas { canvas ->
                val native = canvas.nativeCanvas
                native.save()
                val centerX = imageRect.left + imageRect.width * 0.5f
                val centerY = imageRect.top + imageRect.height * 0.5f
                native.translate(centerX, centerY)
                native.rotate(turns * 90f)
                native.scale(fitScale, fitScale)
                native.translate(-sourceBitmap.width * 0.5f, -sourceBitmap.height * 0.5f)

                native.drawBitmap(sourceBitmap, 0f, 0f, bitmapPaint)

                val srcW = sourceBitmap.width.toFloat()
                val srcH = sourceBitmap.height.toFloat()
                val minSrcEdge = min(srcW, srcH).coerceAtLeast(1f)

                val allStrokes = if (activeStroke != null) snapshot.strokes + activeStroke else snapshot.strokes
                allStrokes.forEach { stroke ->
                    when (stroke) {
                        is EditorStroke.Mosaic -> {
                            val mosaicBmp = mosaicCache[stroke.grain] ?: mosaicCache.values.firstOrNull()
                            if (mosaicBmp != null && !mosaicBmp.isRecycled && stroke.points.isNotEmpty()) {
                                mosaicPaint.strokeWidth = (stroke.widthNorm * minSrcEdge).coerceAtLeast(8f)
                                mosaicPaint.shader = BitmapShader(mosaicBmp, Shader.TileMode.CLAMP, Shader.TileMode.CLAMP)
                                native.drawPath(ImageEditorEngine.buildSmoothPath(stroke.points, srcW, srcH), mosaicPaint)
                            }
                        }

                        is EditorStroke.Draw -> {
                            if (stroke.points.isNotEmpty()) {
                                drawPaint.color = stroke.colorArgb
                                drawPaint.strokeWidth = (stroke.widthNorm * minSrcEdge).coerceAtLeast(2f)
                                native.drawPath(ImageEditorEngine.buildSmoothPath(stroke.points, srcW, srcH), drawPaint)
                            }
                        }
                    }
                }
                native.restore()
            }

            // 2. Crop overlay (full interactive frame in Crop mode, subtle scrim preview in other modes)
            val cropPx = Rect(
                left = imageRect.left + cropRect.left * imageRect.width,
                top = imageRect.top + cropRect.top * imageRect.height,
                right = imageRect.left + cropRect.right * imageRect.width,
                bottom = imageRect.top + cropRect.bottom * imageRect.height,
            )

            val showScrim = activeTool == EditorTool.CROP || !cropRect.isFull
            if (showScrim) {
                val scrimColor = Color.Black.copy(alpha = if (activeTool == EditorTool.CROP) 0.62f else 0.52f)
                // Top scrim
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(imageRect.left, imageRect.top),
                    size = Size(imageRect.width, (cropPx.top - imageRect.top).coerceAtLeast(0f)),
                )
                // Bottom scrim
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(imageRect.left, cropPx.bottom),
                    size = Size(imageRect.width, (imageRect.bottom - cropPx.bottom).coerceAtLeast(0f)),
                )
                // Left scrim
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(imageRect.left, cropPx.top),
                    size = Size((cropPx.left - imageRect.left).coerceAtLeast(0f), cropPx.height),
                )
                // Right scrim
                drawRect(
                    color = scrimColor,
                    topLeft = Offset(cropPx.right, cropPx.top),
                    size = Size((imageRect.right - cropPx.right).coerceAtLeast(0f), cropPx.height),
                )
            }

            if (activeTool == EditorTool.CROP) {
                // Rule of thirds grid
                if (gridAlpha > 0.01f) {
                    val gridColor = Color.White.copy(alpha = gridAlpha)
                    val gridStroke = 1.dp.toPx()
                    for (i in 1..2) {
                        val x = cropPx.left + cropPx.width * (i / 3f)
                        drawLine(gridColor, Offset(x, cropPx.top), Offset(x, cropPx.bottom), strokeWidth = gridStroke)
                        val y = cropPx.top + cropPx.height * (i / 3f)
                        drawLine(gridColor, Offset(cropPx.left, y), Offset(cropPx.right, y), strokeWidth = gridStroke)
                    }
                }

                // Crop border
                val borderWidth = 1.5.dp.toPx()
                drawRect(
                    color = Color.White.copy(alpha = 0.92f),
                    topLeft = Offset(cropPx.left, cropPx.top),
                    size = Size(cropPx.width, cropPx.height),
                    style = androidx.compose.ui.graphics.drawscope.Stroke(width = borderWidth),
                )

                // Expressive bold rounded L-shaped corner handles
                val cornerLen = min(22.dp.toPx(), min(cropPx.width, cropPx.height) * 0.3f)
                val handleStroke = 3.5.dp.toPx()
                val handleColor = Color.White

                // Top-left
                drawLine(handleColor, Offset(cropPx.left, cropPx.top), Offset(cropPx.left + cornerLen, cropPx.top), handleStroke, StrokeCap.Round)
                drawLine(handleColor, Offset(cropPx.left, cropPx.top), Offset(cropPx.left, cropPx.top + cornerLen), handleStroke, StrokeCap.Round)
                // Top-right
                drawLine(handleColor, Offset(cropPx.right, cropPx.top), Offset(cropPx.right - cornerLen, cropPx.top), handleStroke, StrokeCap.Round)
                drawLine(handleColor, Offset(cropPx.right, cropPx.top), Offset(cropPx.right, cropPx.top + cornerLen), handleStroke, StrokeCap.Round)
                // Bottom-left
                drawLine(handleColor, Offset(cropPx.left, cropPx.bottom), Offset(cropPx.left + cornerLen, cropPx.bottom), handleStroke, StrokeCap.Round)
                drawLine(handleColor, Offset(cropPx.left, cropPx.bottom), Offset(cropPx.left, cropPx.bottom - cornerLen), handleStroke, StrokeCap.Round)
                // Bottom-right
                drawLine(handleColor, Offset(cropPx.right, cropPx.bottom), Offset(cropPx.right - cornerLen, cropPx.bottom), handleStroke, StrokeCap.Round)
                drawLine(handleColor, Offset(cropPx.right, cropPx.bottom), Offset(cropPx.right, cropPx.bottom - cornerLen), handleStroke, StrokeCap.Round)
            }
        }
    }
}

private fun detectCropHandle(
    touch: Offset,
    cropPx: Rect,
    hitRadius: Float,
    cornersOnly: Boolean = false,
): CropDragHandle? {
    fun near(a: Offset, b: Offset): Boolean = hypot(a.x - b.x, a.y - b.y) <= hitRadius
    return when {
        near(touch, Offset(cropPx.left, cropPx.top)) -> CropDragHandle.TOP_LEFT
        near(touch, Offset(cropPx.right, cropPx.top)) -> CropDragHandle.TOP_RIGHT
        near(touch, Offset(cropPx.left, cropPx.bottom)) -> CropDragHandle.BOTTOM_LEFT
        near(touch, Offset(cropPx.right, cropPx.bottom)) -> CropDragHandle.BOTTOM_RIGHT
        !cornersOnly && abs(touch.x - cropPx.left) <= hitRadius && touch.y in cropPx.top..cropPx.bottom -> CropDragHandle.LEFT
        !cornersOnly && abs(touch.x - cropPx.right) <= hitRadius && touch.y in cropPx.top..cropPx.bottom -> CropDragHandle.RIGHT
        !cornersOnly && abs(touch.y - cropPx.top) <= hitRadius && touch.x in cropPx.left..cropPx.right -> CropDragHandle.TOP
        !cornersOnly && abs(touch.y - cropPx.bottom) <= hitRadius && touch.x in cropPx.left..cropPx.right -> CropDragHandle.BOTTOM
        cropPx.contains(touch) -> CropDragHandle.MOVE
        else -> null
    }
}

private fun updateCropRectForDrag(
    current: NormalizedRect,
    handle: CropDragHandle,
    dx: Float,
    dy: Float,
    targetAspect: Float?,
    imageAspect: Float,
): NormalizedRect {
    val minSize = NormalizedRect.MIN_CROP_SIZE
    if (handle == CropDragHandle.MOVE) {
        val w = current.width
        val h = current.height
        val newLeft = (current.left + dx).coerceIn(0f, 1f - w)
        val newTop = (current.top + dy).coerceIn(0f, 1f - h)
        return NormalizedRect(newLeft, newTop, newLeft + w, newTop + h)
    }

    var l = current.left
    var t = current.top
    var r = current.right
    var b = current.bottom

    when (handle) {
        CropDragHandle.TOP_LEFT -> {
            l = (l + dx).coerceIn(0f, r - minSize)
            t = (t + dy).coerceIn(0f, b - minSize)
        }
        CropDragHandle.TOP_RIGHT -> {
            r = (r + dx).coerceIn(l + minSize, 1f)
            t = (t + dy).coerceIn(0f, b - minSize)
        }
        CropDragHandle.BOTTOM_LEFT -> {
            l = (l + dx).coerceIn(0f, r - minSize)
            b = (b + dy).coerceIn(t + minSize, 1f)
        }
        CropDragHandle.BOTTOM_RIGHT -> {
            r = (r + dx).coerceIn(l + minSize, 1f)
            b = (b + dy).coerceIn(t + minSize, 1f)
        }
        CropDragHandle.LEFT -> l = (l + dx).coerceIn(0f, r - minSize)
        CropDragHandle.RIGHT -> r = (r + dx).coerceIn(l + minSize, 1f)
        CropDragHandle.TOP -> t = (t + dy).coerceIn(0f, b - minSize)
        CropDragHandle.BOTTOM -> b = (b + dy).coerceIn(t + minSize, 1f)
        CropDragHandle.MOVE -> Unit
    }

    if (targetAspect != null && targetAspect > 0f && imageAspect > 0f) {
        // In normalized coordinates: (normW * imageAspect) / normH == targetAspect
        // => normW / normH == targetAspect / imageAspect
        val normRatio = targetAspect / imageAspect
        val anchorRight = handle == CropDragHandle.TOP_LEFT || handle == CropDragHandle.BOTTOM_LEFT || handle == CropDragHandle.LEFT
        val anchorBottom = handle == CropDragHandle.TOP_LEFT || handle == CropDragHandle.TOP_RIGHT || handle == CropDragHandle.TOP
        val driveByHeight = handle == CropDragHandle.TOP || handle == CropDragHandle.BOTTOM

        if (driveByHeight) {
            val h = (b - t).coerceAtLeast(minSize)
            val w = (h * normRatio).coerceIn(minSize, 1f)
            val center = (l + r) * 0.5f
            l = (center - w * 0.5f).coerceIn(0f, 1f - w)
            r = l + w
            val actualH = (r - l) / normRatio
            if (anchorBottom) t = (b - actualH).coerceIn(0f, b - minSize) else b = (t + actualH).coerceIn(t + minSize, 1f)
        } else {
            val maxW = if (anchorRight) r else (1f - l)
            val maxH = if (anchorBottom) b else (1f - t)
            var w = (r - l).coerceIn(minSize, maxW)
            var h = w / normRatio
            if (h > maxH) {
                h = maxH
                w = (h * normRatio).coerceIn(minSize, maxW)
            }
            if (h < minSize) {
                h = minSize
                w = (h * normRatio).coerceIn(minSize, maxW)
            }
            if (anchorRight) l = r - w else r = l + w
            if (anchorBottom) t = b - h else b = t + h
        }
    }

    return NormalizedRect(l, t, r, b).clamped(minSize)
}

@Composable
private fun CropSubPanel(
    selectedAspect: CropAspectRatio,
    onSelectAspect: (CropAspectRatio) -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        CropAspectRatio.entries.forEach { aspect ->
            val selected = aspect == selectedAspect
            ExpressiveOptionPill(
                label = aspect.label ?: stringResource(aspect.labelRes!!),
                selected = selected,
                onClick = { onSelectAspect(aspect) },
            )
        }
    }
}

@Composable
private fun RotateSubPanel(
    angleDegrees: Int,
    onRotateLeft: () -> Unit,
    onRotateRight: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterHorizontally),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Surface(
            onClick = onRotateLeft,
            shape = CircleShape,
            color = EditorSurfaceElevated,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.RotateLeft,
                    contentDescription = stringResource(R.string.msg_editor_rotate_left),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }

        Surface(
            shape = CircleShape,
            color = MaterialTheme.colorScheme.secondaryContainer,
        ) {
            Text(
                text = "${angleDegrees}°",
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
            )
        }

        Surface(
            onClick = onRotateRight,
            shape = CircleShape,
            color = EditorSurfaceElevated,
            modifier = Modifier.size(44.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.RotateRight,
                    contentDescription = stringResource(R.string.msg_editor_rotate_right),
                    tint = Color.White,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}

@Composable
private fun MosaicSubPanel(
    selectedThickness: BrushThickness,
    selectedGrain: MosaicGrain,
    onSelectThickness: (BrushThickness) -> Unit,
    onSelectGrain: (MosaicGrain) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        ExpressiveSteppedSliderRow(
            title = stringResource(R.string.msg_editor_brush),
            labels = BrushThickness.entries.map { stringResource(it.labelRes) },
            selectedIndex = BrushThickness.entries.indexOf(selectedThickness),
            onSelectedIndexChange = { idx ->
                BrushThickness.entries.getOrNull(idx)?.let(onSelectThickness)
            },
        )
        ExpressiveSteppedSliderRow(
            title = stringResource(R.string.msg_editor_grain),
            labels = MosaicGrain.entries.map { stringResource(it.labelRes) },
            selectedIndex = MosaicGrain.entries.indexOf(selectedGrain),
            onSelectedIndexChange = { idx ->
                MosaicGrain.entries.getOrNull(idx)?.let(onSelectGrain)
            },
        )
    }
}

@Composable
private fun DrawSubPanel(
    selectedColor: Color,
    selectedThickness: BrushThickness,
    onSelectColor: (Color) -> Unit,
    onSelectThickness: (BrushThickness) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 8.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            ExpressiveDrawPalette.forEach { swatch ->
                val isSelected = swatch == selectedColor
                val size by animateDpAsState(
                    targetValue = if (isSelected) 30.dp else 24.dp,
                    animationSpec = spring(dampingRatio = 0.68f, stiffness = 420f),
                    label = "swatch_size",
                )
                Box(
                    modifier = Modifier
                        .size(size)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(
                            width = if (isSelected) 2.5.dp else 1.dp,
                            color = if (isSelected) MaterialTheme.colorScheme.primary else Color.White.copy(alpha = 0.45f),
                            shape = CircleShape,
                        )
                        .clickable { onSelectColor(swatch) },
                )
            }
        }

        ExpressiveSteppedSliderRow(
            title = stringResource(R.string.msg_editor_stroke_width),
            labels = BrushThickness.entries.map { stringResource(it.labelRes) },
            selectedIndex = BrushThickness.entries.indexOf(selectedThickness),
            onSelectedIndexChange = { idx ->
                BrushThickness.entries.getOrNull(idx)?.let(onSelectThickness)
            },
        )
    }
}

@Composable
private fun ExpressiveSteppedSliderRow(
    title: String,
    labels: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
) {
    if (labels.size < 2) return
    val clampedIndex = selectedIndex.coerceIn(0, labels.lastIndex)
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = Color.White.copy(alpha = 0.78f),
            modifier = Modifier.width(34.dp),
        )
        val sliderState = rememberSliderState(
            value = clampedIndex.toFloat(),
            steps = (labels.size - 2).coerceAtLeast(0),
            trackRange = 0f..labels.lastIndex.toFloat(),
        )
        LaunchedEffect(clampedIndex) {
            val target = clampedIndex.toFloat()
            if (sliderState.value != target) {
                sliderState.value = target
            }
        }
        Slider(
            state = sliderState,
            onValueChange = { raw ->
                sliderState.value = raw
                val snapped = raw.roundToInt().coerceIn(0, labels.lastIndex)
                if (snapped != clampedIndex) {
                    onSelectedIndexChange(snapped)
                }
            },
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = EditorSurfaceElevated,
                activeTickColor = MaterialTheme.colorScheme.onPrimary.copy(alpha = 0.85f),
                inactiveTickColor = Color.White.copy(alpha = 0.45f),
            ),
        )
        Surface(
            shape = CircleShape,
            color = EditorSurfaceElevated,
            modifier = Modifier.width(48.dp),
        ) {
            Box(
                modifier = Modifier.padding(vertical = 5.dp),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = labels[clampedIndex],
                    style = MaterialTheme.typography.labelSmall,
                    fontWeight = FontWeight.Medium,
                    color = Color.White.copy(alpha = 0.9f),
                )
            }
        }
    }
}

@Composable
private fun ExpressiveOptionPill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val bgColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.secondaryContainer else EditorSurfaceElevated,
        animationSpec = tween(160),
        label = "option_pill_bg",
    )
    val contentColor by animateColorAsState(
        targetValue = if (selected) MaterialTheme.colorScheme.onSecondaryContainer else Color.White.copy(alpha = 0.85f),
        animationSpec = tween(160),
        label = "option_pill_fg",
    )
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color = bgColor,
        border = if (selected) null else BorderStroke(0.5.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
            color = contentColor,
            modifier = Modifier.padding(horizontal = 13.dp, vertical = 7.dp),
        )
    }
}

@Composable
private fun ExpressiveFloatingToolBar(
    tools: List<EditorTool>,
    activeTool: EditorTool,
    onSelectTool: (EditorTool) -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(28.dp),
        color = EditorSurfaceTonal,
        tonalElevation = 3.dp,
        border = BorderStroke(0.5.dp, Color.White.copy(alpha = 0.1f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 6.dp, vertical = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            tools.forEach { tool ->
                val selected = tool == activeTool
                val containerColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.primaryContainer else Color.Transparent,
                    animationSpec = tween(180),
                    label = "toolbar_item_bg",
                )
                val contentColor by animateColorAsState(
                    targetValue = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else Color.White.copy(alpha = 0.78f),
                    animationSpec = tween(180),
                    label = "toolbar_item_fg",
                )
                val icon = when (tool) {
                    EditorTool.CROP -> Icons.Rounded.Crop
                    EditorTool.ROTATE -> Icons.Rounded.CropRotate
                    EditorTool.MOSAIC -> Icons.Rounded.BlurOn
                    EditorTool.DRAW -> Icons.Rounded.Brush
                }

                Surface(
                    onClick = { onSelectTool(tool) },
                    shape = CircleShape,
                    color = containerColor,
                ) {
                    Row(
                        modifier = Modifier.padding(
                            horizontal = if (selected) 16.dp else 12.dp,
                            vertical = 10.dp,
                        ),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = icon,
                            contentDescription = stringResource(tool.labelRes),
                            tint = contentColor,
                            modifier = Modifier.size(20.dp),
                        )
                        AnimatedVisibility(visible = selected) {
                            Text(
                                text = stringResource(tool.labelRes),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.SemiBold,
                                color = contentColor,
                            )
                        }
                    }
                }
            }
        }
    }
}
