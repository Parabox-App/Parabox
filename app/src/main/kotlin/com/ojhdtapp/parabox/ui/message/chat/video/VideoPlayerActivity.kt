package com.ojhdtapp.parabox.ui.message.chat.video

import com.ojhdtapp.parabox.R

import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.content.res.Configuration
import android.graphics.Rect
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.util.Rational
import android.view.View
import android.view.ViewGroup
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.annotation.OptIn
import androidx.appcompat.app.AppCompatActivity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toAndroidRectF
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.app.ActivityOptionsCompat
import androidx.core.content.ContextCompat
import androidx.core.graphics.toRect
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.PlayerView
import com.ojhdtapp.parabox.core.util.video.VideoMetadataUtil
import com.ojhdtapp.parabox.core.util.video.VideoPlayerDataSourceFactory
import com.ojhdtapp.parabox.ui.theme.ParaboxDarkDynamicTheme
import com.ojhdtapp.paraboxdevelopmentkit.model.message.ParaboxVideo
import dagger.hilt.android.AndroidEntryPoint
import android.net.Uri
import android.widget.Toast
import androidx.compose.runtime.collectAsState
import androidx.lifecycle.lifecycleScope
import com.ojhdtapp.parabox.data.local.entity.TransferDestination
import com.ojhdtapp.parabox.data.local.entity.TransferMediaType
import com.ojhdtapp.parabox.data.local.entity.TransferStatus
import com.ojhdtapp.parabox.domain.service.transfer.TransferManager
import com.ojhdtapp.paraboxdevelopmentkit.model.res_info.ParaboxResourceInfo
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import javax.inject.Inject

@OptIn(UnstableApi::class)
@AndroidEntryPoint
class VideoPlayerActivity : AppCompatActivity() {

    @Inject
    lateinit var videoPlayerDataSourceFactory: VideoPlayerDataSourceFactory

    @Inject
    lateinit var transferManager: TransferManager

    private lateinit var exoPlayer: ExoPlayer

    private var videoUriState by mutableStateOf("")
    private var videoTitleState by mutableStateOf("")
    private var videoMimeTypeState by mutableStateOf<String?>(null)
    private var videoWidthState by mutableIntStateOf(0)
    private var videoHeightState by mutableIntStateOf(0)
    private var initialDurationMsState by mutableLongStateOf(0L)
    private var isInPipModeState by mutableStateOf(false)
    private var videoSourceRect: Rect? = null

