package com.martin.cronometro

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
import androidx.core.app.NotificationCompat

class OverlayChronometerService : Service() {

    private lateinit var windowManager: WindowManager
    private var overlayView: View? = null
    private lateinit var chronometerTextView: TextView
    private lateinit var startPauseButton: Button
    private lateinit var resetButton: Button
    private lateinit var closeButton: ImageView
    private lateinit var overlayRoot: LinearLayout


    private var handler = Handler(Looper.getMainLooper())
    private var startTime = 0L
    private var timeInMilliseconds = 0L
    private var timeSwapBuff = 0L
    private var updatedTime = 0L
    private var isRunning = false


    private lateinit var params: WindowManager.LayoutParams
    private var initialX: Int = 0
    private var initialY: Int = 0
    private var initialTouchX: Float = 0f
    private var initialTouchY: Float = 0f

    companion object {
        const val ACTION_START_PAUSE = "com.martin.cronometro.ACTION_START_PAUSE"
        const val ACTION_RESET = "com.martin.cronometro.ACTION_RESET"
        const val ACTION_STOP_SERVICE = "com.martin.cronometro.ACTION_STOP_SERVICE"

        private const val NOTIFICATION_ID = 12345
        private const val CHANNEL_ID = "OverlayChronometerChannel"
        private const val TAG = "OverlayChronometerSrv"
    }

    private val updateTimerThread: Runnable = object : Runnable {
        override fun run() {
            if (isRunning) {
                timeInMilliseconds = SystemClock.uptimeMillis() - startTime
                updatedTime = timeSwapBuff + timeInMilliseconds

                val secs = (updatedTime / 1000).toInt()
                val mins = secs / 60
                val hrs = mins / 60

                val displaySecs = secs % 60
                val displayMins = mins % 60
                chronometerTextView.text =
                    String.format("%02d:%02d:%02d", hrs, displayMins, displaySecs)

                handler.postDelayed(this, 0)
            }
        }
    }

    override fun onBind(intent: Intent?): IBinder? {
        return null
    }

    override fun onCreate() {
        super.onCreate()
        Log.d(TAG, "Servicio onCreate")

        createNotificationChannel()
        val notification = createNotification("Cronómetro listo")
        startForeground(NOTIFICATION_ID, notification)

        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager

        val inflater = getSystemService(Context.LAYOUT_INFLATER_SERVICE) as LayoutInflater
        overlayView = inflater.inflate(R.layout.overlay_layout, null)


        chronometerTextView = overlayView!!.findViewById(R.id.chronometer_textview)
        startPauseButton = overlayView!!.findViewById(R.id.start_pause_button)
        resetButton = overlayView!!.findViewById(R.id.reset_button)
        closeButton = overlayView!!.findViewById(R.id.close_button)
        overlayRoot = overlayView!!.findViewById(R.id.overlay_content_root)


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
            stopSelf()
        }
    }

    private fun createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val name = "Servicio de Cronómetro Superpuesto"
            val descriptionText = "Muestra el estado del cronómetro superpuesto"
            val importance = NotificationManager.IMPORTANCE_LOW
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


        val stopServiceIntent = Intent(this, OverlayChronometerService::class.java).apply {
            action = ACTION_STOP_SERVICE
        }
        val stopServicePendingIntent = PendingIntent.getService(this, 0, stopServiceIntent, pendingIntentFlags)


        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Cronómetro Superpuesto")
            .setContentText(contentText)
            .setSmallIcon(R.mipmap.ic_launcher)
            .setContentIntent(pendingIntent)
            .addAction(R.drawable.ic_close_white, "Detener", stopServicePendingIntent)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .setOngoing(true)
            .build()
    }

    private fun updateNotification(contentText: String) {
        val notification = createNotification(contentText)
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        notificationManager.notify(NOTIFICATION_ID, notification)
    }

    @SuppressLint("ClickableViewAccessibility")
    private fun setupUIInteractions() {
        startPauseButton.setOnClickListener {
            handleStartPause()
        }

        resetButton.setOnClickListener {
            handleReset()
        }

        closeButton.setOnClickListener {
            stopSelf()
        }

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

                        params.x = initialX + (event.rawX - initialTouchX).toInt()
                        params.y = initialY + (event.rawY - initialTouchY).toInt()
                        if (overlayView != null) {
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
            startTime = SystemClock.uptimeMillis()
            handler.post(updateTimerThread)
            isRunning = true
            startPauseButton.text = "Pausa"
            updateNotification("Cronómetro corriendo: ${chronometerTextView.text}")
            Log.d(TAG, "Cronómetro INICIADO/REANUDADO")
        } else {
            timeSwapBuff += timeInMilliseconds
            handler.removeCallbacks(updateTimerThread)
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
        handler.removeCallbacks(updateTimerThread)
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
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    override fun onDestroy() {
        super.onDestroy()
        Log.d(TAG, "Servicio onDestroy")
        handler.removeCallbacks(updateTimerThread)
        if (overlayView != null) {
            try {
                windowManager.removeView(overlayView)
            } catch (e: Exception) {
                Log.e(TAG, "Error removiendo vista de WindowManager", e)
            }
            overlayView = null
        }

    }
}