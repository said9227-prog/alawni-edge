package com.example.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.IBinder
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.example.AlawniEdgeApp
import com.example.MainActivity
import com.example.R
import com.example.domain.model.EdgeGestureAction
import com.example.domain.model.EdgeGestureType
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.EdgeSettings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch

class EdgeOverlayService : Service() {

  companion object {
    const val CHANNEL_ID = "alawni_edge_handle"
    const val NOTIFICATION_ID = 1001

    const val ACTION_START = "com.example.action.START_EDGE"
    const val ACTION_STOP = "com.example.action.STOP_EDGE"
    const val ACTION_OPEN_PANEL = "com.example.action.OPEN_PANEL"
    const val ACTION_CLOSE_PANEL = "com.example.action.CLOSE_PANEL"
    const val ACTION_TOGGLE_HIDE = "com.example.action.TOGGLE_HIDE"

    @Volatile
    var isRunning: Boolean = false
      private set

    fun start(context: Context) {
      val intent = Intent(context, EdgeOverlayService::class.java).apply { action = ACTION_START }
      ContextCompat.startForegroundService(context, intent)
    }

    fun stop(context: Context) {
      val intent = Intent(context, EdgeOverlayService::class.java).apply { action = ACTION_STOP }
      context.startService(intent)
    }

    fun openPanelPreview(context: Context) {
      val intent =
        Intent(context, EdgeOverlayService::class.java).apply { action = ACTION_OPEN_PANEL }
      ContextCompat.startForegroundService(context, intent)
    }
  }

  private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
  private lateinit var windowController: EdgeWindowController
  private var currentSettings: EdgeSettings = EdgeSettings()

  override fun onBind(intent: Intent?): IBinder? = null

  override fun onCreate() {
    super.onCreate()
    createNotificationChannel()
    val container = (application as AlawniEdgeApp).container
    windowController =
      EdgeWindowController(
        context = this,
        container = container,
        onHandleGesture = ::handleEdgeGesture,
      )
    startForegroundWithType(buildNotification(hidden = false))
    isRunning = true

    serviceScope.launch {
      container.appDiscoveryRepository.refreshInstalledApps()
    }

    serviceScope.launch {
      container.settingsDataStore.settingsFlow.distinctUntilChanged().collectLatest { settings ->
        currentSettings = settings
        if (!Settings.canDrawOverlays(this@EdgeOverlayService)) {
          stopSelfSafely()
          return@collectLatest
        }
        windowController.updateSettings(settings)
        val nm = getSystemService(NotificationManager::class.java)
        nm?.notify(NOTIFICATION_ID, buildNotification(settings.handleTemporarilyHidden))
      }
    }
  }

