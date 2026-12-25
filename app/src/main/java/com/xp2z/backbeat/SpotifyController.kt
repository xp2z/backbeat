package com.xp2z.backbeat

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Tracks Spotify's media session. Call [start] and [stop] on the main thread.
 * Milestone 3: read-only. Transport controls come in Milestone 4.
 */
class SpotifyController(context: Context) {

    private val appContext = context.applicationContext
    private val sessionManager = appContext.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(appContext, MediaListenerService::class.java)
    private val handler = Handler(Looper.getMainLooper())

    private val _state = MutableStateFlow<SpotifyState>(SpotifyState.NotRunning)
    val state: StateFlow<SpotifyState> = _state.asStateFlow()

    private var controller: MediaController? = null
    private var started = false

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { controllers ->
            attach(controllers.orEmpty().firstOrNull { it.packageName == SPOTIFY_PACKAGE })
        }

    private val controllerCallback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onSessionDestroyed() = attach(null)
    }

    fun start() {
        if (started) return
        started = true
        try {
            sessionManager.addOnActiveSessionsChangedListener(
                sessionsListener, listenerComponent, handler,
            )
            val sessions = sessionManager.getActiveSessions(listenerComponent)
            attach(sessions.firstOrNull { it.packageName == SPOTIFY_PACKAGE })
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification access missing", e)
            started = false
            _state.value = SpotifyState.NoAccess
        }
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsListener) }
        controller?.unregisterCallback(controllerCallback)
        controller = null
    }

    private fun attach(next: MediaController?) {
        val current = controller
        if (current != null && next != null && current.sessionToken == next.sessionToken) {
            publish()
            return
        }
        current?.unregisterCallback(controllerCallback)
        controller = next
        next?.registerCallback(controllerCallback, handler)
        publish()
    }

    private fun publish() {
        val c = controller
        _state.value = if (c == null) SpotifyState.NotRunning else readState(c)
    }

    private fun readState(c: MediaController): SpotifyState.Active {
        val playback = c.playbackState
        val position = playback
            ?.takeIf { it.position != PlaybackState.PLAYBACK_POSITION_UNKNOWN }
            ?.let { PlaybackPosition(it.position, it.lastPositionUpdateTime, it.playbackSpeed) }
        return SpotifyState.Active(
            track = c.metadata?.let(::readTrack),
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            position = position,
            actions = playback?.actions ?: 0L,
        )
    }

    private fun readTrack(m: MediaMetadata) = TrackInfo(
        title = m.getString(MediaMetadata.METADATA_KEY_TITLE),
        artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST),
        album = m.getString(MediaMetadata.METADATA_KEY_ALBUM),
        durationMs = m.getLong(MediaMetadata.METADATA_KEY_DURATION).takeIf { it > 0 },
        cover = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: m.getBitmap(MediaMetadata.METADATA_KEY_ART),
    )

    companion object {
        const val SPOTIFY_PACKAGE = "com.spotify.music"
        private const val TAG = "SpotifyController"
    }
}
