package com.chessbot.app.capture

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.PixelFormat
import android.os.Build
import android.os.IBinder
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.TextView
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat

/** User-controlled floating control; it only requests a screenshot for analysis. */
class FloatingAssistantService : Service() {
    private var windowManager: WindowManager? = null
    private var bubble: TextView? = null
    private var receiverRegistered = false
    private val resultReceiver = object : android.content.BroadcastReceiver() {
        override fun onReceive(context: android.content.Context?, intent: Intent?) {
            val move = intent?.getStringExtra(EXTRA_MOVE).orEmpty()
            bubble?.text = move.ifBlank { "?" }
            bubble?.visibility = View.VISIBLE
        }
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        ContextCompat.registerReceiver(
            this, resultReceiver, android.content.IntentFilter(ACTION_MOVE_RESULT),
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        receiverRegistered = true
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        createChannel()
        startForeground(NOTIFICATION_ID, notification())
        if (intent?.action == ACTION_STOP) {
            stopSelf()
            return START_NOT_STICKY
        }
        showBubble()
        return START_STICKY
    }

    private fun showBubble() {
        if (bubble != null) return
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
        val view = TextView(this).apply {
            text = "♟"
            textSize = 24f
            gravity = Gravity.CENTER
            setTextColor(0xFFFFB703.toInt())
            setBackgroundColor(0xFF0E2A47.toInt())
            elevation = 12f
            setPadding(12, 8, 12, 8)
            setOnClickListener {
                visibility = View.INVISIBLE
                text = "…"
                startService(Intent(this@FloatingAssistantService, ScreenCaptureService::class.java)
                    .setAction(ScreenCaptureService.ACTION_CAPTURE_REQUEST))
            }
        }
        val params = WindowManager.LayoutParams(
            58, 58,
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O)
                WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            else @Suppress("DEPRECATION") WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or
                WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.END or Gravity.CENTER_VERTICAL
            x = 14
        }
        runCatching { windowManager?.addView(view, params); bubble = view }
            .onFailure { stopSelf() }
    }

    override fun onDestroy() {
        bubble?.let { runCatching { windowManager?.removeView(it) } }
        bubble = null
        if (receiverRegistered) runCatching { unregisterReceiver(resultReceiver) }
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "ChessBot floating assistant", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun notification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_info_details)
            .setContentTitle("ChessBot is ready")
            .setContentText("Tap the floating chess icon to analyse a visible study position.")
            .setOngoing(true)
            .build()

    companion object {
        const val ACTION_MOVE_RESULT = "com.chessbot.app.capture.MOVE_RESULT"
        const val ACTION_STOP = "com.chessbot.app.capture.FLOATING_STOP"
        const val EXTRA_MOVE = "best_move"
        private const val CHANNEL_ID = "chessbot_floating"
        private const val NOTIFICATION_ID = 7102
    }
}
