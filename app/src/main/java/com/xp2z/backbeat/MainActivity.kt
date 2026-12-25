package com.xp2z.backbeat

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.core.app.NotificationManagerCompat
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/**
 * Temporary setup screen (the full one comes in Milestone 6): notification
 * access status, a live Spotify status line, and a shortcut to Glyph Toys.
 */
class MainActivity : AppCompatActivity() {

    private lateinit var accessView: TextView
    private lateinit var accessButton: Button
    private lateinit var spotifyView: TextView
    private var spotify: SpotifyController? = null
    private var scope: CoroutineScope? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val spacing = (16 * resources.displayMetrics.density).toInt()

        val titleView = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 24f
        }
        val instructionsView = TextView(this).apply {
            text = getString(R.string.setup_instructions)
            textSize = 16f
            setPadding(0, spacing, 0, spacing)
        }
        accessView = TextView(this).apply { textSize = 16f }
        accessButton = Button(this).apply {
            text = getString(R.string.grant_notification_access)
            setOnClickListener { openNotificationAccessSettings() }
        }
        spotifyView = TextView(this).apply {
            textSize = 16f
            setPadding(0, spacing, 0, spacing)
        }
        val openManagerButton = Button(this).apply {
            text = getString(R.string.open_toys_manager)
            setOnClickListener { openGlyphToysManager() }
        }

        val container = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(pad, pad, pad, pad)
            addView(titleView)
            addView(instructionsView)
            addView(accessView)
            addView(accessButton)
            addView(spotifyView)
            addView(openManagerButton)
        }
        setContentView(container)
    }

    override fun onResume() {
        super.onResume()
        val granted = hasNotificationAccess()
        accessView.setText(
            if (granted) R.string.notification_access_granted else R.string.notification_access_missing,
        )
        accessButton.isEnabled = !granted

        stopSpotify()
        val controller = SpotifyController(this)
        val newScope = MainScope()
        spotify = controller
        scope = newScope
        controller.state.onEach { spotifyView.text = describe(it) }.launchIn(newScope)
        controller.start()
    }

    override fun onPause() {
        stopSpotify()
        super.onPause()
    }

    private fun stopSpotify() {
        scope?.cancel()
        scope = null
        spotify?.stop()
        spotify = null
    }

    private fun describe(state: SpotifyState): String = when (state) {
        SpotifyState.NoAccess -> getString(R.string.spotify_no_access)
        SpotifyState.NotRunning -> getString(R.string.spotify_not_running)
        is SpotifyState.Active -> getString(
            if (state.isPlaying) R.string.spotify_playing else R.string.spotify_paused,
            state.track?.title ?: "?",
            state.track?.artist ?: "?",
        )
    }

    private fun hasNotificationAccess(): Boolean =
        NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)

    private fun openNotificationAccessSettings() {
        val component = ComponentName(this, MediaListenerService::class.java)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        runCatching { startActivity(detail) }
            .recoverCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    private fun openGlyphToysManager() {
        val intent = Intent().apply {
            component = ComponentName(
                NOTHING_THIRDPARTY_PACKAGE,
                NOTHING_TOYS_MANAGER_ACTIVITY,
            )
        }
        runCatching { startActivity(intent) }
            .onFailure {
                Toast.makeText(
                    this,
                    R.string.toys_manager_unavailable,
                    Toast.LENGTH_LONG,
                ).show()
            }
    }

    private companion object {
        private const val NOTHING_THIRDPARTY_PACKAGE = "com.nothing.thirdparty"
        private const val NOTHING_TOYS_MANAGER_ACTIVITY =
            "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity"
    }
}
