package com.harroyuz.ddrchartviewer.domain

import kotlin.math.atan2
import kotlin.math.floor
import kotlin.math.hypot
import kotlin.math.roundToInt

enum class SpeedMode { REAL_SPEED, HI_SPEED }

data class PlayerSettings(
    val speed: Float = 1f,
    val speedMode: SpeedMode = SpeedMode.REAL_SPEED,
    val realSpeed: Int = 120,
    val fieldHeight: Int = 1000,
    val constant: Boolean = false,
    val constantMs: Int = 1000,
    val mirror: Boolean = false,
    val reverse: Boolean = false,
    val flip: Boolean = false,
) {
    fun normalized() = copy(
        speed = if (speed.isFinite()) (speed.coerceIn(.25f, 8f) * 100).roundToInt() / 100f else 1f,
        realSpeed = realSpeed.coerceIn(10, 2000),
        fieldHeight = fieldHeight.coerceIn(200, 1000),
        constantMs = ((constantMs.coerceIn(100, 3000) + 5) / 10) * 10,
    )
}

// Measured DDR WORLD field travel time in seconds is approximately 370 / scroll BPM.
internal const val DDR_TRAVEL_FACTOR = 370.0

internal fun playerPixelsPerBeat(settings: PlayerSettings, chartMaxBpm: Double, travelDistance: Float): Float {
    val multiplier = if (settings.speedMode == SpeedMode.REAL_SPEED) {
        (floor(settings.realSpeed * 100.0 / chartMaxBpm) / 100.0).coerceIn(.25, 8.0)
    } else settings.speed.toDouble()
    return (travelDistance.coerceAtLeast(1f) * multiplier * 60.0 / DDR_TRAVEL_FACTOR).toFloat()
}

internal fun playerFieldHeight(available: Float, fraction: Int): Float =
    available.coerceAtLeast(0f) * fraction.coerceIn(200, 1000) / 1000f

/** Visibility uses judgment time, including STOP/DELAY, rather than beat distance. */
internal fun constantAlpha(secondsUntilJudgment: Double, windowMs: Int): Float {
    val window = windowMs.coerceIn(100, 3000) / 1000.0
    val fade = minOf(.1, window)
    return ((window - secondsUntilJudgment) / fade).toFloat().coerceIn(0f, 1f)
}

/** Same clockwise gesture and dead zone as the IIDX rotary control. */
internal class RotaryAdjustment(initial: Float, private val minimum: Float, private val maximum: Float) {
    var value = initial.coerceIn(minimum, maximum)
        private set
    private var lastAngle: Float? = null
    fun move(x: Float, y: Float, deadZone: Float, unitsPerTurn: Float): Float {
        if (hypot(x, y) < deadZone) { lastAngle = null; return value }
        val angle = Math.toDegrees(atan2(y, x).toDouble()).toFloat()
        lastAngle?.let { previous ->
            val delta = (angle - previous + 540f) % 360f - 180f
            value = (value + delta * unitsPerTurn / 360f).coerceIn(minimum, maximum)
        }
        lastAngle = angle
        return value
    }
}
