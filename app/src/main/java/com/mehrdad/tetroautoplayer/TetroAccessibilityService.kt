package com.mehrdad.tetroautoplayer

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.os.Handler
import android.os.Looper
import android.view.accessibility.AccessibilityEvent

class TetroAccessibilityService : AccessibilityService() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingGesture: FloatArray? = null

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
        if (event?.eventType != AccessibilityEvent.TYPE_WINDOW_STATE_CHANGED) return
        if (!automationEnabled || event.packageName?.toString() == packageName) return
        val gesture = pendingGesture ?: return
        pendingGesture = null
        mainHandler.postDelayed({
            if (automationEnabled) dispatchDrag(gesture)
        }, 600L)
    }

    override fun onInterrupt() = Unit

    override fun onDestroy() {
        pendingGesture = null
        if (instance === this) instance = null
        super.onDestroy()
    }

    /** Arms one move; it is dispatched only after another app (the game) becomes foreground. */
    fun armNextMove(fromX: Float, fromY: Float, toX: Float, toY: Float): Boolean {
        if (!automationEnabled) return false
        pendingGesture = floatArrayOf(fromX, fromY, toX, toY)
        return true
    }

    private fun dispatchDrag(points: FloatArray) {
        if (!automationEnabled || points.size != 4) return
        val path = Path().apply {
            moveTo(points[0], points[1])
            lineTo(points[2], points[3])
        }
        val stroke = GestureDescription.StrokeDescription(path, 0, 450L)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()
        dispatchGesture(gesture, null, null)
    }

    companion object {
        @Volatile var instance: TetroAccessibilityService? = null
            private set
        @Volatile var automationEnabled: Boolean = false
            private set

        val isConnected: Boolean get() = instance != null

        fun setAutomationEnabled(enabled: Boolean) {
            automationEnabled = enabled
            if (!enabled) instance?.pendingGesture = null
        }
    }
}
