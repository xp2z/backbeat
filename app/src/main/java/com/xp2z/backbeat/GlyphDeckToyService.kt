package com.xp2z.backbeat

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.content.SharedPreferences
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
 * Milestone 3: logs the player's track and playback state while bound (Spotify, or any app).
 * Milestone 4: Glyph button controls play/pause and next song via [GestureDetector].
 * Milestone 5: [ToyDisplay] draws cover, progress ring, pause icon and title scroll.
 * Gestures run the actions chosen in [BackbeatSettings]; shake listens only when enabled.
 */
class GlyphDeckToyService : Service() {

    private val gestures = GestureDetector()

    private val serviceHandler = Handler(Looper.getMainLooper()) { msg ->
        handleMessage(msg)
        msg.what == GlyphToy.MSG_GLYPH_TOY
    }
    private val serviceMessenger = Messenger(serviceHandler)

    private var glyphMatrixManager: GlyphMatrixManager? = null
    private var isBound = false
    private var isMatrixConnected = false
    private var player: PlayerController? = null
    private var scope: CoroutineScope? = null
    private val display = ToyDisplay(
        style = { settings?.progressStyle ?: ProgressStyle.DEFAULT },
        sink = ::showFrame,
    )
    private var settings: BackbeatSettings? = null
    private var shakeSensor: ShakeSensor? = null
    private val settingsListener = SharedPreferences.OnSharedPreferenceChangeListener { _, key ->
        updateShakeSensor()
        if (key == BackbeatSettings.KEY_PROGRESS_STYLE) display.redraw()
        if (key == BackbeatSettings.KEY_PLAYER_SOURCE) settings?.let { player?.source = it.playerSource }
    }

    private val matrixCallback = object : GlyphMatrixManager.Callback {
        override fun onServiceConnected(componentName: ComponentName?) {
            if (!isBound) return
            val manager = glyphMatrixManager ?: return
            isMatrixConnected = true
            val registered = manager.register(Glyph.DEVICE_23112)
            Log.d(TAG, "onServiceConnected: registered=$registered")
            display.redraw()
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
        val controls = BackbeatSettings(this)
        settings = controls
        startPlayer(controls.playerSource)
        shakeSensor = ShakeSensor(this) { run(Gesture.SHAKE) }
        controls.prefs.registerOnSharedPreferenceChangeListener(settingsListener)
        updateShakeSensor()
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

    private fun handleMessage(msg: Message) {
        if (msg.what != GlyphToy.MSG_GLYPH_TOY) {
            Log.d(EVENT_TAG, "unknown message what=${msg.what}")
            return
        }
        val now = SystemClock.elapsedRealtime()
        val name = msg.data.getString(GlyphToy.MSG_GLYPH_TOY_DATA)
        val event = when (name) {
            GlyphToy.EVENT_ACTION_DOWN -> ButtonEvent.DOWN
            GlyphToy.EVENT_CHANGE -> ButtonEvent.CHANGE
            GlyphToy.EVENT_ACTION_UP -> ButtonEvent.UP
            else -> null
        }
        Log.d(EVENT_TAG, "t=$now event=$name")
        val gesture = event?.let { gestures.onEvent(it, now) } ?: return
        run(gesture)
    }

    private fun run(gesture: Gesture) {
        val action = settings?.actionFor(gesture) ?: return
        val sent = player?.perform(action) ?: false
        Log.d(EVENT_TAG, "gesture=$gesture action=$action sent=$sent")
    }

    private fun updateShakeSensor() {
        val sensor = shakeSensor ?: return
        if (isBound && settings?.actionFor(Gesture.SHAKE) != ControlAction.NONE) {
            sensor.start()
        } else {
            sensor.stop()
        }
    }

    private fun startPlayer(source: PlayerSource) {
        val controller = PlayerController(this, source)
        val newScope = MainScope()
        player = controller
        scope = newScope
        controller.state
            .onEach {
                Log.d(PLAYER_TAG, describe(it))
                display.update(it)
            }
            .launchIn(newScope)
        controller.start()
    }

    private fun stopPlayer() {
        scope?.cancel()
        scope = null
        player?.stop()
        player = null
    }

    private fun describe(state: PlayerState): String = when (state) {
        PlayerState.NoAccess -> "state=NoAccess (grant notification access in the app)"
        PlayerState.NotRunning -> "state=NotRunning"
        is PlayerState.Active -> {
            val t = state.track
            val p = state.position
            "app=${state.packageName} state=${if (state.isPlaying) "Playing" else "Paused"}(${state.stateCode})" +
                " title=${t?.title} artist=${t?.artist} album=${t?.album}" +
                " durationMs=${t?.durationMs} cover=${t?.cover?.let { "${it.width}x${it.height}" }}" +
                " positionMs=${p?.positionMs} speed=${p?.speed}" +
                " actions=0x${state.actions.toString(16)}"
        }
    }

    private fun showFrame(frame: IntArray): Boolean {
        val manager = glyphMatrixManager
        if (!isMatrixConnected || manager == null) return false
        return try {
            manager.setMatrixFrame(frame)
            true
        } catch (e: GlyphException) {
            Log.e(TAG, "Failed to set frame on Glyph Matrix", e)
            false
        }
    }

    private fun cleanupMatrix() {
        isBound = false
        gestures.reset()
        settings?.prefs?.unregisterOnSharedPreferenceChangeListener(settingsListener)
        settings = null
        shakeSensor?.stop()
        shakeSensor = null
        stopPlayer()
        display.stop()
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
        private const val PLAYER_TAG = "GlyphDeckPlayer"
    }
}
