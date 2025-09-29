package com.martin.cronometro // Asegúrate que el package sea el correcto para TU proyecto

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import android.util.Log
import android.view.Gravity
import android.view.LayoutInflater
import android.view.MotionEvent
import android.view.View
import android.view.WindowManager
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import androidx.compose.ui.semantics.text
import androidx.core.app.NotificationCompat

// Asegúrate de tener tu archivo R importado correctamente.
// Si Android Studio no lo importa automáticamente, añádelo manualmente.
// Ejemplo: import com.tu.paquete.R
// Si estás en el mismo módulo que tu R (lo más común),
// no necesitas una importación explícita para R si el package name aquí
// es el mismo que en tu AndroidManifest.xml

class OverlayChronometerService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null // La vista inflada desde overlay_layout.xml
    private lateinit var chronometerTextView: TextView
    private lateinit var startPauseButton: Button
    private lateinit var resetButton: Button
    private lateinit var closeButton: ImageView
    private lateinit var overlayRoot: LinearLayout // El layout raíz para el arrastre

    // Variables del cronómetro
    private var handler = Handler(Looper.getMainLooper())
    private var startTime = 0L
    private var timeInMilliseconds = 0L
    private var timeSwapBuff = 0L // Guarda el tiempo cuando se pausa
    private var updatedTime = 0L // Tiempo total actualizado
    private var isRunning = false

    // Para arrastrar la vista
    private lateinit var params: WindowManager.LayoutParams
    private var initialX: Int = 0
    private var initialY: Int = 0
    private var initialTouchX: Float = 0f
    private var initialTouchY: Float = 0f

    companion object {
        const val ACTION_START_PAUSE = "com.martin.cronometro.ACTION_START_PAUSE"
        const val ACTION_RESET = "com.martin.cronometro.ACTION_RESET"
        const val ACTION_STOP_SERVICE = "com.martin.cronometro.ACTION_STOP_SERVICE"

        private const val NOTIFICATION_ID = 12345 // ID único para la notificación
        private const val CHANNEL_ID = "OverlayChronometerChannel"
        private const val TAG = "OverlayChronometerSrv" // Para logs
    }

    // Runnable para actualizar el cronómetro
    private val updateTimerThread: Runnable = object : Runnable {
        override fun run() {
            if (isRunning) { // Solo actualiza si está corriendo
                timeInMilliseconds = SystemClock.uptimeMillis() - startTime
                updatedTime = timeSwapBuff + timeInMilliseconds

                val secs = (updatedTime / 1000).toInt()
                val mins = secs / 60
                val hrs = mins / 60

                val displaySecs = secs % 60
                val displayMins = mins % 60
                chronometerTextView.text =
                    String.format("%02d:%02d:%02d", hrs, displayMins, displaySecs)

                handler.postDelayed(this, 0) // Se re-postea para la siguiente actualización (0ms para max fluidez)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null // No usamos vinculación
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Servicio onCreate")

        createNotificationChannel()
        val notification = createNotification("Cronómetro listo") // Mensaje inicial
        startForeground(NOTIFICATION_ID, notification)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = inflater.inflate(R.layout.overlay_layout, null)

        // Inicializar las vistas
        chronometerTextView = overlayView!!.findViewById(R.id.chronometer_textview)
        startPauseButton = overlayView!!.findViewById(R.id.start_pause_button)
        resetButton = overlayView!!.findViewById(R.id.reset_button)
        closeButton = overlayView!!.findViewById(R.id.close_button)
        overlayRoot = overlayView!!.findViewById(R.id.overlay_root)

        // Configurar los parámetros del Layout para la ventana de superposición
        val layoutFlag = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            WindowManager.LayoutParams.TYPE_PHONE
        }

        params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            layoutFlag,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        )

        params.gravity = Gravity.TOP or Gravity.START
        params.x = 100
        params.y = 200

        try {
            windowManager.addView(overlayView, params)
            setupUIInteractions()
        } catch (e: Exception) {
            Log.e(TAG, "Error añadiendo vista a WindowManager", e)
            stopSelf() // Detener el servicio si no se puede mostrar la vista
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Servicio de Cronómetro Superpuesto"
            val descriptionText = "Muestra el estado del cronómetro superpuesto"
            val importance = NotificationManager.IMPORTANCE_LOW // Para que no sea muy intrusiva
            val channel = NotificationChannel(CHANNEL_ID, name, importance).apply {
                description = descriptionText
            }
            val notificationManager: NotificationManager =
                getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.createNotificationChannel(channel)
        }
    }

    private fun createNotification(contentText: String): Notification {
        val notificationIntent = Intent(this, MainActivity::class.java) // Asume que tienes una MainActivity
        val pendingIntentFlags = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        } else {
            PendingIntent.FLAG_UPDATE_CURRENT
        }
        val pendingIntent = PendingIntent.getActivity(this, 0, notificationIntent, pendingIntentFlags)

        // Acción para Detener el Servicio desde la Notificación
        val stopServiceIntent = Intent(this, OverlayChronometerService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopServicePendingIntent = PendingIntent.getService(this, 0, stopServiceIntent, pendingIntentFlags)


        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Cronómetro Superpuesto")
            .setContentText(contentText)
            .setSmallIcon(R.mipmap.ic_launcher) // Reemplaza con tu ícono
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_close_white, "Detener", stopServicePendingIntent) // Necesitarás un ícono ic_close_white
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true) // Hace que la notificación no se pueda descartar fácilmente
            .build()
    }

    private fun updateNotification(contentText: String) {
        val notification = createNotification(contentText)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }


    @SuppressLint("ClickableViewAccessibility") // Para el onTouchListener
    private fun setupUIInteractions() {
        startPauseButton.setOnClickListener {
            handleStartPause()
        }

        resetButton.setOnClickListener {
            handleReset()
        }

        closeButton.setOnClickListener {
            stopSelf() // Detiene el servicio, lo que llamará a onDestroy
        }

        // Configurar el listener para arrastrar la ventana
        overlayRoot.setOnTouchListener(object : View.OnTouchListener {
            override fun onTouch(v: View?, event: MotionEvent): Boolean {
                when (event.action) {
                    MotionEvent.ACTION_DOWN -> {
                        initialX = params.x
                        initialY = params.y
                        initialTouchX = event.rawX
                        initialTouchY = event.rawY
                        return true
                    }
                    MotionEvent.ACTION_MOVE -> {
                        // Calcular la nueva posición
                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        // Actualizar la posición de la vista en la ventana
                        if (overlayView != null) { // Asegurarse que la vista no es nula
                            windowManager.updateViewLayout(overlayView, params)
                        }
                        return true
                    }
                }
                return false
            }
        })
    }

    private fun handleStartPause() {
        if (!isRunning) {
            startTime = SystemClock.uptimeMillis() // Inicia o reanuda desde el tiempo actual
            handler.post(updateTimerThread) // Inicia el runnable
            isRunning = true
            startPauseButton.text = "Pausa"
            updateNotification("Cronómetro corriendo: ${chronometerTextView.text}")
            Log.d(TAG, "Cronómetro INICIADO/REANUDADO")
        } else {
            timeSwapBuff += timeInMilliseconds // Guarda el tiempo transcurrido hasta ahora
            handler.removeCallbacks(updateTimerThread) // Detiene el runnable
            isRunning = false
            startPauseButton.text = "Start"
            updateNotification("Cronómetro pausado: ${chronometerTextView.text}")
            Log.d(TAG, "Cronómetro PAUSADO")
        }
    }

    private fun handleReset() {
        startTime = 0L
        timeInMilliseconds = 0L
        timeSwapBuff = 0L
        updatedTime = 0L
        isRunning = false
        handler.removeCallbacks(updateTimerThread) // Asegúrate de detener el hilo si estaba corriendo
        chronometerTextView.text = "00:00:00"
        startPauseButton.text = "Start"
        updateNotification("Cronómetro reiniciado.")
        Log.d(TAG, "Cronómetro REINICIADO")
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        Log.d(TAG, "Servicio onStartCommand, Action: ${intent?.action}")
        when (intent?.action) {
            ACTION_START_PAUSE -> handleStartPause()
            ACTION_RESET -> handleReset()
            ACTION_STOP_SERVICE -> {
                stopSelf() // Detiene el servicio
                return START_NOT_STICKY // No reiniciar el servicio automáticamente
            }
        }
        // START_STICKY: Si el servicio es terminado por el sistema, se recreará, pero el Intent original no se reenvía.
        // Útil si tu servicio maneja su propio estado y puede reiniciarse sin un comando específico.
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Servicio onDestroy")
        handler.removeCallbacks(updateTimerThread) // Detener el cronómetro
        if (overlayView != null) {
            try {
                windowManager.removeView(overlayView) // Quitar la vista de la ventana
            } catch (e: Exception) {
                Log.e(TAG, "Error removiendo vista de WindowManager", e)
            }
            overlayView = null
        }
        // No es necesario llamar a stopForeground si ya se llamó a stopSelf() o si el sistema lo está deteniendo.
        // Pero si quieres ser explícito:
        // stopForeground(STOP_FOREGROUND_REMOVE) // Para versiones recientes
        // stopForeground(true) // Para versiones antiguas
    }
}