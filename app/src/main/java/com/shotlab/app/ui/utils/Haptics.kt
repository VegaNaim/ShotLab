package com.shotlab.app.ui.utils

import android.os.Build
import android.os.SystemClock
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalView

/**
 * Reusable, system-respecting haptic feedback controller for ShotLab.
 * Uses [View.performHapticFeedback] with modern [HapticFeedbackConstants] and no deprecated APIs.
 */
@Stable
class ShotLabHaptics(private val view: View) {

    private var lastSliderTickMs: Long = 0L
    private var lastChartMoveMs: Long = 0L

    /** Clear tactile click for primary/secondary buttons and TopAppBar actions. */
    fun buttonClick() {
        view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
    }

    /** Distinct confirmation pulse for key actions (Simulate, Export CSV, marking points). */
    fun confirm() {
        val constant = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            HapticFeedbackConstants.CONFIRM
        } else {
            HapticFeedbackConstants.CONTEXT_CLICK
        }
        view.performHapticFeedback(constant)
    }

    /** Subtle light tap for cards, FilterChips, tabs, and selectable table rows. */
    fun lightTap() {
        view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
    }

    /** Throttled tick for Sliders so dragging feels crisp without saturating the motor. */
    fun sliderTick() {
        val now = SystemClock.uptimeMillis()
        if (now - lastSliderTickMs >= SLIDER_THROTTLE_MS) {
            lastSliderTickMs = now
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    /** Throttled tactile pulse when scrubbing across points in KinematicsChart. */
    fun chartPointMove() {
        val now = SystemClock.uptimeMillis()
        if (now - lastChartMoveMs >= CHART_THROTTLE_MS) {
            lastChartMoveMs = now
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    private companion object {
        const val SLIDER_THROTTLE_MS = 45L
        const val CHART_THROTTLE_MS = 35L
    }
}

@Composable
fun rememberShotLabHaptics(): ShotLabHaptics {
    val view = LocalView.current
    return remember(view) { ShotLabHaptics(view) }
}
