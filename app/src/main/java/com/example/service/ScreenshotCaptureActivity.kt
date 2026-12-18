package com.example.service

import android.app.Activity
import android.content.Context
import android.content.Intent
import android.media.projection.MediaProjectionConfig
import android.media.projection.MediaProjectionManager
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import com.example.R

/**
 * Transparent bridge activity that requests explicit MediaProjection user consent
 * before launching the short-lived ScreenshotService.
 */
class ScreenshotCaptureActivity : ComponentActivity() {

  private val projectionLauncher =
    registerForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      if (result.resultCode == Activity.RESULT_OK && result.data != null) {
        val serviceIntent =
          Intent(this, ScreenshotService::class.java).apply {
            putExtra(ScreenshotService.EXTRA_RESULT_CODE, result.resultCode)
            putExtra(ScreenshotService.EXTRA_DATA, result.data)
          }
        ContextCompat.startForegroundService(this, serviceIntent)
      } else {
        Toast.makeText(this, getString(R.string.screenshot_cancelled), Toast.LENGTH_SHORT).show()
      }
      finish()
    }

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    val manager = getSystemService(Context.MEDIA_PROJECTION_SERVICE) as? MediaProjectionManager
    if (manager == null) {
      Toast.makeText(this, getString(R.string.screenshot_failed), Toast.LENGTH_SHORT).show()
      finish()
      return
    }
    val captureIntent =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
        manager.createScreenCaptureIntent(MediaProjectionConfig.createConfigForDefaultDisplay())
      } else {
        manager.createScreenCaptureIntent()
      }
    projectionLauncher.launch(captureIntent)
  }
}
