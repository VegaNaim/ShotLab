package com.shotlab.app.physics

/**
 * Single state sample along the simulated 2D trajectory.
 */
data class TrajectoryPoint(
    val t: Double,
    val x: Double,
    val y: Double,
    val vx: Double,
    val vy: Double
)
