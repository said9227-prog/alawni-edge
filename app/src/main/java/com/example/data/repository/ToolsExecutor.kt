package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.media.AudioManager
import android.os.Build
import android.provider.MediaStore
import android.provider.Settings
import com.example.data.local.QuickNoteDao
import com.example.data.local.QuickNoteEntity
import com.example.domain.model.QuickNote
import com.example.domain.model.QuickToolItem
import com.example.domain.model.QuickToolType
import com.example.service.ScreenshotCaptureActivity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

class ToolsExecutor(
  private val context: Context,
  private val quickNoteDao: QuickNoteDao,
) {
  private val pm: PackageManager = context.packageManager
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

  private val _torchEnabled = MutableStateFlow(false)
  val torchEnabled: StateFlow<Boolean> = _torchEnabled.asStateFlow()

  private val _timerRemainingSec = MutableStateFlow(0)
  val timerRemainingSec: StateFlow<Int> = _timerRemainingSec.asStateFlow()

  private val _timerRunning = MutableStateFlow(false)
  val timerRunning: StateFlow<Boolean> = _timerRunning.asStateFlow()

  private var timerJob: Job? = null

  val notesFlow: Flow<List<QuickNote>> =
    quickNoteDao.observeNotes().map { list ->
      list.map {
        QuickNote(id = it.id, title = it.title, content = it.content, updatedAt = it.updatedAt)
      }
    }

  private fun findFlashCameraId(): String? {
    if (!pm.hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH)) return null
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return null
    return runCatching {
        cm.cameraIdList.firstOrNull { id ->
          val chars = cm.getCameraCharacteristics(id)
          chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
            chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        } ?: cm.cameraIdList.firstOrNull { id ->
          cm.getCameraCharacteristics(id).get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
      }
      .getOrNull()
  }

  fun isToolSupported(type: QuickToolType): Boolean =
    when (type) {
      QuickToolType.FLASHLIGHT -> findFlashCameraId() != null
      QuickToolType.CALCULATOR -> true // System calculator or built-in calculator modal
      QuickToolType.CAMERA ->
        canResolve(Intent(MediaStore.ACTION_IMAGE_CAPTURE)) ||
          canResolve(Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA))
      QuickToolType.VOICE_RECORDER -> canResolve(Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION))
      QuickToolType.SCREENSHOT -> true
      QuickToolType.TIMER -> true
      QuickToolType.NOTES -> true
      QuickToolType.VOLUME_SETTINGS -> true
      QuickToolType.WIFI_SETTINGS -> canResolve(Intent(Settings.ACTION_WIFI_SETTINGS))
      QuickToolType.BLUETOOTH_SETTINGS -> canResolve(Intent(Settings.ACTION_BLUETOOTH_SETTINGS))
      QuickToolType.SYSTEM_SETTINGS -> canResolve(Intent(Settings.ACTION_SETTINGS))
    }

  fun getToolsCatalog(enabledInProfile: Set<QuickToolType>, torchOn: Boolean): List<QuickToolItem> =
    QuickToolType.entries
      .filter { isToolSupported(it) }
      .map { type ->
        QuickToolItem(
          type = type,
          isSupported = true,
          isActive = (type == QuickToolType.FLASHLIGHT && torchOn),
          isEnabledInProfile = enabledInProfile.contains(type),
        )
      }

  fun toggleFlashlight(): Boolean {
    val cameraId = findFlashCameraId() ?: return false
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
    val next = !_torchEnabled.value
    return runCatching {
        cm.setTorchMode(cameraId, next)
        _torchEnabled.value = next
        true
      }
      .getOrDefault(false)
  }

  fun launchExternalCalculator(): Boolean {
    val intent =
      Intent(Intent.ACTION_MAIN).apply {
        addCategory(Intent.CATEGORY_APP_CALCULATOR)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return if (canResolve(intent)) {
      runCatching {
          context.startActivity(intent)
          true
        }
        .getOrDefault(false)
    } else {
      false
    }
  }

  fun launchCamera(): Boolean {
    val intent =
      Intent(MediaStore.INTENT_ACTION_STILL_IMAGE_CAMERA).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    val fallback =
      Intent(MediaStore.ACTION_IMAGE_CAPTURE).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    val target = if (canResolve(intent)) intent else fallback
    return runCatching {
        context.startActivity(target)
        true
      }
      .getOrDefault(false)
  }

  fun launchVoiceRecorder(): Boolean {
    val intent =
      Intent(MediaStore.Audio.Media.RECORD_SOUND_ACTION).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun triggerScreenshot() {
    val intent =
      Intent(context, ScreenshotCaptureActivity::class.java).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    context.startActivity(intent)
  }

  fun openVolumePanel() {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      val panelIntent =
        Intent(Settings.Panel.ACTION_VOLUME).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
      if (canResolve(panelIntent)) {
        runCatching {
          context.startActivity(panelIntent)
          return
        }
      }
    }
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    am?.adjustStreamVolume(AudioManager.STREAM_MUSIC, AudioManager.ADJUST_SAME, AudioManager.FLAG_SHOW_UI)
  }

  fun openWifiSettings(): Boolean {
    val intent =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        Intent(Settings.Panel.ACTION_WIFI).takeIf { canResolve(it) }
          ?: Intent(Settings.ACTION_WIFI_SETTINGS)
      } else {
        Intent(Settings.ACTION_WIFI_SETTINGS)
      }
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun openBluetoothSettings(): Boolean {
    val intent =
      Intent(Settings.ACTION_BLUETOOTH_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun openSystemSettings(): Boolean {
    val intent = Intent(Settings.ACTION_SETTINGS).apply { addFlags(Intent.FLAG_ACTIVITY_NEW_TASK) }
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun startTimer(seconds: Int) {
    if (seconds <= 0) return
    timerJob?.cancel()
    _timerRemainingSec.value = seconds
    _timerRunning.value = true
    timerJob =
      scope.launch {
        while (_timerRemainingSec.value > 0 && _timerRunning.value) {
          delay(1000L)
          if (_timerRunning.value) {
            _timerRemainingSec.value = (_timerRemainingSec.value - 1).coerceAtLeast(0)
          }
        }
        _timerRunning.value = false
      }
  }

  fun pauseTimer() {
    _timerRunning.value = false
    timerJob?.cancel()
  }

  fun resetTimer() {
    _timerRunning.value = false
    timerJob?.cancel()
    _timerRemainingSec.value = 0
  }

  suspend fun saveNote(title: String, content: String, id: Long = 0L) {
    if (content.isBlank() && title.isBlank()) return
    quickNoteDao.upsert(
      QuickNoteEntity(
        id = id,
        title = title.trim().ifEmpty { "Note" },
        content = content.trim(),
        updatedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun deleteNote(id: Long) = quickNoteDao.deleteById(id)

  private fun canResolve(intent: Intent): Boolean =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0)) != null
    } else {
      @Suppress("DEPRECATION")
      pm.resolveActivity(intent, 0) != null
    }
}
