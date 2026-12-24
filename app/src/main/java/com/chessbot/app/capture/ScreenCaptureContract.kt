package com.chessbot.app.capture
import android.content.Context
import android.media.projection.MediaProjectionManager
/** Android always displays its own consent UI before screen capture. */
object ScreenCaptureContract{
 fun createConsentIntent(context:Context)= (context.getSystemService(Context.MEDIA_PROJECTION_SERVICE) as MediaProjectionManager).createScreenCaptureIntent()
}
