package com.xp2z.backbeat

import android.app.Service
import android.content.ComponentName
import android.content.Intent
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.Messenger
import android.util.Log
import com.nothing.ketchum.Glyph
import com.nothing.ketchum.GlyphException
import com.nothing.ketchum.GlyphMatrixManager

/**
 * Nothing Phone (3) Glyph Toy service.
 * Milestone 1: binds to [GlyphMatrixManager], registers [Glyph.DEVICE_23112],
 * renders the static icon when selected, and cleans up on unbind.
 */
class GlyphDeckToyService : Service() {

    private val serviceHandler = Handler(Looper.getMainLooper()) {
        // Button events (GlyphToy.MSG_GLYPH_TOY) will be logged in Milestone 2.
        false
    }
    private val serviceMessenger = Messenger(serviceHandler)

    private var glyphMatrixManager: GlyphMatrixManager? = null
    private var isBound = false
    private var isMatrixConnected = false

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

    private fun renderStaticIcon(manager: GlyphMatrixManager) {
        try {
            manager.setMatrixFrame(MatrixRenderer.renderIdleIcon())
        } catch (e: GlyphException) {
            Log.e(TAG, "Failed to set static icon frame on Glyph Matrix", e)
        }
    }

    private fun cleanupMatrix() {
        isBound = false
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
    }
}
