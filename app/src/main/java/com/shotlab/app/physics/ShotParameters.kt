package com.shotlab.app.physics

/**
 * Physical parameters of a soccer shot. Pure Kotlin — zero Android dependencies.
 */
data class ShotParameters(
    val initialVelocityMs: Double = DEFAULT_VELOCITY_MS,
    val launchAngleDeg: Double = DEFAULT_ANGLE_DEG,
    val spinRadPerSec: Double = DEFAULT_SPIN_RAD_S,
    val contactTimeMs: Double = DEFAULT_CONTACT_TIME_MS,
    val goalDistanceM: Double = DEFAULT_GOAL_DISTANCE_M,
    val massKg: Double = BALL_MASS_KG,
    val radiusM: Double = BALL_RADIUS_M,
    val gravityMs2: Double = GRAVITY_MS2,
    val airDensityKgM3: Double = AIR_DENSITY_KGM3,
    val dragCoefficient: Double = DEFAULT_DRAG_COEFFICIENT
) {
    companion object {
        const val MIN_VELOCITY_MS = 5.0
        const val MAX_VELOCITY_MS = 45.0
        const val DEFAULT_VELOCITY_MS = 26.0

        const val MIN_ANGLE_DEG = 5.0
        const val MAX_ANGLE_DEG = 75.0
        const val DEFAULT_ANGLE_DEG = 20.0

        const val MIN_SPIN_RAD_S = -30.0
        const val MAX_SPIN_RAD_S = 30.0
        const val DEFAULT_SPIN_RAD_S = 0.0

        const val MIN_CONTACT_TIME_MS = 8.0
        const val MAX_CONTACT_TIME_MS = 20.0
        const val DEFAULT_CONTACT_TIME_MS = 12.0

        const val MIN_GOAL_DISTANCE_M = 10.0
        const val MAX_GOAL_DISTANCE_M = 35.0
        const val DEFAULT_GOAL_DISTANCE_M = 20.0

        const val BALL_MASS_KG = 0.43
        const val BALL_RADIUS_M = 0.11
        const val GRAVITY_MS2 = 9.81
        const val AIR_DENSITY_KGM3 = 1.225
        const val DEFAULT_DRAG_COEFFICIENT = 0.25

        const val GOAL_HEIGHT_M = 2.44
        const val CROSSBAR_HIT_TOLERANCE_M = 0.14
    }
}
