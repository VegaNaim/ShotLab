package com.shotlab.app.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.shotlab.app.R
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.utils.rememberShotLabHaptics
import com.shotlab.app.ui.viewmodel.ReferenceScale
import com.shotlab.app.ui.viewmodel.VideoAnalysisStep
import com.shotlab.app.ui.viewmodel.VideoAnalysisUiState
import kotlinx.coroutines.delay

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VideoAnalysisScreen(
    videoState: VideoAnalysisUiState,
    onNavigateBack: () -> Unit,
    onVideoSelected: (Uri) -> Unit,
    onPlayingChanged: (Boolean) -> Unit,
    onPlaybackSpeedChanged: (Float) -> Unit,
    onPlayerPositionSync: (Long) -> Unit,
    onStepFrame: (Int) -> Unit,
    onSeekFrame: (Long) -> Unit,
    onReferenceScaleChanged: (ReferenceScale) -> Unit,
    onOverlayTap: (Float, Float, Float, Float) -> Unit,
    onProceedToScale: () -> Unit,
    onResetPoints: () -> Unit,
    onSendToSimulator: () -> Unit,
    onOpenDataAnalysis: () -> Unit,
    onNavigateToGuide: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberShotLabHaptics()
    val extendedColors = ShotLabTheme.extendedColors

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onVideoSelected(uri)
        }
    }

    val exoPlayer = remember {
        ExoPlayer.Builder(context).build()
    }

    DisposableEffect(exoPlayer) {
        onDispose {
            exoPlayer.release()
        }
    }

    LaunchedEffect(videoState.videoUri) {
        val uri = videoState.videoUri
        if (uri != null) {
            exoPlayer.setMediaItem(MediaItem.fromUri(uri))
            exoPlayer.prepare()
            exoPlayer.playWhenReady = false
        }
    }

    LaunchedEffect(videoState.playbackSpeed) {
        exoPlayer.playbackParameters = PlaybackParameters(videoState.playbackSpeed)
    }

    LaunchedEffect(videoState.isPlaying) {
        exoPlayer.playWhenReady = videoState.isPlaying
        if (videoState.isPlaying) {
            while (true) {
                onPlayerPositionSync(exoPlayer.currentPosition.coerceAtLeast(0L))
                if (exoPlayer.playbackState == ExoPlayer.STATE_ENDED) {
                    onPlayingChanged(false)
                    break
                }
                delay(50L)
            }
        }
    }

    LaunchedEffect(videoState.currentPositionMs, videoState.isPlaying) {
        if (!videoState.isPlaying && videoState.videoUri != null) {
            exoPlayer.seekTo(videoState.currentPositionMs)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.screen_video_title),
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = {
                            haptics.buttonClick()
                            onNavigateBack()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(id = R.string.nav_back)
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = {
                            haptics.buttonClick()
                            onNavigateToGuide()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.HelpOutline,
                            contentDescription = stringResource(id = R.string.nav_guide)
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            // 16:9 Video / Frame container with Tracker-style multi-point touch overlay
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = extendedColors.videoBackdrop
                )
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(20.dp))
                        .background(extendedColors.videoBackdrop),
                    contentAlignment = Alignment.Center
                ) {
                    if (videoState.videoUri == null) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.VideoLibrary,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(44.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.video_empty_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onPrimary,
                                textAlign = TextAlign.Center
                            )
                            Text(
                                text = stringResource(id = R.string.video_empty_subtitle),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center
                            )
                        }
                    } else {
                        AndroidView(
                            factory = { ctx ->
                                PlayerView(ctx).apply {
                                    player = exoPlayer
                                    useController = false
                                }
                            },
                            modifier = Modifier.fillMaxSize()
                        )

                        val frameBitmap = videoState.extractedFrame
                        if (!videoState.isPlaying && frameBitmap != null) {
                            Image(
                                bitmap = frameBitmap.asImageBitmap(),
                                contentDescription = null,
                                contentScale = ContentScale.Fit,
                                modifier = Modifier.fillMaxSize()
                            )
                        }

                        Canvas(
                            modifier = Modifier
                                .fillMaxSize()
                                .pointerInput(videoState.step, videoState.currentPositionMs) {
                                    detectTapGestures { offset ->
                                        if (size.width > 0 && size.height > 0) {
                                            haptics.confirm()
                                            onOverlayTap(
                                                offset.x / size.width.toFloat(),
                                                offset.y / size.height.toFloat(),
                                                size.width.toFloat(),
                                                size.height.toFloat()
                                            )
                                        }
                                    }
                                }
                        ) {
                            val tracked = videoState.ballPoints
                            val r1 = videoState.refPoint1
                            val r2 = videoState.refPoint2

                            // Draw connected measured curve across all tracked frames
                            if (tracked.size >= 2) {
                                val curvePath = Path().apply {
                                    tracked.forEachIndexed { idx, pt ->
                                        val px = pt.xFraction * size.width
                                        val py = pt.yFraction * size.height
                                        if (idx == 0) moveTo(px, py) else lineTo(px, py)
                                    }
                                }
                                drawPath(
                                    path = curvePath,
                                    color = extendedColors.overlayPointPrimary,
                                    style = Stroke(
                                        width = 2.8.dp.toPx(),
                                        cap = StrokeCap.Round,
                                        join = StrokeJoin.Round
                                    )
                                )
                            }

                            // Draw subtle automatic (0,0) crosshair on the first point
                            tracked.firstOrNull()?.let { origin ->
                                val ox = origin.xFraction * size.width
                                val oy = origin.yFraction * size.height
                                val axisLen = 20.dp.toPx()
                                drawLine(
                                    color = extendedColors.overlayPointPrimary.copy(alpha = 0.7f),
                                    start = Offset(ox - axisLen * 0.4f, oy),
                                    end = Offset(ox + axisLen, oy),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                                drawLine(
                                    color = extendedColors.overlayPointPrimary.copy(alpha = 0.7f),
                                    start = Offset(ox, oy + axisLen * 0.4f),
                                    end = Offset(ox, oy - axisLen),
                                    strokeWidth = 1.5.dp.toPx()
                                )
                            }

                            // Draw each tracked ball marker
                            tracked.forEachIndexed { idx, point ->
                                val color = if (idx == 0) {
                                    extendedColors.overlayPointPrimary
                                } else {
                                    extendedColors.overlayPointSecondary
                                }
                                val center = Offset(
                                    point.xFraction * size.width,
                                    point.yFraction * size.height
                                )
                                drawCircle(
                                    color = color.copy(alpha = 0.25f),
                                    radius = 12.dp.toPx(),
                                    center = center
                                )
                                drawCircle(
                                    color = color,
                                    radius = 6.dp.toPx(),
                                    center = center,
                                    style = Stroke(width = 2.dp.toPx())
                                )
                                drawCircle(
                                    color = color,
                                    radius = 2.dp.toPx(),
                                    center = center
                                )
                            }

                            // Draw reference scale segment & endpoints
                            if (r1 != null && r2 != null) {
                                drawLine(
                                    color = extendedColors.overlayReference,
                                    start = Offset(r1.xFraction * size.width, r1.yFraction * size.height),
                                    end = Offset(r2.xFraction * size.width, r2.yFraction * size.height),
                                    strokeWidth = 3.dp.toPx(),
                                    cap = StrokeCap.Round
                                )
                            }
                            listOfNotNull(r1, r2).forEach { point ->
                                val center = Offset(
                                    point.xFraction * size.width,
                                    point.yFraction * size.height
                                )
                                drawCircle(
                                    color = extendedColors.overlayReference.copy(alpha = 0.25f),
                                    radius = 14.dp.toPx(),
                                    center = center
                                )
                                drawCircle(
                                    color = extendedColors.overlayReference,
                                    radius = 6.5.dp.toPx(),
                                    center = center,
                                    style = Stroke(width = 2.2.dp.toPx())
                                )
                            }
                        }

                        if (videoState.ballPoints.isNotEmpty()) {
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f),
                                modifier = Modifier
                                    .align(Alignment.TopStart)
                                    .padding(10.dp)
                            ) {
                                Text(
                                    text = stringResource(id = R.string.video_tracker_origin_badge),
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                )
                            }
                        }

                        if (videoState.isExtractingFrame) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.85f)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp
                                    )
                                    Text(
                                        text = stringResource(id = R.string.video_extracting_frame),
                                        style = MaterialTheme.typography.labelMedium
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // Pick or change video button
            Button(
                onClick = {
                    haptics.buttonClick()
                    videoPickerLauncher.launch(
                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                    )
                },
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(14.dp)
            ) {
                Icon(imageVector = Icons.Rounded.VideoLibrary, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(
                        id = if (videoState.videoUri == null) {
                            R.string.video_pick_button
                        } else {
                            R.string.video_change_button
                        }
                    )
                )
            }

            if (videoState.videoUri != null) {
                // Playback, slow-motion & frame precision controls
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.video_frame_time,
                                    videoState.currentPositionMs / 1000.0
                                ),
                                style = MaterialTheme.typography.titleSmall
                            )
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf(
                                    1f to R.string.video_speed_1x,
                                    0.5f to R.string.video_speed_half,
                                    0.25f to R.string.video_speed_quarter
                                ).forEach { (speed, labelRes) ->
                                    FilterChip(
                                        selected = videoState.playbackSpeed == speed,
                                        onClick = {
                                            haptics.lightTap()
                                            onPlaybackSpeedChanged(speed)
                                        },
                                        label = { Text(text = stringResource(id = labelRes)) }
                                    )
                                }
                            }
                        }

                        if (videoState.durationMs > 0L) {
                            Slider(
                                value = videoState.currentPositionMs.toFloat(),
                                onValueChange = {
                                    haptics.sliderTick()
                                    onSeekFrame(it.toLong())
                                },
                                valueRange = 0f..videoState.durationMs.toFloat(),
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.buttonClick()
                                    onStepFrame(-1)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(imageVector = Icons.Rounded.SkipPrevious, contentDescription = null)
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = stringResource(id = R.string.video_prev_frame))
                            }

                            Button(
                                onClick = {
                                    haptics.buttonClick()
                                    onPlayingChanged(!videoState.isPlaying)
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = if (videoState.isPlaying) {
                                        Icons.Rounded.Pause
                                    } else {
                                        Icons.Rounded.PlayArrow
                                    },
                                    contentDescription = stringResource(
                                        id = if (videoState.isPlaying) R.string.video_pause else R.string.video_play
                                    )
                                )
                            }

                            OutlinedButton(
                                onClick = {
                                    haptics.buttonClick()
                                    onStepFrame(1)
                                },
                                modifier = Modifier.weight(1f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(text = stringResource(id = R.string.video_next_frame))
                                Spacer(modifier = Modifier.width(4.dp))
                                Icon(imageVector = Icons.Rounded.SkipNext, contentDescription = null)
                            }
                        }
                    }
                }

                // Guided multi-point Tracker instructions & reference selector
                ElevatedCard(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.elevatedCardColors(
                        containerColor = MaterialTheme.colorScheme.surface
                    )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = stringResource(
                                    id = R.string.video_step_indicator,
                                    videoState.step.stepNumber
                                ),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary
                            )
                            OutlinedButton(
                                onClick = {
                                    haptics.buttonClick()
                                    onResetPoints()
                                },
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Refresh,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(text = stringResource(id = R.string.video_reset_points))
                            }
                        }

                        val (stepTitle, stepDesc) = when (videoState.step) {
                            VideoAnalysisStep.TRACK_BALL ->
                                stringResource(
                                    id = R.string.video_tracker_step_ball_title,
                                    videoState.ballPoints.size
                                ) to stringResource(id = R.string.video_tracker_step_ball_desc)

                            VideoAnalysisStep.MARK_REF_FIRST,
                            VideoAnalysisStep.MARK_REF_SECOND ->
                                stringResource(id = R.string.video_step_3_title) to
                                    stringResource(
                                        id = R.string.video_step_3_desc,
                                        stringResource(id = videoState.referenceScale.labelRes)
                                    )

                            VideoAnalysisStep.COMPLETED ->
                                stringResource(id = R.string.video_step_done_title) to
                                    stringResource(id = R.string.video_step_done_desc)
                        }

                        Text(
                            text = stepTitle,
                            style = MaterialTheme.typography.titleMedium
                        )
                        Text(
                            text = stepDesc,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )

                        if (videoState.step == VideoAnalysisStep.TRACK_BALL && videoState.ballPoints.size >= 2) {
                            FilledTonalButton(
                                onClick = {
                                    haptics.buttonClick()
                                    onProceedToScale()
                                },
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Straighten,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(text = stringResource(id = R.string.video_tracker_finish_points))
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ReferenceScale.entries.forEach { scale ->
                                FilterChip(
                                    selected = videoState.referenceScale == scale,
                                    onClick = {
                                        haptics.lightTap()
                                        onReferenceScaleChanged(scale)
                                    },
                                    label = { Text(text = stringResource(id = scale.labelRes)) }
                                )
                            }
                        }

                        if (videoState.errorMessageResId != null) {
                            Text(
                                text = stringResource(id = videoState.errorMessageResId),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }

                // Computed results card + Send to Simulator & Open Data Analysis
                val estimate = videoState.estimate
                if (estimate != null) {
                    ElevatedCard(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.elevatedCardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f)
                        )
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            Text(
                                text = stringResource(id = R.string.video_result_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                VideoMetricItem(
                                    label = stringResource(id = R.string.video_result_speed_ms),
                                    value = stringResource(id = R.string.unit_ms, estimate.velocityMs)
                                )
                                VideoMetricItem(
                                    label = stringResource(id = R.string.video_result_speed_kmh),
                                    value = stringResource(id = R.string.unit_kmh, estimate.speedKmh)
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                VideoMetricItem(
                                    label = stringResource(id = R.string.video_result_angle),
                                    value = stringResource(id = R.string.unit_degrees, estimate.angleDeg)
                                )
                                VideoMetricItem(
                                    label = stringResource(id = R.string.video_result_force),
                                    value = stringResource(id = R.string.unit_newton, estimate.estimatedForceN)
                                )
                            }

                            FilledTonalButton(
                                onClick = {
                                    haptics.buttonClick()
                                    onOpenDataAnalysis()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Analytics,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(id = R.string.video_view_data_charts))
                            }

                            Button(
                                onClick = {
                                    haptics.confirm()
                                    onSendToSimulator()
                                },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp),
                                shape = RoundedCornerShape(14.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Send,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(text = stringResource(id = R.string.video_send_to_simulator))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun VideoMetricItem(
    label: String,
    value: String
) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}
