package com.xp2z.backbeat

enum class ButtonEvent { DOWN, CHANGE, UP }

enum class GestureAction { PLAY_PAUSE, NEXT }

/**
 * Turns Glyph button events into actions. Pure Kotlin; times are in ms on any
 * monotonic clock. Acts only on release. CHANGE (the system's ~500 ms
 * long-press signal) is ignored so one press can never trigger twice.
 */
class GestureDetector(
    private val minPressMs: Long = MIN_PRESS_MS,
    private val longPressMs: Long = LONG_PRESS_MS,
) {
    private var downAtMs: Long? = null

    /** Returns the action to run, or null. */
    fun onEvent(event: ButtonEvent, nowMs: Long): GestureAction? = when (event) {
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

    fun classify(heldMs: Long): GestureAction? = when {
        heldMs < minPressMs -> null
        heldMs < longPressMs -> GestureAction.PLAY_PAUSE
        else -> GestureAction.NEXT
    }

    companion object {
        const val MIN_PRESS_MS = 500L
        const val LONG_PRESS_MS = 1500L
    }
}
