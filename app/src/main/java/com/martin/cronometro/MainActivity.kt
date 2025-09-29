package com.martin.cronometro // Asegúrate que el package sea el correcto

import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.widget.Button
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.result.launch
import androidx.activity.result.registerForActivityResult
import androidx.appcompat.app.AppCompatActivity


class MainActivity : AppCompatActivity() {

    // Launcher para el resultado de la solicitud de permiso de superposición
    private val overlayPermissionLauncher =
        registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
            // No necesitamos verificar 'result.resultCode' aquí, Settings.canDrawOverlays() es la fuente de verdad.
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                if (Settings.canDrawOverlays(this)) {
                    // Permiso concedido
                    startOverlayService()
                } else {
                    // Permiso denegado
                    Toast.makeText(this, "Permiso de superposición denegado. El cronómetro no se mostrará.", Toast.LENGTH_LONG).show()
                }
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main) // Asume que tienes un layout activity_main.xml

        val startButton: Button = findViewById(R.id.btn_start_overlay) // Asegúrate de tener este botón en activity_main.xml
        val stopButton: Button = findViewById(R.id.btn_stop_overlay)   // Y este también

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
                // El permiso no está concedido, solicitarlo
                val intent = Intent(
                    Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                    Uri.parse("package:$packageName")
                )
                overlayPermissionLauncher.launch(intent)
            } else {
                // Permiso ya concedido
                startOverlayService()
            }
        } else {
            // En versiones anteriores a Android M, el permiso se considera concedido en la instalación
            // (si está declarado en el manifest, lo cual hicimos).
            startOverlayService()
        }
    }

    private fun startOverlayService() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M && !Settings.canDrawOverlays(this)) {
            Toast.makeText(this, "Se requiere permiso de superposición para iniciar el servicio.", Toast.LENGTH_SHORT).show()
            return // No iniciar si no hay permiso
        }

        // Evitar iniciar múltiples instancias del servicio si ya está corriendo (opcional, pero buena práctica)
        // Esto requeriría una forma de verificar si el servicio ya está corriendo.
        // Por ahora, simplemente lo iniciamos.
        Toast.makeText(this, "Iniciando servicio de cronómetro...", Toast.LENGTH_SHORT).show()
        val serviceIntent = Intent(this, OverlayChronometerService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent) // Para Android Oreo y superior
        } else {
            startService(serviceIntent)
        }
    }

    private fun stopOverlayService() {
        Toast.makeText(this, "Deteniendo servicio de cronómetro...", Toast.LENGTH_SHORT).show()
        val serviceIntent = Intent(this, OverlayChronometerService::class.java)
        stopService(serviceIntent)
    }

    // (Opcional) Puedes añadir un onResume para verificar el estado del permiso
    // si el usuario sale de la app para cambiarlo y luego regresa.
    /*
    override fun onResume() {
        super.onResume()
        // Aquí podrías actualizar la UI de la actividad si el permiso fue concedido/revocado
        // mientras la app estaba en segundo plano.
    }
    */
}