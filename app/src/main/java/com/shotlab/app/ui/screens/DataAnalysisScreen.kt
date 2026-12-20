package com.shotlab.app.ui.screens

import android.content.Context
import android.content.Intent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.FileProvider
import com.shotlab.app.R
import com.shotlab.app.physics.KinematicsAnalyzer
import com.shotlab.app.physics.SamplingInterval
import com.shotlab.app.ui.components.KinematicsChart
import com.shotlab.app.ui.components.KinematicsTable
import com.shotlab.app.ui.utils.rememberShotLabHaptics
import com.shotlab.app.ui.viewmodel.DataAnalysisUiState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DataAnalysisScreen(
    dataState: DataAnalysisUiState,
    onNavigateBack: () -> Unit,
    onSelectIndex: (Int) -> Unit,
    onSamplingIntervalChange: (SamplingInterval) -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val snackbarHostState = remember { SnackbarHostState() }
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val haptics = rememberShotLabHaptics()

    val sourceLabel = stringResource(
        id = if (dataState.isVideoComparison) {
            R.string.data_source_video_compare
        } else {
            R.string.data_source_simulator
        }
    )

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(id = R.string.screen_data_title),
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
                    Surface(
                        shape = RoundedCornerShape(50),
                        color = MaterialTheme.colorScheme.secondaryContainer,
                        modifier = Modifier.padding(end = 12.dp)
                    ) {
                        Text(
                            text = sourceLabel,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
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
        ) {
            PrimaryTabRow(selectedTabIndex = selectedTab) {
                Tab(
                    selected = selectedTab == 0,
                    onClick = {
                        haptics.lightTap()
                        selectedTab = 0
                    },
                    text = { Text(text = stringResource(id = R.string.data_tab_charts)) }
                )
                Tab(
                    selected = selectedTab == 1,
                    onClick = {
                        haptics.lightTap()
                        selectedTab = 1
                    },
                    text = { Text(text = stringResource(id = R.string.data_tab_table)) }
                )
            }

            if (selectedTab == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    KinematicsChart(
                        rows = dataState.displayedRows,
                        comparisonRows = dataState.comparisonRows,
                        selectedIndex = dataState.selectedIndex,
                        onSelectIndex = onSelectIndex
                    )
                }
            } else {
                KinematicsTable(
                    rows = dataState.displayedRows,
                    samplingInterval = dataState.samplingInterval,
                    selectedIndex = dataState.selectedIndex,
                    onSamplingIntervalChange = onSamplingIntervalChange,
                    onSelectIndex = onSelectIndex,
                    onExportCsv = {
                        scope.launch {
                            val exported = exportCsvAndShare(
                                context = context,
                                csvContent = KinematicsAnalyzer.toCsv(dataState.displayedRows)
                            )
                            if (!exported) {
                                snackbarHostState.showSnackbar(
                                    context.getString(R.string.csv_export_error)
                                )
                            }
                        }
                    },
                    modifier = Modifier.padding(16.dp)
                )
            }
        }
    }
}

private suspend fun exportCsvAndShare(
    context: Context,
    csvContent: String
): Boolean {
    return try {
        val csvFile = withContext(Dispatchers.IO) {
            val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
            File(exportDir, "shotlab_datos.csv").apply {
                writeText(csvContent, Charsets.UTF_8)
            }
        }
        val uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, context.getString(R.string.csv_share_title))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(
            Intent.createChooser(shareIntent, context.getString(R.string.csv_share_title))
        )
        true
    } catch (_: Exception) {
        false
    }
}
