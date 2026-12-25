package com.xp2z.backbeat

/** Pure progress math. No Android calls, so it is unit-testable. */
object PlaybackProgress {

    /** Current position, extrapolated from the last snapshot while playing. */
    fun currentPositionMs(
        position: PlaybackPosition,
        isPlaying: Boolean,
        nowMs: Long,
        durationMs: Long?,
    ): Long {
        val elapsed = if (isPlaying) (nowMs - position.updatedAtMs).coerceAtLeast(0) else 0
        val estimate = position.positionMs + (elapsed * position.speed).toLong()
        val upper = durationMs?.takeIf { it > 0 } ?: Long.MAX_VALUE
        return estimate.coerceIn(0, upper)
    }

    /** Fraction 0..1 of the song played, or null when the duration is unknown. */
    fun fraction(positionMs: Long, durationMs: Long?): Float? {
        if (durationMs == null || durationMs <= 0) return null
        return (positionMs.toFloat() / durationMs).coerceIn(0f, 1f)
    }
}
