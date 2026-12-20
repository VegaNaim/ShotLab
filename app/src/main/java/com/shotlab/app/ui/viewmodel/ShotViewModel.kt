package com.shotlab.app.ui.viewmodel

import android.app.Application
import android.content.Context
import android.graphics.Bitmap
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.annotation.StringRes
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.shotlab.app.R
import com.shotlab.app.data.ShotDatabase
import com.shotlab.app.data.ShotEntity
import com.shotlab.app.physics.KinematicsAnalyzer
import com.shotlab.app.physics.KinematicsRow
import com.shotlab.app.physics.MeasuredPosition
import com.shotlab.app.physics.SamplingInterval
import com.shotlab.app.physics.ShotParameters
import com.shotlab.app.physics.ShotPhysicsEngine
import com.shotlab.app.physics.ShotResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.hypot
import kotlin.math.roundToLong

enum class ReferenceScale(val lengthMeters: Double, @StringRes val labelRes: Int) {
    BALL_DIAMETER(0.22, R.string.wizard_cal_ball),
    GOAL_WIDTH(7.32, R.string.wizard_cal_goal)
}

enum class VideoWizardStep(val stepNumber: Int) {
    STEP_1_PICK_VIDEO(1),
    STEP_2_CALIBRATE(2),
    STEP_3_TRACK_BALL(3),
    RESULT(3)
}

data class OverlayPoint(
    val xFraction: Float,
    val yFraction: Float,
    val containerWidthPx: Float,
    val containerHeightPx: Float,
    val timestampMs: Long
) {
    val xPx: Float get() = xFraction * containerWidthPx
    val yPx: Float get() = yFraction * containerHeightPx
}

data class VideoShotEstimate(
    val velocityMs: Double,
    val speedKmh: Double,
    val angleDeg: Double,
    val estimatedForceN: Double,
    val isNewRecord: Boolean
)

data class VideoAnalysisUiState(
    val videoUri: Uri? = null,
    val durationMs: Long = 0L,
    val frameRateFps: Double = 30.0,
    val currentPositionMs: Long = 0L,
    val playbackSpeed: Float = 1f,
    val isPlaying: Boolean = false,
    val extractedFrame: Bitmap? = null,
    val isExtractingFrame: Boolean = false,
    val referenceScale: ReferenceScale = ReferenceScale.BALL_DIAMETER,
    val step: VideoWizardStep = VideoWizardStep.STEP_1_PICK_VIDEO,
    val ballPoints: List<OverlayPoint> = emptyList(),
    val refPoint1: OverlayPoint? = null,
    val refPoint2: OverlayPoint? = null,
    val estimate: VideoShotEstimate? = null,
    val measuredRows: List<KinematicsRow> = emptyList(),
    val projectedResult: ShotResult? = null,
    @StringRes val errorMessageResId: Int? = null
) {
    companion object {
        const val RECOMMENDED_MIN_POINTS = 5
        const val AUTO_FINISH_POINTS = 8
    }
}

data class DataAnalysisUiState(
    val rawRows: List<KinematicsRow> = emptyList(),
    val displayedRows: List<KinematicsRow> = emptyList(),
    val comparisonRows: List<KinematicsRow> = emptyList(),
    val samplingInterval: SamplingInterval = SamplingInterval.STEP_0_05,
    val selectedIndex: Int? = null,
    val isVideoComparison: Boolean = false
)

data class ShotUiState(
    val parameters: ShotParameters = ShotParameters(),
    val currentResult: ShotResult = ShotPhysicsEngine.simulate(ShotParameters()),
    val animationKey: Int = 0,
    val ghostResult: ShotResult? = null,
    val ghostLabel: String? = null,
    val history: List<ShotEntity> = emptyList(),
    val topRecord: ShotEntity? = null,
    @StringRes val snackbarMessageResId: Int? = null,
    val videoState: VideoAnalysisUiState = VideoAnalysisUiState(),
    val dataState: DataAnalysisUiState = DataAnalysisUiState(),
    val shouldShowOnboardingGuide: Boolean = false
)

