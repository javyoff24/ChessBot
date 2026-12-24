package com.chessbot.app.capture

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Parcelable
import androidx.core.app.NotificationCompat
import java.io.File
import java.io.FileOutputStream

/** Keeps the user-approved projection active and captures only after a bubble tap. */
class ScreenCaptureService : Service() {
    private var projection: MediaProjection? = null
    private var display: VirtualDisplay? = null
    private var reader: ImageReader? = null
    @Volatile private var captureRequested = false

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_CAPTURE_REQUEST -> {
                captureRequested = true
                return START_STICKY
            }
            ACTION_STOP -> {
                release()
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_START_FLOATING -> startProjection(intent)
            else -> {
                stopSelf()
                return START_NOT_STICKY
            }
        }
        return START_STICKY
    }

    private fun startProjection(intent: Intent) {
        if (projection != null) return
        createChannel()
        startForeground(NOTIFICATION_ID, notification())
        val code = intent.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
        val data = intent.parcelable<Intent>(EXTRA_DATA)
            ?: run { stopSelf(); return }
        projection = (getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager)
            .getMediaProjection(code, data)
        val metrics = resources.displayMetrics
        reader = ImageReader.newInstance(
            metrics.widthPixels, metrics.heightPixels, PixelFormat.RGBA_8888, 3
        )
        projection?.registerCallback(object : MediaProjection.Callback() {
            override fun onStop() {
                release()
                stopSelf()
            }
        }, Handler(mainLooper))
        reader?.setOnImageAvailableListener({ source ->
            val image = source.acquireLatestImage() ?: return@setOnImageAvailableListener
            try {
                if (!captureRequested) return@setOnImageAvailableListener
                captureRequested = false
                val plane = image.planes[0]
                val padding = plane.rowStride - plane.pixelStride * image.width
                val full = Bitmap.createBitmap(
                    image.width + padding / plane.pixelStride, image.height, Bitmap.Config.ARGB_8888
                )
                full.copyPixelsFromBuffer(plane.buffer)
                val cropped = Bitmap.createBitmap(full, 0, 0, image.width, image.height)
                val file = File(cacheDir, "chessbot-screen.jpg")
                FileOutputStream(file).use { cropped.compress(Bitmap.CompressFormat.JPEG, 90, it) }
                sendBroadcast(Intent(ACTION_CAPTURED).setPackage(packageName)
                    .putExtra(EXTRA_FILE, file.absolutePath))
                full.recycle()
                cropped.recycle()
            } finally {
                image.close()
            }
        }, Handler(mainLooper))
        display = projection?.createVirtualDisplay(
            "ChessBotFloatingCapture", metrics.widthPixels, metrics.heightPixels,
            metrics.densityDpi, DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
            reader?.surface, null, null
        )
    }

    private fun release() {
        captureRequested = false
        display?.release()
        display = null
        reader?.setOnImageAvailableListener(null, null)
        reader?.close()
        reader = null
        val activeProjection = projection
        projection = null
        activeProjection?.stop()
    }

    override fun onDestroy() {
        release()
        super.onDestroy()
    }

    private fun createChannel() {
        if (Build.VERSION.SDK_INT >= 26) {
            getSystemService(NotificationManager::class.java).createNotificationChannel(
                NotificationChannel(CHANNEL_ID, "ChessBot screen capture", NotificationManager.IMPORTANCE_LOW)
            )
        }
    }

    private fun notification(): Notification =
        NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_camera)
            .setContentTitle("ChessBot screen analysis")
            .setContentText("Screen capture is active. Tap the floating button to scan.")
            .setOngoing(true)
            .build()

    private inline fun <reified T : Parcelable> Intent.parcelable(key: String): T? =
        if (Build.VERSION.SDK_INT >= 33) getParcelableExtra(key, T::class.java)
        else @Suppress("DEPRECATION") (getParcelableExtra(key) as? T)

    companion object {
        const val ACTION_START_FLOATING = "com.chessbot.app.capture.START_FLOATING"
        const val ACTION_CAPTURE_REQUEST = "com.chessbot.app.capture.REQUEST_CAPTURE"
        const val ACTION_STOP = "com.chessbot.app.capture.STOP"
        const val ACTION_CAPTURED = "com.chessbot.app.capture.CAPTURED"
        const val EXTRA_RESULT_CODE = "result_code"
        const val EXTRA_DATA = "projection_data"
        const val EXTRA_FILE = "capture_file"
        private const val CHANNEL_ID = "chessbot_capture"
        private const val NOTIFICATION_ID = 7101
    }
}
