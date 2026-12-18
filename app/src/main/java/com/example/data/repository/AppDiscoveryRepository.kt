package com.example.data.repository

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ResolveInfo
import android.graphics.Bitmap
import android.os.Build
import com.example.data.local.AppConfigDao
import com.example.data.local.AppFolderEntity
import com.example.data.local.AppUsageEntity
import com.example.data.local.IconMemoryCache
import com.example.data.local.ProfileAppConfigEntity
import com.example.domain.model.AppEntry
import com.example.domain.model.AppFolder
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.withContext

@OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
class AppDiscoveryRepository(
  private val context: Context,
  private val appConfigDao: AppConfigDao,
  private val iconCache: IconMemoryCache,
) {
  private val packageManager: PackageManager = context.packageManager
  private val rawInstalledApps = MutableStateFlow<List<InstalledAppInfo>>(emptyList())

  data class InstalledAppInfo(
    val packageName: String,
    val activityName: String,
    val label: String,
  )

  suspend fun refreshInstalledApps() {
    val list =
      withContext(Dispatchers.IO) {
        val intent =
          Intent(Intent.ACTION_MAIN).apply { addCategory(Intent.CATEGORY_LAUNCHER) }
        val resolved: List<ResolveInfo> =
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            packageManager.queryIntentActivities(
              intent,
              PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong()),
            )
          } else {
            @Suppress("DEPRECATION")
            packageManager.queryIntentActivities(intent, 0)
          }
        resolved
          .asSequence()
          .filter { it.activityInfo != null && it.activityInfo.packageName != context.packageName }
          .distinctBy { it.activityInfo.packageName }
          .map { info ->
            InstalledAppInfo(
              packageName = info.activityInfo.packageName,
              activityName = info.activityInfo.name,
              label = info.loadLabel(packageManager)?.toString()?.trim().orEmpty()
                .ifEmpty { info.activityInfo.packageName },
            )
          }
          .sortedBy { it.label.lowercase() }
          .toList()
      }
    rawInstalledApps.value = list
  }

  fun observeAppsForProfile(profileIdFlow: Flow<String>): Flow<List<AppEntry>> =
    profileIdFlow.flatMapLatest { profileId ->
      combine(
        rawInstalledApps,
        appConfigDao.observeConfigsForProfile(profileId),
        appConfigDao.observeAppUsage(),
      ) { installed, configs, usages ->
        val configMap = configs.associateBy { it.packageName }
        val usageMap = usages.associateBy { it.packageName }
        installed
          .map { app ->
            val cfg = configMap[app.packageName]
            val usage = usageMap[app.packageName]
            AppEntry(
              packageName = app.packageName,
              activityName = app.activityName,
              label = app.label,
              isFavorite = cfg?.isFavorite ?: false,
              isHiddenFromPanel = cfg?.isHiddenFromPanel ?: false,
              folderId = cfg?.folderId,
              sortOrder = cfg?.sortOrder ?: 0,
              launchCount = usage?.launchCount ?: 0,
              lastLaunchedAt = usage?.lastLaunchedAt ?: 0L,
            )
          }
          .sortedWith(
            compareBy<AppEntry> { it.sortOrder }
              .thenByDescending { it.isFavorite }
              .thenBy { it.label.lowercase() }
          )
      }
    }.flowOn(Dispatchers.Default)

  fun observeFoldersForProfile(profileIdFlow: Flow<String>): Flow<List<AppFolder>> =
    profileIdFlow.flatMapLatest { profileId ->
      appConfigDao.observeFolders(profileId).combine(MutableStateFlow(Unit)) { folders, _ ->
        folders.map {
          AppFolder(id = it.id, name = it.name, profileId = it.profileId, sortOrder = it.sortOrder)
        }
      }
    }

  suspend fun loadIconLazy(packageName: String, targetPx: Int = 96): Bitmap? =
    iconCache.loadIcon(packageName, packageManager, targetPx)

  fun getCachedIconImmediate(packageName: String): Bitmap? = iconCache.getIfCached(packageName)

  fun cachedIconCount(): Int = iconCache.snapshotEntriesCount()

  fun trimIconCache() = iconCache.trimToHalf()

  fun clearIconCache() = iconCache.evictAll()

  suspend fun launchApp(packageName: String, activityName: String? = null): Boolean {
    val launchIntent =
      packageManager.getLaunchIntentForPackage(packageName)
        ?: activityName?.let { act ->
          Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            component = ComponentName(packageName, act)
          }
        }
        ?: return false

    launchIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    return runCatching {
        context.startActivity(launchIntent)
        recordLaunch(packageName)
        true
      }
      .getOrDefault(false)
  }

  suspend fun launchLastUsedApp(): Boolean {
    val recent = appConfigDao.getMostRecentUsage() ?: return false
    return launchApp(recent.packageName)
  }

  private suspend fun recordLaunch(packageName: String) {
    val existing = appConfigDao.getUsage(packageName)
    appConfigDao.upsertUsage(
      AppUsageEntity(
        packageName = packageName,
        launchCount = (existing?.launchCount ?: 0) + 1,
        lastLaunchedAt = System.currentTimeMillis(),
      )
    )
  }

  suspend fun toggleFavorite(profileId: String, packageName: String) {
    val existing =
      appConfigDao.getConfig(profileId, packageName)
        ?: ProfileAppConfigEntity(profileId = profileId, packageName = packageName)
    appConfigDao.upsertConfig(existing.copy(isFavorite = !existing.isFavorite))
  }

  suspend fun setHiddenFromPanel(profileId: String, packageName: String, hidden: Boolean) {
    val existing =
      appConfigDao.getConfig(profileId, packageName)
        ?: ProfileAppConfigEntity(profileId = profileId, packageName = packageName)
    appConfigDao.upsertConfig(existing.copy(isHiddenFromPanel = hidden))
  }

  suspend fun assignFolder(profileId: String, packageName: String, folderId: Long?) {
    val existing =
      appConfigDao.getConfig(profileId, packageName)
        ?: ProfileAppConfigEntity(profileId = profileId, packageName = packageName)
    appConfigDao.upsertConfig(existing.copy(folderId = folderId))
  }

  suspend fun moveSortOrder(profileId: String, packageName: String, delta: Int) {
    val existing =
      appConfigDao.getConfig(profileId, packageName)
        ?: ProfileAppConfigEntity(profileId = profileId, packageName = packageName)
    appConfigDao.upsertConfig(existing.copy(sortOrder = (existing.sortOrder + delta).coerceAtLeast(0)))
  }

  suspend fun createFolder(profileId: String, name: String): Long {
    val trimmed = name.trim()
    if (trimmed.isEmpty()) return -1L
    return appConfigDao.insertFolder(AppFolderEntity(name = trimmed, profileId = profileId))
  }

  suspend fun deleteFolder(folderId: Long) {
    appConfigDao.clearFolderAssignments(folderId)
    appConfigDao.deleteFolder(folderId)
  }
}
