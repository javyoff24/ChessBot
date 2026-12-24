package com.chessbot.app.capture
import android.app.*
import android.content.Intent
import android.graphics.Bitmap
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.IBinder
import android.os.Parcelable
import androidx.core.app.NotificationCompat
import java.io.File
import java.io.FileOutputStream
class ScreenCaptureService:Service(){
 private var projection:MediaProjection?=null
 private var display:VirtualDisplay?=null
 private var reader:ImageReader?=null
 override fun onBind(intent:Intent?):IBinder?=null
 override fun onStartCommand(intent:Intent?,flags:Int,startId:Int):Int{
  if(intent?.action!=ACTION_START){stopSelf();return START_NOT_STICKY}
  createChannel();startForeground(NOTIFICATION_ID,notification())
  val code=intent.getIntExtra(EXTRA_RESULT_CODE,Activity.RESULT_CANCELED)
  val data=intent.parcelable<Intent>(EXTRA_DATA)?:run{stopSelf();return START_NOT_STICKY}
  projection=(getSystemService(MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).getMediaProjection(code,data)
  val m=resources.displayMetrics
  reader=ImageReader.newInstance(m.widthPixels,m.heightPixels,android.graphics.PixelFormat.RGBA_8888,2)
  projection?.registerCallback(object:MediaProjection.Callback(){override fun onStop(){release();stopSelf()}},android.os.Handler(mainLooper))
  reader?.setOnImageAvailableListener({src->
   val image=src.acquireLatestImage()?:return@setOnImageAvailableListener
   try{
    val p=image.planes[0];val padding=p.rowStride-p.pixelStride*image.width
    val full=Bitmap.createBitmap(image.width+padding/p.pixelStride,image.height,Bitmap.Config.ARGB_8888)
    full.copyPixelsFromBuffer(p.buffer);val cropped=Bitmap.createBitmap(full,0,0,image.width,image.height)
    val file=File(cacheDir,"chessbot-screen.jpg");FileOutputStream(file).use{cropped.compress(Bitmap.CompressFormat.JPEG,88,it)}
    sendBroadcast(Intent(ACTION_CAPTURED).setPackage(packageName).putExtra(EXTRA_FILE,file.absolutePath))
    full.recycle();cropped.recycle();release();stopSelf()
   }finally{image.close()}
  },android.os.Handler(mainLooper))
  display=projection?.createVirtualDisplay("ChessBotCapture",m.widthPixels,m.heightPixels,m.densityDpi,DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,reader?.surface,null,null)
  return START_NOT_STICKY
 }
 private fun release(){display?.release();display=null;reader?.setOnImageAvailableListener(null,null);reader?.close();reader=null;projection?.stop();projection=null}
 override fun onDestroy(){release();super.onDestroy()}
 private fun createChannel(){if(Build.VERSION.SDK_INT>=26)getSystemService(NotificationManager::class.java).createNotificationChannel(NotificationChannel(CHANNEL_ID,"ChessBot screen capture",NotificationManager.IMPORTANCE_LOW))}
 private fun notification():Notification=NotificationCompat.Builder(this,CHANNEL_ID).setSmallIcon(android.R.drawable.ic_menu_camera).setContentTitle("ChessBot screen capture").setContentText("Capturing one screen frame").setOngoing(true).build()
 private inline fun <reified T:Parcelable> Intent.parcelable(key:String):T?=if(Build.VERSION.SDK_INT>=33)getParcelableExtra(key,T::class.java) else @Suppress("DEPRECATION")(getParcelableExtra(key) as? T)
 companion object{
  const val ACTION_START="com.chessbot.app.capture.START";const val ACTION_CAPTURED="com.chessbot.app.capture.CAPTURED"
  const val EXTRA_RESULT_CODE="result_code";const val EXTRA_DATA="projection_data";const val EXTRA_FILE="capture_file"
  const val CHANNEL_ID="chessbot_capture";const val NOTIFICATION_ID=7101
 }
}
