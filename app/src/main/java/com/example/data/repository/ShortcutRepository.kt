package com.example.data.repository

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import com.example.data.local.ShortcutDao
import com.example.data.local.SmartShortcutEntity
import com.example.domain.model.ShortcutType
import com.example.domain.model.SmartShortcut
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map

@OptIn(ExperimentalCoroutinesApi::class)
class ShortcutRepository(
  private val context: Context,
  private val shortcutDao: ShortcutDao,
) {
  private val pm: PackageManager = context.packageManager

  fun observeShortcuts(profileIdFlow: Flow<String>): Flow<List<SmartShortcut>> =
    profileIdFlow.flatMapLatest { profileId ->
      shortcutDao.observeShortcuts(profileId).map { list ->
        list.map { entity ->
          val type = runCatching { ShortcutType.valueOf(entity.type) }.getOrDefault(ShortcutType.URL)
          SmartShortcut(
            id = entity.id,
            title = entity.title,
            type = type,
            targetValue = entity.targetValue,
            profileId = entity.profileId,
            isValid = isShortcutValid(type, entity.targetValue),
            sortOrder = entity.sortOrder,
          )
        }
      }
    }

  fun isShortcutValid(type: ShortcutType, targetValue: String): Boolean {
    val intent = buildIntent(type, targetValue) ?: return false
    return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      pm.resolveActivity(intent, PackageManager.ResolveInfoFlags.of(0)) != null
    } else {
      @Suppress("DEPRECATION")
      pm.resolveActivity(intent, 0) != null
    }
  }

  suspend fun addShortcut(
    title: String,
    type: ShortcutType,
    targetValue: String,
    profileId: String,
  ): Boolean {
    val cleanTitle = title.trim()
    val cleanTarget = targetValue.trim()
    if (cleanTitle.isEmpty() || cleanTarget.isEmpty()) return false
    if (!isShortcutValid(type, cleanTarget)) return false
    shortcutDao.upsert(
      SmartShortcutEntity(
        title = cleanTitle,
        type = type.name,
        targetValue = cleanTarget,
        profileId = profileId,
      )
    )
    return true
  }

  suspend fun deleteShortcut(id: Long) = shortcutDao.deleteById(id)

  fun executeShortcut(shortcut: SmartShortcut): Boolean {
    val intent = buildIntent(shortcut.type, shortcut.targetValue) ?: return false
    intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun buildIntent(type: ShortcutType, targetValue: String): Intent? {
    val target = targetValue.trim()
    if (target.isEmpty()) return null
    return when (type) {
      ShortcutType.APP -> pm.getLaunchIntentForPackage(target)
      ShortcutType.URL -> {
        val normalized =
          if (target.startsWith("http://") || target.startsWith("https://")) target
          else "https://$target"
        Intent(Intent.ACTION_VIEW, Uri.parse(normalized))
      }
      ShortcutType.DEEP_LINK -> {
        val uri = Uri.parse(target)
        if (uri.scheme.isNullOrBlank()) null else Intent(Intent.ACTION_VIEW, uri)
      }
      ShortcutType.SETTINGS -> {
        val action =
          when (target.lowercase()) {
            "wifi" -> Settings.ACTION_WIFI_SETTINGS
            "bluetooth" -> Settings.ACTION_BLUETOOTH_SETTINGS
            "display" -> Settings.ACTION_DISPLAY_SETTINGS
            "sound" -> Settings.ACTION_SOUND_SETTINGS
            "battery" -> Settings.ACTION_BATTERY_SAVER_SETTINGS
            "apps" -> Settings.ACTION_APPLICATION_SETTINGS
            else -> target
          }
        Intent(action)
      }
    }
  }
}