class ShotViewModel(application: Application) : AndroidViewModel(application) {

    private val prefs = application.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val shotDao = ShotDatabase.getInstance(application).shotDao()

    private val _uiState = MutableStateFlow(
        ShotUiState(
            shouldShowOnboardingGuide = !prefs.getBoolean(KEY_GUIDE_SEEN, false)
        )
    )
    val uiState: StateFlow<ShotUiState> = _uiState.asStateFlow()

    private var simulationJob: Job? = null
    private var frameExtractJob: Job? = null

    init {
        observeDatabase()
    }

    fun markGuideSeen() {
        prefs.edit().putBoolean(KEY_GUIDE_SEEN, true).apply()
        _uiState.update { it.copy(shouldShowOnboardingGuide = false) }
    }

    private fun observeDatabase() {
        viewModelScope.launch(Dispatchers.IO) {
            shotDao.observeHistory().collect { shots ->
                _uiState.update { it.copy(history = shots) }
            }
        }
        viewModelScope.launch(Dispatchers.IO) {
            shotDao.observeTopRecord().collect { record ->
                _uiState.update { it.copy(topRecord = record) }
            }
        }
    }

    fun updateParameters(transform: (ShotParameters) -> ShotParameters) {
        val updatedParams = transform(_uiState.value.parameters)
        _uiState.update { it.copy(parameters = updatedParams) }
        recomputeSimulation(updatedParams, triggerAnimation = false, saveToHistory = false)
    }

    fun applyPreset(params: ShotParameters) {
        _uiState.update { it.copy(parameters = params) }
        recomputeSimulation(params, triggerAnimation = true, saveToHistory = false)
    }

    fun simulateAndSave(label: String? = null) {
        val params = _uiState.value.parameters
        recomputeSimulation(params, triggerAnimation = true, saveToHistory = true, label = label)
    }

    fun resetSimulator() {
        val defaults = ShotParameters()
        _uiState.update {
            it.copy(
                parameters = defaults,
                ghostResult = null,
                ghostLabel = null
            )
        }
        recomputeSimulation(defaults, triggerAnimation = false, saveToHistory = false)
    }

    fun clearComparison() {
        _uiState.update { it.copy(ghostResult = null, ghostLabel = null) }
    }

    fun compareWithTopRecord() {
        val record = _uiState.value.topRecord
        if (record == null) {
            _uiState.update { it.copy(snackbarMessageResId = R.string.no_record_snackbar) }
            return
        }
        loadGhostFromEntity(record)
    }

    fun loadGhostFromEntity(entity: ShotEntity) {
        viewModelScope.launch(Dispatchers.Default) {
            val ghost = ShotPhysicsEngine.simulate(entity.toShotParameters())
            val defaultLabel = getApplication<Application>().getString(
                R.string.history_shot_label_default,
                entity.id
            )
            _uiState.update {
                it.copy(
                    ghostResult = ghost,
                    ghostLabel = entity.label ?: defaultLabel
                )
            }
        }
    }

    fun deleteShot(shotId: Long) {
        viewModelScope.launch(Dispatchers.IO) {
            shotDao.deleteById(shotId)
        }
    }

    fun consumeSnackbar() {
        _uiState.update { it.copy(snackbarMessageResId = null) }
    }

    private fun recomputeSimulation(
        params: ShotParameters,
        triggerAnimation: Boolean,
        saveToHistory: Boolean,
        label: String? = null
    ) {
        simulationJob?.cancel()
        simulationJob = viewModelScope.launch(Dispatchers.Default) {
            val result = ShotPhysicsEngine.simulate(params)
            _uiState.update { current ->
                current.copy(
                    currentResult = result,
                    animationKey = if (triggerAnimation) current.animationKey + 1 else current.animationKey
                )
            }
            if (saveToHistory) {
                withContext(Dispatchers.IO) {
                    shotDao.insert(ShotEntity.fromResult(result = result, label = label))
                }
                _uiState.update { it.copy(snackbarMessageResId = R.string.shot_saved_snackbar) }
            }
        }
    }

