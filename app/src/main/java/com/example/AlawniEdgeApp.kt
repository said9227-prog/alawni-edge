package com.example

import android.app.Application
import com.example.data.local.AlawniDatabase
import com.example.data.local.IconMemoryCache
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AppDiscoveryRepository
import com.example.data.repository.ClipboardRepository
import com.example.data.repository.ContactsRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.ShortcutRepository
import com.example.data.repository.ToolsExecutor
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
  private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

  val database: AlawniDatabase by lazy { AlawniDatabase.build(application) }
  val settingsDataStore: SettingsDataStore by lazy { SettingsDataStore(application) }
  val iconMemoryCache: IconMemoryCache by lazy { IconMemoryCache() }

  val profileRepository: ProfileRepository by lazy {
    ProfileRepository(database.profileDao(), settingsDataStore)
  }

  val appDiscoveryRepository: AppDiscoveryRepository by lazy {
    AppDiscoveryRepository(application, database.appConfigDao(), iconMemoryCache)
  }

  val clipboardRepository: ClipboardRepository by lazy {
    ClipboardRepository(application, database.clipboardDao())
  }

  val contactsRepository: ContactsRepository by lazy {
    ContactsRepository(application, database.contactShortcutDao())
  }

  val shortcutRepository: ShortcutRepository by lazy {
    ShortcutRepository(application, database.shortcutDao())
  }

  val toolsExecutor: ToolsExecutor by lazy {
    ToolsExecutor(application, database.quickNoteDao())
  }

  init {
    appScope.launch {
      profileRepository.ensureDefaultProfiles()
    }
  }
}

class AlawniEdgeApp : Application() {
  lateinit var container: AppContainer
    private set

  override fun onCreate() {
    super.onCreate()
    container = AppContainer(this)
  }

  override fun onTrimMemory(level: Int) {
    super.onTrimMemory(level)
    if (::container.isInitialized && level >= TRIM_MEMORY_MODERATE) {
      container.iconMemoryCache.evictAll()
    }
  }
}
