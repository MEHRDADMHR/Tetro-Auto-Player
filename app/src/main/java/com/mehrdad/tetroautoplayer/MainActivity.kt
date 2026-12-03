package com.mehrdad.tetroautoplayer

import android.app.Activity
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.projection.MediaProjectionManager
import android.graphics.BitmapFactory
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import java.io.File

class MainActivity : Activity() {
    private lateinit var status: TextView
    private lateinit var preview: ImageView
    private lateinit var projectionManager: MediaProjectionManager

    private val captureReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            refreshCapturePreview()
            status.text = "Tetro Auto Player\n\nScreen capture is active. Return to the game, then reopen this app to inspect the latest frame."
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        projectionManager = getSystemService(MediaProjectionManager::class.java)

        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 36, 32, 36)
        }
        status = TextView(this).apply {
            textSize = 16f
            gravity = Gravity.CENTER
            text = "Tetro Auto Player\n\nAccessibility: checking…"
        }
        preview = ImageView(this).apply {
            adjustViewBounds = true
            scaleType = ImageView.ScaleType.FIT_CENTER
        }
        val settings = Button(this).apply {
            text = "Enable Accessibility"
            setOnClickListener { startActivity(Intent(android.provider.Settings.ACTION_ACCESSIBILITY_SETTINGS)) }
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
        val capture = Button(this).apply {
            text = "Start Screen Capture"
            setOnClickListener {
                val request = projectionManager.createScreenCaptureIntent()
                startActivityForResult(request, REQUEST_CAPTURE)
            }
        }
        val analyze = Button(this).apply {
            text = "Analyze Board"
            setOnClickListener {
                val file = File(filesDir, ScreenCaptureService.CAPTURE_FILE)
                val bitmap = if (file.exists()) BitmapFactory.decodeFile(file.absolutePath) else null
                status.text = if (bitmap != null) TetroBoardAnalyzer.analyze(bitmap)
                    else "هنوز تصویری ذخیره نشده است. ابتدا ضبط صفحه را اجرا کن."
                bitmap?.recycle()
            }
        }

        val stopCapture = Button(this).apply {
            text = "Stop Screen Capture"
            setOnClickListener {
                startService(Intent(this@MainActivity, ScreenCaptureService::class.java).apply {
                    action = ScreenCaptureService.ACTION_STOP
                })
                status.text = "Screen capture stopped."
            }
        }

        layout.addView(status, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        layout.addView(settings)
        layout.addView(start)
        layout.addView(stop)
        layout.addView(capture)
        layout.addView(analyze)
        layout.addView(stopCapture)
        layout.addView(preview, ViewGroup.LayoutParams.MATCH_PARENT, 0)
        (preview.layoutParams as LinearLayout.LayoutParams).weight = 1f
        setContentView(layout)
        refreshStatus()
        refreshCapturePreview()
    }

    override fun onResume() {
        super.onResume()
        if (::status.isInitialized) {
            refreshStatus()
            refreshCapturePreview()
        }
    }

    override fun onStart() {
        super.onStart()
        ScreenCaptureService.appVisible = true
        val filter = IntentFilter(ScreenCaptureService.ACTION_FRAME_SAVED)
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            registerReceiver(captureReceiver, filter, Context.RECEIVER_NOT_EXPORTED)
        } else {
            @Suppress("DEPRECATION")
            registerReceiver(captureReceiver, filter)
        }
    }

    override fun onStop() {
        ScreenCaptureService.appVisible = false
        try { unregisterReceiver(captureReceiver) } catch (_: IllegalArgumentException) { }
        super.onStop()
    }

    @Deprecated("Deprecated in Android API; retained for compatibility")
    override fun onActivityResult(requestCode: Int, resultCode: Int, data: Intent?) {
        super.onActivityResult(requestCode, resultCode, data)
        if (requestCode == REQUEST_CAPTURE) {
            if (resultCode == RESULT_OK && data != null) {
                val serviceIntent = Intent(this, ScreenCaptureService::class.java).apply {
                    action = ScreenCaptureService.ACTION_START
                    putExtra(ScreenCaptureService.EXTRA_RESULT_CODE, resultCode)
                    putExtra(ScreenCaptureService.EXTRA_RESULT_DATA, data)
                }
                if (android.os.Build.VERSION.SDK_INT >= 26) startForegroundService(serviceIntent)
                else startService(serviceIntent)
                status.text = "Screen capture started. Switch to Tetro Tiles, play a little, then return here to view the captured screen."
            } else {
                status.text = "Screen capture permission was not granted."
            }
        }
    }

    private fun refreshCapturePreview() {
        val file = File(filesDir, ScreenCaptureService.CAPTURE_FILE)
        if (file.exists() && file.length() > 0L) {
            val bitmap = BitmapFactory.decodeFile(file.absolutePath)
            if (bitmap != null) preview.setImageBitmap(bitmap)
        }
    }

    private fun refreshStatus() {
        val enabled = TetroAccessibilityService.isConnected
        val running = TetroAccessibilityService.automationEnabled
        status.text = "Tetro Auto Player\n\nAccessibility: " +
            (if (enabled) "Connected" else "Not enabled") +
            "\nAutomation: " + (if (running) "ON" else "OFF") +
            "\n\nScreen capture can be started below. Puzzle recognition is not included yet."
    }

    companion object {
        private const val REQUEST_CAPTURE = 4102
    }
}
