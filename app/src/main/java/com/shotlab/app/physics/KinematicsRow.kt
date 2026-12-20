package com.shotlab.app.physics

import java.util.Locale
import kotlin.math.hypot

/**
 * Sampling interval for filtering kinematics rows in the data table.
 */
enum class SamplingInterval(val stepSeconds: Double?) {
    ALL(null),
    STEP_0_05(0.05),
    STEP_0_10(0.10),
    STEP_0_20(0.20)
}

/**
 * Raw measured position sample (e.g. from video frame tracking), relative to origin (0, 0).
 */
data class MeasuredPosition(
    val t: Double,
    val x: Double,
    val y: Double
)

/**
 * Single row of kinematic telemetry for tables, charts, and CSV export.
 * Pure Kotlin — zero Android dependencies.
 */
data class KinematicsRow(
    val t: Double,
    val x: Double,
    val y: Double,
    val vx: Double,
    val vy: Double,
    val v: Double,
    val ax: Double,
    val ay: Double
)

object KinematicsAnalyzer {

    /**
     * Converts a list of [TrajectoryPoint] into [KinematicsRow] entries, computing total speed [v]
     * and finite-difference accelerations [ax], [ay].
     */
    fun fromTrajectory(points: List<TrajectoryPoint>): List<KinematicsRow> {
        if (points.isEmpty()) return emptyList()
        if (points.size == 1) {
            val p = points[0]
            return listOf(
                KinematicsRow(
                    t = p.t,
                    x = p.x,
                    y = p.y,
                    vx = p.vx,
                    vy = p.vy,
                    v = hypot(p.vx, p.vy),
                    ax = 0.0,
                    ay = 0.0
                )
            )
        }

        val lastIdx = points.lastIndex
        return points.mapIndexed { index, p ->
            val (ax, ay) = when (index) {
                0 -> finiteDiff(points[0], points[1])
                lastIdx -> finiteDiff(points[lastIdx - 1], points[lastIdx])
                else -> finiteDiff(points[index - 1], points[index + 1])
            }
            KinematicsRow(
                t = p.t,
                x = p.x,
                y = p.y,
                vx = p.vx,
                vy = p.vy,
                v = hypot(p.vx, p.vy),
                ax = ax,
                ay = ay
            )
        }
    }

    /**
     * Converts raw measured positions (e.g. from multi-frame video tracking) into [KinematicsRow]s
     * by computing velocities and accelerations via finite differences.
     */
    fun fromMeasuredPositions(samples: List<MeasuredPosition>): List<KinematicsRow> {
        if (samples.isEmpty()) return emptyList()
        val sorted = samples.sortedBy { it.t }
        if (sorted.size == 1) {
            val s = sorted[0]
            return listOf(
                KinematicsRow(t = s.t, x = s.x, y = s.y, vx = 0.0, vy = 0.0, v = 0.0, ax = 0.0, ay = 0.0)
            )
        }

        val lastIdx = sorted.lastIndex
        val trajectoryPoints = sorted.mapIndexed { index, s ->
            val (vx, vy) = when (index) {
                0 -> velocityDiff(sorted[0], sorted[1])
                lastIdx -> velocityDiff(sorted[lastIdx - 1], sorted[lastIdx])
                else -> velocityDiff(sorted[index - 1], sorted[index + 1])
            }
            TrajectoryPoint(t = s.t, x = s.x, y = s.y, vx = vx, vy = vy)
        }
        return fromTrajectory(trajectoryPoints)
    }

    /**
     * Downsamples rows according to [interval] while always preserving the first and last sample.
     */
    fun sample(rows: List<KinematicsRow>, interval: SamplingInterval): List<KinematicsRow> {
        val step = interval.stepSeconds ?: return rows
        if (rows.size <= 2) return rows

        val sampled = ArrayList<KinematicsRow>()
        sampled.add(rows.first())
        var lastT = rows.first().t

        for (i in 1 until rows.lastIndex) {
            val row = rows[i]
            if (row.t - lastT >= step - 1e-4) {
                sampled.add(row)
                lastT = row.t
            }
        }
        val last = rows.last()
        if (sampled.last().t < last.t - 1e-6) {
            sampled.add(last)
        }
        return sampled
    }

    /**
     * Generates a standard RFC-4180 CSV string suitable for Excel and Google Sheets.
     */
    fun toCsv(rows: List<KinematicsRow>): String {
        val sb = StringBuilder()
        sb.appendLine("t (s),x (m),y (m),vx (m/s),vy (m/s),v (m/s),ax (m/s2),ay (m/s2)")
        for (row in rows) {
            sb.appendLine(
                String.format(
                    Locale.US,
                    "%.3f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f,%.2f",
                    row.t,
                    row.x,
                    row.y,
                    row.vx,
                    row.vy,
                    row.v,
                    row.ax,
                    row.ay
                )
            )
        }
        return sb.toString()
    }

    private fun finiteDiff(a: TrajectoryPoint, b: TrajectoryPoint): Pair<Double, Double> {
        val dt = b.t - a.t
        if (dt <= 1e-6) return 0.0 to 0.0
        return ((b.vx - a.vx) / dt) to ((b.vy - a.vy) / dt)
    }

    private fun velocityDiff(a: MeasuredPosition, b: MeasuredPosition): Pair<Double, Double> {
        val dt = b.t - a.t
        if (dt <= 1e-6) return 0.0 to 0.0
        return ((b.x - a.x) / dt) to ((b.y - a.y) / dt)
    }
}
