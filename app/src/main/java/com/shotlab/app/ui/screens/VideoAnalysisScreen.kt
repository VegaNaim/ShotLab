package com.shotlab.app.ui.screens

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.MediaStore
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SkipPrevious
import androidx.compose.material.icons.rounded.SlowMotionVideo
import androidx.compose.material.icons.rounded.SportsSoccer
import androidx.compose.material.icons.rounded.StayCurrentLandscape
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.VideoLibrary
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackParameters
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.ui.PlayerView
import com.shotlab.app.R
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.utils.ShareCardGenerator
import com.shotlab.app.ui.utils.rememberShotLabHaptics
import com.shotlab.app.ui.viewmodel.ReferenceScale
import com.shotlab.app.ui.viewmodel.VideoAnalysisUiState
import com.shotlab.app.ui.viewmodel.VideoShotEstimate
import com.shotlab.app.ui.viewmodel.VideoWizardStep
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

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
    onPreviousStep: () -> Unit,
    onProceedToTrack: () -> Unit,
    onFinishTracking: () -> Unit,
    onResetStepPoints: () -> Unit,
    onMeasureAnother: () -> Unit,
    onSendToSimulator: () -> Unit,
    onOpenDataAnalysis: () -> Unit,
    onNavigateToGuide: () -> Unit
) {
    val context = LocalContext.current
    val haptics = rememberShotLabHaptics()
    val extendedColors = ShotLabTheme.extendedColors
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val videoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri: Uri? ->
        if (uri != null) {
            onVideoSelected(uri)
        }
    }

    val recordVideoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val recordedUri = result.data?.data
            if (recordedUri != null) {
                onVideoSelected(recordedUri)
            }
        }
    }

    val exoPlayer = remember { ExoPlayer.Builder(context).build() }
    DisposableEffect(exoPlayer) {
        onDispose { exoPlayer.release() }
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
                            if (videoState.step == VideoWizardStep.STEP_1_PICK_VIDEO) {
                                onNavigateBack()
                            } else {
                                onPreviousStep()
                            }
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
        snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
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
            // Wizard progress header (Steps 1-3)
            if (videoState.step != VideoWizardStep.RESULT) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = stringResource(
                            id = R.string.wizard_step_badge,
                            videoState.step.stepNumber
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    LinearProgressIndicator(
                        progress = { videoState.step.stepNumber / 3f },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(50))
                    )
                }
            }

            when (videoState.step) {
                VideoWizardStep.STEP_1_PICK_VIDEO -> {
                    Step1PickOrRecordContent(
                        onRecordClick = {
                            haptics.buttonClick()
                            runCatching {
                                recordVideoLauncher.launch(Intent(MediaStore.ACTION_VIDEO_CAPTURE))
                            }.onFailure {
                                scope.launch {
                                    snackbarHostState.showSnackbar(
                                        context.getString(R.string.wizard_camera_error)
                                    )
                                }
                            }
                        },
                        onPickGalleryClick = {
                            haptics.buttonClick()
                            videoPickerLauncher.launch(
                                PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.VideoOnly)
                            )
                        }
                    )
                }

                VideoWizardStep.STEP_2_CALIBRATE,
                VideoWizardStep.STEP_3_TRACK_BALL -> {
                    // 16:9 Interactive Video + Frame Canvas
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

                                // Reference segment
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

                                // Tracked ball polyline & points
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

                    // Playback & frame precision controls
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
                                .padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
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

                    // Step-specific card
                    if (videoState.step == VideoWizardStep.STEP_2_CALIBRATE) {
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
                                        text = stringResource(id = R.string.wizard_step2_title),
                                        style = MaterialTheme.typography.titleMedium,
                                        modifier = Modifier.weight(1f)
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            onResetStepPoints()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = stringResource(id = R.string.video_reset_points)
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(id = R.string.wizard_step2_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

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

                                if (videoState.refPoint1 != null && videoState.refPoint2 != null) {
                                    Button(
                                        onClick = {
                                            haptics.confirm()
                                            onProceedToTrack()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(48.dp),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(text = stringResource(id = R.string.wizard_btn_next_step))
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Icon(
                                            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                            contentDescription = null
                                        )
                                    }
                                }
                            }
                        }
                    } else {
                        // STEP 3: Auto-advancing ball tracking + smart 5-8 limit banner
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
                                            id = R.string.wizard_step3_title,
                                            videoState.ballPoints.size,
                                            VideoAnalysisUiState.AUTO_FINISH_POINTS
                                        ),
                                        style = MaterialTheme.typography.titleMedium
                                    )
                                    IconButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            onResetStepPoints()
                                        }
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Refresh,
                                            contentDescription = stringResource(id = R.string.video_reset_points)
                                        )
                                    }
                                }

                                Text(
                                    text = stringResource(id = R.string.wizard_step3_desc),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )

                                if (videoState.errorMessageResId != null) {
                                    Text(
                                        text = stringResource(id = videoState.errorMessageResId),
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.error
                                    )
                                }

                                // Smart banner at 5+ points (or secondary finish button at 2-4 points)
                                AnimatedVisibility(
                                    visible = videoState.ballPoints.size >= VideoAnalysisUiState.RECOMMENDED_MIN_POINTS
                                ) {
                                    Button(
                                        onClick = {
                                            haptics.confirm()
                                            onFinishTracking()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(52.dp),
                                        shape = RoundedCornerShape(16.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.CheckCircle,
                                            contentDescription = null
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = stringResource(id = R.string.wizard_ready_banner),
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                    }
                                }

                                if (videoState.ballPoints.size in 2 until VideoAnalysisUiState.RECOMMENDED_MIN_POINTS) {
                                    FilledTonalButton(
                                        onClick = {
                                            haptics.buttonClick()
                                            onFinishTracking()
                                        },
                                        modifier = Modifier.fillMaxWidth(),
                                        shape = RoundedCornerShape(14.dp)
                                    ) {
                                        Text(text = stringResource(id = R.string.wizard_btn_next_step))
                                    }
                                }
                            }
                        }
                    }
                }

                VideoWizardStep.RESULT -> {
                    val estimate = videoState.estimate
                    if (estimate != null) {
                        ResultSummaryCard(
                            estimate = estimate,
                            onMeasureAnother = {
                                haptics.buttonClick()
                                onMeasureAnother()
                            },
                            onShareResult = {
                                haptics.confirm()
                                scope.launch {
                                    val shared = ShareCardGenerator.generateAndShare(
                                        context = context,
                                        speedKmh = estimate.speedKmh,
                                        forceN = estimate.estimatedForceN,
                                        angleDeg = estimate.angleDeg,
                                        isNewRecord = estimate.isNewRecord
                                    )
                                    if (!shared) {
                                        snackbarHostState.showSnackbar(
                                            context.getString(R.string.share_card_error)
                                        )
                                    }
                                }
                            },
                            onSaveAndOpenSimulator = {
                                haptics.confirm()
                                onSendToSimulator()
                            },
                            onOpenAdvancedData = {
                                haptics.buttonClick()
                                onOpenDataAnalysis()
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun Step1PickOrRecordContent(
    onRecordClick: () -> Unit,
    onPickGalleryClick: () -> Unit
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Text(
            text = stringResource(id = R.string.wizard_step1_title),
            style = MaterialTheme.typography.headlineSmall
        )

        Button(
            onClick = onPickGalleryClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(imageVector = Icons.Rounded.VideoLibrary, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(id = R.string.wizard_step1_gallery),
                style = MaterialTheme.typography.titleMedium
            )
        }

        FilledTonalButton(
            onClick = onRecordClick,
            modifier = Modifier
                .fillMaxWidth()
                .height(60.dp),
            shape = RoundedCornerShape(18.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Videocam, contentDescription = null)
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(id = R.string.wizard_step1_record),
                style = MaterialTheme.typography.titleMedium
            )
        }

        // Visual mini-guide card
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = stringResource(id = R.string.wizard_tips_title),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.primary
                )
                FilmingTipRow(
                    icon = Icons.Rounded.SportsSoccer,
                    text = stringResource(id = R.string.wizard_tip_steady)
                )
                FilmingTipRow(
                    icon = Icons.Rounded.StayCurrentLandscape,
                    text = stringResource(id = R.string.wizard_tip_side)
                )
                FilmingTipRow(
                    icon = Icons.Rounded.SlowMotionVideo,
                    text = stringResource(id = R.string.wizard_tip_slowmo)
                )
            }
        }
    }
}

