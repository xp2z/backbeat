package com.xp2z.backbeat

import android.content.Context
import android.content.SharedPreferences

/** The physical inputs the toy understands. */
enum class Gesture { PRESS, LONG_PRESS, SHAKE }

/** What an input does. */
enum class ControlAction { PLAY_PAUSE, NEXT, PREVIOUS, NONE }

/** User's choice of what each gesture does. Stored locally in SharedPreferences. */
class ControlSettings(context: Context) {

    val prefs: SharedPreferences =
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun actionFor(gesture: Gesture): ControlAction {
        val stored = prefs.getString(key(gesture), null)
        return ControlAction.entries.firstOrNull { it.name == stored } ?: DEFAULTS.getValue(gesture)
    }

    fun setAction(gesture: Gesture, action: ControlAction) {
        prefs.edit().putString(key(gesture), action.name).apply()
    }

    companion object {
        private const val PREFS_NAME = "controls"

        val DEFAULTS = mapOf(
            Gesture.PRESS to ControlAction.PLAY_PAUSE,
            Gesture.LONG_PRESS to ControlAction.NEXT,
            Gesture.SHAKE to ControlAction.NONE, // off by default (agent.md)
        )

        fun key(gesture: Gesture) = "action_${gesture.name.lowercase()}"
    }
}
