package com.example.service

import android.app.Activity
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Bitmap
import android.graphics.PixelFormat
import android.hardware.display.DisplayManager
import android.hardware.display.VirtualDisplay
import android.media.ImageReader
import android.media.projection.MediaProjection
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Environment
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.provider.MediaStore
import android.view.WindowManager
import android.widget.Toast
import androidx.core.app.NotificationCompat
import com.example.R
import java.io.File
import java.io.FileOutputStream
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * Short-lived Foreground Service (foregroundServiceType="mediaProjection") that captures
 * one display frame after user approval, saves it cleanly, and immediately terminates.
 */
class ScreenshotService : Service() {

  companion object {
    const val CHANNEL_ID = "alawni_screenshot_capture"
    const val NOTIFICATION_ID = 1002
    const val EXTRA_RESULT_CODE = "result_code"
    const val EXTRA_DATA = "data_intent"
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private var mediaProjection: MediaProjection? = null
  private var virtualDisplay: VirtualDisplay? = null
  private var imageReader: ImageReader? = null

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    createChannel()
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    val notification = buildNotification()
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PROJECTION,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }

    val resultCode = intent?.getIntExtra(EXTRA_RESULT_CODE, Activity.RESULT_CANCELED)
      ?: Activity.RESULT_CANCELED
    val data: Intent? =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        intent?.getParcelableExtra(EXTRA_DATA, Intent::class.java)
      } else {
        @Suppress("DEPRECATION")
        intent?.getParcelableExtra(EXTRA_DATA)
      }

    if (resultCode != Activity.RESULT_OK || data == null) {
      finishCapture(false)
      return START_NOT_STICKY
    }

    val mpm = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
    val projection = mpm?.getMediaProjection(resultCode, data)
    if (projection == null) {
      finishCapture(false)
      return START_NOT_STICKY
    }

    mediaProjection = projection
    projection.registerCallback(
      object : MediaProjection.Callback() {
        override fun onStop() {
          cleanupResources()
        }
      },
      Handler(Looper.getMainLooper()),
    )

    serviceScope.launch {
      // Allow system consent dialog & edge panel to dismiss cleanly
      delay(220L)
      captureSingleFrame(projection)
    }
    return START_NOT_STICKY
  }

  private fun captureSingleFrame(projection: MediaProjection) {
    val (width, height, densityDpi) = resolveDisplayMetrics()
    if (width <= 0 || height <= 0) {
      finishCapture(false)
      return
    }

    val reader = ImageReader.newInstance(width, height, PixelFormat.RGBA_8888, 2)
    imageReader = reader
    var captured = false

    reader.setOnImageAvailableListener(
      { imgReader ->
        if (captured) return@setOnImageAvailableListener
        val image = imgReader.acquireLatestImage() ?: return@setOnImageAvailableListener
        captured = true
        serviceScope.launch {
          val success =
            withContext(Dispatchers.IO) {
              try {
                val plane = image.planes[0]
                val buffer = plane.buffer
                val pixelStride = plane.pixelStride
                val rowStride = plane.rowStride
                val rowPadding = rowStride - pixelStride * width
                val rawBitmap =
                  Bitmap.createBitmap(
                    width + rowPadding / pixelStride,
                    height,
                    Bitmap.Config.ARGB_8888,
                  )
                rawBitmap.copyPixelsFromBuffer(buffer)
                val finalBitmap = Bitmap.createBitmap(rawBitmap, 0, 0, width, height)
                if (rawBitmap !== finalBitmap) rawBitmap.recycle()
                saveBitmapToGallery(finalBitmap).also { finalBitmap.recycle() }
              } catch (_: Throwable) {
                false
              } finally {
                image.close()
              }
            }
          finishCapture(success)
        }
      },
      Handler(Looper.getMainLooper()),
    )

    virtualDisplay =
      projection.createVirtualDisplay(
        "AlawniEdgeCapture",
        width,
        height,
        densityDpi,
        DisplayManager.VIRTUAL_DISPLAY_FLAG_AUTO_MIRROR,
        reader.surface,
        null,
        null,
      )
  }

  private fun resolveDisplayMetrics(): Triple<Int, Int, Int> {
    val wm = getSystemService(Context.WINDOW_SERVICE) as WindowManager
    val density = resources.displayMetrics.densityDpi
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
      val bounds = wm.maximumWindowMetrics.bounds
      Triple(bounds.width(), bounds.height(), density)
    } else {
      val dm = resources.displayMetrics
      Triple(dm.widthPixels, dm.heightPixels, density)
    }
  }

  private fun saveBitmapToGallery(bitmap: Bitmap): Boolean {
    val filename = "ALAWNI_EDGE_${System.currentTimeMillis()}.png"
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val values =
        ContentValues().apply {
          put(MediaStore.Images.Media.DISPLAY_NAME, filename)
          put(MediaStore.Images.Media.MIME_TYPE, "image/png")
          put(
            MediaStore.Images.Media.RELATIVE_PATH,
            "${Environment.DIRECTORY_PICTURES}/AlawniEdge",
          )
          put(MediaStore.Images.Media.IS_PENDING, 1)
        }
      val uri =
        contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
          ?: return false
      contentResolver.openOutputStream(uri)?.use { out ->
        bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
      } ?: return false
      values.clear()
      values.put(MediaStore.Images.Media.IS_PENDING, 0)
      contentResolver.update(uri, values, null, null)
      true
    } else {
      val dir = File(getExternalFilesDir(Environment.DIRECTORY_PICTURES), "AlawniEdge")
      if (!dir.exists()) dir.mkdirs()
      val file = File(dir, filename)
      FileOutputStream(file).use { out -> bitmap.compress(Bitmap.CompressFormat.PNG, 100, out) }
      true
    }
  }

  private fun finishCapture(success: Boolean) {
    cleanupResources()
    val msg = if (success) R.string.screenshot_saved else R.string.screenshot_failed
    Toast.makeText(applicationContext, getString(msg), Toast.LENGTH_SHORT).show()
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun cleanupResources() {
    runCatching { virtualDisplay?.release() }
    virtualDisplay = null
    runCatching { imageReader?.close() }
    imageReader = null
    runCatching { mediaProjection?.stop() }
    mediaProjection = null
  }

  override fun onDestroy() {
    cleanupResources()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun createChannel() {
    val nm = getSystemService(NotificationManager::class.java) ?: return
    val channel =
      NotificationChannel(
        CHANNEL_ID,
        getString(R.string.notif_channel_capture_name),
        NotificationManager.IMPORTANCE_LOW,
      ).apply { description = getString(R.string.notif_channel_capture_desc) }
    nm.createNotificationChannel(channel)
  }

  private fun buildNotification(): Notification =
    NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.notif_capture_title))
      .setOngoing(true)
      .setSilent(true)
      .build()
}
