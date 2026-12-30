package com.nolmodal.ffautodrag

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var overlayView: View? = null
    private var toggleButton: Button? = null

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        DragAccessibilityService.centerX = metrics.widthPixels / 2
        DragAccessibilityService.centerY = metrics.heightPixels / 2

        val view = LayoutInflater.from(this).inflate(R.layout.overlay_panel, null)
        toggleButton = view.findViewById(R.id.btnToggle)

        val lp = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else
                @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                or WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        )
        lp.gravity = Gravity.TOP or Gravity.START
        lp.x = 60
        lp.y = 120

        toggleButton?.setOnClickListener {
            val svc = DragAccessibilityService.instance
            if (svc == null) {
                toggleButton?.text = "NO ACC"
                return@setOnClickListener
            }
            DragAccessibilityService.enabled = !DragAccessibilityService.enabled
            toggleButton?.text = if (DragAccessibilityService.enabled) "ON" else "OFF"
        }

        view.setOnTouchListener(object : View.OnTouchListener {
            private var startX = 0
            private var startY = 0
            private var startTouchX = 0f
            private var startTouchY = 0f
            private var dragging = false

            override fun onTouch(v: View?, e: MotionEvent?): Boolean {
                if (e == null) return false
                when (e.action) {
                    MotionEvent.ACTION_DOWN -> {
                        startX = lp.x; startY = lp.y
                        startTouchX = e.rawX; startTouchY = e.rawY
                        dragging = false
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        val dx = (e.rawX - startTouchX).toInt()
                        val dy = (e.rawY - startTouchY).toInt()
                        if (Humanize.absDiff(dx, 0) > 6 || Humanize.absDiff(dy, 0) > 6) dragging = true
                        lp.x = startX + dx
                        lp.y = startY + dy
                        wm.updateViewLayout(overlayView, lp)
                        return true
                    }
                    MotionEvent.ACTION_UP -> {
                        if (!dragging) v?.performClick()
                        return true
                    }
                }
                return false
            }
        })

        overlayView = view
        wm.addView(view, lp)
    }

    override fun onDestroy() {
        super.onDestroy()
        overlayView?.let { wm.removeView(it) }
        overlayView = null
    }
}
