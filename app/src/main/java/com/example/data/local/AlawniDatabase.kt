package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
  entities = [
    ProfileEntity::class,
    ProfileAppConfigEntity::class,
    AppFolderEntity::class,
    AppUsageEntity::class,
    ClipboardEntity::class,
    ContactShortcutEntity::class,
    SmartShortcutEntity::class,
    QuickNoteEntity::class,
  ],
  version = 1,
  exportSchema = false,
)
abstract class AlawniDatabase : RoomDatabase() {
  abstract fun profileDao(): ProfileDao
  abstract fun appConfigDao(): AppConfigDao
  abstract fun clipboardDao(): ClipboardDao
  abstract fun contactShortcutDao(): ContactShortcutDao
  abstract fun shortcutDao(): ShortcutDao
  abstract fun quickNoteDao(): QuickNoteDao

  companion object {
    fun build(context: Context): AlawniDatabase =
      Room.databaseBuilder(
        context.applicationContext,
        AlawniDatabase::class.java,
        "alawni_edge.db",
      ).build()
  }
}
