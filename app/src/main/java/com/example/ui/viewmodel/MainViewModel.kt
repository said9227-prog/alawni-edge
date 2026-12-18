package com.example.ui.viewmodel

import android.Manifest
import android.app.Application
import android.content.Context
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.core.content.ContextCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.AlawniEdgeApp
import com.example.domain.model.AppEntry
import com.example.domain.model.AppFolder
import com.example.domain.model.ClipboardEntry
import com.example.domain.model.ContactEntry
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.EdgeProfile
import com.example.domain.model.EdgeSettings
import com.example.domain.model.QuickNote
import com.example.domain.model.QuickToolItem
import com.example.domain.model.QuickToolType
import com.example.domain.model.ShortcutType
import com.example.domain.model.SmartShortcut
import com.example.service.EdgeOverlayService
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class PermissionStatus(
  val overlayGranted: Boolean = false,
  val notificationsGranted: Boolean = true,
  val contactsGranted: Boolean = false,
  val batteryOptimizationIgnored: Boolean = false,
)

@OptIn(ExperimentalCoroutinesApi::class)
class MainViewModel(application: Application) : AndroidViewModel(application) {

  val container = (application as AlawniEdgeApp).container

  val settings: StateFlow<EdgeSettings> =
    container.settingsDataStore.settingsFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = EdgeSettings(),
    )

  private val activeProfileIdFlow =
    container.settingsDataStore.settingsFlow.map { it.activeProfileId }.distinctUntilChanged()

  val profiles: StateFlow<List<EdgeProfile>> =
    container.profileRepository.profilesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val apps: StateFlow<List<AppEntry>> =
    container.appDiscoveryRepository
      .observeAppsForProfile(activeProfileIdFlow)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val folders: StateFlow<List<AppFolder>> =
    container.appDiscoveryRepository
      .observeFoldersForProfile(activeProfileIdFlow)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val clipboardEntries: StateFlow<List<ClipboardEntry>> =
    container.clipboardRepository.entriesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val contacts: StateFlow<List<ContactEntry>> =
    container.contactsRepository
      .observeContacts(activeProfileIdFlow)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val shortcuts: StateFlow<List<SmartShortcut>> =
    container.shortcutRepository
      .observeShortcuts(activeProfileIdFlow)
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = emptyList(),
      )

  val notes: StateFlow<List<QuickNote>> =
    container.toolsExecutor.notesFlow.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5000),
      initialValue = emptyList(),
    )

  val torchEnabled: StateFlow<Boolean> = container.toolsExecutor.torchEnabled
  val timerRemainingSec: StateFlow<Int> = container.toolsExecutor.timerRemainingSec
  val timerRunning: StateFlow<Boolean> = container.toolsExecutor.timerRunning

  val toolsCatalog: StateFlow<List<QuickToolItem>> =
    combine(profiles, settings, torchEnabled) { profs, st, torch ->
        val active = profs.find { it.id == st.activeProfileId }
        val enabledSet = active?.enabledTools() ?: QuickToolType.entries.toSet()
        container.toolsExecutor.getToolsCatalog(enabledSet, torch)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = container.toolsExecutor.getToolsCatalog(QuickToolType.entries.toSet(), false),
      )

  private val _permissions = MutableStateFlow(PermissionStatus())
  val permissions: StateFlow<PermissionStatus> = _permissions.asStateFlow()

  private val _serviceRunning = MutableStateFlow(EdgeOverlayService.isRunning)
  val serviceRunning: StateFlow<Boolean> = _serviceRunning.asStateFlow()

  init {
    refreshEnvironmentState()
    viewModelScope.launch { container.appDiscoveryRepository.refreshInstalledApps() }
  }

  fun refreshEnvironmentState() {
    val ctx = getApplication<Application>()
    val overlay = Settings.canDrawOverlays(ctx)
    val notifications =
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
        ContextCompat.checkSelfPermission(ctx, Manifest.permission.POST_NOTIFICATIONS) ==
          PackageManager.PERMISSION_GRANTED
      } else {
        true
      }
    val contactsPerm = container.contactsRepository.hasContactsPermission()
    val pm = ctx.getSystemService(Context.POWER_SERVICE) as? PowerManager
    val batteryIgnored = pm?.isIgnoringBatteryOptimizations(ctx.packageName) ?: false

    _permissions.value =
      PermissionStatus(
        overlayGranted = overlay,
        notificationsGranted = notifications,
        contactsGranted = contactsPerm,
        batteryOptimizationIgnored = batteryIgnored,
      )
    _serviceRunning.value = EdgeOverlayService.isRunning
  }

  fun completeOnboarding() {
    viewModelScope.launch {
      container.settingsDataStore.update { it.copy(onboardingCompleted = true) }
    }
  }

  fun updateSettings(transform: (EdgeSettings) -> EdgeSettings) {
    viewModelScope.launch { container.settingsDataStore.update(transform) }
  }

  fun startEdgeService(): Boolean {
    val ctx = getApplication<Application>()
    if (!Settings.canDrawOverlays(ctx)) return false
    EdgeOverlayService.start(ctx)
    _serviceRunning.value = true
    return true
  }

  fun stopEdgeService() {
    val ctx = getApplication<Application>()
    EdgeOverlayService.stop(ctx)
    _serviceRunning.value = false
  }

  fun restartEdgeServiceSafely() {
    val ctx = getApplication<Application>()
    EdgeOverlayService.stop(ctx)
    if (Settings.canDrawOverlays(ctx)) {
      EdgeOverlayService.start(ctx)
      _serviceRunning.value = true
    } else {
      _serviceRunning.value = false
    }
  }

  fun trimIconCache() {
    container.appDiscoveryRepository.clearIconCache()
  }

  fun refreshApps() {
    viewModelScope.launch { container.appDiscoveryRepository.refreshInstalledApps() }
  }

  fun launchApp(packageName: String, activityName: String? = null) {
    viewModelScope.launch { container.appDiscoveryRepository.launchApp(packageName, activityName) }
  }

  fun toggleFavoriteApp(packageName: String) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch { container.appDiscoveryRepository.toggleFavorite(pid, packageName) }
  }

  fun setAppHidden(packageName: String, hidden: Boolean) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch {
      container.appDiscoveryRepository.setHiddenFromPanel(pid, packageName, hidden)
    }
  }

  fun assignAppFolder(packageName: String, folderId: Long?) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch { container.appDiscoveryRepository.assignFolder(pid, packageName, folderId) }
  }

  fun moveAppOrder(packageName: String, delta: Int) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch { container.appDiscoveryRepository.moveSortOrder(pid, packageName, delta) }
  }

  fun createFolder(name: String) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch { container.appDiscoveryRepository.createFolder(pid, name) }
  }

  fun deleteFolder(folderId: Long) {
    viewModelScope.launch { container.appDiscoveryRepository.deleteFolder(folderId) }
  }

  fun activateProfile(profileId: String) {
    viewModelScope.launch { container.profileRepository.activateProfile(profileId) }
  }

  fun toggleSectionInProfile(profile: EdgeProfile, section: EdgePanelSection) {
    viewModelScope.launch { container.profileRepository.toggleSectionInProfile(profile, section) }
  }

  fun toggleToolInProfile(profile: EdgeProfile, tool: QuickToolType) {
    viewModelScope.launch { container.profileRepository.toggleToolInProfile(profile, tool) }
  }

  fun saveCurrentClipboard(onResult: (Boolean) -> Unit) {
    viewModelScope.launch {
      val ok =
        container.clipboardRepository.saveCurrentClipboardManually(
          settings.value.clipboardMaxItems
        )
      onResult(ok)
    }
  }

  fun copyClip(text: String) {
    container.clipboardRepository.copyToSystemClipboard(text)
  }

  fun togglePinClip(id: Long, pinned: Boolean) {
    viewModelScope.launch { container.clipboardRepository.setPinned(id, pinned) }
  }

  fun deleteClip(id: Long) {
    viewModelScope.launch { container.clipboardRepository.deleteById(id) }
  }

  fun clearUnpinnedClips() {
    viewModelScope.launch { container.clipboardRepository.clearUnpinned() }
  }

  fun clearAllClips() {
    viewModelScope.launch { container.clipboardRepository.clearAll() }
  }

  fun addPickedContactUri(uri: Uri) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch { container.contactsRepository.resolveAndAddPickedPhoneUri(uri, pid) }
  }

  fun addManualContact(name: String, phone: String) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch { container.contactsRepository.addManualContact(name, phone, pid) }
  }

  fun toggleFavoriteContact(id: Long, favorite: Boolean) {
    viewModelScope.launch { container.contactsRepository.toggleFavorite(id, favorite) }
  }

  fun deleteContact(id: Long) {
    viewModelScope.launch { container.contactsRepository.deleteContact(id) }
  }

  fun dialContact(phone: String) = container.contactsRepository.dialContact(phone)

  fun messageContact(phone: String) = container.contactsRepository.messageContact(phone)

  fun createShortcut(
    title: String,
    type: ShortcutType,
    targetValue: String,
    onResult: (Boolean) -> Unit,
  ) {
    val pid = settings.value.activeProfileId
    viewModelScope.launch {
      val ok = container.shortcutRepository.addShortcut(title, type, targetValue, pid)
      onResult(ok)
    }
  }

  fun deleteShortcut(id: Long) {
    viewModelScope.launch { container.shortcutRepository.deleteShortcut(id) }
  }

  fun executeShortcut(shortcut: SmartShortcut) =
    container.shortcutRepository.executeShortcut(shortcut)

  fun saveNote(title: String, content: String) {
    viewModelScope.launch { container.toolsExecutor.saveNote(title, content) }
  }

  fun deleteNote(id: Long) {
    viewModelScope.launch { container.toolsExecutor.deleteNote(id) }
  }

  fun appHeapMb(): Double {
    val runtime = Runtime.getRuntime()
    val usedBytes = runtime.totalMemory() - runtime.freeMemory()
    return usedBytes / (1024.0 * 1024.0)
  }

  fun cachedIconCount(): Int = container.appDiscoveryRepository.cachedIconCount()
}
