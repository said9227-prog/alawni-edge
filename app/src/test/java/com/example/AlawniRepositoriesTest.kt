package com.example

import android.content.Context
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import com.example.data.local.AlawniDatabase
import com.example.data.local.SettingsDataStore
import com.example.data.repository.AppDiscoveryRepository
import com.example.data.repository.ClipboardRepository
import com.example.data.repository.ContactsRepository
import com.example.data.repository.ProfileRepository
import com.example.data.repository.ShortcutRepository
import com.example.data.local.IconMemoryCache
import com.example.domain.model.HandleSide
import com.example.domain.model.ShortcutType
import com.example.domain.model.ThemeMode
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class AlawniRepositoriesTest {

  private lateinit var context: Context
  private lateinit var db: AlawniDatabase

  @Before
  fun setUp() {
    context = ApplicationProvider.getApplicationContext()
    db = Room.inMemoryDatabaseBuilder(context, AlawniDatabase::class.java)
      .allowMainThreadQueries()
      .build()
  }

  @After
  fun tearDown() {
    db.close()
  }

  @Test
  fun `default profiles seed and activate cleanly`() = runTest {
    val store = SettingsDataStore(context)
    val repo = ProfileRepository(db.profileDao(), store)

    repo.ensureDefaultProfiles()
    val profiles = repo.profilesFlow.first()
    assertEquals(5, profiles.size)

    repo.activateProfile("gaming")
    val updatedSettings = store.settingsFlow.first()
    assertEquals("gaming", updatedSettings.activeProfileId)
    assertEquals(248, updatedSettings.panelWidthDp)
  }

  @Test
  fun `clipboard repository adds pins searches and clears unpinned`() = runTest {
    val repo = ClipboardRepository(context, db.clipboardDao())
    assertTrue(repo.addClipDirect("First clip", 10))
    assertTrue(repo.addClipDirect("Second clip", 10))

    val initial = repo.entriesFlow.first()
    assertEquals(2, initial.size)

    val firstId = initial.first { it.content == "First clip" }.id
    repo.setPinned(firstId, true)
    repo.clearUnpinned()

    val remaining = repo.entriesFlow.first()
    assertEquals(1, remaining.size)
    assertEquals("First clip", remaining.first().content)
  }

  @Test
  fun `contacts repository adds toggles favorite and deletes`() = runTest {
    val repo = ContactsRepository(context, db.contactShortcutDao())
    assertTrue(repo.addManualContact("Ali", "+967770000000", "personal"))
    val list = repo.observeContacts(flowOf("personal")).first()
    assertEquals(1, list.size)

    repo.toggleFavorite(list.first().id, true)
    assertTrue(repo.observeContacts(flowOf("personal")).first().first().isFavorite)

    repo.deleteContact(list.first().id)
    assertTrue(repo.observeContacts(flowOf("personal")).first().isEmpty())
  }

  @Test
  fun `shortcut repository rejects blank targets and validates settings shortcuts`() = runTest {
    val repo = ShortcutRepository(context, db.shortcutDao())
    assertFalse(repo.addShortcut("Bad", ShortcutType.URL, "   ", "personal"))
    assertFalse(repo.isShortcutValid(ShortcutType.APP, "com.nonexistent.fake.pkg"))
  }

  @Test
  fun `app discovery repository manages folders favorites and hiding`() = runTest {
    val repo = AppDiscoveryRepository(context, db.appConfigDao(), IconMemoryCache())
    val folderId = repo.createFolder("personal", "Utilities")
    assertTrue(folderId > 0)

    repo.toggleFavorite("personal", "com.test.app")
    repo.setHiddenFromPanel("personal", "com.test.app", true)
    repo.assignFolder("personal", "com.test.app", folderId)

    val cfg = db.appConfigDao().getConfig("personal", "com.test.app")
    assertEquals(true, cfg?.isFavorite)
    assertEquals(true, cfg?.isHiddenFromPanel)
    assertEquals(folderId, cfg?.folderId)
  }

  @Test
  fun `settings datastore persists theme and handle side changes`() = runTest {
    val store = SettingsDataStore(context)
    store.update { it.copy(handleSide = HandleSide.LEFT, themeMode = ThemeMode.LIGHT, panelColumns = 4) }
    val loaded = store.settingsFlow.first()
    assertEquals(HandleSide.LEFT, loaded.handleSide)
    assertEquals(ThemeMode.LIGHT, loaded.themeMode)
    assertEquals(4, loaded.panelColumns)
  }
}
