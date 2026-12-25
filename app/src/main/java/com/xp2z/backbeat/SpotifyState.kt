package com.xp2z.backbeat

import android.graphics.Bitmap

/** What the toy knows about Spotify. Kept in memory only; never stored or uploaded. */
sealed interface SpotifyState {
    /** Notification access is missing or was revoked. */
    data object NoAccess : SpotifyState

    /** No active `com.spotify.music` media session. */
    data object NotRunning : SpotifyState

    data class Active(
        val track: TrackInfo?,
        val isPlaying: Boolean,
        /** Raw PlaybackState.getState() code, or null without a playback state. */
        val stateCode: Int?,
        val position: PlaybackPosition?,
        /** PlaybackState action bitmask (ACTION_PLAY_PAUSE, ACTION_SKIP_TO_NEXT, ...). */
        val actions: Long,
    ) : SpotifyState
}

data class TrackInfo(
    val title: String?,
    val artist: String?,
    val album: String?,
    /** Null when Spotify reports no or a non-positive duration. */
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
