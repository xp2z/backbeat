package com.xp2z.backbeat

import kotlin.math.sqrt

/**
 * Detects a deliberate shake from accelerometer samples (m/s^2). Pure Kotlin.
 * Needs [peaksNeeded] strong peaks within [windowMs], then waits [cooldownMs],
 * so a single bump or putting the phone down doesn't trigger it.
 */
class ShakeDetector(
    private val thresholdG: Float = 2.3f,
    private val peaksNeeded: Int = 2,
    private val windowMs: Long = 700,
    private val cooldownMs: Long = 1_500,
    private val peakGapMs: Long = 120,
) {
    private val peaks = ArrayDeque<Long>()
    private var lastShakeMs = Long.MIN_VALUE / 2

    /** Returns true once per detected shake. */
    fun onSample(x: Float, y: Float, z: Float, nowMs: Long): Boolean {
        if (nowMs - lastShakeMs < cooldownMs) return false
        val g = sqrt(x * x + y * y + z * z) / EARTH_GRAVITY
        if (g < thresholdG) return false
        // One physical jolt produces several samples above the threshold; count it once.
        if (peaks.isNotEmpty() && nowMs - peaks.last() < peakGapMs) return false
        peaks.addLast(nowMs)
        while (peaks.isNotEmpty() && nowMs - peaks.first() > windowMs) peaks.removeFirst()
        if (peaks.size < peaksNeeded) return false
        peaks.clear()
        lastShakeMs = nowMs
        return true
    }

    fun reset() {
        peaks.clear()
    }

    private companion object {
        const val EARTH_GRAVITY = 9.80665f
    }
}
