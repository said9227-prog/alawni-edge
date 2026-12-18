package com.example.service

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.provider.Settings
import com.example.AlawniEdgeApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class BootCompletedReceiver : BroadcastReceiver() {
  override fun onReceive(context: Context, intent: Intent?) {
    val action = intent?.action ?: return
    if (action != Intent.ACTION_BOOT_COMPLETED && action != Intent.ACTION_MY_PACKAGE_REPLACED) return

    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val app = context.applicationContext as? AlawniEdgeApp ?: return@launch
        val settings = app.container.settingsDataStore.settingsFlow.first()
        if (settings.startOnBoot && Settings.canDrawOverlays(context)) {
          EdgeOverlayService.start(context)
        }
      } finally {
        pending.finish()
      }
    }
  }
}
