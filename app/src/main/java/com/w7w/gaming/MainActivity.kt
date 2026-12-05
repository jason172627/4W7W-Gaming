package com.w7w.gaming

import android.app.Activity
import android.content.Intent
import android.graphics.Color
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ScrollView
import android.widget.TextView

class MainActivity : Activity() {
    private val background = Color.rgb(12, 13, 16)
    private val panel = Color.rgb(25, 27, 32)
    private val accent = Color.rgb(205, 45, 55)
    private val muted = Color.rgb(165, 169, 178)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        window.statusBarColor = background
        window.navigationBarColor = background
        window.decorView.systemUiVisibility = 0
        setContentView(buildScreen())
    }

    private fun buildScreen(): View {
        val page = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(this@MainActivity.background)
            setPadding(dp(20), dp(28), dp(20), dp(24))
        }

        val scroll = ScrollView(this)
        val content = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
        }
        scroll.addView(content)

        content.addView(TextView(this).apply {
            text = "4W7W"
            textSize = 30f
            setTextColor(Color.WHITE)
            letterSpacing = 0.12f
        })
        content.addView(TextView(this).apply {
            text = "GAMING SPACE"
            textSize = 12f
            letterSpacing = 0.22f
            setTextColor(accent)
            setPadding(0, 0, 0, dp(22))
        })
        content.addView(TextView(this).apply {
            text = "Your controls. Your layout."
            textSize = 21f
            setTextColor(Color.WHITE)
        })
        content.addView(TextView(this).apply {
            text = "A lightweight control hub for your games. The original GG behavior is being mapped before feature implementations are enabled."
            textSize = 13f
            setTextColor(muted)
            setPadding(0, dp(8), 0, dp(22))
        })

        addFeature(content, "KEYMAP EDITOR", "Button mapping, trigger types and component configuration")
        addFeature(content, "KEYMAP SETTINGS", "Profiles and original keymap behavior")
        addFeature(content, "MACRO", "Macro recording, editing, saving and playback")
        addFeature(content, "VIRTUAL CROSSHAIR", "Crosshair styles and user settings")
        addFeature(content, "SOUND", "Sound effects and equalizer")

        content.addView(TextView(this).apply {
            text = "PERMISSIONS"
            textSize = 11f
            letterSpacing = 0.16f
            setTextColor(accent)
            setPadding(0, dp(24), 0, dp(10))
        })
        content.addView(actionButton("Overlay permission") {
            if (!Settings.canDrawOverlays(this)) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        })
        content.addView(TextView(this).apply {
            text = "Shizuku connection will be added after its service/API compatibility is verified against the reference app."
            textSize = 12f
            setTextColor(muted)
            setPadding(0, dp(12), 0, 0)
        })

        page.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))
        return page
    }

    private fun addFeature(parent: LinearLayout, title: String, description: String) {
        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setBackgroundColor(panel)
            setPadding(dp(16), dp(14), dp(16), dp(14))
        }
        card.addView(TextView(this).apply {
            text = title
            textSize = 14f
            letterSpacing = 0.06f
            setTextColor(Color.WHITE)
        })
        card.addView(TextView(this).apply {
            text = description
            textSize = 12f
            setTextColor(muted)
            setPadding(0, dp(6), 0, 0)
        })
        val params = LinearLayout.LayoutParams(-1, -2)
        params.bottomMargin = dp(10)
        parent.addView(card, params)
    }

    private fun actionButton(label: String, action: () -> Unit): Button =
        Button(this).apply {
            text = label
            isAllCaps = false
            setTextColor(Color.WHITE)
            setBackgroundColor(accent)
            setOnClickListener { action() }
        }

    private fun dp(value: Int): Int = (value * resources.displayMetrics.density).toInt()
}
