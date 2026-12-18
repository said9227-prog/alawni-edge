package com.example.data.repository

import android.content.ClipData
import android.content.ClipDescription
import android.content.ClipboardManager
import android.content.Context
import android.os.Build
import com.example.data.local.ClipboardDao
import com.example.data.local.ClipboardEntity
import com.example.domain.model.ClipboardEntry
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

/**
 * Privacy-first Smart Clipboard:
 * - Never polls clipboard in background.
 * - Captures text only on explicit user action.
 * - Respects ClipDescription.EXTRA_IS_SENSITIVE (API 33+) to skip passwords/OTPs.
 */
class ClipboardRepository(
  private val context: Context,
  private val clipboardDao: ClipboardDao,
) {
  private val clipboardManager: ClipboardManager?
    get() = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager

  val entriesFlow: Flow<List<ClipboardEntry>> =
    clipboardDao.observeAll().map { list ->
      list.map {
        ClipboardEntry(
          id = it.id,
          content = it.content,
          createdAt = it.createdAt,
          isPinned = it.isPinned,
        )
      }
    }

  suspend fun saveCurrentClipboardManually(maxUnpinnedItems: Int): Boolean {
    val cm = clipboardManager ?: return false
    val clip = cm.primaryClip ?: return false
    if (clip.itemCount == 0) return false

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      val isSensitive =
        clip.description.extras?.getBoolean(ClipDescription.EXTRA_IS_SENSITIVE, false) == true
      if (isSensitive) return false
    }

    val text = clip.getItemAt(0).coerceToText(context)?.toString()?.trim().orEmpty()
    if (text.isEmpty()) return false

    clipboardDao.insertOrReplace(
      ClipboardEntity(
        content = text,
        createdAt = System.currentTimeMillis(),
        isPinned = false,
      )
    )
    clipboardDao.trimUnpinnedToLimit(maxUnpinnedItems.coerceAtLeast(5))
    return true
  }

  suspend fun addClipDirect(text: String, maxUnpinnedItems: Int): Boolean {
    val trimmed = text.trim()
    if (trimmed.isEmpty()) return false
    clipboardDao.insertOrReplace(
      ClipboardEntity(
        content = trimmed,
        createdAt = System.currentTimeMillis(),
        isPinned = false,
      )
    )
    clipboardDao.trimUnpinnedToLimit(maxUnpinnedItems.coerceAtLeast(5))
    return true
  }

  fun copyToSystemClipboard(text: String): Boolean {
    val cm = clipboardManager ?: return false
    cm.setPrimaryClip(ClipData.newPlainText("alawni_clip", text))
    return true
  }

  suspend fun setPinned(id: Long, pinned: Boolean) = clipboardDao.setPinned(id, pinned)

  suspend fun deleteById(id: Long) = clipboardDao.deleteById(id)

  suspend fun clearUnpinned() = clipboardDao.deleteUnpinned()

  suspend fun clearAll() = clipboardDao.clearAll()
}
