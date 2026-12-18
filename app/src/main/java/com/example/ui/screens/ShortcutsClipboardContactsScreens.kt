package com.example.ui.screens

import android.Manifest
import android.provider.ContactsContract
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DeleteSweep
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.domain.model.AppEntry
import com.example.domain.model.ClipboardEntry
import com.example.domain.model.ContactEntry
import com.example.domain.model.ShortcutType
import com.example.domain.model.SmartShortcut

@Composable
fun ShortcutsScreen(
  shortcuts: List<SmartShortcut>,
  apps: List<AppEntry>,
  isArabic: Boolean,
  onCreateShortcut: (String, ShortcutType, String, (Boolean) -> Unit) -> Unit,
  onExecuteShortcut: (SmartShortcut) -> Unit,
  onDeleteShortcut: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val shortcutInvalidText = stringResource(R.string.shortcut_invalid)
  var showDialog by remember { mutableStateOf(false) }
  var title by remember { mutableStateOf("") }
  var target by remember { mutableStateOf("") }
  var type by remember { mutableStateOf(ShortcutType.URL) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = stringResource(R.string.shortcuts_title),
          style = MaterialTheme.typography.headlineMedium,
        )
        Button(
          onClick = { showDialog = true },
          modifier = Modifier.testTag("shortcuts_add_btn"),
        ) {
          Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(4.dp))
          Text(stringResource(R.string.btn_add))
        }
      }
    }

    if (shortcuts.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.shortcuts_empty),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(shortcuts, key = { it.id }) { sc ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable(enabled = sc.isValid) { onExecuteShortcut(sc) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Icon(Icons.Default.Link, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            Column(modifier = Modifier.weight(1f)) {
              Text(sc.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(
                text = "${sc.type.name} • ${sc.targetValue}",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
            IconButton(onClick = { onDeleteShortcut(sc.id) }) {
              Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.btn_delete))
            }
          }
        }
      }
    }
  }

  if (showDialog) {
    AlertDialog(
      onDismissRequest = { showDialog = false },
      title = { Text(stringResource(R.string.btn_add_shortcut)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
          LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            items(ShortcutType.entries) { itemType ->
              FilterChip(
                selected = type == itemType,
                onClick = {
                  type = itemType
                  if (itemType == ShortcutType.SETTINGS && target.isBlank()) {
                    target = "wifi"
                  }
                },
                label = { Text(itemType.name) },
              )
            }
          }
          OutlinedTextField(
            value = title,
            onValueChange = { title = it },
            placeholder = { Text(stringResource(R.string.shortcut_title_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("shortcut_title_input"),
          )
          OutlinedTextField(
            value = target,
            onValueChange = { target = it },
            placeholder = { Text(stringResource(R.string.shortcut_target_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("shortcut_target_input"),
          )
          if (type == ShortcutType.APP && apps.isNotEmpty()) {
            LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
              items(apps.take(8), key = { it.packageName }) { app ->
                FilterChip(
                  selected = target == app.packageName,
                  onClick = {
                    if (title.isBlank()) title = app.label
                    target = app.packageName
                  },
                  label = { Text(app.label) },
                )
              }
            }
          }
        }
      },
      confirmButton = {
        Button(
          onClick = {
            onCreateShortcut(title, type, target) { ok ->
              if (ok) {
                title = ""
                target = ""
                showDialog = false
              } else {
                Toast.makeText(
                    context,
                    shortcutInvalidText,
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            }
          },
          modifier = Modifier.testTag("shortcut_save_btn"),
        ) {
          Text(stringResource(R.string.btn_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showDialog = false }) { Text(stringResource(R.string.btn_cancel)) }
      },
    )
  }
}

@Composable
fun ClipboardScreen(
  entries: List<ClipboardEntry>,
  onSaveCurrent: ((Boolean) -> Unit) -> Unit,
  onCopy: (String) -> Unit,
  onTogglePin: (Long, Boolean) -> Unit,
  onDelete: (Long) -> Unit,
  onClearUnpinned: () -> Unit,
  onClearAll: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val copiedText = stringResource(R.string.clipboard_copied)
  val nothingToSaveText = stringResource(R.string.clipboard_nothing_to_save)
  var query by remember { mutableStateOf("") }

  val filtered =
    entries.filter { query.isBlank() || it.content.contains(query, ignoreCase = true) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.clipboard_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    }
    item {
      Text(
        text = stringResource(R.string.clipboard_privacy_note),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            onSaveCurrent { ok ->
              val msg = if (ok) copiedText else nothingToSaveText
              Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
            }
          },
          modifier = Modifier.weight(1f).testTag("clipboard_save_current_btn"),
        ) {
          Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text(stringResource(R.string.btn_save_current_clip), maxLines = 1, overflow = TextOverflow.Ellipsis)
        }
        OutlinedButton(
          onClick = onClearUnpinned,
          modifier = Modifier.testTag("clipboard_clear_unpinned_btn"),
        ) {
          Icon(Icons.Default.DeleteSweep, contentDescription = null, modifier = Modifier.size(18.dp))
        }
      }
    }
    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        OutlinedTextField(
          value = query,
          onValueChange = { query = it },
          placeholder = { Text(stringResource(R.string.search_clipboard_hint)) },
          leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
          singleLine = true,
          modifier = Modifier.weight(1f).testTag("clipboard_search_input"),
        )
        TextButton(onClick = onClearAll) { Text(stringResource(R.string.btn_clear_all)) }
      }
    }

    if (filtered.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.clipboard_empty),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(filtered, key = { it.id }) { item ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable {
                onCopy(item.content)
                Toast.makeText(
                    context,
                    copiedText,
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = item.content,
              style = MaterialTheme.typography.bodyLarge,
              maxLines = 3,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f),
            )
            IconButton(onClick = { onTogglePin(item.id, !item.isPinned) }) {
              Icon(
                imageVector = Icons.Default.PushPin,
                contentDescription = null,
                tint =
                  if (item.isPinned) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(
              onClick = {
                onCopy(item.content)
                Toast.makeText(
                    context,
                    copiedText,
                    Toast.LENGTH_SHORT,
                  )
                  .show()
              }
            ) {
              Icon(Icons.Default.ContentCopy, contentDescription = null)
            }
            IconButton(onClick = { onDelete(item.id) }) {
              Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.btn_delete))
            }
          }
        }
      }
    }
  }
}

