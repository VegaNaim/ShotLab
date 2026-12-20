package com.shotlab.app.ui.components

import android.content.res.Configuration
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.shotlab.app.R
import com.shotlab.app.physics.ShotParameters
import com.shotlab.app.physics.ShotPhysicsEngine
import com.shotlab.app.physics.ShotResult
import com.shotlab.app.ui.theme.ShotLabExtendedColors
import com.shotlab.app.ui.theme.ShotLabTheme
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.min

@Composable
fun TrajectoryCanvas(
    shotResult: ShotResult,
    animationKey: Int,
    modifier: Modifier = Modifier,
    ghostResult: ShotResult? = null,
    ghostLabel: String? = null
) {
    val extendedColors = ShotLabTheme.extendedColors
    val textMeasurer = rememberTextMeasurer()
    val axisTextStyle = TextStyle(
        color = extendedColors.canvasAxisText,
        fontSize = 10.sp
    )

    val progress = remember { Animatable(1f) }
    LaunchedEffect(animationKey) {
        if (animationKey > 0) {
            progress.snapTo(0f)
            val durationMs = (shotResult.flightTimeS * 900.0).toInt().coerceIn(550, 2200)
            progress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = durationMs, easing = LinearEasing)
            )
        } else {
            progress.snapTo(1f)
        }
    }

    val goalLabelText = stringResource(
        id = R.string.canvas_goal_label,
        shotResult.parameters.goalDistanceM
    )
    val axisFormat = stringResource(id = R.string.canvas_axis_m)

    ElevatedCard(
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.elevatedCardColors(
            containerColor = MaterialTheme.colorScheme.surface
        ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 4.dp)
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val leftPad = 34.dp.toPx()
                val rightPad = 18.dp.toPx()
                val topPad = 24.dp.toPx()
                val turfHeight = 24.dp.toPx()
                val groundY = size.height - turfHeight
                val plotWidth = (size.width - leftPad - rightPad).coerceAtLeast(1f)
                val plotHeight = (groundY - topPad).coerceAtLeast(1f)

                // Sky backdrop
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            extendedColors.canvasSkyTop,
                            extendedColors.canvasSkyBottom
                        ),
                        startY = 0f,
                        endY = groundY
                    ),
                    size = Size(size.width, groundY)
                )

                // Compute dynamic world bounds so both shot, ghost, and goal fit comfortably
                val ghostMaxX = ghostResult?.totalRangeM ?: 0.0
                val ghostMaxY = ghostResult?.maxHeightM ?: 0.0
                val worldMaxX = max(
                    max(shotResult.totalRangeM, ghostMaxX),
                    shotResult.parameters.goalDistanceM + 4.0
                ).coerceAtLeast(25.0) * 1.08

                val worldMaxY = max(
                    max(shotResult.maxHeightM, ghostMaxY),
                    ShotParameters.GOAL_HEIGHT_M * 2.5
                ).coerceAtLeast(8.0) * 1.18

                fun toCanvasX(metersX: Double): Float =
                    leftPad + ((metersX / worldMaxX) * plotWidth).toFloat()

                fun toCanvasY(metersY: Double): Float =
                    groundY - ((metersY / worldMaxY) * plotHeight).toFloat()

                // Coordinate grid lines
                val xStep = if (worldMaxX > 45.0) 10 else 5
                var gx = xStep
                while (gx < worldMaxX) {
                    val cx = toCanvasX(gx.toDouble())
                    drawLine(
                        color = extendedColors.canvasGrid,
                        start = Offset(cx, topPad),
                        end = Offset(cx, groundY),
                        strokeWidth = 1.dp.toPx()
                    )
                    val labelLayout = textMeasurer.measure(
                        text = String.format(axisFormat, gx.toFloat()),
                        style = axisTextStyle
                    )
                    drawText(
                        textLayoutResult = labelLayout,
                        topLeft = Offset(
                            cx - labelLayout.size.width / 2f,
                            groundY + 4.dp.toPx()
                        )
                    )
                    gx += xStep
                }

                val yStep = ceil(worldMaxY / 4.0).toInt().coerceAtLeast(2)
                var gy = yStep
                while (gy < worldMaxY) {
                    val cy = toCanvasY(gy.toDouble())
                    drawLine(
                        color = extendedColors.canvasGrid,
                        start = Offset(leftPad, cy),
                        end = Offset(size.width - rightPad, cy),
                        strokeWidth = 1.dp.toPx()
                    )
                    val labelLayout = textMeasurer.measure(
                        text = String.format(axisFormat, gy.toFloat()),
                        style = axisTextStyle
                    )
                    drawText(
                        textLayoutResult = labelLayout,
                        topLeft = Offset(
                            4.dp.toPx(),
                            cy - labelLayout.size.height / 2f
                        )
                    )
                    gy += yStep
                }

                // Turf ground strip
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(
                            extendedColors.canvasTurfTop,
                            extendedColors.canvasTurfBottom
                        ),
                        startY = groundY,
                        endY = size.height
                    ),
                    topLeft = Offset(0f, groundY),
                    size = Size(size.width, turfHeight)
                )

                // Goal frame at selected distance (2.44 m height)
                drawSoccerGoal(
                    goalX = toCanvasX(shotResult.parameters.goalDistanceM),
                    goalTopY = toCanvasY(ShotParameters.GOAL_HEIGHT_M),
                    groundY = groundY,
                    goalDepthPx = ((1.8 / worldMaxX) * plotWidth).toFloat().coerceIn(14f, 32f),
                    colors = extendedColors
                )

                // Ghost comparison trajectory (dashed)
                if (ghostResult != null && ghostResult.points.size >= 2) {
                    val ghostPath = Path().apply {
                        ghostResult.points.forEachIndexed { index, pt ->
                            val px = toCanvasX(pt.x)
                            val py = toCanvasY(pt.y)
                            if (index == 0) moveTo(px, py) else lineTo(px, py)
                        }
                    }
                    drawPath(
                        path = ghostPath,
                        color = extendedColors.trajectoryGhost,
                        style = Stroke(
                            width = 2.5.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round,
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(12f, 10f), 0f)
                        )
                    )
                }

                // Animated primary trajectory + luminous trail + soccer ball
                val pts = shotResult.points
                if (pts.size >= 2) {
                    val currentProgress = progress.value.coerceIn(0f, 1f)
                    val targetFloatIndex = currentProgress * (pts.size - 1)
                    val endIdx = min(pts.size - 1, targetFloatIndex.toInt())
                    val frac = targetFloatIndex - endIdx

                    val trailPath = Path()
                    for (i in 0..endIdx) {
                        val px = toCanvasX(pts[i].x)
                        val py = toCanvasY(pts[i].y)
                        if (i == 0) trailPath.moveTo(px, py) else trailPath.lineTo(px, py)
                    }

                    val headX: Float
                    val headY: Float
                    if (endIdx < pts.size - 1 && frac > 0f) {
                        val p0 = pts[endIdx]
                        val p1 = pts[endIdx + 1]
                        headX = toCanvasX(p0.x + (p1.x - p0.x) * frac)
                        headY = toCanvasY(p0.y + (p1.y - p0.y) * frac)
                        trailPath.lineTo(headX, headY)
                    } else {
                        headX = toCanvasX(pts[endIdx].x)
                        headY = toCanvasY(pts[endIdx].y)
                    }

                    // Outer luminous glow
                    drawPath(
                        path = trailPath,
                        color = extendedColors.trajectoryGlow,
                        style = Stroke(
                            width = 9.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )
                    // Core trajectory line
                    drawPath(
                        path = trailPath,
                        color = extendedColors.trajectoryMain,
                        style = Stroke(
                            width = 3.dp.toPx(),
                            cap = StrokeCap.Round,
                            join = StrokeJoin.Round
                        )
                    )

                    // Ball glow halo
                    drawCircle(
                        color = extendedColors.trajectoryGlow,
                        radius = 11.dp.toPx(),
                        center = Offset(headX, headY)
                    )
                    // Ball body
                    drawCircle(
                        color = extendedColors.ballFill,
                        radius = 6.dp.toPx(),
                        center = Offset(headX, headY)
                    )
                    drawCircle(
                        color = extendedColors.ballStroke,
                        radius = 6.dp.toPx(),
                        center = Offset(headX, headY),
                        style = Stroke(width = 1.8.dp.toPx())
                    )
                }
            }

            // Top overlay row: Goal distance / ghost badge on left, outcome badge on right
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .align(Alignment.TopCenter)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.88f)
                ) {
                    val caption = if (ghostResult != null) {
                        stringResource(
                            id = R.string.ghost_comparison_active,
                            ghostLabel ?: stringResource(id = R.string.ghost_default_label)
                        )
                    } else {
                        goalLabelText
                    }
                    Text(
                        text = caption,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }

                OutcomeBadge(outcome = shotResult.outcome)
            }
        }
    }
}

