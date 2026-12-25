package com.xp2z.backbeat

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.core.app.NotificationManagerCompat
import androidx.core.net.toUri
import com.xp2z.backbeat.ui.BackbeatApp
import com.xp2z.backbeat.ui.BackbeatTheme
import com.xp2z.backbeat.ui.GuideSheet
import androidx.compose.foundation.layout.Box
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach

/** Setup, live matrix preview and control settings. */
class MainActivity : ComponentActivity() {

    private lateinit var settings: BackbeatSettings
    private val hasAccess = mutableStateOf(false)
    private val frame = mutableStateOf(MatrixRenderer.renderIdleIcon())
    private val actions = mutableStateMapOf<Gesture, ControlAction>()
    private val spotifyState = MutableStateFlow<SpotifyState>(SpotifyState.NotRunning)

    private var spotify: SpotifyController? = null
    private var scope: CoroutineScope? = null
    private val progressStyle = mutableStateOf(ProgressStyle.DEFAULT)
    private val showGuide = mutableStateOf(false)
    private val display = ToyDisplay(style = { progressStyle.value }, sink = { frame.value = it; true })

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        settings = BackbeatSettings(this)
        Gesture.entries.forEach { actions[it] = settings.actionFor(it) }
        progressStyle.value = settings.progressStyle
        if (!settings.guideSeen) {
            showGuide.value = true
            settings.guideSeen = true
        }

        setContent {
            val state by spotifyState.collectAsState()
            BackbeatTheme {
                Box {
                    BackbeatApp(
                        spotify = state,
                        frame = frame.value,
                        hasAccess = hasAccess.value,
                        actions = actions,
                        progressStyle = progressStyle.value,
                        onSelectStyle = {
                            settings.progressStyle = it
                            progressStyle.value = it
                            display.redraw()
                        },
                        onGrantAccess = ::openNotificationAccessSettings,
                        onOpenToys = ::openGlyphToysManager,
                        onChangeAction = { gesture, action ->
                            settings.setAction(gesture, action)
                            actions[gesture] = action
                        },
                        onTip = ::openTipPage,
                        onOpenGuide = { showGuide.value = true },
                    )
                    GuideSheet(visible = showGuide.value, onDismiss = { showGuide.value = false })
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        hasAccess.value = NotificationManagerCompat.getEnabledListenerPackages(this).contains(packageName)
        val controller = SpotifyController(this)
        val newScope = MainScope()
        spotify = controller
        scope = newScope
        controller.state
            .onEach {
                spotifyState.value = it
                display.update(it)
            }
            .launchIn(newScope)
        controller.start()
    }

    override fun onPause() {
        scope?.cancel()
        scope = null
        spotify?.stop()
        spotify = null
        display.stop()
        super.onPause()
    }

    private fun openNotificationAccessSettings() {
        val component = ComponentName(this, MediaListenerService::class.java)
        val detail = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS)
            .putExtra(Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, component.flattenToString())
        runCatching { startActivity(detail) }
            .recoverCatching { startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)) }
    }

    private fun openTipPage() {
        val intent = Intent(Intent.ACTION_VIEW, getString(R.string.tip_url).toUri())
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, R.string.tip_unavailable, Toast.LENGTH_SHORT).show() }
    }

    private fun openGlyphToysManager() {
        val intent = Intent().setComponent(ComponentName(NOTHING_THIRDPARTY_PACKAGE, NOTHING_TOYS_MANAGER_ACTIVITY))
        runCatching { startActivity(intent) }
            .onFailure { Toast.makeText(this, R.string.toys_manager_unavailable, Toast.LENGTH_LONG).show() }
    }

    private companion object {
        const val NOTHING_THIRDPARTY_PACKAGE = "com.nothing.thirdparty"
        const val NOTHING_TOYS_MANAGER_ACTIVITY =
            "com.nothing.thirdparty.matrix.toys.manager.ToysManagerActivity"
    }
}