    private val pipActionReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action != ACTION_PIP_CONTROL) return
            when (intent.getIntExtra(EXTRA_PIP_CONTROL_TYPE, -1)) {
                PIP_CONTROL_PLAY_PAUSE -> {
                    if (exoPlayer.playbackState == Player.STATE_ENDED) {
                        exoPlayer.seekTo(0L)
                        exoPlayer.playWhenReady = true
                    } else if (exoPlayer.isPlaying) {
                        exoPlayer.pause()
                    } else {
                        exoPlayer.play()
                    }
                    updatePipParams()
                }
                PIP_CONTROL_REWIND -> {
                    exoPlayer.seekTo((exoPlayer.currentPosition - SEEK_STEP_MS).coerceAtLeast(0L))
                }
                PIP_CONTROL_FORWARD -> {
                    val dur = exoPlayer.duration.takeIf { it > 0L } ?: Long.MAX_VALUE
                    exoPlayer.seekTo((exoPlayer.currentPosition + SEEK_STEP_MS).coerceAtMost(dur))
                }
            }
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        WindowCompat.setDecorFitsSystemWindows(window, false)

        exoPlayer = ExoPlayer.Builder(this)
            .setMediaSourceFactory(DefaultMediaSourceFactory(videoPlayerDataSourceFactory))
            .build()

        exoPlayer.addListener(object : Player.Listener {
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.width > 0 && videoSize.height > 0) {
                    videoWidthState = videoSize.width
                    videoHeightState = videoSize.height
                    updatePipParams()
                }
            }

            override fun onIsPlayingChanged(isPlaying: Boolean) {
                updatePipParams()
            }
        })

        ContextCompat.registerReceiver(
            this,
            pipActionReceiver,
            IntentFilter(ACTION_PIP_CONTROL),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )

        applyIntent(intent)

        val supportsPip = packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

        setContent {
            ParaboxDarkDynamicTheme {
                val resInfo = remember(videoUriState) { buildResourceInfoFromUri(videoUriState) }
                val resKey = remember(resInfo, videoTitleState) {
                    resInfo?.let {
                        TransferManager.buildResourceKey(
                            it,
                            TransferDestination.LOCAL,
                            videoTitleState.ifBlank { "video.mp4" },
                        )
                    }
                }
                val downloadTask by remember(resKey) {
                    if (resKey != null) transferManager.observeTaskByResourceKey(resKey)
                    else kotlinx.coroutines.flow.flowOf(null)
                }.collectAsState(initial = null)
                val downloadProgress = downloadTask?.let { t ->
                    if (t.totalBytes > 0L) (t.transferredBytes.toFloat() / t.totalBytes.toFloat()).coerceIn(0f, 1f)
                    else -1f
                } ?: -1f

                VideoPlayerScreen(
                    player = exoPlayer,
                    title = videoTitleState,
                    fallbackDurationMs = initialDurationMsState,
                    isInPipMode = isInPipModeState,
                    supportsPip = supportsPip,
                    downloadStatus = downloadTask?.status,
                    downloadProgress = downloadProgress,
                    onDownloadClick = resInfo?.let { info ->
                        {
                            lifecycleScope.launch(Dispatchers.IO) {
                                val task = downloadTask
                                when (task?.status) {
                                    TransferStatus.RUNNING, TransferStatus.PENDING -> {
                                        transferManager.pauseTransfer(task.taskId)
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(this@VideoPlayerActivity, getString(R.string.msg_download_paused), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    TransferStatus.PAUSED -> {
                                        transferManager.resumeTransfer(task.taskId)
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(this@VideoPlayerActivity, getString(R.string.msg_resume_video_download), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    TransferStatus.COMPLETED -> {
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(this@VideoPlayerActivity, getString(R.string.msg_video_downloaded_local), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                    else -> {
                                        val name = videoTitleState.ifBlank { "parabox_video_${System.currentTimeMillis()}.mp4" }
                                        transferManager.enqueueDownload(
                                            resourceInfo = info,
                                            fileName = name,
                                            mimeType = videoMimeTypeState ?: "video/mp4",
                                            mediaType = TransferMediaType.VIDEO,
                                        )
                                        withContext(Dispatchers.Main) {
                                            Toast.makeText(this@VideoPlayerActivity, getString(R.string.msg_added_to_download_queue), Toast.LENGTH_SHORT).show()
                                        }
                                    }
                                }
                            }
                        }
                    },
                    onBack = { finishWithTransition() },
                    onEnterPip = { enterPipMode() },
                    onToggleOrientation = { toggleScreenOrientation() },
                    onVideoBoundsChanged = { rect ->
                        videoSourceRect = rect
                        updatePipParams()
                    },
                    onControlsVisibilityChanged = { visible ->
                        updateSystemBarsVisibility(visible && !isInPipModeState)
                    },
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        applyIntent(intent)
    }

    private fun applyIntent(intent: Intent?) {
        val uri = intent?.getStringExtra(EXTRA_URI).orEmpty()
        if (uri.isBlank()) {
            finish()
            return
        }
        val title = intent?.getStringExtra(EXTRA_TITLE).orEmpty()
        val mime = intent?.getStringExtra(EXTRA_MIME_TYPE)?.takeIf { it.isNotBlank() }
        val width = intent?.getIntExtra(EXTRA_WIDTH, 0) ?: 0
        val height = intent?.getIntExtra(EXTRA_HEIGHT, 0) ?: 0
        val durationMs = intent?.getLongExtra(EXTRA_DURATION_MS, 0L) ?: 0L

        val isSameVideo = uri == videoUriState && exoPlayer.mediaItemCount > 0
        videoUriState = uri
        videoTitleState = title
        videoMimeTypeState = mime
        if (width > 0 && height > 0) {
            videoWidthState = width
            videoHeightState = height
        }
        initialDurationMsState = durationMs

        if (!isSameVideo) {
            val mediaItemBuilder = MediaItem.Builder().setUri(uri)
            if (mime != null) {
                mediaItemBuilder.setMimeType(mime)
            }
            exoPlayer.setMediaItem(mediaItemBuilder.build())
            exoPlayer.prepare()
            exoPlayer.playWhenReady = true
        }
        updatePipParams()
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S && exoPlayer.isPlaying) {
            enterPipMode()
        }
    }

    override fun onPictureInPictureModeChanged(
        isInPictureInPictureMode: Boolean,
        newConfig: Configuration,
    ) {
        super.onPictureInPictureModeChanged(isInPictureInPictureMode, newConfig)
        isInPipModeState = isInPictureInPictureMode
        if (isInPictureInPictureMode) {
            updateSystemBarsVisibility(false)
        } else {
            updateSystemBarsVisibility(true)
        }
    }

    override fun onStop() {
        super.onStop()
        if (!isChangingConfigurations) {
            exoPlayer.pause()
        }
    }

    override fun onDestroy() {
        runCatching { unregisterReceiver(pipActionReceiver) }
        exoPlayer.release()
        super.onDestroy()
    }

    private fun finishWithTransition() {
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, android.R.anim.fade_out)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, android.R.anim.fade_out)
        }
    }

    private fun toggleScreenOrientation() {
        requestedOrientation = if (resources.configuration.orientation == Configuration.ORIENTATION_LANDSCAPE) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_PORTRAIT
        } else {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        }
    }

    private fun updateSystemBarsVisibility(visible: Boolean) {
        val controller = WindowInsetsControllerCompat(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        if (visible) {
            controller.show(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.hide(WindowInsetsCompat.Type.systemBars())
        }
    }

    private fun buildPipParams(): PictureInPictureParams {
        val builder = PictureInPictureParams.Builder()
            .setAspectRatio(computePipAspectRatio(videoWidthState, videoHeightState))
            .setActions(buildPipActions())

        videoSourceRect?.takeIf { !it.isEmpty }?.let { rect ->
            builder.setSourceRectHint(rect)
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            builder.setAutoEnterEnabled(exoPlayer.isPlaying)
            builder.setSeamlessResizeEnabled(true)
        }
        return builder.build()
    }

    private fun updatePipParams() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        runCatching {
            setPictureInPictureParams(buildPipParams())
        }
    }

    private fun enterPipMode() {
        if (!packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)) return
        runCatching {
            enterPictureInPictureMode(buildPipParams())
        }
    }

    private fun buildPipActions(): List<RemoteAction> {
        val isPlaying = exoPlayer.isPlaying
        val rewindIntent = PendingIntent.getBroadcast(
            this,
            PIP_CONTROL_REWIND,
            Intent(ACTION_PIP_CONTROL).setPackage(packageName).putExtra(EXTRA_PIP_CONTROL_TYPE, PIP_CONTROL_REWIND),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val playPauseIntent = PendingIntent.getBroadcast(
            this,
            PIP_CONTROL_PLAY_PAUSE,
            Intent(ACTION_PIP_CONTROL).setPackage(packageName).putExtra(EXTRA_PIP_CONTROL_TYPE, PIP_CONTROL_PLAY_PAUSE),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        val forwardIntent = PendingIntent.getBroadcast(
            this,
            PIP_CONTROL_FORWARD,
            Intent(ACTION_PIP_CONTROL).setPackage(packageName).putExtra(EXTRA_PIP_CONTROL_TYPE, PIP_CONTROL_FORWARD),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
        return listOf(
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_rew),
                getString(R.string.msg_rewind_10s),
                getString(R.string.msg_rewind_10s),
                rewindIntent,
            ),
            RemoteAction(
                Icon.createWithResource(
                    this,
                    if (isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play,
                ),
                getString(if (isPlaying) R.string.msg_pause else R.string.msg_play),
                getString(if (isPlaying) R.string.msg_pause else R.string.msg_play),
                playPauseIntent,
            ),
            RemoteAction(
                Icon.createWithResource(this, android.R.drawable.ic_media_ff),
                getString(R.string.msg_forward_10s),
                getString(R.string.msg_forward_10s),
                forwardIntent,
            ),
        )
    }

    companion object {
        private const val EXTRA_URI = "extra_video_uri"
        private const val EXTRA_TITLE = "extra_video_title"
        private const val EXTRA_MIME_TYPE = "extra_video_mime_type"
        private const val EXTRA_WIDTH = "extra_video_width"
        private const val EXTRA_HEIGHT = "extra_video_height"
        private const val EXTRA_DURATION_MS = "extra_video_duration_ms"

        private const val ACTION_PIP_CONTROL = "com.ojhdtapp.parabox.action.VIDEO_PIP_CONTROL"
        private const val EXTRA_PIP_CONTROL_TYPE = "extra_pip_control_type"
        private const val PIP_CONTROL_PLAY_PAUSE = 1
        private const val PIP_CONTROL_REWIND = 2
        private const val PIP_CONTROL_FORWARD = 3
        private const val SEEK_STEP_MS = 10_000L

        private const val MIN_PIP_RATIO = 0.42f
        private const val MAX_PIP_RATIO = 2.38f

        internal fun buildResourceInfoFromUri(uriString: String): ParaboxResourceInfo? {
            if (uriString.isBlank()) return null
            val lower = uriString.lowercase()
            return if (lower.startsWith("content://") || lower.startsWith("file://")) {
                ParaboxResourceInfo.ParaboxLocalInfo.UriLocalInfo(Uri.parse(uriString))
            } else {
                ParaboxResourceInfo.ParaboxRemoteInfo.UrlRemoteInfo(uriString)
            }
        }

        internal fun computePipAspectRatio(width: Int, height: Int): Rational {
            if (width <= 0 || height <= 0) return Rational(16, 9)
            val raw = width.toFloat() / height.toFloat()
            val clamped = raw.coerceIn(MIN_PIP_RATIO, MAX_PIP_RATIO)
            return Rational((clamped * 1000).toInt(), 1000)
        }

        fun launch(
            context: Context,
            video: ParaboxVideo,
            sourceView: View? = null,
            sourceBounds: Rect? = null,
        ): Boolean {
            val uri = VideoMetadataUtil.resolvePlayableUri(video.resourceInfo) ?: return false
            val intent = Intent(context, VideoPlayerActivity::class.java).apply {
                putExtra(EXTRA_URI, uri)
                putExtra(EXTRA_TITLE, video.fileName.orEmpty())
                putExtra(EXTRA_MIME_TYPE, video.mimeType.orEmpty())
                putExtra(EXTRA_WIDTH, video.width)
                putExtra(EXTRA_HEIGHT, video.height)
                putExtra(EXTRA_DURATION_MS, video.length)
                val parsedUri = android.net.Uri.parse(uri)
                if (parsedUri.scheme == "content") {
                    clipData = android.content.ClipData.newRawUri("video", parsedUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                if (context !is android.app.Activity) {
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
            }
            val options = if (sourceView != null && sourceBounds != null && !sourceBounds.isEmpty) {
                ActivityOptionsCompat.makeScaleUpAnimation(
                    sourceView,
                    sourceBounds.left,
                    sourceBounds.top,
                    sourceBounds.width(),
                    sourceBounds.height(),
                )
            } else {
                null
            }
            context.startActivity(intent, options?.toBundle())
            return true
        }
    }
}

@OptIn(UnstableApi::class)
@Composable
private fun VideoPlayerScreen(
    player: ExoPlayer,
    title: String,
    fallbackDurationMs: Long,
    isInPipMode: Boolean,
    supportsPip: Boolean,
    downloadStatus: Int? = null,
    downloadProgress: Float = -1f,
    onDownloadClick: (() -> Unit)? = null,
    onBack: () -> Unit,
    onEnterPip: () -> Unit,
    onToggleOrientation: () -> Unit,
    onVideoBoundsChanged: (Rect) -> Unit,
    onControlsVisibilityChanged: (Boolean) -> Unit,
) {
    val context = LocalContext.current
    var controlsVisible by remember { mutableStateOf(true) }
    var isPlaying by remember { mutableStateOf(player.isPlaying) }
    var playbackState by remember { mutableIntStateOf(player.playbackState) }
    var playbackError by remember { mutableStateOf<String?>(null) }
    var currentPositionMs by remember { mutableLongStateOf(0L) }
    var bufferedPositionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(fallbackDurationMs.coerceAtLeast(0L)) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var speedBarExpanded by remember { mutableStateOf(false) }
    var isScrubbing by remember { mutableStateOf(false) }
    var scrubPositionMs by remember { mutableLongStateOf(0L) }
    var doubleTapFeedback by remember { mutableStateOf<Pair<Boolean, String>?>(null) } // (isForward, label)

    DisposableEffect(player) {
        val listener = object : Player.Listener {
            override fun onIsPlayingChanged(playing: Boolean) {
                isPlaying = playing
            }

            override fun onPlaybackStateChanged(state: Int) {
                playbackState = state
                if (state == Player.STATE_READY) {
                    playbackError = null
                    val playerDur = player.duration
                    if (playerDur > 0L) durationMs = playerDur
                }
            }

            override fun onPlayerError(error: PlaybackException) {
                var cause: Throwable? = error
                var isPermissionDenied = false
                while (cause != null) {
                    if (cause is SecurityException) {
                        isPermissionDenied = true
                        break
                    }
                    cause = cause.cause
                }
                playbackError = if (isPermissionDenied) {
                    context.getString(R.string.msg_local_video_expired_or_removed)
                } else {
                    error.localizedMessage ?: context.getString(R.string.msg_video_playback_failed)
                }
            }
        }
        player.addListener(listener)
        onDispose { player.removeListener(listener) }
    }

    LaunchedEffect(player, isPlaying, playbackState, controlsVisible, isInPipMode) {
        val pollIntervalMs = if (isPlaying && controlsVisible && !isInPipMode) 100L else 250L
        while (true) {
            if (!isScrubbing) {
                currentPositionMs = player.currentPosition.coerceAtLeast(0L)
            }
            bufferedPositionMs = player.bufferedPosition.coerceAtLeast(0L)
            val playerDur = player.duration
            if (playerDur > 0L) durationMs = playerDur
            delay(pollIntervalMs)
        }
    }

    LaunchedEffect(controlsVisible, isInPipMode) {
        onControlsVisibilityChanged(controlsVisible && !isInPipMode)
        if (!controlsVisible) {
            speedBarExpanded = false
        }
    }

    // Auto-hide controls after 3.5s while playing
    LaunchedEffect(controlsVisible, isPlaying, speedBarExpanded, isScrubbing, isInPipMode) {
        if (controlsVisible && isPlaying && !speedBarExpanded && !isScrubbing && !isInPipMode) {
            delay(3500L)
            controlsVisible = false
        }
    }

    LaunchedEffect(doubleTapFeedback) {
        if (doubleTapFeedback != null) {
            delay(650L)
            doubleTapFeedback = null
        }
    }

    val togglePlayPause: () -> Unit = {
        if (player.playbackState == Player.STATE_ENDED) {
            player.seekTo(0L)
            player.playWhenReady = true
        } else if (player.isPlaying) {
            player.pause()
        } else {
            player.play()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(isInPipMode, durationMs) {
                if (!isInPipMode) {
                    detectTapGestures(
                        onTap = {
                            if (speedBarExpanded) {
                                speedBarExpanded = false
                            } else {
                                controlsVisible = !controlsVisible
                            }
                        },
                        onDoubleTap = { offset ->
                            val third = size.width / 3f
                            when {
                                offset.x < third -> {
                                    val target = (player.currentPosition - 10_000L).coerceAtLeast(0L)
                                    player.seekTo(target)
                                    currentPositionMs = target
                                    doubleTapFeedback = false to "-10s"
                                }
                                offset.x > third * 2f -> {
                                    val maxPos = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                                    val target = (player.currentPosition + 10_000L).coerceAtMost(maxPos)
                                    player.seekTo(target)
                                    currentPositionMs = target
                                    doubleTapFeedback = true to "+10s"
                                }
                                else -> {
                                    togglePlayPause()
                                    controlsVisible = true
                                }
                            }
                        },
                    )
                }
            },
    ) {
        AndroidView(
            modifier = Modifier
                .fillMaxSize()
                .onGloballyPositioned { coords ->
                    onVideoBoundsChanged(coords.boundsInWindow().toAndroidRectF().toRect())
                },
            factory = { ctx ->
                PlayerView(ctx).apply {
                    this.player = player
                    useController = false
                    keepScreenOn = true
                    layoutParams = ViewGroup.LayoutParams(
                        ViewGroup.LayoutParams.MATCH_PARENT,
                        ViewGroup.LayoutParams.MATCH_PARENT,
                    )
                }
            },
            update = { view ->
                if (view.player !== player) {
                    view.player = player
                }
            },
        )

        // Double-tap seek feedback pill
        val seekFeedback = doubleTapFeedback
        AnimatedVisibility(
            visible = seekFeedback != null && !isInPipMode,
            enter = fadeIn() + scaleIn(initialScale = 0.85f),
            exit = fadeOut() + scaleOut(targetScale = 0.85f),
            modifier = Modifier
                .align(
                    if (seekFeedback?.first == true) Alignment.CenterEnd else Alignment.CenterStart
                )
                .padding(horizontal = 36.dp),
        ) {
            DoubleTapSeekBadge(text = seekFeedback?.second.orEmpty())
        }

        // Center M3 loading indicator even when controls are hidden
        if (playbackState == Player.STATE_BUFFERING && playbackError == null && !isInPipMode) {
            VideoBufferingIndicator(modifier = Modifier.align(Alignment.Center))
        }

        // M3 Error card
        if (playbackError != null && !isInPipMode) {
            VideoErrorCard(
                message = playbackError ?: stringResource(R.string.msg_video_playback_failed),
                onRetry = {
                    playbackError = null
                    player.prepare()
                    player.playWhenReady = true
                },
                modifier = Modifier.align(Alignment.Center),
            )
        }

        // Material You controls overlay (hidden in PiP)
        AnimatedVisibility(
            visible = controlsVisible && !isInPipMode,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.fillMaxSize(),
        ) {
            Box(modifier = Modifier.fillMaxSize()) {
                VideoPlayerTopBar(
                    title = title,
                    supportsPip = supportsPip,
                    downloadStatus = downloadStatus,
                    downloadProgress = downloadProgress,
                    onDownloadClick = onDownloadClick,
                    onBack = onBack,
                    onEnterPip = onEnterPip,
                    modifier = Modifier.align(Alignment.TopCenter),
                )

                if (playbackError == null) {
                    VideoCenterControls(
                        isPlaying = isPlaying,
                        playbackState = playbackState,
                        onRewind = {
                            val target = (player.currentPosition - 10_000L).coerceAtLeast(0L)
                            player.seekTo(target)
                            currentPositionMs = target
                        },
                        onPlayPause = togglePlayPause,
                        onForward = {
                            val maxPos = durationMs.takeIf { it > 0L } ?: Long.MAX_VALUE
                            val target = (player.currentPosition + 10_000L).coerceAtMost(maxPos)
                            player.seekTo(target)
                            currentPositionMs = target
                        },
                        modifier = Modifier.align(Alignment.Center),
                    )
                }

                VideoPlayerBottomDock(
                    currentPositionMs = currentPositionMs,
                    bufferedPositionMs = bufferedPositionMs,
                    durationMs = durationMs,
                    isPlaying = isPlaying,
                    isScrubbing = isScrubbing,
                    scrubPositionMs = scrubPositionMs,
                    playbackSpeed = playbackSpeed,
                    speedBarExpanded = speedBarExpanded,
                    onScrubStart = { posMs ->
                        isScrubbing = true
                        scrubPositionMs = posMs
                    },
                    onScrubChange = { posMs ->
                        scrubPositionMs = posMs
                    },
                    onScrubFinish = { posMs ->
                        player.seekTo(posMs)
                        currentPositionMs = posMs
                        isScrubbing = false
                    },
                    onToggleSpeedBar = {
                        speedBarExpanded = !speedBarExpanded
                    },
                    onSelectSpeed = { speed ->
                        playbackSpeed = speed
                        player.setPlaybackSpeed(speed)
                        speedBarExpanded = false
                    },
                    onToggleOrientation = onToggleOrientation,
                    modifier = Modifier.align(Alignment.BottomCenter),
                )
            }
        }
    }
}
