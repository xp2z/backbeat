package com.xp2z.backbeat

enum class ButtonEvent { DOWN, CHANGE, UP }

/**
 * Turns Glyph button events into [Gesture.PRESS] or [Gesture.LONG_PRESS]. Pure Kotlin; times are in ms on any
 * monotonic clock. Acts only on release. CHANGE (the system's ~500 ms
 * long-press signal) is ignored so one press can never trigger twice.
 */
class GestureDetector(
    private val minPressMs: Long = MIN_PRESS_MS,
    private val longPressMs: Long = LONG_PRESS_MS,
) {
    private var downAtMs: Long? = null

    /** Returns the completed gesture, or null. */
    fun onEvent(event: ButtonEvent, nowMs: Long): Gesture? = when (event) {
        ButtonEvent.DOWN -> {
            downAtMs = nowMs
            null
        }
        ButtonEvent.CHANGE -> null
        ButtonEvent.UP -> {
            val down = downAtMs
            downAtMs = null
            down?.let { classify(nowMs - it) }
        }
    }

    /** Forget a press in progress, e.g. when the toy is unbound. */
    fun reset() {
        downAtMs = null
    }

    fun classify(heldMs: Long): Gesture? = when {
        heldMs < minPressMs -> null
        heldMs < longPressMs -> Gesture.PRESS
        else -> Gesture.LONG_PRESS
    }

    companion object {
        const val MIN_PRESS_MS = 500L
        const val LONG_PRESS_MS = 1500L
    }
}
