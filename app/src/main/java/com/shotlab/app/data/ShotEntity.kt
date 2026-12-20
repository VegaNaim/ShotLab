package com.shotlab.app.data

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.shotlab.app.physics.GoalOutcome
import com.shotlab.app.physics.ShotParameters
import com.shotlab.app.physics.ShotResult

@Entity(tableName = "shots")
data class ShotEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0L,
    val timestampMillis: Long,
    val initialVelocityMs: Double,
    val launchAngleDeg: Double,
    val spinRadPerSec: Double,
    val contactTimeMs: Double,
    val goalDistanceM: Double,
    val speedKmh: Double,
    val averageForceN: Double,
    val totalRangeM: Double,
    val maxHeightM: Double,
    val outcome: String,
    val label: String? = null
) {
    fun toGoalOutcome(): GoalOutcome =
        runCatching { GoalOutcome.valueOf(outcome) }.getOrDefault(GoalOutcome.SHORT)

    fun toShotParameters(): ShotParameters = ShotParameters(
        initialVelocityMs = initialVelocityMs,
        launchAngleDeg = launchAngleDeg,
        spinRadPerSec = spinRadPerSec,
        contactTimeMs = contactTimeMs,
        goalDistanceM = goalDistanceM
    )

    companion object {
        fun fromResult(
            result: ShotResult,
            timestampMillis: Long = System.currentTimeMillis(),
            label: String? = null
        ): ShotEntity = ShotEntity(
            timestampMillis = timestampMillis,
            initialVelocityMs = result.parameters.initialVelocityMs,
            launchAngleDeg = result.parameters.launchAngleDeg,
            spinRadPerSec = result.parameters.spinRadPerSec,
            contactTimeMs = result.parameters.contactTimeMs,
            goalDistanceM = result.parameters.goalDistanceM,
            speedKmh = result.speedKmh,
            averageForceN = result.averageForceN,
            totalRangeM = result.totalRangeM,
            maxHeightM = result.maxHeightM,
            outcome = result.outcome.name,
            label = label
        )
    }
}
