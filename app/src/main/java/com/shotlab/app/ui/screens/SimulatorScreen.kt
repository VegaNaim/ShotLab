package com.shotlab.app.ui.screens

import android.content.res.Configuration
import androidx.annotation.StringRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.rounded.Analytics
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CompareArrows
import androidx.compose.material.icons.rounded.ExpandLess
import androidx.compose.material.icons.rounded.ExpandMore
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.Speed
import androidx.compose.material.icons.rounded.Straighten
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Videocam
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.shotlab.app.BuildConfig
import com.shotlab.app.R
import com.shotlab.app.physics.ShotParameters
import com.shotlab.app.physics.ShotPhysicsEngine
import com.shotlab.app.ui.components.ResultStatCard
import com.shotlab.app.ui.components.TrajectoryCanvas
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.utils.ShotLabHaptics
import com.shotlab.app.ui.utils.rememberShotLabHaptics
import com.shotlab.app.ui.viewmodel.ShotUiState
import kotlin.math.roundToInt

private data class ShotPreset(
    @StringRes val labelRes: Int,
    val params: ShotParameters
)

private val SimulatorPresets = listOf(
    ShotPreset(
        labelRes = R.string.preset_free_kick,
        params = ShotParameters(
            initialVelocityMs = 26.0,
            launchAngleDeg = 22.0,
            spinRadPerSec = 18.0,
            contactTimeMs = 12.0,
            goalDistanceM = 22.0
        )
    ),
    ShotPreset(
        labelRes = R.string.preset_penalty,
        params = ShotParameters(
            initialVelocityMs = 30.0,
            launchAngleDeg = 12.0,
            spinRadPerSec = 5.0,
            contactTimeMs = 11.0,
            goalDistanceM = 11.0
        )
    ),
    ShotPreset(
        labelRes = R.string.preset_power_shot,
        params = ShotParameters(
            initialVelocityMs = 36.0,
            launchAngleDeg = 14.0,
            spinRadPerSec = 2.0,
            contactTimeMs = 10.0,
            goalDistanceM = 20.0
        )
    ),
    ShotPreset(
        labelRes = R.string.preset_long_range,
        params = ShotParameters(
            initialVelocityMs = 32.0,
            launchAngleDeg = 18.0,
            spinRadPerSec = 10.0,
            contactTimeMs = 12.0,
            goalDistanceM = 25.0
        )
    )
)

