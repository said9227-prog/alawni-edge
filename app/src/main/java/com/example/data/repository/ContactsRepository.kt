package com.example.data.repository

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.provider.ContactsContract
import androidx.core.content.ContextCompat
import com.example.data.local.ContactShortcutDao
import com.example.data.local.ContactShortcutEntity
import com.example.domain.model.ContactEntry
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class ContactsRepository(
  private val context: Context,
  private val contactDao: ContactShortcutDao,
) {
  fun hasContactsPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CONTACTS) ==
      PackageManager.PERMISSION_GRANTED

  fun observeContacts(profileIdFlow: Flow<String>): Flow<List<ContactEntry>> =
    profileIdFlow.flatMapLatest { profileId ->
      contactDao.observeContacts(profileId).map { list ->
        list.map {
          ContactEntry(
            id = it.id,
            displayName = it.displayName,
            phoneNumber = it.phoneNumber,
            isFavorite = it.isFavorite,
            profileId = it.profileId,
          )
        }
      }
    }

  suspend fun resolveAndAddPickedPhoneUri(uri: Uri, profileId: String): Boolean {
    val resolved =
      withContext(Dispatchers.IO) {
        val projection =
          arrayOf(
            ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME,
            ContactsContract.CommonDataKinds.Phone.NUMBER,
          )
        context.contentResolver.query(uri, projection, null, null, null)?.use { cursor ->
          if (cursor.moveToFirst()) {
            val nameIdx =
              cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.DISPLAY_NAME)
            val numIdx = cursor.getColumnIndex(ContactsContract.CommonDataKinds.Phone.NUMBER)
            val name = if (nameIdx >= 0) cursor.getString(nameIdx) else ""
            val number = if (numIdx >= 0) cursor.getString(numIdx) else ""
            if (!number.isNullOrBlank()) {
              Pair(name.orEmpty().ifBlank { number }, number.trim())
            } else {
              null
            }
          } else {
            null
          }
        }
      } ?: return false

    contactDao.upsert(
      ContactShortcutEntity(
        displayName = resolved.first,
        phoneNumber = resolved.second,
        isFavorite = false,
        profileId = profileId,
      )
    )
    return true
  }

  suspend fun addManualContact(name: String, phone: String, profileId: String): Boolean {
    if (name.isBlank() || phone.isBlank()) return false
    contactDao.upsert(
      ContactShortcutEntity(
        displayName = name.trim(),
        phoneNumber = phone.trim(),
        isFavorite = false,
        profileId = profileId,
      )
    )
    return true
  }

  suspend fun toggleFavorite(id: Long, favorite: Boolean) = contactDao.setFavorite(id, favorite)

  suspend fun deleteContact(id: Long) = contactDao.deleteById(id)

  fun dialContact(phoneNumber: String): Boolean {
    val intent =
      Intent(Intent.ACTION_DIAL, Uri.parse("tel:${Uri.encode(phoneNumber)}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }

  fun messageContact(phoneNumber: String): Boolean {
    val intent =
      Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${Uri.encode(phoneNumber)}")).apply {
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      }
    return runCatching {
        context.startActivity(intent)
        true
      }
      .getOrDefault(false)
  }
}
