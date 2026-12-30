package com.nolmodal.ffautodrag

import android.annotation.SuppressLint
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.DisplayMetrics
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.TextView

class OverlayService : Service() {

    private lateinit var wm: WindowManager
    private var overlayView: View? = null
    private var toggleButton: Button? = null
    private var dragButton: Button? = null
    private var statusView: TextView? = null
    private val handler = Handler(Looper.getMainLooper())

    private val refresh = object : Runnable {
        override fun run() {
            statusView?.text = "acc=${DragAccessibilityService.instance != null} en=${DragAccessibilityService.enabled} cx=${DragAccessibilityService.centerX} cy=${DragAccessibilityService.centerY} st=${DragAccessibilityService.lastStatus}"
            handler.postDelayed(this, 500)
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    @SuppressLint("ClickableViewAccessibility")
    override fun onCreate() {
        super.onCreate()
        wm = getSystemService(WINDOW_SERVICE) as WindowManager

        setCenter()

        val view = LayoutInflater.from(this).inflate(R.layout.overlay_panel, null)
        toggleButton = view.findViewById(R.id.btnToggle)
        dragButton = view.findViewById(R.id.btnDrag)
        statusView = view.findViewById(R.id.tvStatus2)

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

        dragButton?.setOnClickListener {
            val svc = DragAccessibilityService.instance
            if (svc == null) {
                DragAccessibilityService.lastStatus = "no acc (panel)"
                return@setOnClickListener
            }
            if (DragAccessibilityService.centerX <= 0 || DragAccessibilityService.centerY <= 0) {
                setCenter()
            }
            svc.performAutoDrag()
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
        handler.post(refresh)
    }

    private fun setCenter() {
        val metrics = DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getRealMetrics(metrics)
        DragAccessibilityService.centerX = metrics.widthPixels / 2
        DragAccessibilityService.centerY = metrics.heightPixels / 2
    }

    override fun onDestroy() {
        super.onDestroy()
        handler.removeCallbacks(refresh)
        overlayView?.let { wm.removeView(it) }
        overlayView = null
    }
}
