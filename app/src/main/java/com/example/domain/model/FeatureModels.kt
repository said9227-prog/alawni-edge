package com.example.domain.model

data class AppEntry(
  val packageName: String,
  val activityName: String,
  val label: String,
  val isFavorite: Boolean = false,
  val isHiddenFromPanel: Boolean = false,
  val folderId: Long? = null,
  val sortOrder: Int = 0,
  val launchCount: Int = 0,
  val lastLaunchedAt: Long = 0L,
)

data class AppFolder(
  val id: Long = 0,
  val name: String,
  val profileId: String,
  val sortOrder: Int = 0,
)

enum class QuickToolType {
  FLASHLIGHT,
  CALCULATOR,
  CAMERA,
  VOICE_RECORDER,
  SCREENSHOT,
  TIMER,
  NOTES,
  VOLUME_SETTINGS,
  WIFI_SETTINGS,
  BLUETOOTH_SETTINGS,
  SYSTEM_SETTINGS,
}

data class QuickToolItem(
  val type: QuickToolType,
  val isSupported: Boolean,
  val isActive: Boolean = false,
  val isEnabledInProfile: Boolean = true,
)

data class ClipboardEntry(
  val id: Long = 0,
  val content: String,
  val createdAt: Long,
  val isPinned: Boolean = false,
)

data class ContactEntry(
  val id: Long = 0,
  val displayName: String,
  val phoneNumber: String,
  val isFavorite: Boolean = false,
  val profileId: String = "personal",
)

enum class ShortcutType {
  APP,
  URL,
  DEEP_LINK,
  SETTINGS,
}

data class SmartShortcut(
  val id: Long = 0,
  val title: String,
  val type: ShortcutType,
  val targetValue: String,
  val profileId: String = "personal",
  val isValid: Boolean = true,
  val sortOrder: Int = 0,
)

data class EdgeProfile(
  val id: String,
  val name: String,
  val nameAr: String,
  val iconKey: String,
  val isDefault: Boolean = true,
  val panelWidthDp: Int = 264,
  val panelColumns: Int = 3,
  val accentColorArgb: Long = 0xFF38BDF8L,
  val enabledSectionsCsv: String =
    "APPS,RECENT,FAVORITES,TOOLS,CONTACTS,CLIPBOARD,SHORTCUTS",
  val enabledToolsCsv: String = QuickToolType.entries.joinToString(",") { it.name },
) {
  fun enabledSections(): List<EdgePanelSection> =
    enabledSectionsCsv
      .split(",")
      .mapNotNull { token -> runCatching { EdgePanelSection.valueOf(token.trim()) }.getOrNull() }
      .ifEmpty { EdgePanelSection.entries }

  fun enabledTools(): Set<QuickToolType> =
    enabledToolsCsv
      .split(",")
      .mapNotNull { token -> runCatching { QuickToolType.valueOf(token.trim()) }.getOrNull() }
      .toSet()
      .ifEmpty { QuickToolType.entries.toSet() }
}

data class QuickNote(
  val id: Long = 0,
  val title: String,
  val content: String,
  val updatedAt: Long,
)
