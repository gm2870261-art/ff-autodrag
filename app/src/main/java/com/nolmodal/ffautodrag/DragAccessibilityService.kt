package com.nolmodal.ffautodrag

import android.accessibilityservice.AccessibilityService
import android.accessibilityservice.GestureDescription
import android.graphics.Path
import android.view.KeyEvent
import android.view.accessibility.AccessibilityEvent
import kotlin.math.hypot

class DragAccessibilityService : AccessibilityService() {

    companion object {
        @Volatile
        var instance: DragAccessibilityService? = null
            private set

        @Volatile var enabled: Boolean = false
        @Volatile var centerX: Int = 0
        @Volatile var centerY: Int = 0
        @Volatile var dragUpPx: Int = 120
        @Volatile var spreadPx: Int = 3
        @Volatile var dragChance: Float = 1.0f
        @Volatile var rateLimitPerSec: Int = 30

        private val limiter = Humanize.RateLimiter(rateLimitPerSec)

        @Volatile var lastStatus: String = "idle"
    }

    override fun onServiceConnected() {
        super.onServiceConnected()
        instance = this
        lastStatus = "connected"
    }

    override fun onAccessibilityEvent(event: AccessibilityEvent?) {
    }

    override fun onInterrupt() {
        instance = null
        lastStatus = "interrupted"
    }

    override fun onDestroy() {
        super.onDestroy()
        instance = null
    }

    override fun onKeyEvent(event: KeyEvent): Boolean {
        if (event.action == KeyEvent.ACTION_DOWN && event.keyCode == KeyEvent.KEYCODE_VOLUME_UP) {
            if (enabled) {
                performAutoDrag()
                return true
            }
        }
        return super.onKeyEvent(event)
    }

    fun performAutoDrag(): Boolean {
        if (!enabled) { lastStatus = "not enabled"; return false }
        if (!limiter.allow()) { lastStatus = "rate limit"; return false }
        if (!Humanize.shouldDrag(dragChance)) { lastStatus = "chance skip"; return false }

        val cx = centerX
        val cy = centerY
        if (cx <= 0 || cy <= 0) { lastStatus = "center=0"; return false }

        val dy = -Humanize.jitter(dragUpPx, spreadPx)
        val dx = Humanize.jitter(0, spreadPx)
        val duration = Humanize.dragDurationMs()
        val startDelay = Humanize.preDelayMs()

        val shReady = ShizukuInjector.isReady()
        if (shReady) {
            lastStatus = "shizuku inject"
            val ok = ShizukuInjector.injectSwipe(cx, cy, dx, dy, duration)
            lastStatus = if (ok) "shizuku ok" else "shizuku err: ${ShizukuInjector.lastError}"
            if (ok) return true
        } else {
            lastStatus = "shz notready: ${ShizukuInjector.lastError}"
        }

        val path = Path().apply {
            moveTo(cx.toFloat(), cy.toFloat())
            val steps = 6
            val interp = Humanize.interpolatePath(dx, dy, steps)
            var x = cx
            var y = cy
            for ((stepX, stepY) in interp) {
                x += stepX
                y += stepY
                lineTo(x.toFloat(), y.toFloat())
            }
        }

        val stroke = GestureDescription.StrokeDescription(path, startDelay, duration)
        val gesture = GestureDescription.Builder().addStroke(stroke).build()

        lastStatus = "dispatch cx=$cx cy=$cy dy=$dy dur=$duration"
        return dispatchGesture(gesture, object : GestureResultCallback() {
            override fun onCompleted(gestureDescription: GestureDescription?) { lastStatus = "gesture ok" }
            override fun onCancelled(gestureDescription: GestureDescription?) { lastStatus = "gesture cancelled" }
        }, null)
    }

    fun sanityCheckDxDy(dx: Int, dy: Int): Boolean {
        return hypot(dx.toDouble(), dy.toDouble()) <= 200.0
    }
}
