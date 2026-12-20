package com.shotlab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shotlab.app.ui.screens.DataAnalysisScreen
import com.shotlab.app.ui.screens.GuideScreen
import com.shotlab.app.ui.screens.HistoryScreen
import com.shotlab.app.ui.screens.HomeScreen
import com.shotlab.app.ui.screens.SimulatorScreen
import com.shotlab.app.ui.screens.VideoAnalysisScreen
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.viewmodel.ShotViewModel

private object ShotLabRoutes {
    const val HOME = "home"
    const val SIMULATOR = "simulator"
    const val VIDEO_ANALYSIS = "video_analysis"
    const val HISTORY = "history"
    const val DATA_ANALYSIS = "data_analysis"
    const val GUIDE = "guide"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShotLabTheme {
                var visible by remember { mutableStateOf(false) }
                LaunchedEffect(Unit) { visible = true }
                AnimatedVisibility(
                    visible = visible,
                    enter = fadeIn(animationSpec = tween(durationMillis = 220))
                ) {
                    ShotLabApp()
                }
            }
        }
    }
}

@Composable
private fun ShotLabApp(
    viewModel: ShotViewModel = viewModel()
) {
    val navController = rememberNavController()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()

    LaunchedEffect(uiState.shouldShowOnboardingGuide) {
        if (uiState.shouldShowOnboardingGuide) {
            navController.navigate(ShotLabRoutes.GUIDE) {
                launchSingleTop = true
            }
        }
    }

    NavHost(
        navController = navController,
        startDestination = ShotLabRoutes.HOME
    ) {
        composable(ShotLabRoutes.HOME) {
            HomeScreen(
                personalRecordKmh = uiState.topRecord?.speedKmh,
                onMeasureShotClick = {
                    viewModel.startNewVideoMeasurement()
                    navController.navigate(ShotLabRoutes.VIDEO_ANALYSIS)
                },
                onOpenSimulatorClick = { navController.navigate(ShotLabRoutes.SIMULATOR) },
                onOpenHistoryClick = { navController.navigate(ShotLabRoutes.HISTORY) },
                onOpenGuideClick = { navController.navigate(ShotLabRoutes.GUIDE) }
            )
        }

        composable(ShotLabRoutes.SIMULATOR) {
            SimulatorScreen(
                uiState = uiState,
                onNavigateBack = { navController.popBackStack() },
                onParametersChange = viewModel::updateParameters,
                onPresetSelected = viewModel::applyPreset,
                onSimulateClick = { viewModel.simulateAndSave() },
                onResetClick = viewModel::resetSimulator,
                onCompareTopRecordClick = viewModel::compareWithTopRecord,
                onClearComparisonClick = viewModel::clearComparison,
                onNavigateToVideo = {
                    viewModel.startNewVideoMeasurement()
                    navController.navigate(ShotLabRoutes.VIDEO_ANALYSIS)
                },
                onNavigateToHistory = { navController.navigate(ShotLabRoutes.HISTORY) },
                onNavigateToDataAnalysis = {
                    viewModel.openSimulatorDataAnalysis()
                    navController.navigate(ShotLabRoutes.DATA_ANALYSIS)
                },
                onNavigateToGuide = { navController.navigate(ShotLabRoutes.GUIDE) },
                onSnackbarConsumed = viewModel::consumeSnackbar
            )
        }

        composable(ShotLabRoutes.VIDEO_ANALYSIS) {
            VideoAnalysisScreen(
                videoState = uiState.videoState,
                onNavigateBack = { navController.popBackStack() },
                onVideoSelected = viewModel::onVideoSelected,
                onPlayingChanged = viewModel::setVideoPlaying,
                onPlaybackSpeedChanged = viewModel::setPlaybackSpeed,
                onPlayerPositionSync = viewModel::onPlayerPositionSync,
                onStepFrame = viewModel::stepFrame,
                onSeekFrame = viewModel::seekAndExtractFrame,
                onReferenceScaleChanged = viewModel::setReferenceScale,
                onOverlayTap = viewModel::onVideoOverlayTap,
                onPreviousStep = viewModel::goToPreviousWizardStep,
                onProceedToTrack = viewModel::proceedToTrackBallStep,
                onFinishTracking = viewModel::finishTrackingAndShowResult,
                onResetStepPoints = viewModel::resetCurrentStepPoints,
                onMeasureAnother = viewModel::startNewVideoMeasurement,
                onSendToSimulator = {
                    viewModel.applyVideoEstimateToSimulator()
                    navController.navigate(ShotLabRoutes.SIMULATOR) {
                        launchSingleTop = true
                    }
                },
                onOpenDataAnalysis = {
                    viewModel.openVideoDataAnalysis()
                    navController.navigate(ShotLabRoutes.DATA_ANALYSIS)
                },
                onNavigateToGuide = { navController.navigate(ShotLabRoutes.GUIDE) }
            )
        }

        composable(ShotLabRoutes.HISTORY) {
            HistoryScreen(
                history = uiState.history,
                topRecord = uiState.topRecord,
                onNavigateBack = { navController.popBackStack() },
                onCompareShot = { shot ->
                    viewModel.loadGhostFromEntity(shot)
                    navController.navigate(ShotLabRoutes.SIMULATOR) {
                        launchSingleTop = true
                    }
                },
                onDeleteShot = viewModel::deleteShot
            )
        }

        composable(ShotLabRoutes.DATA_ANALYSIS) {
            DataAnalysisScreen(
                dataState = uiState.dataState,
                onNavigateBack = { navController.popBackStack() },
                onSelectIndex = viewModel::selectDataPoint,
                onSamplingIntervalChange = viewModel::setSamplingInterval
            )
        }

        composable(ShotLabRoutes.GUIDE) {
            GuideScreen(
                onFinish = {
                    viewModel.markGuideSeen()
                    navController.popBackStack()
                }
            )
        }
    }
}
