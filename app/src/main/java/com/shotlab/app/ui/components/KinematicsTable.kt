package com.shotlab.app.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FileDownload
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.shotlab.app.R
import com.shotlab.app.physics.KinematicsRow
import com.shotlab.app.physics.SamplingInterval
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.utils.rememberShotLabHaptics
import java.util.Locale

private val ColumnWidth = 74.dp

@Composable
fun KinematicsTable(
    rows: List<KinematicsRow>,
    samplingInterval: SamplingInterval,
    selectedIndex: Int?,
    onSamplingIntervalChange: (SamplingInterval) -> Unit,
    onSelectIndex: (Int) -> Unit,
    onExportCsv: () -> Unit,
    modifier: Modifier = Modifier
) {
    val extendedColors = ShotLabTheme.extendedColors
    val haptics = rememberShotLabHaptics()
    val horizontalScrollState = rememberScrollState()
    val listState = rememberLazyListState()

    LaunchedEffect(selectedIndex) {
        if (selectedIndex != null && selectedIndex in rows.indices) {
            listState.animateScrollToItem(selectedIndex)
        }
    }

    Column(
        modifier = modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Sampling filter chips + Export CSV action
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            listOf(
                SamplingInterval.STEP_0_05 to R.string.sampling_005,
                SamplingInterval.STEP_0_10 to R.string.sampling_010,
                SamplingInterval.STEP_0_20 to R.string.sampling_020,
                SamplingInterval.ALL to R.string.sampling_all
            ).forEach { (interval, labelRes) ->
                FilterChip(
                    selected = samplingInterval == interval,
                    onClick = {
                        haptics.lightTap()
                        onSamplingIntervalChange(interval)
                    },
                    label = { Text(text = stringResource(id = labelRes)) }
                )
            }

            FilledTonalButton(
                onClick = {
                    haptics.confirm()
                    onExportCsv()
                },
                enabled = rows.isNotEmpty(),
                shape = RoundedCornerShape(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.FileDownload,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(text = stringResource(id = R.string.btn_export_csv))
            }
        }

        // Synchronized sticky-header table
        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            shape = RoundedCornerShape(18.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            )
        ) {
            if (rows.isEmpty()) {
                Column(
                    modifier = Modifier.fillMaxSize(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = stringResource(id = R.string.data_empty_message),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .horizontalScroll(horizontalScrollState)
                ) {
                    // Fixed header row
                    Row(
                        modifier = Modifier
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                            .padding(vertical = 10.dp, horizontal = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TableHeaderCell(stringResource(id = R.string.table_col_t))
                        TableHeaderCell(stringResource(id = R.string.table_col_x))
                        TableHeaderCell(stringResource(id = R.string.table_col_y))
                        TableHeaderCell(stringResource(id = R.string.table_col_vx))
                        TableHeaderCell(stringResource(id = R.string.table_col_vy))
                        TableHeaderCell(stringResource(id = R.string.table_col_v))
                        TableHeaderCell(stringResource(id = R.string.table_col_ay))
                    }
                    HorizontalDivider()

                    LazyColumn(
                        state = listState,
                        modifier = Modifier.weight(1f)
                    ) {
                        itemsIndexed(rows) { index, row ->
                            val isSelected = selectedIndex == index
                            val bgColor = when {
                                isSelected -> extendedColors.tableRowSelected
                                index % 2 == 1 -> extendedColors.tableRowAlt
                                else -> MaterialTheme.colorScheme.surface
                            }
                            Row(
                                modifier = Modifier
                                    .background(bgColor)
                                    .clickable {
                                        haptics.lightTap()
                                        onSelectIndex(index)
                                    }
                                    .padding(vertical = 9.dp, horizontal = 8.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                TableValueCell(row.t, isSelected)
                                TableValueCell(row.x, isSelected)
                                TableValueCell(row.y, isSelected)
                                TableValueCell(row.vx, isSelected)
                                TableValueCell(row.vy, isSelected)
                                TableValueCell(row.v, isSelected)
                                TableValueCell(row.ay, isSelected)
                            }
                            HorizontalDivider(
                                thickness = 0.5.dp,
                                color = MaterialTheme.colorScheme.outline.copy(alpha = 0.2f)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TableHeaderCell(text: String) {
    Text(
        text = text,
        modifier = Modifier.width(ColumnWidth),
        style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        textAlign = TextAlign.End
    )
}

@Composable
private fun TableValueCell(value: Double, highlighted: Boolean) {
    Text(
        text = String.format(Locale.US, "%.2f", value),
        modifier = Modifier.width(ColumnWidth),
        style = MaterialTheme.typography.bodyMedium.copy(
            fontFamily = FontFamily.Monospace,
            fontWeight = if (highlighted) FontWeight.Bold else FontWeight.Normal
        ),
        color = if (highlighted) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.onSurface
        },
        textAlign = TextAlign.End
    )
}
