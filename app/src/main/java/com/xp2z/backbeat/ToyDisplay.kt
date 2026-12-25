package com.xp2z.backbeat

import android.graphics.Bitmap
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.SystemClock

/**
 * Chooses what the matrix shows for a [SpotifyState] and drives the few
 * animations. Pushes a frame to [sink] only when it differs from the last one.
 * [sink] returns false if the frame could not be shown (matrix not connected).
 * Main thread only.
 */
class ToyDisplay(private val sink: (IntArray) -> Boolean) {

    private val handler = Handler(Looper.getMainLooper())
    private val tick = Runnable {
        // Only the timer advances the scroll, so bursts of state updates can't speed it up.
        if (scrollText != null) scrollOffset += SCROLL_STEP_PX
        render()
    }

    private var state: SpotifyState = SpotifyState.NotRunning
    private var lastFrame: IntArray? = null

    private var trackKey: String? = null
    private var coverBitmap: Bitmap? = null
    private var coverLuminance: IntArray? = null

    private var scrollText: String? = null
    private var scrollOffset = 0
    private var pausedSinceMs: Long? = null

    fun update(next: SpotifyState) {
        val active = next as? SpotifyState.Active
        val track = active?.track
        val key = track?.let { "${it.title}\u0000${it.artist}\u0000${it.album}" }
        if (key != null && trackKey != null && key != trackKey) startScroll(track.title)
        if (key != null) trackKey = key

        val cover = track?.cover
        if (cover !== coverBitmap) {
            coverBitmap = cover
            coverLuminance = cover?.let(CoverSampler::luminance)
        }

        val paused = active != null && active.stateCode in PAUSED_CODES
        pausedSinceMs = if (paused) pausedSinceMs ?: SystemClock.elapsedRealtime() else null

        state = next
        render()
    }

    /** Re-sends the current frame, e.g. after the matrix (re)connects. */
    fun redraw() {
        lastFrame = null
        render()
    }

    fun stop() {
        handler.removeCallbacksAndMessages(null)
        scrollText = null
        lastFrame = null
    }

    private fun startScroll(title: String?) {
        val text = title?.let(MatrixFont::normalize).orEmpty()
        if (text.isEmpty()) return
        scrollText = text
        scrollOffset = 0
    }

    private fun render() {
        handler.removeCallbacks(tick)
        val now = SystemClock.elapsedRealtime()
        val (frame, nextTickMs) = compose(now)
        if (lastFrame?.contentEquals(frame) != true && sink(frame)) lastFrame = frame
        if (nextTickMs != null) handler.postDelayed(tick, nextTickMs)
    }

    /** Returns the frame and, if something will change, when to look again. */
    private fun compose(now: Long): Pair<IntArray, Long?> {
        val active = state as? SpotifyState.Active
        if (active?.track == null) {
            scrollText = null
            return MatrixRenderer.renderIdleIcon() to null
        }
        val duration = active.track.durationMs
        val pausedFor = pausedSinceMs?.let { now - it }
        val showPause = pausedFor != null && pausedFor >= PAUSE_DEBOUNCE_MS
        val advancing = pausedFor == null
        val ring = active.position?.let {
            val pos = PlaybackProgress.currentPositionMs(it, advancing, now, duration)
            PlaybackProgress.fraction(pos, duration)
        }?.let { MatrixRenderer.Ring(it, if (showPause) null else pulseAt(now)) }

        val text = scrollText
        if (text != null) {
            if (scrollOffset < MatrixRenderer.scrollLength(text)) {
                return MatrixRenderer.renderText(text, scrollOffset, ring) to FRAME_MS
            }
            scrollText = null
        }

        if (showPause) return MatrixRenderer.renderPause(ring) to null

        val luminance = coverLuminance
        val frame = if (luminance != null) {
            MatrixRenderer.renderCover(luminance, ring)
        } else {
            MatrixRenderer.renderNoteWithRing(ring)
        }
        val next = when {
            pausedFor != null -> PAUSE_DEBOUNCE_MS - pausedFor
            ring != null -> FRAME_MS
            else -> null
        }
        return frame to next
    }

    /** 0..1 sine breath, eased so it lingers at the bright end. */
    private fun pulseAt(now: Long): Float {
        val phase = (now % PULSE_PERIOD_MS).toFloat() / PULSE_PERIOD_MS
        return (0.5f + 0.5f * kotlin.math.sin(phase * 2 * Math.PI.toFloat()))
    }

    private companion object {
        /** About 10 fps, the upper limit from agent.md. */
        const val FRAME_MS = 100L
        const val SCROLL_STEP_PX = 1
        /** One slow breath of the comet head while playing. */
        const val PULSE_PERIOD_MS = 2_400L
        /** Seeks and skips briefly report non-playing states; don't flash the pause icon. */
        const val PAUSE_DEBOUNCE_MS = 300L
        val PAUSED_CODES = setOf(
            PlaybackState.STATE_NONE,
            PlaybackState.STATE_STOPPED,
            PlaybackState.STATE_PAUSED,
            PlaybackState.STATE_ERROR,
        )
    }
}
