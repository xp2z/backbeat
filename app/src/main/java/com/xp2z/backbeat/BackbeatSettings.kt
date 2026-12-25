package com.xp2z.backbeat

import android.content.Context
import android.content.SharedPreferences
import androidx.core.content.edit

/** The physical inputs the toy understands. */
enum class Gesture { PRESS, LONG_PRESS, SHAKE }

/** What an input does. */
enum class ControlAction { PLAY_PAUSE, NEXT, PREVIOUS, NONE }

/** User settings: what each gesture does and the progress style. Stored locally in SharedPreferences. */
class BackbeatSettings(context: Context) {

    val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun actionFor(gesture: Gesture): ControlAction {
        val stored = prefs.getString(key(gesture), null)
        return ControlAction.entries.firstOrNull { it.name == stored } ?: DEFAULTS.getValue(gesture)
    }

    fun setAction(gesture: Gesture, action: ControlAction) {
        prefs.edit { putString(key(gesture), action.name) }
    }

    var progressStyle: ProgressStyle
        get() {
            val stored = prefs.getString(KEY_PROGRESS_STYLE, null)
            return ProgressStyle.entries.firstOrNull { it.name == stored } ?: ProgressStyle.DEFAULT
        }
        set(value) = prefs.edit { putString(KEY_PROGRESS_STYLE, value.name) }

    var playerSource: PlayerSource
        get() {
            val stored = prefs.getString(KEY_PLAYER_SOURCE, null)
            return PlayerSource.entries.firstOrNull { it.name == stored } ?: PlayerSource.DEFAULT
        }
        set(value) = prefs.edit { putString(KEY_PLAYER_SOURCE, value.name) }

    /** Whether the guide was opened at least once (it opens by itself on first launch). */
    var guideSeen: Boolean
        get() = prefs.getBoolean(KEY_GUIDE_SEEN, false)
        set(value) = prefs.edit { putBoolean(KEY_GUIDE_SEEN, value) }

    companion object {
        private const val PREFS_NAME = "controls"
        private const val KEY_GUIDE_SEEN = "guide_seen"
        const val KEY_PROGRESS_STYLE = "progress_style"
        const val KEY_PLAYER_SOURCE = "player_source"

        val DEFAULTS = mapOf(
            Gesture.PRESS to ControlAction.PLAY_PAUSE,
            Gesture.LONG_PRESS to ControlAction.NEXT,
            Gesture.SHAKE to ControlAction.NONE, // off by default (agent.md)
        )

        fun key(gesture: Gesture) = "action_${gesture.name.lowercase()}"
    }
}