    // --- Data Analysis (Charts & Table) ---

    fun openSimulatorDataAnalysis() {
        val points = _uiState.value.currentResult.points
        viewModelScope.launch(Dispatchers.Default) {
            val rawRows = KinematicsAnalyzer.fromTrajectory(points)
            val interval = SamplingInterval.STEP_0_05
            val displayed = KinematicsAnalyzer.sample(rawRows, interval)
            _uiState.update { state ->
                state.copy(
                    dataState = DataAnalysisUiState(
                        rawRows = rawRows,
                        displayedRows = displayed,
                        comparisonRows = emptyList(),
                        samplingInterval = interval,
                        selectedIndex = if (displayed.isNotEmpty()) 0 else null,
                        isVideoComparison = false
                    )
                )
            }
        }
    }

    fun openVideoDataAnalysis() {
        val video = _uiState.value.videoState
        val measured = video.measuredRows
        val projectedPoints = video.projectedResult?.points.orEmpty()
        if (measured.isEmpty()) return

        viewModelScope.launch(Dispatchers.Default) {
            val projectedRows = KinematicsAnalyzer.sample(
                KinematicsAnalyzer.fromTrajectory(projectedPoints),
                SamplingInterval.STEP_0_05
            )
            _uiState.update { state ->
                state.copy(
                    dataState = DataAnalysisUiState(
                        rawRows = measured,
                        displayedRows = measured,
                        comparisonRows = projectedRows,
                        samplingInterval = SamplingInterval.ALL,
                        selectedIndex = 0,
                        isVideoComparison = true
                    )
                )
            }
        }
    }

    fun selectDataPoint(index: Int) {
        _uiState.update { state ->
            val maxIdx = (state.dataState.displayedRows.size - 1).coerceAtLeast(0)
            state.copy(
                dataState = state.dataState.copy(
                    selectedIndex = index.coerceIn(0, maxIdx)
                )
            )
        }
    }

    fun setSamplingInterval(interval: SamplingInterval) {
        viewModelScope.launch(Dispatchers.Default) {
            val currentData = _uiState.value.dataState
            val sampled = KinematicsAnalyzer.sample(currentData.rawRows, interval)
            val clampedIdx = currentData.selectedIndex
                ?.coerceIn(0, (sampled.size - 1).coerceAtLeast(0))
                ?: if (sampled.isNotEmpty()) 0 else null
            _uiState.update { state ->
                state.copy(
                    dataState = state.dataState.copy(
                        samplingInterval = interval,
                        displayedRows = sampled,
                        selectedIndex = clampedIdx
                    )
                )
            }
        }
    }

    // --- Video Analysis Wizard (3 steps + auto-advance + Result) ---

    fun startNewVideoMeasurement() {
        frameExtractJob?.cancel()
        _uiState.update { it.copy(videoState = VideoAnalysisUiState()) }
    }