@Composable
fun SimulatorScreen(
    uiState: ShotUiState,
    onNavigateBack: () -> Unit,
    onParametersChange: ((ShotParameters) -> ShotParameters) -> Unit,
    onPresetSelected: (ShotParameters) -> Unit,
    onSimulateClick: () -> Unit,
    onResetClick: () -> Unit,
    onCompareTopRecordClick: () -> Unit,
    onClearComparisonClick: () -> Unit,
    onNavigateToVideo: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToDataAnalysis: () -> Unit,
    onNavigateToGuide: () -> Unit,
    onSnackbarConsumed: () -> Unit
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current

    LaunchedEffect(uiState.snackbarMessageResId) {
        val messageId = uiState.snackbarMessageResId
        if (messageId != null) {
            snackbarHostState.showSnackbar(context.getString(messageId))
            onSnackbarConsumed()
        }
    }

    SimulatorScreenContent(
        uiState = uiState,
        snackbarHostState = snackbarHostState,
        onNavigateBack = onNavigateBack,
        onParametersChange = onParametersChange,
        onPresetSelected = onPresetSelected,
        onSimulateClick = onSimulateClick,
        onResetClick = onResetClick,
        onCompareTopRecordClick = onCompareTopRecordClick,
        onClearComparisonClick = onClearComparisonClick,
        onNavigateToVideo = onNavigateToVideo,
        onNavigateToHistory = onNavigateToHistory,
        onNavigateToDataAnalysis = onNavigateToDataAnalysis,
        onNavigateToGuide = onNavigateToGuide
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SimulatorScreenContent(
    uiState: ShotUiState,
    snackbarHostState: SnackbarHostState,
    onNavigateBack: () -> Unit,
    onParametersChange: ((ShotParameters) -> ShotParameters) -> Unit,
    onPresetSelected: (ShotParameters) -> Unit,
    onSimulateClick: () -> Unit,
    onResetClick: () -> Unit,
    onCompareTopRecordClick: () -> Unit,
    onClearComparisonClick: () -> Unit,
    onNavigateToVideo: () -> Unit,
    onNavigateToHistory: () -> Unit,
    onNavigateToDataAnalysis: () -> Unit,
    onNavigateToGuide: () -> Unit
) {
    val haptics = rememberShotLabHaptics()
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val canvasHeight = (screenHeightDp * 0.36f).coerceIn(220f, 310f).dp
    val params = uiState.parameters
    val result = uiState.currentResult
    var showAboutDialog by remember { mutableStateOf(false) }
    var fineTuneExpanded by remember { mutableStateOf(false) }
    var activePresetRes by remember { mutableStateOf<Int?>(null) }

    if (showAboutDialog) {
        AlertDialog(
            onDismissRequest = { showAboutDialog = false },
            icon = {
                Icon(
                    imageVector = Icons.Outlined.Info,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary
                )
            },
            title = {
                Text(
                    text = stringResource(id = R.string.app_name),
                    style = MaterialTheme.typography.titleLarge
                )
            },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = stringResource(
                            id = R.string.about_version_format,
                            BuildConfig.VERSION_NAME,
                            BuildConfig.VERSION_CODE
                        ),
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = stringResource(id = R.string.about_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        haptics.buttonClick()
                        showAboutDialog = false
                    }
                ) {
                    Text(text = stringResource(id = R.string.btn_close))
                }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.home_nav_simulator),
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
                            onNavigateToVideo()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Videocam,
                            contentDescription = stringResource(id = R.string.nav_video)
                        )
                    }
                    IconButton(
                        onClick = {
                            haptics.buttonClick()
                            onNavigateToHistory()
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = stringResource(id = R.string.nav_history)
                        )
                    }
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
                    IconButton(
                        onClick = {
                            haptics.buttonClick()
                            showAboutDialog = true
                        }
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Info,
                            contentDescription = stringResource(id = R.string.nav_about)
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
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            TrajectoryCanvas(
                shotResult = result,
                animationKey = uiState.animationKey,
                ghostResult = uiState.ghostResult,
                ghostLabel = uiState.ghostLabel,
                modifier = Modifier.height(canvasHeight)
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                ResultStatCard(
                    label = stringResource(id = R.string.stat_speed_label),
                    value = stringResource(id = R.string.unit_kmh, result.speedKmh),
                    icon = Icons.Rounded.Speed,
                    modifier = Modifier.weight(1f)
                )
                ResultStatCard(
                    label = stringResource(id = R.string.stat_force_label),
                    value = stringResource(id = R.string.unit_newton, result.averageForceN),
                    icon = Icons.Rounded.Bolt,
                    modifier = Modifier.weight(1f)
                )
                ResultStatCard(
                    label = stringResource(id = R.string.stat_range_height_label),
                    value = stringResource(
                        id = R.string.unit_range_height,
                        result.totalRangeM,
                        result.maxHeightM
                    ),
                    icon = Icons.Rounded.Straighten,
                    modifier = Modifier.weight(1f)
                )
            }

            // 1-tap football presets
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                SimulatorPresets.forEach { preset ->
                    FilterChip(
                        selected = activePresetRes == preset.labelRes,
                        onClick = {
                            haptics.lightTap()
                            activePresetRes = preset.labelRes
                            onPresetSelected(preset.params)
                        },
                        label = { Text(text = stringResource(id = preset.labelRes)) }
                    )
                }
            }

            // Collapsible "Ajuste fino" card for manual sliders
            ElevatedCard(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                colors = CardDefaults.elevatedCardColors(
                    containerColor = MaterialTheme.colorScheme.surface
                )
            ) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                haptics.lightTap()
                                fineTuneExpanded = !fineTuneExpanded
                            }
                            .padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Tune,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = stringResource(id = R.string.simulator_fine_tune_title),
                                style = MaterialTheme.typography.titleMedium
                            )
                        }
                        Icon(
                            imageVector = if (fineTuneExpanded) {
                                Icons.Rounded.ExpandLess
                            } else {
                                Icons.Rounded.ExpandMore
                            },
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    AnimatedVisibility(visible = fineTuneExpanded) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            HorizontalDivider()
                            ParameterSliderRow(
                                label = stringResource(id = R.string.slider_velocity),
                                valueText = stringResource(id = R.string.unit_ms, params.initialVelocityMs),
                                value = params.initialVelocityMs.toFloat(),
                                valueRange = ShotParameters.MIN_VELOCITY_MS.toFloat()..ShotParameters.MAX_VELOCITY_MS.toFloat(),
                                haptics = haptics,
                                onValueChange = { v ->
                                    activePresetRes = null
                                    onParametersChange { it.copy(initialVelocityMs = v.toDouble()) }
                                }
                            )
                            ParameterSliderRow(
                                label = stringResource(id = R.string.slider_angle),
                                valueText = stringResource(id = R.string.unit_degrees, params.launchAngleDeg),
                                value = params.launchAngleDeg.toFloat(),
                                valueRange = ShotParameters.MIN_ANGLE_DEG.toFloat()..ShotParameters.MAX_ANGLE_DEG.toFloat(),
                                haptics = haptics,
                                onValueChange = { v ->
                                    activePresetRes = null
                                    onParametersChange { it.copy(launchAngleDeg = v.toDouble()) }
                                }
                            )
                            ParameterSliderRow(
                                label = stringResource(id = R.string.slider_magnus),
                                valueText = stringResource(id = R.string.unit_rads, params.spinRadPerSec),
                                value = params.spinRadPerSec.toFloat(),
                                valueRange = ShotParameters.MIN_SPIN_RAD_S.toFloat()..ShotParameters.MAX_SPIN_RAD_S.toFloat(),
                                haptics = haptics,
                                onValueChange = { v ->
                                    activePresetRes = null
                                    onParametersChange { it.copy(spinRadPerSec = v.toDouble()) }
                                }
                            )
                            ParameterSliderRow(
                                label = stringResource(id = R.string.slider_contact_time),
                                valueText = stringResource(id = R.string.unit_milliseconds, params.contactTimeMs),
                                value = params.contactTimeMs.toFloat(),
                                valueRange = ShotParameters.MIN_CONTACT_TIME_MS.toFloat()..ShotParameters.MAX_CONTACT_TIME_MS.toFloat(),
                                haptics = haptics,
                                onValueChange = { v ->
                                    activePresetRes = null
                                    onParametersChange { it.copy(contactTimeMs = v.toDouble()) }
                                }
                            )
                            ParameterSliderRow(
                                label = stringResource(id = R.string.slider_goal_distance),
                                valueText = stringResource(id = R.string.unit_meters, params.goalDistanceM),
                                value = params.goalDistanceM.toFloat(),
                                valueRange = ShotParameters.MIN_GOAL_DISTANCE_M.toFloat()..ShotParameters.MAX_GOAL_DISTANCE_M.toFloat(),
                                haptics = haptics,
                                onValueChange = { v ->
                                    activePresetRes = null
                                    onParametersChange { it.copy(goalDistanceM = v.toDouble()) }
                                }
                            )
                        }
                    }
                }
            }

            Button(
                onClick = {
                    haptics.confirm()
                    onSimulateClick()
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(52.dp),
                shape = RoundedCornerShape(16.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.PlayArrow,
                    contentDescription = null
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(id = R.string.btn_simulate),
                    style = MaterialTheme.typography.titleSmall
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.buttonClick()
                        activePresetRes = null
                        onResetClick()
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.RestartAlt,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(text = stringResource(id = R.string.btn_clear))
                }

                FilledTonalButton(
                    onClick = {
                        haptics.buttonClick()
                        if (uiState.ghostResult != null) {
                            onClearComparisonClick()
                        } else {
                            onCompareTopRecordClick()
                        }
                    },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CompareArrows,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(
                            id = if (uiState.ghostResult != null) {
                                R.string.btn_clear_comparison
                            } else {
                                R.string.btn_compare_best
                            }
                        )
                    )
                }
            }

            // Discreet advanced link to charts/table/CSV
            TextButton(
                onClick = {
                    haptics.buttonClick()
                    onNavigateToDataAnalysis()
                },
                modifier = Modifier.align(Alignment.CenterHorizontally)
            ) {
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
}

