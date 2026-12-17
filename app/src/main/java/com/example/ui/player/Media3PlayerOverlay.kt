package com.example.ui.player

import android.app.Activity
import android.app.PictureInPictureParams
import android.content.pm.ActivityInfo
import android.os.Build
import android.util.Rational
import android.view.ViewGroup
import androidx.activity.compose.BackHandler
import androidx.annotation.OptIn
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.automirrored.filled.PlaylistPlay
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ErrorOutline
import androidx.compose.material.icons.filled.FiberManualRecord
import androidx.compose.material.icons.filled.Hd
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PictureInPictureAlt
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.ScreenRotation
import androidx.compose.material.icons.filled.SkipNext
import androidx.compose.material.icons.filled.SkipPrevious
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MimeTypes
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.ui.components.NeonGlowButton
import com.example.ui.theme.VexoraCardBorder
import com.example.ui.theme.VexoraCardBorderBright
import com.example.ui.theme.VexoraCyanGlow
import com.example.ui.theme.VexoraNeonViolet
import com.example.ui.theme.VexoraStatusActive
import com.example.ui.theme.VexoraStatusInactive
import com.example.ui.theme.VexoraSurface
import com.example.ui.theme.VexoraSurfaceElevated
import com.example.ui.theme.VexoraTextMuted
import com.example.ui.theme.VexoraTextPrimary
import com.example.ui.theme.VexoraTextSecondary
import com.example.ui.theme.VexoraVoidBlack
import com.example.ui.viewmodel.ActivePlaybackItem
import kotlinx.coroutines.delay
import okhttp3.OkHttpClient

private data class TrackOption(
    val label: String,
    val trackType: Int,
    val group: Tracks.Group?,
    val trackIndex: Int,
    val isSelected: Boolean
)

