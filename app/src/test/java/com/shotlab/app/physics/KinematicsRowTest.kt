package com.shotlab.app.physics

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KinematicsRowTest {

    @Test
    fun fromTrajectory_computesTotalSpeedAndFiniteDifferenceAccelerations() {
        val points = listOf(
            TrajectoryPoint(t = 0.0, x = 0.0, y = 0.0, vx = 20.0, vy = 10.0),
            TrajectoryPoint(t = 0.1, x = 2.0, y = 0.95, vx = 19.0, vy = 9.0),
            TrajectoryPoint(t = 0.2, x = 3.9, y = 1.80, vx = 18.0, vy = 8.0)
        )

        val rows = KinematicsAnalyzer.fromTrajectory(points)
        assertEquals(3, rows.size)

        // Speed at t=0: sqrt(20^2 + 10^2) = 22.3606...
        assertEquals(22.36, rows[0].v, 0.01)

        // Constant deceleration: ax = -10 m/s^2, ay = -10 m/s^2
        assertEquals(-10.0, rows[0].ax, 0.01)
        assertEquals(-10.0, rows[0].ay, 0.01)
        assertEquals(-10.0, rows[1].ax, 0.01)
        assertEquals(-10.0, rows[1].ay, 0.01)
        assertEquals(-10.0, rows[2].ax, 0.01)
        assertEquals(-10.0, rows[2].ay, 0.01)
    }

    @Test
    fun sample_filtersByTimeIntervalAndPreservesEndpoints() {
        val result = ShotPhysicsEngine.simulate(
            ShotParameters(initialVelocityMs = 25.0, launchAngleDeg = 30.0)
        )
        val rawRows = KinematicsAnalyzer.fromTrajectory(result.points)
        val sampled010 = KinematicsAnalyzer.sample(rawRows, SamplingInterval.STEP_0_10)

        assertTrue("Sampled rows should be significantly fewer than raw RK4 rows", sampled010.size < rawRows.size / 10)
        assertEquals(rawRows.first().t, sampled010.first().t, 1e-6)
        assertEquals(rawRows.last().t, sampled010.last().t, 1e-6)
    }

    @Test
    fun toCsv_generatesValidHeaderAndFormattedRows() {
        val rows = listOf(
            KinematicsRow(t = 0.0, x = 0.0, y = 0.0, vx = 20.0, vy = 10.0, v = 22.36, ax = -2.5, ay = -9.81),
            KinematicsRow(t = 0.05, x = 1.0, y = 0.48, vx = 19.88, vy = 9.51, v = 22.04, ax = -2.4, ay = -9.81)
        )

        val csv = KinematicsAnalyzer.toCsv(rows)
        val lines = csv.trim().lines()

        assertEquals(3, lines.size)
        assertEquals("t (s),x (m),y (m),vx (m/s),vy (m/s),v (m/s),ax (m/s2),ay (m/s2)", lines[0])
        assertEquals("0.000,0.00,0.00,20.00,10.00,22.36,-2.50,-9.81", lines[1])
        assertEquals("0.050,1.00,0.48,19.88,9.51,22.04,-2.40,-9.81", lines[2])
    }
}
