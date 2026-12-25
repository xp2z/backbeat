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
 * [style] is read on every frame, so a changed setting applies on the next redraw.
 * Main thread only.
 */
class ToyDisplay(
    private val style: () -> ProgressStyle,
    private val sink: (IntArray) -> Boolean,
) {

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
        val pausedSince = pausedSinceMs
        val pausedFor = pausedSince?.let { now - it }
        val showPause = pausedFor != null && pausedFor >= PAUSE_DEBOUNCE_MS
        val progress = active.position?.let {
            val pos = PlaybackProgress.currentPositionMs(it, pausedFor == null, now, duration)
            PlaybackProgress.fraction(pos, duration)
        }
        val style = style()
        // While paused the animation clock stops, so the frame freezes.
        val animTime = if (showPause && pausedSince != null) pausedSince else now

        val text = scrollText
        if (text != null) {
            if (scrollOffset < MatrixRenderer.scrollLength(text)) {
                return ProgressArt.textFrame(style, progress, animTime, text, scrollOffset) to FRAME_MS
            }
            scrollText = null
        }

        val frame = ProgressArt.songFrame(style, progress, animTime, showPause, coverLuminance)
        val next = when {
            showPause -> null
            pausedFor != null -> PAUSE_DEBOUNCE_MS - pausedFor
            progress != null -> style.tickMs
            else -> null
        }
        return frame to next
    }

    private companion object {
        /** About 10 fps, the upper limit from agent.md. */
        const val FRAME_MS = 100L
        const val SCROLL_STEP_PX = 1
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