    fun onVideoSelected(uri: Uri) {
        frameExtractJob?.cancel()
        _uiState.update { state ->
            state.copy(
                videoState = VideoAnalysisUiState(
                    videoUri = uri,
                    step = VideoWizardStep.STEP_2_CALIBRATE,
                    isExtractingFrame = true
                )
            )
        }
        viewModelScope.launch(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(getApplication(), uri)
                val durationMs = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_DURATION)
                    ?.toLongOrNull() ?: 0L
                val fps = retriever
                    .extractMetadata(MediaMetadataRetriever.METADATA_KEY_CAPTURE_FRAMERATE)
                    ?.toDoubleOrNull()
                    ?.takeIf { it in 10.0..240.0 } ?: 30.0
                val firstFrame = retriever.getFrameAtTime(0L, MediaMetadataRetriever.OPTION_CLOSEST)

                _uiState.update { state ->
                    state.copy(
                        videoState = state.videoState.copy(
                            durationMs = durationMs,
                            frameRateFps = fps,
                            currentPositionMs = 0L,
                            extractedFrame = firstFrame,
                            isExtractingFrame = false,
                            errorMessageResId = null
                        )
                    )
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(
                        videoState = state.videoState.copy(
                            isExtractingFrame = false,
                            errorMessageResId = R.string.video_error_load
                        )
                    )
                }
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    fun setVideoPlaying(playing: Boolean) {
        _uiState.update { state ->
            state.copy(
                videoState = state.videoState.copy(
                    isPlaying = playing,
                    extractedFrame = if (playing) null else state.videoState.extractedFrame
                )
            )
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        _uiState.update { state ->
            state.copy(videoState = state.videoState.copy(playbackSpeed = speed))
        }
    }

    fun onPlayerPositionSync(positionMs: Long) {
        _uiState.update { state ->
            state.copy(videoState = state.videoState.copy(currentPositionMs = positionMs))
        }
    }

    fun stepFrame(deltaFrames: Int) {
        val current = _uiState.value.videoState
        if (current.videoUri == null) return
        val frameDurationMs = (1000.0 / current.frameRateFps).roundToLong().coerceAtLeast(16L)
        val targetMs = (current.currentPositionMs + deltaFrames * frameDurationMs)
            .coerceIn(0L, current.durationMs.coerceAtLeast(0L))
        seekAndExtractFrame(targetMs)
    }

    fun seekAndExtractFrame(positionMs: Long) {
        val uri = _uiState.value.videoState.videoUri ?: return
        val clampedMs = positionMs.coerceIn(0L, _uiState.value.videoState.durationMs.coerceAtLeast(0L))
        _uiState.update { state ->
            state.copy(
                videoState = state.videoState.copy(
                    isPlaying = false,
                    currentPositionMs = clampedMs,
                    isExtractingFrame = true,
                    errorMessageResId = null
                )
            )
        }
        frameExtractJob?.cancel()
        frameExtractJob = viewModelScope.launch(Dispatchers.IO) {
            val retriever = MediaMetadataRetriever()
            try {
                retriever.setDataSource(getApplication(), uri)
                val frame = retriever.getFrameAtTime(
                    clampedMs * 1000L,
                    MediaMetadataRetriever.OPTION_CLOSEST
                )
                _uiState.update { state ->
                    state.copy(
                        videoState = state.videoState.copy(
                            extractedFrame = frame,
                            isExtractingFrame = false
                        )
                    )
                }
            } catch (_: Exception) {
                _uiState.update { state ->
                    state.copy(
                        videoState = state.videoState.copy(
                            isExtractingFrame = false,
                            errorMessageResId = R.string.video_error_load
                        )
                    )
                }
            } finally {
                runCatching { retriever.release() }
            }
        }
    }

    fun setReferenceScale(scale: ReferenceScale) {
        _uiState.update { state ->
            val updated = state.videoState.copy(referenceScale = scale)
            state.copy(
                videoState = if (updated.step == VideoWizardStep.RESULT) {
                    computeEstimateAndProjection(updated)
                } else {
                    updated
                }
            )
        }
    }

    fun goToPreviousWizardStep() {
        _uiState.update { state ->
            val v = state.videoState
            val next = when (v.step) {
                VideoWizardStep.STEP_1_PICK_VIDEO -> v
                VideoWizardStep.STEP_2_CALIBRATE -> v.copy(
                    step = VideoWizardStep.STEP_1_PICK_VIDEO,
                    errorMessageResId = null
                )
                VideoWizardStep.STEP_3_TRACK_BALL -> v.copy(
                    step = VideoWizardStep.STEP_2_CALIBRATE,
                    ballPoints = emptyList(),
                    errorMessageResId = null
                )
                VideoWizardStep.RESULT -> v.copy(
                    step = VideoWizardStep.STEP_3_TRACK_BALL,
                    errorMessageResId = null
                )
            }
            state.copy(videoState = next)
        }
    }

    fun proceedToTrackBallStep() {
        val v = _uiState.value.videoState
        if (v.refPoint1 == null || v.refPoint2 == null) return
        _uiState.update { state ->
            state.copy(
                videoState = state.videoState.copy(
                    step = VideoWizardStep.STEP_3_TRACK_BALL,
                    ballPoints = emptyList(),
                    errorMessageResId = null
                )
            )
        }
    }

    fun resetCurrentStepPoints() {
        _uiState.update { state ->
            val v = state.videoState
            val next = when (v.step) {
                VideoWizardStep.STEP_2_CALIBRATE -> v.copy(
                    refPoint1 = null,
                    refPoint2 = null,
                    errorMessageResId = null
                )
                VideoWizardStep.STEP_3_TRACK_BALL -> v.copy(
                    ballPoints = emptyList(),
                    estimate = null,
                    measuredRows = emptyList(),
                    projectedResult = null,
                    errorMessageResId = null
                )
                else -> v
            }
            state.copy(videoState = next)
        }
    }

    fun finishTrackingAndShowResult() {
        val current = _uiState.value.videoState
        if (current.ballPoints.size < 2) {
            _uiState.update { state ->
                state.copy(
                    videoState = state.videoState.copy(
                        errorMessageResId = R.string.video_error_need_two_points
                    )
                )
            }
            return
        }
        val computed = computeEstimateAndProjection(
            current.copy(step = VideoWizardStep.RESULT, isPlaying = false)
        )
        _uiState.update { it.copy(videoState = computed) }
    }

    fun onVideoOverlayTap(
        xFraction: Float,
        yFraction: Float,
        containerWidthPx: Float,
        containerHeightPx: Float
    ) {
        val current = _uiState.value.videoState
        if (current.videoUri == null) return

        val tappedPoint = OverlayPoint(
            xFraction = xFraction.coerceIn(0f, 1f),
            yFraction = yFraction.coerceIn(0f, 1f),
            containerWidthPx = containerWidthPx,
            containerHeightPx = containerHeightPx,
            timestampMs = current.currentPositionMs
        )

        when (current.step) {
            VideoWizardStep.STEP_2_CALIBRATE -> {
                val updated = when {
                    current.refPoint1 == null -> current.copy(
                        refPoint1 = tappedPoint,
                        errorMessageResId = null
                    )
                    current.refPoint2 == null -> current.copy(
                        refPoint2 = tappedPoint,
                        errorMessageResId = null
                    )
                    else -> current.copy(
                        refPoint1 = tappedPoint,
                        refPoint2 = null,
                        errorMessageResId = null
                    )
                }
                _uiState.update { it.copy(videoState = updated) }
            }

            VideoWizardStep.STEP_3_TRACK_BALL -> {
                val lastPoint = current.ballPoints.lastOrNull()
                if (lastPoint != null && abs(tappedPoint.timestampMs - lastPoint.timestampMs) < 5L) {
                    _uiState.update { state ->
                        state.copy(
                            videoState = state.videoState.copy(
                                errorMessageResId = R.string.video_error_same_time
                            )
                        )
                    }
                    return
                }

                val updatedPoints = current.ballPoints + tappedPoint
                if (updatedPoints.size >= VideoAnalysisUiState.AUTO_FINISH_POINTS) {
                    val computed = computeEstimateAndProjection(
                        current.copy(
                            ballPoints = updatedPoints,
                            step = VideoWizardStep.RESULT,
                            isPlaying = false,
                            errorMessageResId = null
                        )
                    )
                    _uiState.update { it.copy(videoState = computed) }
                } else {
                    _uiState.update { state ->
                        state.copy(
                            videoState = state.videoState.copy(
                                ballPoints = updatedPoints,
                                errorMessageResId = null
                            )
                        )
                    }
                    // Auto-advance +1 frame after every ball tap!
                    stepFrame(1)
                }
            }

            else -> Unit
        }
    }

    private fun computeEstimateAndProjection(videoState: VideoAnalysisUiState): VideoAnalysisUiState {
        val points = videoState.ballPoints.sortedBy { it.timestampMs }
        val r1 = videoState.refPoint1 ?: return videoState
        val r2 = videoState.refPoint2 ?: return videoState
        if (points.size < 2) return videoState

        val refDistPx = hypot((r2.xPx - r1.xPx).toDouble(), (r2.yPx - r1.yPx).toDouble())
        if (refDistPx < 4.0) {
            return videoState.copy(errorMessageResId = R.string.video_error_same_time)
        }

        val metersPerPixel = videoState.referenceScale.lengthMeters / refDistPx
        val origin = points.first()
        val directionSign = if (points.last().xPx >= origin.xPx) 1.0 else -1.0

        val measuredPositions = points.map { pt ->
            val tSec = (pt.timestampMs - origin.timestampMs) / 1000.0
            val xMeters = (pt.xPx - origin.xPx) * metersPerPixel * directionSign
            val yMeters = (origin.yPx - pt.yPx) * metersPerPixel
            MeasuredPosition(t = tSec, x = xMeters, y = yMeters.coerceAtLeast(0.0))
        }

        val dtInitial = (points[1].timestampMs - origin.timestampMs) / 1000.0
        if (dtInitial <= 0.001) {
            return videoState.copy(errorMessageResId = R.string.video_error_same_time)
        }

        val dxInitial = measuredPositions[1].x - measuredPositions[0].x
        val dyInitial = measuredPositions[1].y - measuredPositions[0].y
        val velocityMs = (hypot(dxInitial, dyInitial) / dtInitial)
            .coerceIn(ShotParameters.MIN_VELOCITY_MS, ShotParameters.MAX_VELOCITY_MS)
        val speedKmh = velocityMs * 3.6
        val angleDeg = Math.toDegrees(atan2(abs(dyInitial), abs(dxInitial).coerceAtLeast(1e-4)))
            .coerceIn(ShotParameters.MIN_ANGLE_DEG, ShotParameters.MAX_ANGLE_DEG)
        val contactTimeS = ShotParameters.DEFAULT_CONTACT_TIME_MS / 1000.0
        val estimatedForceN = (ShotParameters.BALL_MASS_KG * velocityMs) / contactTimeS

        val previousBestKmh = _uiState.value.topRecord?.speedKmh ?: 0.0
        val isNewRecord = speedKmh > previousBestKmh

        val measuredRows = KinematicsAnalyzer.fromMeasuredPositions(measuredPositions)
        val projectedParams = _uiState.value.parameters.copy(
            initialVelocityMs = velocityMs,
            launchAngleDeg = angleDeg
        )
        val projectedResult = ShotPhysicsEngine.simulate(projectedParams)

        return videoState.copy(
            estimate = VideoShotEstimate(
                velocityMs = velocityMs,
                speedKmh = speedKmh,
                angleDeg = angleDeg,
                estimatedForceN = estimatedForceN,
                isNewRecord = isNewRecord
            ),
            measuredRows = measuredRows,
            projectedResult = projectedResult,
            errorMessageResId = null
        )
    }

    fun applyVideoEstimateToSimulator() {
        val estimate = _uiState.value.videoState.estimate ?: return
        val newParams = _uiState.value.parameters.copy(
            initialVelocityMs = estimate.velocityMs.coerceIn(
                ShotParameters.MIN_VELOCITY_MS,
                ShotParameters.MAX_VELOCITY_MS
            ),
            launchAngleDeg = estimate.angleDeg.coerceIn(
                ShotParameters.MIN_ANGLE_DEG,
                ShotParameters.MAX_ANGLE_DEG
            )
        )
        _uiState.update {
            it.copy(
                parameters = newParams,
                snackbarMessageResId = R.string.video_imported_snackbar
            )
        }
        val videoTag = getApplication<Application>().getString(R.string.history_video_tag)
        recomputeSimulation(newParams, triggerAnimation = true, saveToHistory = true, label = videoTag)
    }

    private companion object {
        const val PREFS_NAME = "shotlab_prefs"
        const val KEY_GUIDE_SEEN = "guide_seen"
    }
}
