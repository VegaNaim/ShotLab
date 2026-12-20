package com.shotlab.app.physics

/**
 * Aggregated result of a simulated shot.
 */
data class ShotResult(
    val parameters: ShotParameters,
    val points: List<TrajectoryPoint>,
    val speedKmh: Double,
    val averageForceN: Double,
    val totalRangeM: Double,
    val maxHeightM: Double,
    val flightTimeS: Double,
    val heightAtGoalM: Double?,
    val outcome: GoalOutcome
)
