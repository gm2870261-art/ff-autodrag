package com.nolmodal.ffautodrag

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import rikka.shizuku.Shizuku

class MainActivity : AppCompatActivity() {

    private lateinit var status: TextView

    private val shizukuListener = Shizuku.OnRequestPermissionResultListener { requestCode, grantResult ->
        if (requestCode == 1001) {
            val granted = grantResult == 0
            status.text = if (granted) "Shizuku permission granted" else "Shizuku permission denied"
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        status = findViewById(R.id.tvStatus)

        Shizuku.addRequestPermissionResultListener(shizukuListener)

        findViewById<Button>(R.id.btnAccessibility).setOnClickListener {
            startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS))
        }
        findViewById<Button>(R.id.btnOverlay).setOnClickListener {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, Uri.parse("package:$packageName")))
            }
        }
        findViewById<Button>(R.id.btnStart).setOnClickListener {
            startForegroundService(Intent(this, OverlayService::class.java))
            status.text = "Overlay started"
        }

        // Tombol minta izin Shizuku pakai tombol yang sama (btnStart) klik panjang? 
        // Biar gampang, kita pakai btnAccessibility kedua kalinya: tambah listener di btnOverlay + btnStart.
        // Simpel: btnStart double-tap? Nggak, kita pakai btnStart + long click untuk Shizuku.
        findViewById<Button>(R.id.btnStart).setOnLongClickListener {
            requestShizuku()
            true
        }
    }

    private fun requestShizuku() {
        try {
            if (Shizuku.pingBinder()) {
                if (Shizuku.checkSelfPermission() != 0) {
                    Shizuku.requestPermission(1001)
                } else {
                    status.text = "Shizuku udah punya izin"
                }
            } else {
                status.text = "Shizuku gak jalan — buka app Shizuku dulu"
            }
        } catch (e: Throwable) {
            status.text = "Shizuku error: ${e.message}"
        }
    }

    override fun onResume() {
        super.onResume()
        val acc = DragAccessibilityService.instance != null
        val overlay = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) Settings.canDrawOverlays(this) else true
        status.text = "Accessibility: ${if (acc) "ON" else "OFF"} | Overlay: ${if (overlay) "ON" else "OFF"}"
    }

    override fun onDestroy() {
        super.onDestroy()
        Shizuku.removeRequestPermissionResultListener(shizukuListener)
    }
}
