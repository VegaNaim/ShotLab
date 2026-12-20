package com.shotlab.app.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.sin

class ShotPhysicsEngineTest {

    @Test
    fun simulate_standardShot_producesPhysicallyReasonableRangeHeightAndForce() {
        val params = ShotParameters(
            initialVelocityMs = 25.0,
            launchAngleDeg = 30.0,
            spinRadPerSec = 0.0,
            contactTimeMs = 12.0,
            goalDistanceM = 20.0
        )

        val result = ShotPhysicsEngine.simulate(params)

        // Vacuum upper bounds for comparison (drag must reduce both range and max height)
        val angleRad = Math.toRadians(30.0)
        val vacuumRange = (25.0 * 25.0 * sin(2.0 * angleRad)) / params.gravityMs2
        val vacuumMaxHeight = (25.0 * sin(angleRad)).let { vy0 ->
            (vy0 * vy0) / (2.0 * params.gravityMs2)
        }

        assertTrue("Range should be positive and realistic", result.totalRangeM in 25.0..vacuumRange)
        assertTrue("Max height should be positive and below vacuum max", result.maxHeightM in 4.0..vacuumMaxHeight)
        assertEquals(90.0, result.speedKmh, 0.01)

        // F = m * v0 / dt = 0.43 * 25.0 / 0.012 = 895.833 N
        val expectedForce = (0.43 * 25.0) / 0.012
        assertEquals(expectedForce, result.averageForceN, 0.1)
        assertTrue("Trajectory should contain multiple RK4 samples", result.points.size > 50)
    }

    @Test
    fun simulate_magnusSpin_backspinLiftsAndTopspinDips() {
        val neutral = ShotPhysicsEngine.simulate(
            ShotParameters(initialVelocityMs = 26.0, launchAngleDeg = 20.0, spinRadPerSec = 0.0)
        )
        val backspin = ShotPhysicsEngine.simulate(
            ShotParameters(initialVelocityMs = 26.0, launchAngleDeg = 20.0, spinRadPerSec = 25.0)
        )
        val topspin = ShotPhysicsEngine.simulate(
            ShotParameters(initialVelocityMs = 26.0, launchAngleDeg = 20.0, spinRadPerSec = -25.0)
        )

        assertTrue(
            "Backspin should increase max height over neutral spin",
            backspin.maxHeightM > neutral.maxHeightM
        )
        assertTrue(
            "Backspin should increase total range over neutral spin",
            backspin.totalRangeM > neutral.totalRangeM
        )
        assertTrue(
            "Topspin should reduce max height below neutral spin",
            topspin.maxHeightM < neutral.maxHeightM
        )
        assertTrue(
            "Topspin should reduce total range below neutral spin",
            topspin.totalRangeM < neutral.totalRangeM
        )
    }

    @Test
    fun simulate_evaluatesShortGoalAndOverBarOutcomes() {
        val shortShot = ShotPhysicsEngine.simulate(
            ShotParameters(initialVelocityMs = 8.0, launchAngleDeg = 15.0, goalDistanceM = 25.0)
        )
        assertEquals(GoalOutcome.SHORT, shortShot.outcome)

        val overBarShot = ShotPhysicsEngine.simulate(
            ShotParameters(initialVelocityMs = 35.0, launchAngleDeg = 45.0, goalDistanceM = 15.0)
        )
        assertEquals(GoalOutcome.OVER_BAR, overBarShot.outcome)

        val lowDrivenGoal = ShotPhysicsEngine.simulate(
            ShotParameters(initialVelocityMs = 30.0, launchAngleDeg = 10.0, goalDistanceM = 18.0)
        )
        assertEquals(GoalOutcome.GOAL, lowDrivenGoal.outcome)
    }
}
