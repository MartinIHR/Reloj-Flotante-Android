package com.martin.cronometro

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity


class MainActivity : AppCompatActivity() {

    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Settings.canDrawOverlays(this)) {
                    startOverlayService()
                } else {
                    Toast.makeText(this, "Permiso de superposición denegado. El cronómetro no se mostrará.", Toast.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        val startButton: Button = findViewById(R.id.btn_start_overlay)
        val stopButton: Button = findViewById(R.id.btn_stop_overlay)
        startButton.setOnClickListener {
            checkAndRequestOverlayPermission()
        }

        stopButton.setOnClickListener {
            stopOverlayService()
        }
    }

    private fun checkAndRequestOverlayPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            if (!Settings.canDrawOverlays(this)) {
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                overlayPermissionLauncher.launch(intent)
            } else {
                startOverlayService()
            }
        } else {
            startOverlayService()
        }
    }

    private fun startOverlayService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Se requiere permiso de superposición para iniciar el servicio.", Toast.LENGTH_SHORT).show()
            return
        }

        Toast.makeText(this, "Iniciando servicio de cronómetro...", Toast.LENGTH_SHORT).show()
        val serviceIntent = Intent(this, OverlayChronometerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent)
        } else {
            startService(serviceIntent)
        }
    }

    private fun stopOverlayService() {
        Toast.makeText(this, "Deteniendo servicio de cronómetro...", Toast.LENGTH_SHORT).show()
        val serviceIntent = Intent(this, OverlayChronometerService::class.java)
        stopService(serviceIntent)
    }

}