package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface ProfileDao {
  @Query("SELECT * FROM profiles")
  fun observeProfiles(): Flow<List<ProfileEntity>>

  @Query("SELECT * FROM profiles WHERE id = :id LIMIT 1")
  suspend fun getProfileById(id: String): ProfileEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertProfile(profile: ProfileEntity)

  @Insert(onConflict = OnConflictStrategy.IGNORE)
  suspend fun insertMissingProfiles(profiles: List<ProfileEntity>)

  @Query("DELETE FROM profiles WHERE id = :id AND isDefault = 0")
  suspend fun deleteCustomProfile(id: String)
}

@Dao
interface AppConfigDao {
  @Query("SELECT * FROM profile_app_configs WHERE profileId = :profileId")
  fun observeConfigsForProfile(profileId: String): Flow<List<ProfileAppConfigEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertConfig(config: ProfileAppConfigEntity)

  @Query("SELECT * FROM profile_app_configs WHERE profileId = :profileId AND packageName = :packageName LIMIT 1")
  suspend fun getConfig(profileId: String, packageName: String): ProfileAppConfigEntity?

  @Query("SELECT * FROM app_folders WHERE profileId = :profileId ORDER BY sortOrder ASC, id ASC")
  fun observeFolders(profileId: String): Flow<List<AppFolderEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertFolder(folder: AppFolderEntity): Long

  @Query("DELETE FROM app_folders WHERE id = :folderId")
  suspend fun deleteFolder(folderId: Long)

  @Query("UPDATE profile_app_configs SET folderId = NULL WHERE folderId = :folderId")
  suspend fun clearFolderAssignments(folderId: Long)

  @Query("SELECT * FROM app_usage")
  fun observeAppUsage(): Flow<List<AppUsageEntity>>

  @Query("SELECT * FROM app_usage WHERE packageName = :packageName LIMIT 1")
  suspend fun getUsage(packageName: String): AppUsageEntity?

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsertUsage(usage: AppUsageEntity)

  @Query("SELECT * FROM app_usage ORDER BY lastLaunchedAt DESC LIMIT 1")
  suspend fun getMostRecentUsage(): AppUsageEntity?
}

@Dao
interface ClipboardDao {
  @Query("SELECT * FROM clipboard_entries ORDER BY isPinned DESC, createdAt DESC")
  fun observeAll(): Flow<List<ClipboardEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun insertOrReplace(entry: ClipboardEntity)

  @Query("UPDATE clipboard_entries SET isPinned = :pinned WHERE id = :id")
  suspend fun setPinned(id: Long, pinned: Boolean)

  @Query("DELETE FROM clipboard_entries WHERE id = :id")
  suspend fun deleteById(id: Long)

  @Query("DELETE FROM clipboard_entries WHERE isPinned = 0")
  suspend fun deleteUnpinned()

  @Query("DELETE FROM clipboard_entries")
  suspend fun clearAll()

  @Query(
    "DELETE FROM clipboard_entries WHERE isPinned = 0 AND id NOT IN " +
      "(SELECT id FROM clipboard_entries WHERE isPinned = 0 ORDER BY createdAt DESC LIMIT :limit)"
  )
  suspend fun trimUnpinnedToLimit(limit: Int)
}

@Dao
interface ContactShortcutDao {
  @Query("SELECT * FROM contact_shortcuts WHERE profileId = :profileId ORDER BY isFavorite DESC, displayName ASC")
  fun observeContacts(profileId: String): Flow<List<ContactShortcutEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(contact: ContactShortcutEntity)

  @Query("UPDATE contact_shortcuts SET isFavorite = :favorite WHERE id = :id")
  suspend fun setFavorite(id: Long, favorite: Boolean)

  @Query("DELETE FROM contact_shortcuts WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface ShortcutDao {
  @Query("SELECT * FROM smart_shortcuts WHERE profileId = :profileId ORDER BY sortOrder ASC, id ASC")
  fun observeShortcuts(profileId: String): Flow<List<SmartShortcutEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(shortcut: SmartShortcutEntity)

  @Query("DELETE FROM smart_shortcuts WHERE id = :id")
  suspend fun deleteById(id: Long)
}

@Dao
interface QuickNoteDao {
  @Query("SELECT * FROM quick_notes ORDER BY updatedAt DESC")
  fun observeNotes(): Flow<List<QuickNoteEntity>>

  @Insert(onConflict = OnConflictStrategy.REPLACE)
  suspend fun upsert(note: QuickNoteEntity)

  @Query("DELETE FROM quick_notes WHERE id = :id")
  suspend fun deleteById(id: Long)
}
