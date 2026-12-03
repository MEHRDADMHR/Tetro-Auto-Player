package com.mehrdad.tetroautoplayer

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.provider.Settings
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

class MainActivity : Activity() {
    private lateinit var status: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 48, 32, 48)
        }
        status = TextView(this).apply {
            textSize = 18f
            gravity = Gravity.CENTER
            text = "Tetro Auto Player\n\nAccessibility: checking…"
        }
        val settings = Button(this).apply {
            text = "Enable Accessibility"
            setOnClickListener {
                startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
            }
        }
        val start = Button(this).apply {
            text = "Start"
            setOnClickListener {
                TetroAccessibilityService.setAutomationEnabled(true)
                refreshStatus()
            }
        }
        val stop = Button(this).apply {
            text = "Stop"
            setOnClickListener {
                TetroAccessibilityService.setAutomationEnabled(false)
                refreshStatus()
            }
        }
        layout.addView(status, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        layout.addView(settings)
        layout.addView(start)
        layout.addView(stop)
        setContentView(layout)
        refreshStatus()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) refreshStatus()
    }

    private fun refreshStatus() {
        val enabled = TetroAccessibilityService.isConnected
        val running = TetroAccessibilityService.automationEnabled
        status.text = "Tetro Auto Player\n\nAccessibility: " +
            (if (enabled) "Connected" else "Not enabled") +
            "\nAutomation: " + (if (running) "ON" else "OFF") +
            "\n\nPuzzle recognition and move planning are not included in this build yet."
    }
}
