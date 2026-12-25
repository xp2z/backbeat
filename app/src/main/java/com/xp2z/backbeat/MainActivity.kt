package com.xp2z.backbeat

import android.content.ComponentName
import android.content.Intent
import android.os.Bundle
import android.view.Gravity
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity

/**
 * Minimal launcher activity for Milestone 1 so the app deploys cleanly from Android Studio
 * and offers a direct shortcut to Nothing OS's Glyph Toys Manager screen.
 */
class MainActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (24 * resources.displayMetrics.density).toInt()
        val spacing = (16 * resources.displayMetrics.density).toInt()

        val titleView = TextView(this).apply {
            text = getString(R.string.app_name)
            textSize = 24f
        }

        val instructionsView = TextView(this).apply {
            text = getString(R.string.milestone_1_instructions)
            textSize = 16f
            setPadding(0, spacing, 0, spacing * 2)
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
            addView(openManagerButton)
        }

        setContentView(container)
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