@Composable
fun ContactsScreen(
  contacts: List<ContactEntry>,
  hasPermission: Boolean,
  isArabic: Boolean,
  onPermissionResult: () -> Unit,
  onPickedContactUri: (android.net.Uri) -> Unit,
  onAddManualContact: (String, String) -> Unit,
  onToggleFavorite: (Long, Boolean) -> Unit,
  onDeleteContact: (Long) -> Unit,
  onDial: (String) -> Unit,
  onMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var showManualDialog by remember { mutableStateOf(false) }
  var manualName by remember { mutableStateOf("") }
  var manualPhone by remember { mutableStateOf("") }

  val phonePickerLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { result ->
      val uri = result.data?.data
      if (uri != null) {
        onPickedContactUri(uri)
      }
    }
  val permissionLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
      onPermissionResult()
      if (granted) {
        val intent =
          android.content.Intent(
            android.content.Intent.ACTION_PICK,
            ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
          )
        phonePickerLauncher.launch(intent)
      }
    }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.contacts_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    }
    item {
      Text(
        text = stringResource(R.string.contacts_permission_needed),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
    item {
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Button(
          onClick = {
            if (hasPermission) {
              val intent =
                android.content.Intent(
                  android.content.Intent.ACTION_PICK,
                  ContactsContract.CommonDataKinds.Phone.CONTENT_URI,
                )
              phonePickerLauncher.launch(intent)
            } else {
              permissionLauncher.launch(Manifest.permission.READ_CONTACTS)
            }
          },
          modifier = Modifier.weight(1f).testTag("contacts_pick_btn"),
        ) {
          Icon(Icons.Default.PersonAdd, contentDescription = null, modifier = Modifier.size(18.dp))
          Spacer(Modifier.size(6.dp))
          Text(stringResource(R.string.btn_pick_contact))
        }
        OutlinedButton(
          onClick = { showManualDialog = true },
          modifier = Modifier.testTag("contacts_manual_btn"),
        ) {
          Text(if (isArabic) "يدوياً" else "Manual")
        }
      }
    }

    if (contacts.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Text(
            text = stringResource(R.string.contacts_empty),
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(20.dp),
          )
        }
      }
    } else {
      items(contacts, key = { it.id }) { contact ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(16.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(contact.displayName, style = MaterialTheme.typography.titleMedium)
              Text(
                text = contact.phoneNumber,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onToggleFavorite(contact.id, !contact.isFavorite) }) {
              Icon(
                imageVector = if (contact.isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
                contentDescription = null,
                tint =
                  if (contact.isFavorite) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            IconButton(onClick = { onDial(contact.phoneNumber) }) {
              Icon(Icons.Default.Call, contentDescription = stringResource(R.string.action_call))
            }
            IconButton(onClick = { onMessage(contact.phoneNumber) }) {
              Icon(Icons.Default.Sms, contentDescription = stringResource(R.string.action_message))
            }
            IconButton(onClick = { onDeleteContact(contact.id) }) {
              Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.btn_delete))
            }
          }
        }
      }
    }
  }

  if (showManualDialog) {
    AlertDialog(
      onDismissRequest = { showManualDialog = false },
      title = { Text(stringResource(R.string.btn_pick_contact)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = manualName,
            onValueChange = { manualName = it },
            placeholder = { Text(if (isArabic) "الاسم" else "Name") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("manual_contact_name_input"),
          )
          OutlinedTextField(
            value = manualPhone,
            onValueChange = { manualPhone = it },
            placeholder = { Text(if (isArabic) "رقم الهاتف" else "Phone number") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("manual_contact_phone_input"),
          )
        }
      },
      confirmButton = {
        Button(
          onClick = {
            if (manualName.isNotBlank() && manualPhone.isNotBlank()) {
              onAddManualContact(manualName, manualPhone)
              manualName = ""
              manualPhone = ""
              showManualDialog = false
            }
          },
          modifier = Modifier.testTag("manual_contact_save_btn"),
        ) {
          Text(stringResource(R.string.btn_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showManualDialog = false }) {
          Text(stringResource(R.string.btn_cancel))
        }
      },
    )
  }
}