@Composable
private fun FilmingTipRow(icon: ImageVector, text: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(22.dp)
        )
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun ResultSummaryCard(
    estimate: VideoShotEstimate,
    onMeasureAnother: () -> Unit,
    onShareResult: () -> Unit,
    onSaveAndOpenSimulator: () -> Unit,
    onOpenAdvancedData: () -> Unit
) {
    val haptics = rememberShotLabHaptics()
    val badgeScale by animateFloatAsState(
        targetValue = if (estimate.isNewRecord) 1f else 0.8f,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessLow
        ),
        label = "record_badge_scale"
    )

    LaunchedEffect(estimate.isNewRecord) {
        if (estimate.isNewRecord) {
            haptics.confirm()
        }
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        ElevatedCard(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(28.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 24.dp, vertical = 28.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                if (estimate.isNewRecord) {
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.tertiaryContainer,
                        modifier = Modifier.scale(badgeScale)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.EmojiEvents,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.size(18.dp)
                            )
                            Text(
                                text = stringResource(id = R.string.result_new_record),
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.onTertiaryContainer
                            )
                        }
                    }
                }

                // Giant protagonist speed figure
                Text(
                    text = stringResource(id = R.string.result_hero_kmh, estimate.speedKmh),
                    style = MaterialTheme.typography.headlineSmall.copy(
                        fontSize = 84.sp,
                        lineHeight = 88.sp,
                        fontWeight = FontWeight.ExtraBold
                    ),
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(id = R.string.result_unit_kmh_label),
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Spacer(modifier = Modifier.height(6.dp))

                // Clean secondary metrics: Potencia & Ángulo
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(id = R.string.stat_force_label),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(id = R.string.unit_newton, estimate.estimatedForceN),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(id = R.string.video_result_angle),
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = stringResource(id = R.string.unit_degrees, estimate.angleDeg),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }

        // Primary actions
        Button(
            onClick = onShareResult,
            modifier = Modifier
                .fillMaxWidth()
                .height(54.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Share, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = stringResource(id = R.string.result_btn_share),
                style = MaterialTheme.typography.titleSmall
            )
        }

        FilledTonalButton(
            onClick = onSaveAndOpenSimulator,
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Tune, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(id = R.string.result_btn_save_simulator))
        }

        OutlinedButton(
            onClick = onMeasureAnother,
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(14.dp)
        ) {
            Icon(imageVector = Icons.Rounded.Videocam, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text(text = stringResource(id = R.string.result_btn_measure_another))
        }

        // Discreet advanced data button (keeps charts/table/CSV out of the way)
        TextButton(onClick = onOpenAdvancedData) {
            Icon(
                imageVector = Icons.Rounded.Analytics,
                contentDescription = null,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(text = stringResource(id = R.string.result_btn_advanced_data))
        }
    }
}
