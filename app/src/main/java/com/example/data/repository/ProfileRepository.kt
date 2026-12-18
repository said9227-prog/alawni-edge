package com.example.data.repository

import com.example.data.local.ProfileDao
import com.example.data.local.ProfileEntity
import com.example.data.local.SettingsDataStore
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.EdgeProfile
import com.example.domain.model.QuickToolType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class ProfileRepository(
  private val profileDao: ProfileDao,
  private val settingsDataStore: SettingsDataStore,
) {

  val profilesFlow: Flow<List<EdgeProfile>> =
    profileDao.observeProfiles().map { list -> list.map { it.toDomain() } }

  suspend fun ensureDefaultProfiles() {
    val allTools = QuickToolType.entries.joinToString(",") { it.name }
    val defaults =
      listOf(
        ProfileEntity(
          id = "personal",
          name = "Personal",
          nameAr = "شخصي",
          iconKey = "person",
          isDefault = true,
          panelWidthDp = 264,
          panelColumns = 3,
          accentColorArgb = 0xFF38BDF8L,
          enabledSectionsCsv = "APPS,RECENT,FAVORITES,TOOLS,CONTACTS,CLIPBOARD,SHORTCUTS",
          enabledToolsCsv = allTools,
        ),
        ProfileEntity(
          id = "work",
          name = "Work",
          nameAr = "العمل",
          iconKey = "work",
          isDefault = true,
          panelWidthDp = 280,
          panelColumns = 3,
          accentColorArgb = 0xFF6366F1L,
          enabledSectionsCsv = "FAVORITES,SHORTCUTS,CLIPBOARD,CONTACTS,TOOLS,APPS,RECENT",
          enabledToolsCsv = "NOTES,TIMER,CALCULATOR,SCREENSHOT,WIFI_SETTINGS,VOLUME_SETTINGS,SYSTEM_SETTINGS",
        ),
        ProfileEntity(
          id = "gaming",
          name = "Gaming",
          nameAr = "الألعاب",
          iconKey = "sports_esports",
          isDefault = true,
          panelWidthDp = 248,
          panelColumns = 3,
          accentColorArgb = 0xFF22D3EEL,
          enabledSectionsCsv = "FAVORITES,TOOLS,RECENT,APPS,SHORTCUTS",
          enabledToolsCsv = "SCREENSHOT,VOLUME_SETTINGS,WIFI_SETTINGS,TIMER,FLASHLIGHT",
        ),
        ProfileEntity(
          id = "social",
          name = "Social",
          nameAr = "التواصل",
          iconKey = "forum",
          isDefault = true,
          panelWidthDp = 264,
          panelColumns = 3,
          accentColorArgb = 0xFFEC4899L,
          enabledSectionsCsv = "CONTACTS,FAVORITES,CLIPBOARD,SHORTCUTS,APPS,TOOLS",
          enabledToolsCsv = "CAMERA,VOICE_RECORDER,SCREENSHOT,NOTES,VOLUME_SETTINGS",
        ),
        ProfileEntity(
          id = "study",
          name = "Study",
          nameAr = "الدراسة",
          iconKey = "school",
          isDefault = true,
          panelWidthDp = 272,
          panelColumns = 3,
          accentColorArgb = 0xFF10B981L,
          enabledSectionsCsv = "TOOLS,NOTES,CLIPBOARD,SHORTCUTS,FAVORITES,APPS".replace("NOTES,", ""),
          enabledToolsCsv = "TIMER,NOTES,CALCULATOR,SCREENSHOT,VOICE_RECORDER,WIFI_SETTINGS",
        ),
      )
    profileDao.insertMissingProfiles(defaults)
  }

  suspend fun activateProfile(profileId: String) {
    val profile = profileDao.getProfileById(profileId) ?: return
    settingsDataStore.update { current ->
      current.copy(
        activeProfileId = profile.id,
        panelWidthDp = profile.panelWidthDp,
        panelColumns = profile.panelColumns,
        accentColorArgb = profile.accentColorArgb,
      )
    }
  }

  suspend fun saveProfile(profile: EdgeProfile) {
    profileDao.upsertProfile(profile.toEntity())
  }

  suspend fun toggleSectionInProfile(profile: EdgeProfile, section: EdgePanelSection) {
    val current = profile.enabledSections().toMutableList()
    if (current.contains(section)) {
      if (current.size > 1) current.remove(section)
    } else {
      current.add(section)
    }
    saveProfile(profile.copy(enabledSectionsCsv = current.joinToString(",") { it.name }))
  }

  suspend fun toggleToolInProfile(profile: EdgeProfile, tool: QuickToolType) {
    val current = profile.enabledTools().toMutableSet()
    if (current.contains(tool)) {
      if (current.size > 1) current.remove(tool)
    } else {
      current.add(tool)
    }
    saveProfile(profile.copy(enabledToolsCsv = current.joinToString(",") { it.name }))
  }

  private fun ProfileEntity.toDomain() =
    EdgeProfile(
      id = id,
      name = name,
      nameAr = nameAr,
      iconKey = iconKey,
      isDefault = isDefault,
      panelWidthDp = panelWidthDp,
      panelColumns = panelColumns,
      accentColorArgb = accentColorArgb,
      enabledSectionsCsv = enabledSectionsCsv,
      enabledToolsCsv = enabledToolsCsv,
    )

  private fun EdgeProfile.toEntity() =
    ProfileEntity(
      id = id,
      name = name,
      nameAr = nameAr,
      iconKey = iconKey,
      isDefault = isDefault,
      panelWidthDp = panelWidthDp,
      panelColumns = panelColumns,
      accentColorArgb = accentColorArgb,
      enabledSectionsCsv = enabledSectionsCsv,
      enabledToolsCsv = enabledToolsCsv,
    )
}
