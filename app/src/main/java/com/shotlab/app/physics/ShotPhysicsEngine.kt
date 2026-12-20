package com.shotlab.app.physics

import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sign
import kotlin.math.sin

/**
 * Pure Kotlin 2D soccer shot physics engine using 4th-order Runge-Kutta (RK4) integration.
 * Models gravity, quadratic aerodynamic drag (proportional to v^2), and Magnus lift
 * perpendicular to the instantaneous velocity vector.
 */
object ShotPhysicsEngine {

    const val TIME_STEP_S = 0.005
    private const val MAX_SIMULATION_TIME_S = 15.0
    private const val MAX_LIFT_COEFFICIENT = 0.45

    private data class Derivative(
        val dx: Double,
        val dy: Double,
        val dvx: Double,
        val dvy: Double
    )

    fun simulate(parameters: ShotParameters): ShotResult {
        val v0 = parameters.initialVelocityMs.coerceIn(
            ShotParameters.MIN_VELOCITY_MS,
            ShotParameters.MAX_VELOCITY_MS
        )
        val angleRad = Math.toRadians(
            parameters.launchAngleDeg.coerceIn(
                ShotParameters.MIN_ANGLE_DEG,
                ShotParameters.MAX_ANGLE_DEG
            )
        )
        val contactTimeS = parameters.contactTimeMs.coerceIn(
            ShotParameters.MIN_CONTACT_TIME_MS,
            ShotParameters.MAX_CONTACT_TIME_MS
        ) / 1000.0

        val crossSectionArea = PI * parameters.radiusM * parameters.radiusM
        val dragFactor = 0.5 * parameters.airDensityKgM3 * parameters.dragCoefficient *
            crossSectionArea / parameters.massKg
        val magnusAreaFactor = 0.5 * parameters.airDensityKgM3 * crossSectionArea / parameters.massKg

        var t = 0.0
        var x = 0.0
        var y = 0.0
        var vx = v0 * cos(angleRad)
        var vy = v0 * sin(angleRad)

        val points = ArrayList<TrajectoryPoint>(400)
        points.add(TrajectoryPoint(t = t, x = x, y = y, vx = vx, vy = vy))

        var maxHeight = 0.0
        var heightAtGoal: Double? = null

        val dt = TIME_STEP_S
        while (t < MAX_SIMULATION_TIME_S) {
            val k1 = derivative(vx, vy, parameters, dragFactor, magnusAreaFactor)
            val k2 = derivative(
                vx + 0.5 * dt * k1.dvx,
                vy + 0.5 * dt * k1.dvy,
                parameters,
                dragFactor,
                magnusAreaFactor
            )
            val k3 = derivative(
                vx + 0.5 * dt * k2.dvx,
                vy + 0.5 * dt * k2.dvy,
                parameters,
                dragFactor,
                magnusAreaFactor
            )
            val k4 = derivative(
                vx + dt * k3.dvx,
                vy + dt * k3.dvy,
                parameters,
                dragFactor,
                magnusAreaFactor
            )

            val nextT = t + dt
            val nextX = x + (dt / 6.0) * (k1.dx + 2.0 * k2.dx + 2.0 * k3.dx + k4.dx)
            val nextY = y + (dt / 6.0) * (k1.dy + 2.0 * k2.dy + 2.0 * k3.dy + k4.dy)
            val nextVx = vx + (dt / 6.0) * (k1.dvx + 2.0 * k2.dvx + 2.0 * k3.dvx + k4.dvx)
            val nextVy = vy + (dt / 6.0) * (k1.dvy + 2.0 * k2.dvy + 2.0 * k3.dvy + k4.dvy)

            if (heightAtGoal == null && x < parameters.goalDistanceM && nextX >= parameters.goalDistanceM) {
                val frac = (parameters.goalDistanceM - x) / (nextX - x)
                val interpolatedY = y + frac * (nextY - y)
                if (interpolatedY >= 0.0) {
                    heightAtGoal = interpolatedY
                }
            }

            if (nextY < 0.0 && t > 0.0) {
                val frac = if (y != nextY) y / (y - nextY) else 0.0
                val landT = t + frac * dt
                val landX = x + frac * (nextX - x)
                val landVx = vx + frac * (nextVx - vx)
                val landVy = vy + frac * (nextVy - vy)
                points.add(TrajectoryPoint(t = landT, x = landX, y = 0.0, vx = landVx, vy = landVy))
                t = landT
                x = landX
                break
            }

            t = nextT
            x = nextX
            y = nextY
            vx = nextVx
            vy = nextVy
            maxHeight = max(maxHeight, y)
            points.add(TrajectoryPoint(t = t, x = x, y = y, vx = vx, vy = vy))
        }

        val outcome = evaluateGoalOutcome(
            totalRangeM = x,
            goalDistanceM = parameters.goalDistanceM,
            heightAtGoalM = heightAtGoal
        )

        val speedKmh = v0 * 3.6
        val averageForceN = (parameters.massKg * v0) / contactTimeS

        return ShotResult(
            parameters = parameters,
            points = points,
            speedKmh = speedKmh,
            averageForceN = averageForceN,
            totalRangeM = x,
            maxHeightM = maxHeight,
            flightTimeS = t,
            heightAtGoalM = heightAtGoal,
            outcome = outcome
        )
    }

    private fun derivative(
        vx: Double,
        vy: Double,
        params: ShotParameters,
        dragFactor: Double,
        magnusAreaFactor: Double
    ): Derivative {
        val speed = hypot(vx, vy)
        if (speed < 1e-6) {
            return Derivative(dx = vx, dy = vy, dvx = 0.0, dvy = -params.gravityMs2)
        }

        // Quadratic aerodynamic drag opposite to velocity
        val axDrag = -dragFactor * speed * vx
        val ayDrag = -dragFactor * speed * vy

        // Magnus acceleration perpendicular to velocity:
        // Positive spin (backspin) creates upward lift (-vy, vx); negative spin (topspin) dips downward.
        val spinParameter = (params.radiusM * abs(params.spinRadPerSec)) / speed
        val liftCoefficient = min(MAX_LIFT_COEFFICIENT, spinParameter)
        val magnusAccelMag = magnusAreaFactor * liftCoefficient * speed * speed
        val spinDir = sign(params.spinRadPerSec)
        val axMagnus = spinDir * magnusAccelMag * (-vy / speed)
        val ayMagnus = spinDir * magnusAccelMag * (vx / speed)

        val ax = axDrag + axMagnus
        val ay = -params.gravityMs2 + ayDrag + ayMagnus

        return Derivative(dx = vx, dy = vy, dvx = ax, dvy = ay)
    }

    private fun evaluateGoalOutcome(
        totalRangeM: Double,
        goalDistanceM: Double,
        heightAtGoalM: Double?
    ): GoalOutcome {
        if (totalRangeM < goalDistanceM || heightAtGoalM == null) {
            return GoalOutcome.SHORT
        }
        val lowerBarBound = ShotParameters.GOAL_HEIGHT_M - ShotParameters.CROSSBAR_HIT_TOLERANCE_M
        val upperBarBound = ShotParameters.GOAL_HEIGHT_M + ShotParameters.CROSSBAR_HIT_TOLERANCE_M
        return when {
            heightAtGoalM in lowerBarBound..upperBarBound -> GoalOutcome.HIT_POST
            heightAtGoalM > upperBarBound -> GoalOutcome.OVER_BAR
            else -> GoalOutcome.GOAL
        }
    }
}
