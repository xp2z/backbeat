package com.xp2z.backbeat

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSession
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Follows one media session: Spotify's, or with [PlayerSource.ANY] whichever app
 * [PlayerSelector] picks. Call everything on the main thread. Controls check the
 * live supported actions first (ads or restrictions can remove them).
 */
class PlayerController(context: Context, source: PlayerSource) {

    private val appContext = context.applicationContext
    private val sessionManager = appContext.getSystemService(MediaSessionManager::class.java)
    private val listenerComponent = ComponentName(appContext, MediaListenerService::class.java)
    private val handler = Handler(Looper.getMainLooper())
    private val labels = mutableMapOf<String, String>()

    private val _state = MutableStateFlow<PlayerState>(PlayerState.NotRunning)
    val state: StateFlow<PlayerState> = _state.asStateFlow()

    /** Eligible sessions we watch, so a player that starts playing can take over. */
    private var watched: List<MediaController> = emptyList()
    private var controller: MediaController? = null
    private var started = false

    var source: PlayerSource = source
        set(value) {
            if (field == value) return
            field = value
            if (started) reloadSessions()
        }

    private val sessionsListener =
        MediaSessionManager.OnActiveSessionsChangedListener { watch(it.orEmpty()) }

    private val callback = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(state: PlaybackState?) = refresh()
        override fun onMetadataChanged(metadata: MediaMetadata?) = refresh()
        override fun onSessionDestroyed() = reloadSessions()
    }

    fun start() {
        if (started) return
        started = true
        try {
            sessionManager.addOnActiveSessionsChangedListener(sessionsListener, listenerComponent, handler)
            watch(sessionManager.getActiveSessions(listenerComponent))
        } catch (e: SecurityException) {
            Log.w(TAG, "Notification access missing", e)
            started = false
            _state.value = PlayerState.NoAccess
        }
    }

    fun stop() {
        if (!started) return
        started = false
        runCatching { sessionManager.removeOnActiveSessionsChangedListener(sessionsListener) }
        watched.forEach { it.unregisterCallback(callback) }
        watched = emptyList()
        controller = null
    }

    /** Pauses if playing, plays if paused. Returns false if the player does not allow it right now. */
    fun playPause(): Boolean {
        val c = controller ?: return false
        val playback = c.playbackState ?: return false
        return when {
            playback.isPlaying() && playback.supports(PlaybackState.ACTION_PAUSE) -> {
                c.transportControls.pause(); true
            }
            !playback.isPlaying() && playback.supports(PlaybackState.ACTION_PLAY) -> {
                c.transportControls.play(); true
            }
            else -> false
        }
    }

    /** Skips to the next track. Returns false if the player does not allow it right now. */
    fun next(): Boolean {
        val c = controller ?: return false
        val playback = c.playbackState ?: return false
        if (!playback.supports(PlaybackState.ACTION_SKIP_TO_NEXT)) return false
        c.transportControls.skipToNext()
        return true
    }

    /** Skips to the previous track. Returns false if the player does not allow it right now. */
    fun previous(): Boolean {
        val c = controller ?: return false
        val playback = c.playbackState ?: return false
        if (!playback.supports(PlaybackState.ACTION_SKIP_TO_PREVIOUS)) return false
        c.transportControls.skipToPrevious()
        return true
    }

    /** Runs [action]. Returns false if nothing was sent. */
    fun perform(action: ControlAction): Boolean = when (action) {
        ControlAction.PLAY_PAUSE -> playPause()
        ControlAction.NEXT -> next()
        ControlAction.PREVIOUS -> previous()
        ControlAction.NONE -> false
    }

    private fun PlaybackState.supports(action: Long) = actions and action != 0L

    private fun PlaybackState.isPlaying() =
        state == PlaybackState.STATE_PLAYING || state == PlaybackState.STATE_BUFFERING

    private fun reloadSessions() {
        runCatching { sessionManager.getActiveSessions(listenerComponent) }
            .onSuccess(::watch)
            .onFailure {
                Log.w(TAG, "Could not list media sessions", it)
                watch(emptyList())
            }
    }

    private fun watch(sessions: List<MediaController>) {
        watched.forEach { it.unregisterCallback(callback) }
        watched = sessions.filter { PlayerSelector.eligible(it.packageName, source) }
        watched.forEach { it.registerCallback(callback, handler) }
        refresh()
    }

    private fun refresh() {
        val infos = watched.map { SessionInfo(it.sessionToken, it.packageName, it.playbackState?.isPlaying() == true) }
        val chosen = PlayerSelector.choose<MediaSession.Token>(infos, controller?.sessionToken, source)
        controller = watched.firstOrNull { it.sessionToken == chosen?.key }
        val c = controller
        _state.value = if (c == null) PlayerState.NotRunning else readState(c)
    }

    private fun readState(c: MediaController): PlayerState.Active {
        val playback = c.playbackState
        val position = playback
            ?.takeIf { it.position != PlaybackState.PLAYBACK_POSITION_UNKNOWN }
            ?.let { PlaybackPosition(it.position, it.lastPositionUpdateTime, it.playbackSpeed) }
        return PlayerState.Active(
            packageName = c.packageName,
            appName = appName(c.packageName),
            track = c.metadata?.let(::readTrack),
            isPlaying = playback?.state == PlaybackState.STATE_PLAYING,
            stateCode = playback?.state,
            position = position,
            actions = playback?.actions ?: 0L,
        )
    }

    private fun appName(packageName: String): String = labels.getOrPut(packageName) {
        runCatching {
            val pm = appContext.packageManager
            pm.getApplicationLabel(pm.getApplicationInfo(packageName, PackageManager.ApplicationInfoFlags.of(0))).toString()
        }.getOrDefault(packageName)
    }

    private fun readTrack(m: MediaMetadata) = TrackInfo(
        title = m.getString(MediaMetadata.METADATA_KEY_TITLE)
            ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_TITLE),
        artist = m.getString(MediaMetadata.METADATA_KEY_ARTIST)
            ?: m.getString(MediaMetadata.METADATA_KEY_AUTHOR)
            ?: m.getString(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE),
        album = m.getString(MediaMetadata.METADATA_KEY_ALBUM),
        durationMs = m.getLong(MediaMetadata.METADATA_KEY_DURATION).takeIf { it > 0 },
        cover = m.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
            ?: m.getBitmap(MediaMetadata.METADATA_KEY_ART)
            ?: m.getBitmap(MediaMetadata.METADATA_KEY_DISPLAY_ICON),
    )

    private companion object {
        const val TAG = "PlayerController"
    }
}
