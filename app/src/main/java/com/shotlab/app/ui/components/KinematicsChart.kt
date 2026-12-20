package com.shotlab.app.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shotlab.app.R
import com.shotlab.app.physics.KinematicsRow
import com.shotlab.app.ui.theme.ShotLabTheme
import com.shotlab.app.ui.utils.rememberShotLabHaptics
import java.util.Locale
import kotlin.math.abs

enum class ChartMode(
    @StringRes val labelRes: Int,
    @StringRes val xAxisRes: Int,
    @StringRes val yAxisRes: Int
) {
    Y_VS_X(R.string.chart_mode_y_vs_x, R.string.chart_axis_x_m, R.string.chart_axis_y_m),
    X_VS_T(R.string.chart_mode_x_vs_t, R.string.chart_axis_t_s, R.string.chart_axis_x_m),
    Y_VS_T(R.string.chart_mode_y_vs_t, R.string.chart_axis_t_s, R.string.chart_axis_y_m),
    V_VS_T(R.string.chart_mode_v_vs_t, R.string.chart_axis_t_s, R.string.chart_axis_v_ms),
    VY_VS_T(R.string.chart_mode_vy_vs_t, R.string.chart_axis_t_s, R.string.chart_axis_vy_ms)
}

@Composable
fun KinematicsChart(
    rows: List<KinematicsRow>,
    selectedIndex: Int?,
    onSelectIndex: (Int) -> Unit,
    modifier: Modifier = Modifier,
    comparisonRows: List<KinematicsRow> = emptyList()
) {
    var chartMode by remember { mutableStateOf(ChartMode.Y_VS_X) }
    val extendedColors = ShotLabTheme.extendedColors
    val haptics = rememberShotLabHaptics()
    val textMeasurer = rememberTextMeasurer()
    val axisLabelStyle = TextStyle(
        color = extendedColors.canvasAxisText,
        fontSize = 10.sp
    )
    val axisTitleStyle = TextStyle(
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        fontSize = 11.sp,
        fontWeight = FontWeight.SemiBold
    )

    val effectiveIndex = selectedIndex?.coerceIn(0, (rows.size - 1).coerceAtLeast(0))
    val selectedRow = effectiveIndex?.let { rows.getOrNull(it) } ?: rows.firstOrNull()

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Mode selector chips
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChartMode.entries.forEach { mode ->
                FilterChip(
                    selected = chartMode == mode,
                    onClick = {
                        haptics.lightTap()
                        chartMode = mode
                    },
                    label = { Text(text = stringResource(id = mode.labelRes)) }
                )
            }
        }

        // Live readout card for selected point
        if (selectedRow != null) {
            SelectedPointReadoutCard(row = selectedRow)
        }

        // Legend when comparing measured video vs projected physics
        if (comparisonRows.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LegendItem(
                    color = extendedColors.chartCurvePrimary,
                    label = stringResource(id = R.string.data_legend_measured)
                )
                LegendItem(
                    color = extendedColors.chartCurveComparison,
                    label = stringResource(id = R.string.data_legend_projected)
                )
            }
        }

        // Interactive Canvas chart
        val xAxisTitle = stringResource(id = chartMode.xAxisRes)
        val yAxisTitle = stringResource(id = chartMode.yAxisRes)

        ElevatedCard(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            shape = RoundedCornerShape(20.dp),
            colors = CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            elevation = CardDefaults.elevatedCardElevation(defaultElevation = 3.dp)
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
                val allPoints = remember(rows, comparisonRows, chartMode) {
                    (rows + comparisonRows).map { it.extractXY(chartMode) }
                }
                val minX = remember(allPoints) { allPoints.minOf { it.first } }
                val maxX = remember(allPoints) {
                    allPoints.maxOf { it.first }.let { if (it - minX < 1e-4) minX + 1.0 else it }
                }
                val rawMinY = remember(allPoints) { allPoints.minOf { it.second } }
                val rawMaxY = remember(allPoints) { allPoints.maxOf { it.second } }
                val ySpan = (rawMaxY - rawMinY).let { if (it < 1e-4) 1.0 else it }
                val minY = rawMinY - ySpan * 0.08
                val maxY = rawMaxY + ySpan * 0.12

                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(12.dp)
                        .pointerInput(rows, chartMode, minX, maxX) {
                            val leftPadPx = 44.dp.toPx()
                            val rightPadPx = 12.dp.toPx()
                            val plotW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)

                            fun selectAtX(touchX: Float) {
                                val normalized = ((touchX - leftPadPx) / plotW).coerceIn(0f, 1f)
                                val targetX = minX + normalized * (maxX - minX)
                                var bestIdx = 0
                                var bestDist = Double.MAX_VALUE
                                rows.forEachIndexed { idx, row ->
                                    val rx = row.extractXY(chartMode).first
                                    val d = abs(rx - targetX)
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestIdx = idx
                                    }
                                }
                                onSelectIndex(bestIdx)
                                haptics.confirm()
                            }

                            detectTapGestures { offset -> selectAtX(offset.x) }
                        }
                        .pointerInput(rows, chartMode, minX, maxX) {
                            val leftPadPx = 44.dp.toPx()
                            val rightPadPx = 12.dp.toPx()
                            val plotW = (size.width - leftPadPx - rightPadPx).coerceAtLeast(1f)
                            var lastDraggedIdx = -1

                            detectHorizontalDragGestures { change, _ ->
                                val normalized = ((change.position.x - leftPadPx) / plotW).coerceIn(0f, 1f)
                                val targetX = minX + normalized * (maxX - minX)
                                var bestIdx = 0
                                var bestDist = Double.MAX_VALUE
                                rows.forEachIndexed { idx, row ->
                                    val rx = row.extractXY(chartMode).first
                                    val d = abs(rx - targetX)
                                    if (d < bestDist) {
                                        bestDist = d
                                        bestIdx = idx
                                    }
                                }
                                if (bestIdx != lastDraggedIdx) {
                                    lastDraggedIdx = bestIdx
                                    haptics.chartPointMove()
                                    onSelectIndex(bestIdx)
                                }
                            }
                        }
                ) {
                    val leftPad = 44.dp.toPx()
                    val rightPad = 12.dp.toPx()
                    val topPad = 20.dp.toPx()
                    val bottomPad = 32.dp.toPx()
                    val plotW = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                    val plotH = (size.height - topPad - bottomPad).coerceAtLeast(1f)

                    fun toPxX(value: Double): Float =
                        leftPad + (((value - minX) / (maxX - minX)) * plotW).toFloat()

                    fun toPxY(value: Double): Float =
                        topPad + plotH - (((value - minY) / (maxY - minY)) * plotH).toFloat()

                    // Grid & tick labels (4 horizontal, 4 vertical)
                    val gridSteps = 4
                    for (i in 0..gridSteps) {
                        val frac = i.toFloat() / gridSteps
                        val yVal = minY + (maxY - minY) * frac
                        val py = toPxY(yVal)
                        drawLine(
                            color = extendedColors.canvasGrid,
                            start = Offset(leftPad, py),
                            end = Offset(size.width - rightPad, py),
                            strokeWidth = 1.dp.toPx()
                        )
                        val yLabel = textMeasurer.measure(
                            text = String.format(Locale.US, "%.1f", yVal),
                            style = axisLabelStyle
                        )
                        drawText(
                            textLayoutResult = yLabel,
                            topLeft = Offset(
                                (leftPad - yLabel.size.width - 6.dp.toPx()).coerceAtLeast(0f),
                                py - yLabel.size.height / 2f
                            )
                        )

                        val xVal = minX + (maxX - minX) * frac
                        val px = toPxX(xVal)
                        drawLine(
                            color = extendedColors.canvasGrid,
                            start = Offset(px, topPad),
                            end = Offset(px, topPad + plotH),
                            strokeWidth = 1.dp.toPx()
                        )
                        val xLabel = textMeasurer.measure(
                            text = String.format(Locale.US, "%.1f", xVal),
                            style = axisLabelStyle
                        )
                        drawText(
                            textLayoutResult = xLabel,
                            topLeft = Offset(
                                (px - xLabel.size.width / 2f).coerceIn(0f, size.width - xLabel.size.width),
                                topPad + plotH + 4.dp.toPx()
                            )
                        )
                    }

                    // Axis titles
                    val yTitleLayout = textMeasurer.measure(yAxisTitle, style = axisTitleStyle)
                    drawText(
                        textLayoutResult = yTitleLayout,
                        topLeft = Offset(leftPad, 2.dp.toPx())
                    )
                    val xTitleLayout = textMeasurer.measure(xAxisTitle, style = axisTitleStyle)
                    drawText(
                        textLayoutResult = xTitleLayout,
                        topLeft = Offset(
                            size.width - rightPad - xTitleLayout.size.width,
                            size.height - xTitleLayout.size.height
                        )
                    )

                    // Optional comparison curve (dashed)
                    if (comparisonRows.size >= 2) {
                        val compPath = Path().apply {
                            comparisonRows.forEachIndexed { idx, row ->
                                val (rx, ry) = row.extractXY(chartMode)
                                val px = toPxX(rx)
                                val py = toPxY(ry)
                                if (idx == 0) moveTo(px, py) else lineTo(px, py)
                            }
                        }
                        drawPath(
                            path = compPath,
                            color = extendedColors.chartCurveComparison,
                            style = Stroke(
                                width = 2.2.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round,
                                pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                            )
                        )
                    }

                    // Primary data curve
                    if (rows.size >= 2) {
                        val mainPath = Path().apply {
                            rows.forEachIndexed { idx, row ->
                                val (rx, ry) = row.extractXY(chartMode)
                                val px = toPxX(rx)
                                val py = toPxY(ry)
                                if (idx == 0) moveTo(px, py) else lineTo(px, py)
                            }
                        }
                        drawPath(
                            path = mainPath,
                            color = extendedColors.chartCurvePrimary,
                            style = Stroke(
                                width = 3.dp.toPx(),
                                cap = StrokeCap.Round,
                                join = StrokeJoin.Round
                            )
                        )
                    }

                    // Draw individual markers for sparse measured datasets (e.g. video tracking)
                    if (rows.size <= 24) {
                        rows.forEach { row ->
                            val (rx, ry) = row.extractXY(chartMode)
                            drawCircle(
                                color = extendedColors.chartCurvePrimary,
                                radius = 3.5.dp.toPx(),
                                center = Offset(toPxX(rx), toPxY(ry))
                            )
                        }
                    }

                    // Interactive crosshair & selected highlight
                    if (selectedRow != null) {
                        val (sx, sy) = selectedRow.extractXY(chartMode)
                        val px = toPxX(sx)
                        val py = toPxY(sy)
                        drawLine(
                            color = extendedColors.chartCrosshair,
                            start = Offset(px, topPad),
                            end = Offset(px, topPad + plotH),
                            strokeWidth = 1.6.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
                        )
                        drawCircle(
                            color = extendedColors.chartCrosshair.copy(alpha = 0.28f),
                            radius = 12.dp.toPx(),
                            center = Offset(px, py)
                        )
                        drawCircle(
                            color = extendedColors.chartCrosshair,
                            radius = 5.5.dp.toPx(),
                            center = Offset(px, py)
                        )
                    }
                }
            }
        }

        Text(
            text = stringResource(id = R.string.chart_hint_touch),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun SelectedPointReadoutCard(row: KinematicsRow) {
    ElevatedCard(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        )
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Text(
                text = stringResource(id = R.string.chart_readout_title, row.t),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ReadoutCell(label = "x", value = String.format(Locale.US, "%.2f m", row.x))
                ReadoutCell(label = "y", value = String.format(Locale.US, "%.2f m", row.y))
                ReadoutCell(label = "v", value = String.format(Locale.US, "%.2f m/s", row.v))
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                ReadoutCell(label = "vy", value = String.format(Locale.US, "%.2f m/s", row.vy))
                ReadoutCell(label = "vx", value = String.format(Locale.US, "%.2f m/s", row.vx))
                ReadoutCell(label = "ay", value = String.format(Locale.US, "%.2f m/s²", row.ay))
            }
        }
    }
}

@Composable
private fun ReadoutCell(label: String, value: String) {
    Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            text = value,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontFamily = FontFamily.Monospace,
                fontWeight = FontWeight.SemiBold
            ),
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Composable
private fun LegendItem(color: androidx.compose.ui.graphics.Color, label: String) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Canvas(modifier = Modifier.height(8.dp).padding(end = 2.dp)) {
            drawCircle(color = color, radius = 4.dp.toPx(), center = Offset(4.dp.toPx(), size.height / 2f))
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
    }
}

private fun KinematicsRow.extractXY(mode: ChartMode): Pair<Double, Double> = when (mode) {
    ChartMode.Y_VS_X -> x to y
    ChartMode.X_VS_T -> t to x
    ChartMode.Y_VS_T -> t to y
    ChartMode.V_VS_T -> t to v
    ChartMode.VY_VS_T -> t to vy
}
