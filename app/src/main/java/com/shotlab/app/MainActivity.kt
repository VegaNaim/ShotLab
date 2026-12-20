package com.shotlab.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.shotlab.app.ui.screens.DataAnalysisScreen
import com.shotlab.app.ui.screens.HistoryScreen
import com.shotlab.app.ui.screens.SimulatorScreen
import com.shotlab.app.ui.screens.VideoAnalysisScreen
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.viewmodel.ShotViewModel

private object ShotLabRoutes {
    const val SIMULATOR = "simulator"
    const val VIDEO_ANALYSIS = "video_analysis"
    const val HISTORY = "history"
    const val DATA_ANALYSIS = "data_analysis"
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            ShotLabTheme {
                ShotLabApp()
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

    NavHost(
        navController = navController,
        startDestination = ShotLabRoutes.SIMULATOR
    ) {
        composable(ShotLabRoutes.SIMULATOR) {
            SimulatorScreen(
                uiState = uiState,
                onParametersChange = viewModel::updateParameters,
                onSimulateClick = { viewModel.simulateAndSave() },
                onResetClick = viewModel::resetSimulator,
                onCompareTopRecordClick = viewModel::compareWithTopRecord,
                onClearComparisonClick = viewModel::clearComparison,
                onNavigateToVideo = { navController.navigate(ShotLabRoutes.VIDEO_ANALYSIS) },
                onNavigateToHistory = { navController.navigate(ShotLabRoutes.HISTORY) },
                onNavigateToDataAnalysis = {
                    viewModel.openSimulatorDataAnalysis()
                    navController.navigate(ShotLabRoutes.DATA_ANALYSIS)
                },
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
                onProceedToScale = viewModel::proceedToReferenceScale,
                onResetPoints = viewModel::resetVideoPoints,
                onSendToSimulator = {
                    viewModel.applyVideoEstimateToSimulator()
                    navController.popBackStack()
                },
                onOpenDataAnalysis = {
                    viewModel.openVideoDataAnalysis()
                    navController.navigate(ShotLabRoutes.DATA_ANALYSIS)
                }
            )
        }

        composable(ShotLabRoutes.HISTORY) {
            HistoryScreen(
                history = uiState.history,
                topRecord = uiState.topRecord,
                onNavigateBack = { navController.popBackStack() },
                onCompareShot = { shot ->
                    viewModel.loadGhostFromEntity(shot)
                    navController.popBackStack()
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
    }
}
