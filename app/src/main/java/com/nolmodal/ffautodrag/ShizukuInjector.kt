package com.nolmodal.ffautodrag

import android.os.SystemClock
import android.view.InputEvent
import android.view.MotionEvent
import rikka.shizuku.Shizuku
import rikka.shizuku.ShizukuBinderWrapper
import rikka.shizuku.SystemServiceHelper

object ShizukuInjector {

    private const val TAG = "ShizukuInjector"

    @Volatile var lastError: String = "none"

    fun isReady(): Boolean {
        return try {
            if (!Shizuku.pingBinder()) {
                lastError = "binder mati"
                return false
            }
            val perm = Shizuku.checkSelfPermission()
            if (perm != 0) {
                lastError = "perm=$perm"
                return false
            }
            true
        } catch (e: Throwable) {
            lastError = "ready err: ${e.javaClass.simpleName}"
            false
        }
    }

    fun injectSwipe(cx: Int, cy: Int, dx: Int, dy: Int, durationMs: Long): Boolean {
        if (!isReady()) return false
        return try {
            val inputManager = SystemServiceHelper.getSystemService("input")
            if (inputManager == null) {
                lastError = "inputManager null"
                return false
            }
            val injector = ShizukuBinderWrapper(inputManager)
            val cls = Class.forName("android.hardware.input.InputManager")
            val injectMethod = cls.getMethod("injectInputEvent", InputEvent::class.java, Int::class.javaPrimitiveType)
            injectMethod.isAccessible = true

            val downTime = SystemClock.uptimeMillis()
            val steps = 6
            val dxf = dx.toFloat()
            val dyf = dy.toFloat()
            val startX = cx.toFloat()
            val startY = cy.toFloat()

            var x = startX
            var y = startY

            for (i in 1..steps) {
                x = startX + dxf * i / steps
                y = startY + dyf * i / steps
                val eventTime = downTime + (durationMs * i / steps)
                val action = if (i == steps) MotionEvent.ACTION_UP else MotionEvent.ACTION_MOVE
                val ev = MotionEvent.obtain(downTime, eventTime, action, x, y, 0)
                injectMethod.invoke(injector, ev, 0)
                ev.recycle()
            }
            lastError = "ok"
            true
        } catch (e: Throwable) {
            lastError = "${e.javaClass.simpleName}: ${e.message?.take(40)}"
            android.util.Log.e(TAG, "injectSwipe gagal", e)
            false
        }
    }
}