@OptIn(UnstableApi::class)
@Composable
fun Media3PlayerOverlay(
    playbackItem: ActivePlaybackItem,
    playbackQueue: List<ActivePlaybackItem>,
    currentIndex: Int,
    okHttpClient: OkHttpClient,
    onSelectQueueIndex: (Int) -> Unit,
    onPreviousChannel: () -> Unit,
    onNextChannel: () -> Unit,
    onCopyUrl: (String) -> Unit = {},
    onOpenPageUrl: (String) -> Unit = {},
    onClose: () -> Unit
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val lifecycleOwner = LocalLifecycleOwner.current

    var isBuffering by remember(playbackItem.url) { mutableStateOf(true) }
    var playbackError by remember(playbackItem.url) { mutableStateOf<String?>(null) }
    var detectedVideoSize by remember(playbackItem.url) { mutableStateOf<String?>(null) }
    var videoCodecInfo by remember(playbackItem.url) { mutableStateOf<String?>(null) }
    var audioCodecInfo by remember(playbackItem.url) { mutableStateOf<String?>(null) }
    var bufferedPercentage by remember(playbackItem.url) { mutableIntStateOf(0) }
    var videoTracks by remember(playbackItem.url) { mutableStateOf<List<TrackOption>>(emptyList()) }
    var audioTracks by remember(playbackItem.url) { mutableStateOf<List<TrackOption>>(emptyList()) }

    var isMuted by remember { mutableStateOf(false) }
    var isLandscape by remember { mutableStateOf(false) }
    var showStatsHud by remember { mutableStateOf(false) }
    var showQualityMenu by remember { mutableStateOf(false) }
    var showZappingDrawer by remember { mutableStateOf(false) }
    var resizeMode by remember { mutableIntStateOf(AspectRatioFrameLayout.RESIZE_MODE_FIT) }
    var retryTrigger by remember { mutableIntStateOf(0) }

    val pulseTransition = rememberInfiniteTransition(label = "live_pulse")
    val livePulseAlpha by pulseTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(900), RepeatMode.Reverse),
        label = "live_pulse_alpha"
    )

    BackHandler {
        when {
            showQualityMenu -> showQualityMenu = false
            showZappingDrawer -> showZappingDrawer = false
            else -> onClose()
        }
    }

    val exoPlayer = remember(playbackItem.url, retryTrigger) {
        val headers = buildMap {
            put(
                "User-Agent",
                playbackItem.userAgent?.takeIf { it.isNotBlank() }
                    ?: "VexoraTV/1.0 (Android; Media3 ExoPlayer)"
            )
            playbackItem.referrer?.takeIf { it.isNotBlank() }?.let { put("Referer", it) }
        }
        val dataSourceFactory = OkHttpDataSource.Factory(okHttpClient)
            .setDefaultRequestProperties(headers)

        val player = ExoPlayer.Builder(context)
            .setMediaSourceFactory(DefaultMediaSourceFactory(dataSourceFactory))
            .build()

        val mediaItemBuilder = MediaItem.Builder().setUri(playbackItem.url)
        if (playbackItem.url.contains(".m3u8", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_M3U8)
        } else if (playbackItem.url.contains(".mpd", ignoreCase = true)) {
            mediaItemBuilder.setMimeType(MimeTypes.APPLICATION_MPD)
        }
        player.setMediaItem(mediaItemBuilder.build())
        player.playWhenReady = true
        player.prepare()
        player
    }

    LaunchedEffect(exoPlayer, showStatsHud) {
        while (showStatsHud) {
            bufferedPercentage = exoPlayer.bufferedPercentage
            val vFmt = exoPlayer.videoFormat
            if (vFmt != null) {
                val br = if (vFmt.bitrate > 0) " • ${vFmt.bitrate / 1000} kbps" else ""
                videoCodecInfo = "${vFmt.sampleMimeType ?: "video"}$br"
            }
            val aFmt = exoPlayer.audioFormat
            if (aFmt != null) {
                audioCodecInfo = aFmt.sampleMimeType ?: "audio"
            }
            delay(1000L)
        }
    }

    DisposableEffect(exoPlayer) {
        val listener = object : Player.Listener {
            override fun onPlaybackStateChanged(playbackState: Int) {
                isBuffering = playbackState == Player.STATE_BUFFERING
                if (playbackState == Player.STATE_READY) {
                    playbackError = null
                }
            }

            override fun onVideoSizeChanged(videoSize: VideoSize) {
                if (videoSize.height > 0 && videoSize.width > 0) {
                    detectedVideoSize = "${videoSize.width}x${videoSize.height}"
                }
            }

            override fun onTracksChanged(tracks: Tracks) {
                val overrides = exoPlayer.trackSelectionParameters.overrides
                val hasVideoOverride = overrides.keys.any { it.type == C.TRACK_TYPE_VIDEO }
                val hasAudioOverride = overrides.keys.any { it.type == C.TRACK_TYPE_AUDIO }

                val vOpts = mutableListOf(
                    TrackOption(
                        label = "Auto (Adaptativo)",
                        trackType = C.TRACK_TYPE_VIDEO,
                        group = null,
                        trackIndex = -1,
                        isSelected = !hasVideoOverride
                    )
                )
                val aOpts = mutableListOf(
                    TrackOption(
                        label = "Audio predeterminado",
                        trackType = C.TRACK_TYPE_AUDIO,
                        group = null,
                        trackIndex = -1,
                        isSelected = !hasAudioOverride
                    )
                )

                tracks.groups.forEach { group ->
                    when (group.type) {
                        C.TRACK_TYPE_VIDEO -> {
                            for (i in 0 until group.length) {
                                if (group.isTrackSupported(i)) {
                                    val fmt = group.getTrackFormat(i)
                                    val resLabel = if (fmt.height > 0) "${fmt.height}p" else "Stream ${i + 1}"
                                    val bwLabel = if (fmt.bitrate > 0) " (${fmt.bitrate / 1000} kbps)" else ""
                                    vOpts.add(
                                        TrackOption(
                                            label = "$resLabel$bwLabel",
                                            trackType = C.TRACK_TYPE_VIDEO,
                                            group = group,
                                            trackIndex = i,
                                            isSelected = hasVideoOverride && group.isTrackSelected(i)
                                        )
                                    )
                                }
                            }
                        }
                        C.TRACK_TYPE_AUDIO -> {
                            for (i in 0 until group.length) {
                                if (group.isTrackSupported(i)) {
                                    val fmt = group.getTrackFormat(i)
                                    val lang = fmt.language?.uppercase() ?: "Pista ${i + 1}"
                                    val label = fmt.label?.takeIf { it.isNotBlank() } ?: lang
                                    aOpts.add(
                                        TrackOption(
                                            label = label,
                                            trackType = C.TRACK_TYPE_AUDIO,
                                            group = group,
                                            trackIndex = i,
                                            isSelected = hasAudioOverride && group.isTrackSelected(i)
                                        )
                                    )
                                }
                            }
                        }
                    }
                }
                videoTracks = vOpts
                audioTracks = aOpts
            }

            override fun onPlayerError(error: PlaybackException) {
                isBuffering = false
                playbackError = "No se pudo reproducir el canal (${error.errorCodeName}). Es posible que el servidor bloquee la región o el enlace esté temporalmente caído."
            }
        }
        exoPlayer.addListener(listener)

        val lifecycleObserver = LifecycleEventObserver { _, event ->
            val inPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                activity?.isInPictureInPictureMode == true
            } else false

            when (event) {
                Lifecycle.Event.ON_PAUSE -> if (!inPip) exoPlayer.pause()
                Lifecycle.Event.ON_RESUME -> exoPlayer.play()
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(lifecycleObserver)

        onDispose {
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            lifecycleOwner.lifecycle.removeObserver(lifecycleObserver)
            exoPlayer.removeListener(listener)
            exoPlayer.release()
        }
    }

    val isInPip = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
        activity?.isInPictureInPictureMode == true
    } else false

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(VexoraVoidBlack)
            .then(if (!isInPip) Modifier.statusBarsPadding() else Modifier)
            .testTag("media3_player_overlay")
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            if (!isInPip) {
                // Top Player Bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VexoraSurface.copy(alpha = 0.94f))
                        .padding(horizontal = 8.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(
                        onClick = onClose,
                        modifier = Modifier.testTag("player_back_btn")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                            contentDescription = "Volver de reproductor",
                            tint = VexoraTextPrimary
                        )
                    }

                    Column(modifier = Modifier.weight(1f)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (playbackItem.isLiveStream) {
                                Icon(
                                    imageVector = Icons.Filled.FiberManualRecord,
                                    contentDescription = null,
                                    tint = if (playbackError == null) VexoraStatusActive else VexoraStatusInactive,
                                    modifier = Modifier
                                        .size(10.dp)
                                        .alpha(if (playbackError == null) livePulseAlpha else 1f)
                                )
                                Spacer(Modifier.width(6.dp))
                            }
                            Text(
                                text = playbackItem.title,
                                style = MaterialTheme.typography.titleMedium,
                                color = VexoraTextPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        val resolutionTag = detectedVideoSize?.let { " • $it" } ?: ""
                        Text(
                            text = "${playbackItem.subtitle}$resolutionTag",
                            style = MaterialTheme.typography.labelMedium,
                            color = VexoraCyanGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (playbackQueue.size > 1) {
                        IconButton(onClick = onPreviousChannel) {
                            Icon(
                                imageVector = Icons.Filled.SkipPrevious,
                                contentDescription = "Canal anterior",
                                tint = VexoraTextPrimary
                            )
                        }
                        IconButton(onClick = onNextChannel) {
                            Icon(
                                imageVector = Icons.Filled.SkipNext,
                                contentDescription = "Canal siguiente",
                                tint = VexoraTextPrimary
                            )
                        }
                        IconButton(onClick = { showZappingDrawer = !showZappingDrawer; showQualityMenu = false }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.PlaylistPlay,
                                contentDescription = "Lista rápida de canales",
                                tint = if (showZappingDrawer) VexoraNeonViolet else VexoraTextPrimary
                            )
                        }
                    }

                    IconButton(onClick = { showQualityMenu = !showQualityMenu; showZappingDrawer = false }) {
                        Icon(
                            imageVector = Icons.Filled.Hd,
                            contentDescription = "Calidad y pistas de audio",
                            tint = if (showQualityMenu) VexoraCyanGlow else VexoraTextPrimary
                        )
                    }

                    IconButton(onClick = { showStatsHud = !showStatsHud }) {
                        Icon(
                            imageVector = Icons.Filled.Info,
                            contentDescription = "Telemetría de transmisión",
                            tint = if (showStatsHud) VexoraCyanGlow else VexoraTextPrimary
                        )
                    }

                    IconButton(onClick = {
                        isMuted = !isMuted
                        exoPlayer.volume = if (isMuted) 0f else 1f
                    }) {
                        Icon(
                            imageVector = if (isMuted) Icons.AutoMirrored.Filled.VolumeOff else Icons.AutoMirrored.Filled.VolumeUp,
                            contentDescription = if (isMuted) "Activar sonido" else "Silenciar",
                            tint = VexoraTextPrimary
                        )
                    }

                    IconButton(onClick = {
                        resizeMode = when (resizeMode) {
                            AspectRatioFrameLayout.RESIZE_MODE_FIT -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
                            AspectRatioFrameLayout.RESIZE_MODE_ZOOM -> AspectRatioFrameLayout.RESIZE_MODE_FILL
                            else -> AspectRatioFrameLayout.RESIZE_MODE_FIT
                        }
                    }) {
                        Icon(
                            imageVector = Icons.Filled.AspectRatio,
                            contentDescription = "Proporción de pantalla",
                            tint = VexoraTextPrimary
                        )
                    }

                    if (activity != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                        IconButton(onClick = {
                            runCatching {
                                val params = PictureInPictureParams.Builder()
                                    .setAspectRatio(Rational(16, 9))
                                    .build()
                                activity.enterPictureInPictureMode(params)
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Filled.PictureInPictureAlt,
                                contentDescription = "Modo Picture-in-Picture",
                                tint = VexoraTextPrimary
                            )
                        }
                    }

                    if (activity != null) {
                        IconButton(onClick = {
                            isLandscape = !isLandscape
                            activity.requestedOrientation = if (isLandscape) {
                                ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                            } else {
                                ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                            }
                        }) {
                            Icon(
                                imageVector = Icons.Filled.ScreenRotation,
                                contentDescription = "Girar pantalla",
                                tint = if (isLandscape) VexoraNeonViolet else VexoraTextPrimary
                            )
                        }
                    }
                }
            }

            // Video viewport + overlays
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .background(Color.Black),
                contentAlignment = Alignment.Center
            ) {
                AndroidView(
                    factory = { ctx ->
                        PlayerView(ctx).apply {
                            useController = !isInPip
                            keepScreenOn = true
                            layoutParams = ViewGroup.LayoutParams(
                                ViewGroup.LayoutParams.MATCH_PARENT,
                                ViewGroup.LayoutParams.MATCH_PARENT
                            )
                        }
                    },
                    update = { view ->
                        view.player = exoPlayer
                        view.resizeMode = resizeMode
                        view.useController = !isInPip
                    },
                    modifier = Modifier.fillMaxSize()
                )

                if (!isInPip) {
                    // Live Telemetry HUD
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showStatsHud,
                        modifier = Modifier
                            .align(Alignment.TopStart)
                            .padding(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(VexoraVoidBlack.copy(alpha = 0.84f))
                                .border(1.dp, VexoraCyanGlow.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                                .padding(12.dp)
                        ) {
                            Text(
                                text = "MEDIA3 TELEMETRY HUD",
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraCyanGlow,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Resolución: ${detectedVideoSize ?: "Detectando..."}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VexoraTextPrimary
                            )
                            Text(
                                text = "Video: ${videoCodecInfo ?: "N/A"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VexoraTextSecondary
                            )
                            Text(
                                text = "Audio: ${audioCodecInfo ?: "N/A"}",
                                style = MaterialTheme.typography.bodySmall,
                                color = VexoraTextSecondary
                            )
                            Text(
                                text = "Buffer: $bufferedPercentage%",
                                style = MaterialTheme.typography.bodySmall,
                                color = VexoraStatusActive
                            )
                        }
                    }

                    // Quality & Audio Track Selector Overlay
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showQualityMenu,
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(12.dp)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(260.dp)
                                .heightIn(max = 360.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(VexoraSurface.copy(alpha = 0.96f))
                                .border(1.2.dp, VexoraCardBorderBright, RoundedCornerShape(14.dp))
                                .verticalScroll(rememberScrollState())
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    text = "Calidad y Audio HLS",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VexoraTextPrimary
                                )
                                IconButton(onClick = { showQualityMenu = false }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cerrar calidad", tint = VexoraTextSecondary)
                                }
                            }

                            Text(
                                text = "VIDEO",
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraTextMuted
                            )
                            videoTracks.forEach { opt ->
                                TrackOptionRow(
                                    option = opt,
                                    onClick = {
                                        val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                        if (opt.group == null) {
                                            builder.clearOverridesOfType(C.TRACK_TYPE_VIDEO)
                                        } else {
                                            builder.setOverrideForType(
                                                TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex)
                                            )
                                        }
                                        exoPlayer.trackSelectionParameters = builder.build()
                                        showQualityMenu = false
                                    }
                                )
                            }

                            if (audioTracks.size > 1) {
                                Spacer(Modifier.height(6.dp))
                                HorizontalDivider(color = VexoraCardBorder)
                                Spacer(Modifier.height(6.dp))
                                Text(
                                    text = "AUDIO",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = VexoraTextMuted
                                )
                                audioTracks.forEach { opt ->
                                    TrackOptionRow(
                                        option = opt,
                                        onClick = {
                                            val builder = exoPlayer.trackSelectionParameters.buildUpon()
                                            if (opt.group == null) {
                                                builder.clearOverridesOfType(C.TRACK_TYPE_AUDIO)
                                            } else {
                                                builder.setOverrideForType(
                                                    TrackSelectionOverride(opt.group.mediaTrackGroup, opt.trackIndex)
                                                )
                                            }
                                            exoPlayer.trackSelectionParameters = builder.build()
                                            showQualityMenu = false
                                        }
                                    )
                                }
                            }
                        }
                    }

                    // Zapping Channel Drawer inside Player
                    androidx.compose.animation.AnimatedVisibility(
                        visible = showZappingDrawer,
                        modifier = Modifier.align(Alignment.CenterEnd)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(290.dp)
                                .fillMaxHeight()
                                .background(VexoraSurface.copy(alpha = 0.96f))
                                .border(1.dp, VexoraCardBorderBright)
                                .padding(12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = "Zapping (${playbackQueue.size})",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = VexoraTextPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(onClick = { showZappingDrawer = false }) {
                                    Icon(Icons.Filled.Close, contentDescription = "Cerrar zapping", tint = VexoraTextSecondary)
                                }
                            }
                            LazyColumn(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                itemsIndexed(playbackQueue) { idx, qItem ->
                                    val isCurrent = idx == currentIndex
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(if (isCurrent) VexoraNeonViolet.copy(alpha = 0.25f) else VexoraSurfaceElevated)
                                            .border(
                                                1.dp,
                                                if (isCurrent) VexoraNeonViolet else VexoraCardBorder,
                                                RoundedCornerShape(10.dp)
                                            )
                                            .clickable {
                                                onSelectQueueIndex(idx)
                                                showZappingDrawer = false
                                            }
                                            .padding(10.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(
                                                text = qItem.title,
                                                style = MaterialTheme.typography.labelLarge,
                                                color = VexoraTextPrimary,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            Text(
                                                text = qItem.subtitle,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = VexoraTextSecondary,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                if (isBuffering && playbackError == null) {
                    Surface(
                        color = VexoraVoidBlack.copy(alpha = 0.78f),
                        shape = RoundedCornerShape(16.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, VexoraNeonViolet)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 18.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            CircularProgressIndicator(
                                color = VexoraNeonViolet,
                                strokeWidth = 2.5.dp,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(12.dp))
                            Text(
                                text = "Cargando stream con Media3...",
                                style = MaterialTheme.typography.titleSmall,
                                color = VexoraTextPrimary
                            )
                        }
                    }
                }

                if (playbackError != null && !isInPip) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth(0.86f)
                            .clip(RoundedCornerShape(20.dp))
                            .background(VexoraSurface.copy(alpha = 0.95f))
                            .border(1.5.dp, VexoraStatusInactive, RoundedCornerShape(20.dp))
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ErrorOutline,
                            contentDescription = null,
                            tint = VexoraStatusInactive,
                            modifier = Modifier.size(40.dp)
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Error de reproducción",
                            style = MaterialTheme.typography.titleLarge,
                            color = VexoraTextPrimary
                        )
                        Spacer(Modifier.height(6.dp))
                        Text(
                            text = playbackError!!,
                            style = MaterialTheme.typography.bodyMedium,
                            color = VexoraTextSecondary
                        )
                        Spacer(Modifier.height(14.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            NeonGlowButton(
                                text = "REINTENTAR",
                                icon = Icons.Filled.Refresh,
                                onClick = {
                                    playbackError = null
                                    isBuffering = true
                                    retryTrigger++
                                }
                            )
                            if (playbackQueue.size > 1) {
                                NeonGlowButton(
                                    text = "SIGUIENTE CANAL",
                                    icon = Icons.Filled.SkipNext,
                                    onClick = onNextChannel
                                )
                            }
                        }
                    }
                }
            }

            if (!isInPip) {
                // Bottom stream URL & source page URL footer
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(VexoraSurface)
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = playbackItem.url,
                            style = MaterialTheme.typography.bodySmall,
                            color = VexoraCyanGlow,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (!playbackItem.pageUrl.isNullOrBlank() && playbackItem.pageUrl != playbackItem.url) {
                            Text(
                                text = "Página: ${playbackItem.pageUrl}",
                                style = MaterialTheme.typography.labelSmall,
                                color = VexoraTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    IconButton(onClick = { onCopyUrl(playbackItem.url) }) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copiar URL del video",
                            tint = VexoraCyanGlow
                        )
                    }
                    if (!playbackItem.pageUrl.isNullOrBlank() && playbackItem.pageUrl != playbackItem.url) {
                        IconButton(onClick = { onOpenPageUrl(playbackItem.pageUrl) }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.OpenInNew,
                                contentDescription = "Abrir página de origen",
                                tint = VexoraNeonViolet
                            )
                        }
                    }
                    Spacer(Modifier.width(4.dp))
                    Surface(
                        color = VexoraNeonViolet.copy(alpha = 0.2f),
                        shape = CircleShape,
                        border = androidx.compose.foundation.BorderStroke(1.dp, VexoraCardBorderBright)
                    ) {
                        Text(
                            text = if (playbackQueue.size > 1) "Canal ${currentIndex + 1}/${playbackQueue.size} • Media3" else "AndroidX Media3",
                            style = MaterialTheme.typography.labelSmall,
                            color = VexoraTextPrimary,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun TrackOptionRow(
    option: TrackOption,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = option.label,
            style = MaterialTheme.typography.bodyMedium,
            color = if (option.isSelected) VexoraCyanGlow else VexoraTextPrimary,
            modifier = Modifier.weight(1f)
        )
        if (option.isSelected) {
            Icon(
                imageVector = Icons.Filled.Check,
                contentDescription = "Seleccionado",
                tint = VexoraCyanGlow,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}
