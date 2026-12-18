package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import com.example.data.repository.AppDiscoveryRepository
import com.example.data.repository.ToolsExecutor
import com.example.domain.model.AppEntry
import com.example.domain.model.AppFolder
import com.example.domain.model.QuickNote
import com.example.domain.model.QuickToolItem
import com.example.domain.model.QuickToolType
import com.example.service.toolIcon
import com.example.ui.components.LazyAppIcon
import com.example.ui.components.MiniCalculatorCard
import com.example.ui.components.QuickNotesCard
import com.example.ui.components.QuickTimerCard
import com.example.util.LocaleHelper

@Composable
fun AppsScreen(
  apps: List<AppEntry>,
  folders: List<AppFolder>,
  appRepository: AppDiscoveryRepository,
  isArabic: Boolean,
  onRefresh: () -> Unit,
  onLaunchApp: (AppEntry) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onSetHidden: (String, Boolean) -> Unit,
  onAssignFolder: (String, Long?) -> Unit,
  onMoveOrder: (String, Int) -> Unit,
  onCreateFolder: (String) -> Unit,
  onDeleteFolder: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  var selectedTab by remember { mutableIntStateOf(0) }
  var searchQuery by remember { mutableStateOf("") }
  var selectedFolderId by remember { mutableStateOf<Long?>(null) }
  var showNewFolderDialog by remember { mutableStateOf(false) }
  var newFolderName by remember { mutableStateOf("") }
  var folderPickerTargetApp by remember { mutableStateOf<AppEntry?>(null) }

  Column(modifier = modifier.fillMaxSize()) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
      horizontalArrangement = Arrangement.SpaceBetween,
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text(
        text = stringResource(R.string.section_apps),
        style = MaterialTheme.typography.headlineMedium,
      )
      Row {
        IconButton(
          onClick = { showNewFolderDialog = true },
          modifier = Modifier.testTag("apps_new_folder_btn"),
        ) {
          Icon(
            Icons.Default.CreateNewFolder,
            contentDescription = stringResource(R.string.btn_create_folder),
          )
        }
        IconButton(onClick = onRefresh, modifier = Modifier.testTag("apps_refresh_btn")) {
          Icon(Icons.Default.Refresh, contentDescription = null)
        }
      }
    }

    OutlinedTextField(
      value = searchQuery,
      onValueChange = { searchQuery = it },
      placeholder = { Text(stringResource(R.string.search_apps_hint)) },
      leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
      singleLine = true,
      modifier =
        Modifier.fillMaxWidth()
          .padding(horizontal = 16.dp)
          .testTag("apps_search_input"),
    )

    Spacer(Modifier.height(8.dp))

    TabRow(selectedTabIndex = selectedTab) {
      Tab(
        selected = selectedTab == 0,
        onClick = { selectedTab = 0 },
        text = { Text(stringResource(R.string.tab_all_apps)) },
      )
      Tab(
        selected = selectedTab == 1,
        onClick = { selectedTab = 1 },
        text = { Text(stringResource(R.string.tab_folders)) },
      )
      Tab(
        selected = selectedTab == 2,
        onClick = { selectedTab = 2 },
        text = { Text(stringResource(R.string.tab_hidden)) },
      )
    }

    when (selectedTab) {
      0 -> {
        val visibleApps =
          apps.filter {
            !it.isHiddenFromPanel &&
              (searchQuery.isBlank() || it.label.contains(searchQuery, ignoreCase = true))
          }
        AppListContent(
          apps = visibleApps,
          appRepository = appRepository,
          isHiddenTab = false,
          isArabic = isArabic,
          onLaunchApp = onLaunchApp,
          onToggleFavorite = onToggleFavorite,
          onSetHidden = onSetHidden,
          onMoveOrder = onMoveOrder,
          onPickFolder = { folderPickerTargetApp = it },
        )
      }
      1 -> {
        LazyColumn(
          modifier = Modifier.fillMaxSize(),
          contentPadding = PaddingValues(16.dp),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          items(folders, key = { it.id }) { folder ->
            val folderApps = apps.filter { it.folderId == folder.id && !it.isHiddenFromPanel }
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(16.dp),
              modifier =
                Modifier.fillMaxWidth()
                  .clip(RoundedCornerShape(16.dp))
                  .clickable {
                    selectedFolderId = if (selectedFolderId == folder.id) null else folder.id
                  },
            ) {
              Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(Icons.Default.Folder, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                  Text(
                    text = "${folder.name} (${folderApps.size})",
                    style = MaterialTheme.typography.titleMedium,
                    modifier = Modifier.weight(1f),
                  )
                  IconButton(onClick = { onDeleteFolder(folder.id) }) {
                    Icon(Icons.Default.Delete, contentDescription = stringResource(R.string.btn_delete))
                  }
                }
                if (selectedFolderId == folder.id) {
                  folderApps.forEach { app ->
                    Row(
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(RoundedCornerShape(12.dp))
                          .clickable { onLaunchApp(app) }
                          .padding(6.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                      LazyAppIcon(app.packageName, app.label, appRepository, size = 34.dp)
                      Text(app.label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                      TextButton(onClick = { onAssignFolder(app.packageName, null) }) {
                        Text(if (isArabic) "إزالة" else "Remove")
                      }
                    }
                  }
                }
              }
            }
          }
          if (folders.isEmpty()) {
            item {
              Text(
                text =
                  if (isArabic) "أنشئ مجلداً لتنظيم تطبيقاتك في اللوحة"
                  else "Create a folder to organize apps inside the panel.",
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      }
      2 -> {
        val hiddenApps =
          apps.filter {
            it.isHiddenFromPanel &&
              (searchQuery.isBlank() || it.label.contains(searchQuery, ignoreCase = true))
          }
        AppListContent(
          apps = hiddenApps,
          appRepository = appRepository,
          isHiddenTab = true,
          isArabic = isArabic,
          onLaunchApp = onLaunchApp,
          onToggleFavorite = onToggleFavorite,
          onSetHidden = onSetHidden,
          onMoveOrder = onMoveOrder,
          onPickFolder = { folderPickerTargetApp = it },
        )
      }
    }
  }

  if (showNewFolderDialog) {
    AlertDialog(
      onDismissRequest = { showNewFolderDialog = false },
      title = { Text(stringResource(R.string.btn_create_folder)) },
      text = {
        OutlinedTextField(
          value = newFolderName,
          onValueChange = { newFolderName = it },
          placeholder = { Text(stringResource(R.string.folder_name_hint)) },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("new_folder_name_input"),
        )
      },
      confirmButton = {
        Button(
          onClick = {
            if (newFolderName.isNotBlank()) {
              onCreateFolder(newFolderName)
              newFolderName = ""
              showNewFolderDialog = false
            }
          },
          modifier = Modifier.testTag("confirm_create_folder_btn"),
        ) {
          Text(stringResource(R.string.btn_save))
        }
      },
      dismissButton = {
        TextButton(onClick = { showNewFolderDialog = false }) {
          Text(stringResource(R.string.btn_cancel))
        }
      },
    )
  }

  folderPickerTargetApp?.let { targetApp ->
    AlertDialog(
      onDismissRequest = { folderPickerTargetApp = null },
      title = { Text(stringResource(R.string.action_assign_folder)) },
      text = {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          folders.forEach { folder ->
            FilterChip(
              selected = targetApp.folderId == folder.id,
              onClick = {
                onAssignFolder(targetApp.packageName, folder.id)
                folderPickerTargetApp = null
              },
              label = { Text(folder.name) },
            )
          }
          if (folders.isEmpty()) {
            Text(if (isArabic) "لا توجد مجلدات بعد" else "No folders created yet.")
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { folderPickerTargetApp = null }) {
          Text(stringResource(R.string.btn_close))
        }
      },
    )
  }
}

@Composable
private fun AppListContent(
  apps: List<AppEntry>,
  appRepository: AppDiscoveryRepository,
  isHiddenTab: Boolean,
  isArabic: Boolean,
  onLaunchApp: (AppEntry) -> Unit,
  onToggleFavorite: (String) -> Unit,
  onSetHidden: (String, Boolean) -> Unit,
  onMoveOrder: (String, Int) -> Unit,
  onPickFolder: (AppEntry) -> Unit,
) {
  if (apps.isEmpty()) {
    Box(modifier = Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
      Text(stringResource(R.string.no_apps_found), style = MaterialTheme.typography.bodyLarge)
    }
    return
  }

  LazyColumn(
    modifier = Modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    items(apps, key = { it.packageName }) { app ->
      var menuExpanded by remember { mutableStateOf(false) }
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(16.dp),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(16.dp))
            .clickable { onLaunchApp(app) },
      ) {
        Row(
          modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          LazyAppIcon(app.packageName, app.label, appRepository, size = 44.dp)
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = app.label,
              style = MaterialTheme.typography.titleMedium,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = app.packageName,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
          IconButton(onClick = { onToggleFavorite(app.packageName) }) {
            Icon(
              imageVector = if (app.isFavorite) Icons.Default.Star else Icons.Default.StarOutline,
              contentDescription = stringResource(R.string.action_add_favorite),
              tint =
                if (app.isFavorite) MaterialTheme.colorScheme.primary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Box {
            IconButton(onClick = { menuExpanded = true }) {
              Icon(Icons.Default.MoreVert, contentDescription = null)
            }
            DropdownMenu(expanded = menuExpanded, onDismissRequest = { menuExpanded = false }) {
              DropdownMenuItem(
                text = {
                  Text(
                    if (isHiddenTab) stringResource(R.string.action_restore_to_panel)
                    else stringResource(R.string.action_hide_from_panel)
                  )
                },
                leadingIcon = {
                  Icon(
                    if (isHiddenTab) Icons.Default.Visibility else Icons.Default.VisibilityOff,
                    contentDescription = null,
                  )
                },
                onClick = {
                  menuExpanded = false
                  onSetHidden(app.packageName, !isHiddenTab)
                },
              )
              DropdownMenuItem(
                text = { Text(stringResource(R.string.action_assign_folder)) },
                leadingIcon = { Icon(Icons.Default.Folder, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onPickFolder(app)
                },
              )
              DropdownMenuItem(
                text = { Text(if (isArabic) "تقديم الترتيب" else "Move Up") },
                leadingIcon = { Icon(Icons.Default.ArrowUpward, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onMoveOrder(app.packageName, -1)
                },
              )
              DropdownMenuItem(
                text = { Text(if (isArabic) "تأخير الترتيب" else "Move Down") },
                leadingIcon = { Icon(Icons.Default.ArrowDownward, contentDescription = null) },
                onClick = {
                  menuExpanded = false
                  onMoveOrder(app.packageName, 1)
                },
              )
            }
          }
        }
      }
    }
  }
}

private enum class ActiveInlineTool {
  NONE,
  CALCULATOR,
  TIMER,
  NOTES,
}

@Composable
fun ToolsScreen(
  tools: List<QuickToolItem>,
  toolsExecutor: ToolsExecutor,
  timerRemainingSec: Int,
  timerRunning: Boolean,
  notes: List<QuickNote>,
  isArabic: Boolean,
  onSaveNote: (String, String) -> Unit,
  onDeleteNote: (Long) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val toolUnavailableText = stringResource(R.string.tool_unavailable)
  var activeInlineTool by remember { mutableStateOf(ActiveInlineTool.NONE) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.section_tools),
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    if (activeInlineTool != ActiveInlineTool.NONE) {
      item {
        when (activeInlineTool) {
          ActiveInlineTool.CALCULATOR ->
            MiniCalculatorCard(
              isArabic = isArabic,
              onClose = { activeInlineTool = ActiveInlineTool.NONE },
            )
          ActiveInlineTool.TIMER ->
            QuickTimerCard(
              remainingSec = timerRemainingSec,
              isRunning = timerRunning,
              isArabic = isArabic,
              onStart = { toolsExecutor.startTimer(it) },
              onPause = { toolsExecutor.pauseTimer() },
              onReset = { toolsExecutor.resetTimer() },
              onClose = { activeInlineTool = ActiveInlineTool.NONE },
            )
          ActiveInlineTool.NOTES ->
            QuickNotesCard(
              notes = notes,
              isArabic = isArabic,
              onSaveNote = onSaveNote,
              onDeleteNote = onDeleteNote,
              onClose = { activeInlineTool = ActiveInlineTool.NONE },
            )
          ActiveInlineTool.NONE -> Unit
        }
      }
    }

    items(tools.chunked(2)) { pair ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        pair.forEach { tool ->
          Card(
            colors =
              CardDefaults.cardColors(
                containerColor =
                  if (tool.isActive) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surface,
              ),
            shape = RoundedCornerShape(18.dp),
            modifier =
              Modifier.weight(1f)
                .clip(RoundedCornerShape(18.dp))
                .clickable {
                  when (tool.type) {
                    QuickToolType.FLASHLIGHT -> {
                      if (!toolsExecutor.toggleFlashlight()) {
                        Toast.makeText(
                            context,
                            toolUnavailableText,
                            Toast.LENGTH_SHORT,
                          )
                          .show()
                      }
                    }
                    QuickToolType.CALCULATOR -> activeInlineTool = ActiveInlineTool.CALCULATOR
                    QuickToolType.CAMERA -> toolsExecutor.launchCamera()
                    QuickToolType.VOICE_RECORDER -> toolsExecutor.launchVoiceRecorder()
                    QuickToolType.SCREENSHOT -> toolsExecutor.triggerScreenshot()
                    QuickToolType.TIMER -> activeInlineTool = ActiveInlineTool.TIMER
                    QuickToolType.NOTES -> activeInlineTool = ActiveInlineTool.NOTES
                    QuickToolType.VOLUME_SETTINGS -> toolsExecutor.openVolumePanel()
                    QuickToolType.WIFI_SETTINGS -> toolsExecutor.openWifiSettings()
                    QuickToolType.BLUETOOTH_SETTINGS -> toolsExecutor.openBluetoothSettings()
                    QuickToolType.SYSTEM_SETTINGS -> toolsExecutor.openSystemSettings()
                  }
                }
                .testTag("tool_card_${tool.type.name.lowercase()}"),
          ) {
            Column(
              modifier = Modifier.padding(16.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f),
                modifier = Modifier.size(40.dp),
              ) {
                Box(contentAlignment = Alignment.Center) {
                  Icon(
                    imageVector = toolIcon(tool.type),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                  )
                }
              }
              Text(
                text = LocaleHelper.toolLabel(tool.type, isArabic),
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
        if (pair.size == 1) Spacer(Modifier.weight(1f))
      }
    }
  }
}