@Composable
private fun ParameterSliderRow(
    label: String,
    valueText: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    haptics: ShotLabHaptics,
    onValueChange: (Float) -> Unit
) {
    var lastBucket by remember { mutableStateOf(value.roundToInt()) }
    Column(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = valueText,
                style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                color = MaterialTheme.colorScheme.primary
            )
        }
        Slider(
            value = value,
            onValueChange = { next ->
                val bucket = next.roundToInt()
                if (bucket != lastBucket) {
                    lastBucket = bucket
                    haptics.sliderTick()
                }
                onValueChange(next)
            },
            valueRange = valueRange,
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Preview(name = "SimulatorScreen Light", showBackground = true, showSystemUi = true)
@Preview(
    name = "SimulatorScreen Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true,
    showSystemUi = true
)
@Composable
private fun SimulatorScreenPreview() {
    val sampleParams = ShotParameters(
        initialVelocityMs = 28.0,
        launchAngleDeg = 19.0,
        spinRadPerSec = 8.0,
        contactTimeMs = 12.0,
        goalDistanceM = 20.0
    )
    val sampleState = ShotUiState(
        parameters = sampleParams,
        currentResult = ShotPhysicsEngine.simulate(sampleParams)
    )
    ShotLabTheme {
        SimulatorScreenContent(
            uiState = sampleState,
            snackbarHostState = remember { SnackbarHostState() },
            onNavigateBack = {},
            onParametersChange = {},
            onPresetSelected = {},
            onSimulateClick = {},
            onResetClick = {},
            onCompareTopRecordClick = {},
            onClearComparisonClick = {},
            onNavigateToVideo = {},
            onNavigateToHistory = {},
            onNavigateToDataAnalysis = {},
            onNavigateToGuide = {}
        )
    }
}
