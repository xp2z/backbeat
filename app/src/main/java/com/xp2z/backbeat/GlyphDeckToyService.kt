package com.xp2z.backbeat

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Message
import android.os.Messenger
import android.os.SystemClock
import android.util.Log
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphException
import com.nothing.ketchum.GlyphMatrixManager
import com.nothing.ketchum.GlyphToy
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Nothing Phone (3) Glyph Toy service.
 * Milestone 1: binds to [GlyphMatrixManager], registers [Glyph.DEVICE_23112],
 * renders the static icon when selected, and cleans up on unbind.
 * Milestone 3: logs Spotify's song and playback state while bound.
 */
class GlyphDeckToyService : Service() {

    // Milestone 2: log every message and press timing; no actions are triggered yet.
    private var downAtMs: Long? = null

    private val serviceHandler = Handler(Looper.getMainLooper()) { msg ->
        logMessage(msg)
        msg.what == GlyphToy.MSG_GLYPH_TOY
    }
    private val serviceMessenger = Messenger(serviceHandler)

    private var glyphMatrixManager: GlyphMatrixManager? = null
    private var isBound = false
    private var isMatrixConnected = false
    private var spotify: SpotifyController? = null
    private var scope: CoroutineScope? = null

    private val matrixCallback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(componentName: ComponentName?) {
            if (!isBound) return
            val manager = glyphMatrixManager ?: return
            isMatrixConnected = true
            val registered = manager.register(Glyph.DEVICE_23112)
            Log.d(TAG, "onServiceConnected: registered=$registered")
            renderStaticIcon(manager)
        }

        override fun onServiceDisconnected(componentName: ComponentName?) {
            isMatrixConnected = false
            Log.d(TAG, "onServiceDisconnected")
        }
    }

    override fun onBind(intent: Intent?): IBinder {
        Log.d(TAG, "onBind")
        isBound = true
        isMatrixConnected = false
        val manager = GlyphMatrixManager.getInstance(applicationContext)
        glyphMatrixManager = manager
        manager.init(matrixCallback)
        startSpotify()
        return serviceMessenger.binder
    }

    override fun onUnbind(intent: Intent?): Boolean {
        Log.d(TAG, "onUnbind")
        cleanupMatrix()
        return false
    }

    override fun onDestroy() {
        cleanupMatrix()
        super.onDestroy()
    }

    private fun logMessage(msg: Message) {
        val now = SystemClock.elapsedRealtime()
        val data = msg.data
        val entries = data.keySet().joinToString { key ->
            @Suppress("DEPRECATION")
            "$key=${data.get(key)}"
        }
        Log.d(
            EVENT_TAG,
            "t=$now what=${msg.what} arg1=${msg.arg1} arg2=${msg.arg2} data={$entries}",
        )
        if (msg.what != GlyphToy.MSG_GLYPH_TOY) return

        val down = downAtMs
        when (data.getString(GlyphToy.MSG_GLYPH_TOY_DATA)) {
            GlyphToy.EVENT_ACTION_DOWN -> {
                if (down != null) Log.d(EVENT_TAG, "action_down while already down")
                downAtMs = now
            }
            GlyphToy.EVENT_CHANGE -> Log.d(
                EVENT_TAG,
                "change at +${down?.let { now - it } ?: "?"} ms since down",
            )
            GlyphToy.EVENT_ACTION_UP -> {
                if (down == null) {
                    Log.d(EVENT_TAG, "action_up without action_down")
                } else {
                    val held = now - down
                    Log.d(EVENT_TAG, "press held=$held ms bucket=${bucketFor(held)}")
                }
                downAtMs = null
            }
        }
    }

    private fun bucketFor(heldMs: Long): String = when {
        heldMs < 500 -> "short(<500, ignore)"
        heldMs < 1500 -> "medium(500-1499, play/pause)"
        else -> "long(>=1500, next)"
    }

    private fun startSpotify() {
        val controller = SpotifyController(this)
        val newScope = MainScope()
        spotify = controller
        scope = newScope
        controller.state
            .onEach { Log.d(SPOTIFY_TAG, describe(it)) }
            .launchIn(newScope)
        controller.start()
    }

    private fun stopSpotify() {
        scope?.cancel()
        scope = null
        spotify?.stop()
        spotify = null
    }

    private fun describe(state: SpotifyState): String = when (state) {
        SpotifyState.NoAccess -> "state=NoAccess (grant notification access in the app)"
        SpotifyState.NotRunning -> "state=NotRunning"
        is SpotifyState.Active -> {
            val t = state.track
            val p = state.position
            "state=${if (state.isPlaying) "Playing" else "Paused"}" +
                " title=${t?.title} artist=${t?.artist} album=${t?.album}" +
                " durationMs=${t?.durationMs} cover=${t?.cover?.let { "${it.width}x${it.height}" }}" +
                " positionMs=${p?.positionMs} speed=${p?.speed}" +
                " actions=0x${state.actions.toString(16)}"
        }
    }

    private fun renderStaticIcon(manager: GlyphMatrixManager) {
        try {
            manager.setMatrixFrame(MatrixRenderer.renderIdleIcon())
        } catch (e: GlyphException) {
            Log.e(TAG, "Failed to set static icon frame on Glyph Matrix", e)
        }
    }

    private fun cleanupMatrix() {
        isBound = false
        downAtMs = null
        stopSpotify()
        serviceHandler.removeCallbacksAndMessages(null)
        val manager = glyphMatrixManager ?: return
        val wasConnected = isMatrixConnected
        isMatrixConnected = false
        glyphMatrixManager = null
        if (wasConnected) {
            runCatching { manager.turnOff() }
                .onFailure { Log.w(TAG, "turnOff failed during cleanup", it) }
        }
        runCatching { manager.unInit() }
            .onFailure { Log.w(TAG, "unInit failed during cleanup", it) }
    }

    private companion object {
        private const val TAG = "GlyphDeckToyService"
        private const val EVENT_TAG = "GlyphDeckEvents"
        private const val SPOTIFY_TAG = "GlyphDeckSpotify"
    }
}