private fun DrawScope.drawSoccerGoal(
    goalX: Float,
    goalTopY: Float,
    groundY: Float,
    goalDepthPx: Float,
    colors: ShotLabExtendedColors
) {
    val netBackTopX = goalX + goalDepthPx * 0.75f
    val netBackBottomX = goalX + goalDepthPx

    // Net polygon outline and diagonal mesh
    val netPath = Path().apply {
        moveTo(goalX, goalTopY)
        lineTo(netBackTopX, goalTopY + 3.dp.toPx())
        lineTo(netBackBottomX, groundY)
        lineTo(goalX, groundY)
        close()
    }
    drawPath(
        path = netPath,
        color = colors.canvasGoalNet,
        style = Stroke(width = 1.2.dp.toPx())
    )

    val meshRows = 4
    for (i in 1 until meshRows) {
        val ratio = i.toFloat() / meshRows
        val y = goalTopY + (groundY - goalTopY) * ratio
        val backX = netBackTopX + (netBackBottomX - netBackTopX) * ratio
        drawLine(
            color = colors.canvasGoalNet,
            start = Offset(goalX, y),
            end = Offset(backX, y),
            strokeWidth = 1.dp.toPx()
        )
    }

    // Front vertical post
    drawLine(
        color = colors.canvasGoalPost,
        start = Offset(goalX, groundY),
        end = Offset(goalX, goalTopY),
        strokeWidth = 3.2.dp.toPx(),
        cap = StrokeCap.Round
    )
    // Crossbar cap
    drawCircle(
        color = colors.canvasGoalPost,
        radius = 3.dp.toPx(),
        center = Offset(goalX, goalTopY)
    )
}

@Preview(name = "TrajectoryCanvas Light", showBackground = true)
@Preview(
    name = "TrajectoryCanvas Dark",
    uiMode = Configuration.UI_MODE_NIGHT_YES,
    showBackground = true
)
@Composable
private fun TrajectoryCanvasPreview() {
    val primary = ShotPhysicsEngine.simulate(
        ShotParameters(initialVelocityMs = 27.0, launchAngleDeg = 18.0, goalDistanceM = 20.0)
    )
    val ghost = ShotPhysicsEngine.simulate(
        ShotParameters(initialVelocityMs = 24.0, launchAngleDeg = 28.0, goalDistanceM = 20.0)
    )
    ShotLabTheme {
        TrajectoryCanvas(
            shotResult = primary,
            ghostResult = ghost,
            ghostLabel = "Récord",
            animationKey = 0,
            modifier = Modifier
                .padding(16.dp)
                .height(240.dp)
        )
    }
}
