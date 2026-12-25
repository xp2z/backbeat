package com.xp2z.backbeat

import android.graphics.Bitmap

/** What the toy knows about the followed media player. Kept in memory only; never stored or uploaded. */
sealed interface PlayerState {
    /** Notification access is missing or was revoked. */
    data object NoAccess : PlayerState

    /** No eligible media session (see [PlayerSource]). */
    data object NotRunning : PlayerState

    data class Active(
        val packageName: String,
        /** The player app's name, e.g. "Spotify" or "Audible". */
        val appName: String,
        val track: TrackInfo?,
        val isPlaying: Boolean,
        /** Raw PlaybackState.getState() code, or null without a playback state. */
        val stateCode: Int?,
        val position: PlaybackPosition?,
        /** PlaybackState action bitmask (ACTION_PLAY_PAUSE, ACTION_SKIP_TO_NEXT, ...). */
        val actions: Long,
    ) : PlayerState
}

data class TrackInfo(
    val title: String?,
    val artist: String?,
    val album: String?,
    /** Null when the player reports no or a non-positive duration. */
    val durationMs: Long?,
    val cover: Bitmap?,
)

/**
 * A position snapshot as reported by PlaybackState. [updatedAtMs] uses the
 * SystemClock.elapsedRealtime() timebase, like PlaybackState.getLastPositionUpdateTime().
 */
data class PlaybackPosition(
    val positionMs: Long,
    val updatedAtMs: Long,
    val speed: Float,
)
