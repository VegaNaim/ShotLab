package com.shotlab.app.ui.theme

import androidx.compose.runtime.Immutable
import androidx.compose.ui.graphics.Color

// Light sporty palette (daylight pitch & telemetry)
val LightPrimary = Color(0xFF007A43)
val LightOnPrimary = Color(0xFFFFFFFF)
val LightPrimaryContainer = Color(0xFFAAF6C3)
val LightOnPrimaryContainer = Color(0xFF002110)

val LightSecondary = Color(0xFF00677D)
val LightOnSecondary = Color(0xFFFFFFFF)
val LightSecondaryContainer = Color(0xFFB4EBFF)
val LightOnSecondaryContainer = Color(0xFF001F27)

val LightTertiary = Color(0xFFB36B00)
val LightOnTertiary = Color(0xFFFFFFFF)
val LightTertiaryContainer = Color(0xFFFFDDB8)
val LightOnTertiaryContainer = Color(0xFF2B1700)

val LightBackground = Color(0xFFF4F8F5)
val LightOnBackground = Color(0xFF101C15)
val LightSurface = Color(0xFFFFFFFF)
val LightOnSurface = Color(0xFF101C15)
val LightSurfaceVariant = Color(0xFFE1ECE4)
val LightOnSurfaceVariant = Color(0xFF3E4F44)
val LightOutline = Color(0xFF6F8074)
val LightError = Color(0xFFBA1A1A)
val LightOnError = Color(0xFFFFFFFF)

// Dark high-contrast night stadium palette
val DarkPrimary = Color(0xFF39FF88)
val DarkOnPrimary = Color(0xFF00391B)
val DarkPrimaryContainer = Color(0xFF00522A)
val DarkOnPrimaryContainer = Color(0xFF9EFFBE)

val DarkSecondary = Color(0xFF38E8FF)
val DarkOnSecondary = Color(0xFF003640)
val DarkSecondaryContainer = Color(0xFF004F5D)
val DarkOnSecondaryContainer = Color(0xFFB4F3FF)

val DarkTertiary = Color(0xFFFFD166)
val DarkOnTertiary = Color(0xFF3B2600)
val DarkTertiaryContainer = Color(0xFF563900)
val DarkOnTertiaryContainer = Color(0xFFFFE4A8)

val DarkBackground = Color(0xFF070D11)
val DarkOnBackground = Color(0xFFE7F2EC)
val DarkSurface = Color(0xFF0D161D)
val DarkOnSurface = Color(0xFFE7F2EC)
val DarkSurfaceVariant = Color(0xFF17242E)
val DarkOnSurfaceVariant = Color(0xFFA7BCC8)
val DarkOutline = Color(0xFF3D5260)
val DarkError = Color(0xFFFF6B6B)
val DarkOnError = Color(0xFF470007)

@Immutable
data class ShotLabExtendedColors(
    val canvasSkyTop: Color,
    val canvasSkyBottom: Color,
    val canvasGrid: Color,
    val canvasAxisText: Color,
    val canvasTurfTop: Color,
    val canvasTurfBottom: Color,
    val canvasGoalPost: Color,
    val canvasGoalNet: Color,
    val trajectoryMain: Color,
    val trajectoryGlow: Color,
    val trajectoryGhost: Color,
    val ballFill: Color,
    val ballStroke: Color,
    val outcomeGoal: Color,
    val outcomeGoalContainer: Color,
    val outcomeOverBar: Color,
    val outcomeOverBarContainer: Color,
    val outcomeShort: Color,
    val outcomeShortContainer: Color,
    val outcomePost: Color,
    val outcomePostContainer: Color,
    val overlayPointPrimary: Color,
    val overlayPointSecondary: Color,
    val overlayReference: Color,
    val videoBackdrop: Color,
    val chartCurvePrimary: Color,
    val chartCurveComparison: Color,
    val chartCrosshair: Color,
    val tableRowAlt: Color,
    val tableRowSelected: Color
)

val LightExtendedColors = ShotLabExtendedColors(
    canvasSkyTop = Color(0xFFE9F4EE),
    canvasSkyBottom = Color(0xFFF7FBF8),
    canvasGrid = Color(0xFFC8DBD0),
    canvasAxisText = Color(0xFF455A4E),
    canvasTurfTop = Color(0xFF2EA85D),
    canvasTurfBottom = Color(0xFF1B7B42),
    canvasGoalPost = Color(0xFF1F2D25),
    canvasGoalNet = Color(0x66455A4E),
    trajectoryMain = Color(0xFF007A43),
    trajectoryGlow = Color(0x4400B865),
    trajectoryGhost = Color(0x9900677D),
    ballFill = Color(0xFFFFFFFF),
    ballStroke = Color(0xFF101C15),
    outcomeGoal = Color(0xFF005E32),
    outcomeGoalContainer = Color(0xFFB7F8CC),
    outcomeOverBar = Color(0xFF9C4100),
    outcomeOverBarContainer = Color(0xFFFFDCC4),
    outcomeShort = Color(0xFF9B1C1C),
    outcomeShortContainer = Color(0xFFFFDAD6),
    outcomePost = Color(0xFF7A5300),
    outcomePostContainer = Color(0xFFFFE59E),
    overlayPointPrimary = Color(0xFF00C853),
    overlayPointSecondary = Color(0xFF00B0FF),
    overlayReference = Color(0xFFFFAB00),
    videoBackdrop = Color(0xFF0B1217),
    chartCurvePrimary = Color(0xFF007A43),
    chartCurveComparison = Color(0xFF00677D),
    chartCrosshair = Color(0xFFB36B00),
    tableRowAlt = Color(0xFFF0F6F2),
    tableRowSelected = Color(0xFFCCF5DA)
)

val DarkExtendedColors = ShotLabExtendedColors(
    canvasSkyTop = Color(0xFF07111A),
    canvasSkyBottom = Color(0xFF0D1E29),
    canvasGrid = Color(0xFF1E3645),
    canvasAxisText = Color(0xFF9BB4C4),
    canvasTurfTop = Color(0xFF1C6B3C),
    canvasTurfBottom = Color(0xFF0F3D22),
    canvasGoalPost = Color(0xFFF0F7FA),
    canvasGoalNet = Color(0x55CFE3EE),
    trajectoryMain = Color(0xFF39FF88),
    trajectoryGlow = Color(0x5539FF88),
    trajectoryGhost = Color(0xAA38E8FF),
    ballFill = Color(0xFFFFFFFF),
    ballStroke = Color(0xFF39FF88),
    outcomeGoal = Color(0xFF00391B),
    outcomeGoalContainer = Color(0xFF39FF88),
    outcomeOverBar = Color(0xFF421A00),
    outcomeOverBarContainer = Color(0xFFFFB26B),
    outcomeShort = Color(0xFF470007),
    outcomeShortContainer = Color(0xFFFF7A7A),
    outcomePost = Color(0xFF3A2500),
    outcomePostContainer = Color(0xFFFFD166),
    overlayPointPrimary = Color(0xFF39FF88),
    overlayPointSecondary = Color(0xFF38E8FF),
    overlayReference = Color(0xFFFFD166),
    videoBackdrop = Color(0xFF04080B),
    chartCurvePrimary = Color(0xFF39FF88),
    chartCurveComparison = Color(0xFF38E8FF),
    chartCrosshair = Color(0xFFFFD166),
    tableRowAlt = Color(0xFF121E26),
    tableRowSelected = Color(0xFF143C29)
)