  override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
    when (intent?.action) {
      ACTION_STOP -> {
        stopSelfSafely()
        return START_NOT_STICKY
      }
      ACTION_OPEN_PANEL -> {
        if (Settings.canDrawOverlays(this)) {
          windowController.openPanel(EdgePanelSection.FAVORITES)
        }
      }
      ACTION_CLOSE_PANEL -> windowController.closePanel()
      ACTION_TOGGLE_HIDE -> {
        val container = (application as AlawniEdgeApp).container
        serviceScope.launch {
          container.settingsDataStore.update {
            it.copy(handleTemporarilyHidden = !it.handleTemporarilyHidden)
          }
        }
      }
      else -> {
        if (!Settings.canDrawOverlays(this)) {
          stopSelfSafely()
          return START_NOT_STICKY
        }
        windowController.attachHandleIfNeeded(currentSettings)
      }
    }
    return START_STICKY
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    val container = (application as AlawniEdgeApp).container
    if (level >= TRIM_MEMORY_MODERATE) {
      container.appDiscoveryRepository.clearIconCache()
    } else if (level >= TRIM_MEMORY_RUNNING_LOW) {
      container.appDiscoveryRepository.trimIconCache()
    }
  }

  override fun onDestroy() {
    isRunning = false
    windowController.releaseAll()
    serviceScope.cancel()
    super.onDestroy()
  }

  private fun stopSelfSafely() {
    isRunning = false
    windowController.releaseAll()
    stopForeground(STOP_FOREGROUND_REMOVE)
    stopSelf()
  }

  private fun handleEdgeGesture(gesture: EdgeGestureType) {
    performHapticIfEnabled()
    val container = (application as AlawniEdgeApp).container
    when (currentSettings.actionFor(gesture)) {
      EdgeGestureAction.OPEN_PANEL -> windowController.openPanel(EdgePanelSection.FAVORITES)
      EdgeGestureAction.CLOSE_PANEL -> windowController.closePanel()
      EdgeGestureAction.OPEN_FAVORITES -> windowController.openPanel(EdgePanelSection.FAVORITES)
      EdgeGestureAction.OPEN_TOOLS -> windowController.openPanel(EdgePanelSection.TOOLS)
      EdgeGestureAction.OPEN_APPS -> windowController.openPanel(EdgePanelSection.APPS)
      EdgeGestureAction.OPEN_RECENT -> windowController.openPanel(EdgePanelSection.RECENT)
      EdgeGestureAction.OPEN_CLIPBOARD -> windowController.openPanel(EdgePanelSection.CLIPBOARD)
      EdgeGestureAction.LAUNCH_LAST_APP -> {
        serviceScope.launch { container.appDiscoveryRepository.launchLastUsedApp() }
      }
      EdgeGestureAction.TOGGLE_FLASHLIGHT -> container.toolsExecutor.toggleFlashlight()
      EdgeGestureAction.TAKE_SCREENSHOT -> container.toolsExecutor.triggerScreenshot()
      EdgeGestureAction.NONE -> Unit
    }
  }

  private fun performHapticIfEnabled() {
    if (!currentSettings.hapticFeedbackEnabled || currentSettings.lowPowerMode) return
    val vibrator =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        (getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager)?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    vibrator?.vibrate(VibrationEffect.createOneShot(18L, VibrationEffect.DEFAULT_AMPLITUDE))
  }

  private fun startForegroundWithType(notification: Notification) {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
      startForeground(
        NOTIFICATION_ID,
        notification,
        ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE,
      )
    } else {
      startForeground(NOTIFICATION_ID, notification)
    }
  }

  private fun createNotificationChannel() {
    val manager = getSystemService(NotificationManager::class.java) ?: return
    val channel =
      NotificationChannel(
        CHANNEL_ID,
        getString(R.string.notif_channel_edge_name),
        NotificationManager.IMPORTANCE_MIN,
      ).apply {
        description = getString(R.string.notif_channel_edge_desc)
        setShowBadge(false)
      }
    manager.createNotificationChannel(channel)
  }

  private fun buildNotification(hidden: Boolean): Notification {
    val openAppIntent =
      PendingIntent.getActivity(
        this,
        0,
        Intent(this, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val hideIntent =
      PendingIntent.getService(
        this,
        1,
        Intent(this, EdgeOverlayService::class.java).apply { action = ACTION_TOGGLE_HIDE },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val stopIntent =
      PendingIntent.getService(
        this,
        2,
        Intent(this, EdgeOverlayService::class.java).apply { action = ACTION_STOP },
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val hideLabel =
      if (hidden) getString(R.string.notif_action_show) else getString(R.string.notif_action_hide)

    return NotificationCompat.Builder(this, CHANNEL_ID)
      .setSmallIcon(R.mipmap.ic_launcher)
      .setContentTitle(getString(R.string.notif_edge_title))
      .setContentText(getString(R.string.notif_edge_text))
      .setContentIntent(openAppIntent)
      .setOngoing(true)
      .setSilent(true)
      .setPriority(NotificationCompat.PRIORITY_MIN)
      .addAction(0, hideLabel, hideIntent)
      .addAction(0, getString(R.string.notif_action_stop), stopIntent)
      .build()
  }
}
