package com.example.data.local

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "profiles")
data class ProfileEntity(
  @PrimaryKey val id: String,
  val name: String,
  val nameAr: String,
  val iconKey: String,
  val isDefault: Boolean,
  val panelWidthDp: Int,
  val panelColumns: Int,
  val accentColorArgb: Long,
  val enabledSectionsCsv: String,
  val enabledToolsCsv: String,
)

@Entity(
  tableName = "profile_app_configs",
  primaryKeys = ["profileId", "packageName"],
)
data class ProfileAppConfigEntity(
  val profileId: String,
  val packageName: String,
  val isFavorite: Boolean = false,
  val isHiddenFromPanel: Boolean = false,
  val folderId: Long? = null,
  val sortOrder: Int = 0,
)

@Entity(tableName = "app_folders")
data class AppFolderEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val name: String,
  val profileId: String,
  val sortOrder: Int = 0,
)

@Entity(tableName = "app_usage")
data class AppUsageEntity(
  @PrimaryKey val packageName: String,
  val launchCount: Int = 0,
  val lastLaunchedAt: Long = 0L,
)

@Entity(
  tableName = "clipboard_entries",
  indices = [Index(value = ["content"], unique = true)],
)
data class ClipboardEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val content: String,
  val createdAt: Long,
  val isPinned: Boolean = false,
)

@Entity(tableName = "contact_shortcuts")
data class ContactShortcutEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val displayName: String,
  val phoneNumber: String,
  val isFavorite: Boolean = false,
  val profileId: String = "personal",
)

@Entity(tableName = "smart_shortcuts")
data class SmartShortcutEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val type: String,
  val targetValue: String,
  val profileId: String = "personal",
  val sortOrder: Int = 0,
)

@Entity(tableName = "quick_notes")
data class QuickNoteEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val title: String,
  val content: String,
  val updatedAt: Long,
)
