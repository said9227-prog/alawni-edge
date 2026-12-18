package com.example.service

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Apps
import androidx.compose.material.icons.filled.Bluetooth
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Calculate
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.FlashlightOn
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Notes
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PushPin
import androidx.compose.material.icons.filled.Screenshot
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Sms
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material.icons.filled.Wifi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.AppContainer
import com.example.MainActivity
import com.example.domain.model.AppEntry
import com.example.domain.model.EdgeGestureType
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.EdgeSettings
import com.example.domain.model.HandleSide
import com.example.domain.model.PanelBackgroundStyle
import com.example.domain.model.QuickToolType
import com.example.ui.components.LazyAppIcon
import com.example.ui.components.MiniCalculatorCard
import com.example.ui.components.QuickNotesCard
import com.example.ui.components.QuickTimerCard
import com.example.ui.theme.AlawniEdgeTheme
import com.example.util.LocaleHelper
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch

private enum class PanelSubOverlay {
  NONE,
  CALCULATOR,
  TIMER,
  NOTES,
}

@Composable
fun EdgePanelOverlayContent(
  container: AppContainer,
  initialSection: EdgePanelSection,
  onClosePanel: () -> Unit,
  onOpenSettingsApp: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val settings by
    container.settingsDataStore.settingsFlow.collectAsStateWithLifecycle(initialValue = EdgeSettings())
  val profiles by
    container.profileRepository.profilesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
  val activeProfile = profiles.find { it.id == settings.activeProfileId } ?: profiles.firstOrNull()

  val profileIdFlow =
    remember(container) { container.settingsDataStore.settingsFlow.map { it.activeProfileId } }
  val apps by
    container.appDiscoveryRepository
      .observeAppsForProfile(profileIdFlow)
      .collectAsStateWithLifecycle(initialValue = emptyList())
  val clipboard by
    container.clipboardRepository.entriesFlow.collectAsStateWithLifecycle(initialValue = emptyList())
  val contacts by
    container.contactsRepository
      .observeContacts(profileIdFlow)
      .collectAsStateWithLifecycle(initialValue = emptyList())
  val shortcuts by
    container.shortcutRepository
      .observeShortcuts(profileIdFlow)
      .collectAsStateWithLifecycle(initialValue = emptyList())
  val torchOn by container.toolsExecutor.torchEnabled.collectAsStateWithLifecycle()
  val timerSec by container.toolsExecutor.timerRemainingSec.collectAsStateWithLifecycle()
  val timerRunning by container.toolsExecutor.timerRunning.collectAsStateWithLifecycle()
  val notes by container.toolsExecutor.notesFlow.collectAsStateWithLifecycle(initialValue = emptyList())

  val isArabic = LocaleHelper.isArabic(context, settings.appLanguage)
  val layoutDir = LocaleHelper.layoutDirectionFor(context, settings.appLanguage)

  val availableSections = activeProfile?.enabledSections() ?: EdgePanelSection.entries
  var activeSection by remember(initialSection) { mutableStateOf(initialSection) }
  if (!availableSections.contains(activeSection)) {
    activeSection = availableSections.first()
  }

  var searchQuery by remember { mutableStateOf("") }
  var subOverlay by remember { mutableStateOf(PanelSubOverlay.NONE) }

  val swipeThresholdPx = with(LocalDensity.current) { 36.dp.toPx() }

  AlawniEdgeTheme(
    themeMode = settings.themeMode,
    accentColorArgb = settings.accentColorArgb,
  ) {
    CompositionLocalProvider(LocalLayoutDirection provides layoutDir) {
      val bgColor =
        when (settings.panelBackgroundStyle) {
          PanelBackgroundStyle.GLASS_DARK -> Color(0xFF0B1120).copy(alpha = settings.panelOpacity)
          PanelBackgroundStyle.GLASS_LIGHT -> Color(0xFFF8FAFC).copy(alpha = settings.panelOpacity)
          PanelBackgroundStyle.SOLID_SURFACE ->
            MaterialTheme.colorScheme.surface.copy(alpha = settings.panelOpacity)
          PanelBackgroundStyle.ACCENT_TINT ->
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = settings.panelOpacity)
        }
      val contentColor =
        when (settings.panelBackgroundStyle) {
          PanelBackgroundStyle.GLASS_DARK -> Color(0xFFF1F5F9)
          PanelBackgroundStyle.GLASS_LIGHT -> Color(0xFF0F172A)
          else -> MaterialTheme.colorScheme.onSurface
        }

      Surface(
        shape =
          if (settings.handleSide == HandleSide.RIGHT) {
            RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
          } else {
            RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
          },
        color = bgColor,
        contentColor = contentColor,
        tonalElevation = 6.dp,
        modifier =
          modifier
            .width(settings.panelWidthDp.dp)
            .fillMaxHeight(settings.panelHeightFraction)
            .border(
              width = 1.dp,
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.28f),
              shape =
                if (settings.handleSide == HandleSide.RIGHT) {
                  RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp)
                } else {
                  RoundedCornerShape(topEnd = 24.dp, bottomEnd = 24.dp)
                },
            )
            .pointerInput(settings.handleSide) {
              var totalDx = 0f
              detectHorizontalDragGestures(
                onDragStart = { totalDx = 0f },
                onHorizontalDrag = { _, dragAmount -> totalDx += dragAmount },
                onDragEnd = {
                  val gesture =
                    EdgeGestureDetector.classifySwipe(
                      dx = totalDx,
                      dy = 0f,
                      handleSide = settings.handleSide,
                      swipeThresholdPx = swipeThresholdPx,
                    )
                  if (gesture == EdgeGestureType.SWIPE_OUT) {
                    onClosePanel()
                  }
                },
              )
            },
      ) {
        Column(modifier = Modifier.fillMaxSize().padding(12.dp)) {
          // Header: Active Profile + Settings + Close
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = MaterialTheme.colorScheme.primary.copy(alpha = 0.16f),
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(14.dp))
                  .clickable {
                    if (profiles.size > 1) {
                      val idx = profiles.indexOfFirst { it.id == settings.activeProfileId }
                      val next = profiles[(idx + 1) % profiles.size]
                      scope.launch { container.profileRepository.activateProfile(next.id) }
                    }
                  }
                  .testTag("panel_profile_switcher"),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                Box(
                  modifier =
                    Modifier.size(8.dp)
                      .clip(CircleShape)
                      .background(MaterialTheme.colorScheme.primary)
                )
                Text(
                  text =
                    activeProfile?.let { LocaleHelper.profileDisplayName(it, isArabic) }
                      ?: "ALAWNI EDGE",
                  style = MaterialTheme.typography.labelLarge,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
            IconButton(
              onClick = {
                onClosePanel()
                onOpenSettingsApp()
              },
              modifier = Modifier.testTag("panel_open_app_btn"),
            ) {
              Icon(
                imageVector = Icons.Default.Settings,
                contentDescription = if (isArabic) "الإعدادات" else "Settings",
                modifier = Modifier.size(20.dp),
              )
            }
            IconButton(
              onClick = onClosePanel,
              modifier = Modifier.testTag("panel_close_btn"),
            ) {
              Icon(
                imageVector = Icons.Default.Close,
                contentDescription = if (isArabic) "إغلاق" else "Close",
                modifier = Modifier.size(20.dp),
              )
            }
          }

          Spacer(Modifier.height(8.dp))

          // Section Switcher Strip
          LazyRow(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 2.dp),
          ) {
            items(availableSections, key = { it.name }) { section ->
              val selected = section == activeSection
              Surface(
                shape = RoundedCornerShape(12.dp),
                color =
                  if (selected) MaterialTheme.colorScheme.primary
                  else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f),
                contentColor =
                  if (selected) MaterialTheme.colorScheme.onPrimary
                  else contentColor,
                modifier =
                  Modifier.clip(RoundedCornerShape(12.dp))
                    .clickable {
                      subOverlay = PanelSubOverlay.NONE
                      activeSection = section
                    }
                    .testTag("panel_tab_${section.name.lowercase()}"),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                  Icon(
                    imageVector = sectionIcon(section),
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                  )
                  Text(
                    text = LocaleHelper.sectionLabel(section, isArabic),
                    style = MaterialTheme.typography.labelMedium,
                  )
                }
              }
            }
          }

          Spacer(Modifier.height(10.dp))

          // Inline Tool Sub-Overlays (Calculator / Timer / Notes)
          when (subOverlay) {
            PanelSubOverlay.CALCULATOR -> {
              MiniCalculatorCard(
                isArabic = isArabic,
                onClose = { subOverlay = PanelSubOverlay.NONE },
              )
            }
            PanelSubOverlay.TIMER -> {
              QuickTimerCard(
                remainingSec = timerSec,
                isRunning = timerRunning,
                isArabic = isArabic,
                onStart = { container.toolsExecutor.startTimer(it) },
                onPause = { container.toolsExecutor.pauseTimer() },
                onReset = { container.toolsExecutor.resetTimer() },
                onClose = { subOverlay = PanelSubOverlay.NONE },
              )
            }
            PanelSubOverlay.NOTES -> {
              QuickNotesCard(
                notes = notes,
                isArabic = isArabic,
                onSaveNote = { title, body ->
                  scope.launch { container.toolsExecutor.saveNote(title, body) }
                },
                onDeleteNote = { id -> scope.launch { container.toolsExecutor.deleteNote(id) } },
                onClose = { subOverlay = PanelSubOverlay.NONE },
              )
            }
            PanelSubOverlay.NONE -> {
              // Main Section Content
              when (activeSection) {
            EdgePanelSection.APPS -> {
              val visibleApps =
                apps.filter {
                  !it.isHiddenFromPanel &&
                    (searchQuery.isBlank() ||
                      it.label.contains(searchQuery, ignoreCase = true))
                }
              OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = {
                  Text(
                    if (isArabic) "بحث…" else "Search apps…",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                },
                leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
              )
              PanelAppsGrid(
                apps = visibleApps,
                columns = settings.panelColumns,
                iconSizeDp = settings.panelIconSizeDp,
                spacingDp = settings.panelItemSpacingDp,
                container = container,
                onLaunch = { app ->
                  scope.launch {
                    container.appDiscoveryRepository.launchApp(app.packageName, app.activityName)
                    onClosePanel()
                  }
                },
              )
            }

            EdgePanelSection.FAVORITES -> {
              val favs = apps.filter { it.isFavorite && !it.isHiddenFromPanel }
              if (favs.isEmpty()) {
                PanelEmptyHint(
                  text =
                    if (isArabic) "أضف تطبيقات للمفضلة من مدير التطبيقات"
                    else "Mark apps as favorites in Apps Manager",
                )
              } else {
                PanelAppsGrid(
                  apps = favs,
                  columns = settings.panelColumns,
                  iconSizeDp = settings.panelIconSizeDp,
                  spacingDp = settings.panelItemSpacingDp,
                  container = container,
                  onLaunch = { app ->
                    scope.launch {
                      container.appDiscoveryRepository.launchApp(app.packageName, app.activityName)
                      onClosePanel()
                    }
                  },
                )
              }
            }

            EdgePanelSection.RECENT -> {
              val recents =
                apps
                  .filter { !it.isHiddenFromPanel && it.lastLaunchedAt > 0L }
                  .sortedByDescending { it.lastLaunchedAt }
                  .take(12)
              if (recents.isEmpty()) {
                PanelEmptyHint(
                  text =
                    if (isArabic) "ستظهر هنا التطبيقات التي تشغلها من اللوحة"
                    else "Apps you launch from ALAWNI EDGE appear here",
                )
              } else {
                PanelAppsGrid(
                  apps = recents,
                  columns = settings.panelColumns,
                  iconSizeDp = settings.panelIconSizeDp,
                  spacingDp = settings.panelItemSpacingDp,
                  container = container,
                  onLaunch = { app ->
                    scope.launch {
                      container.appDiscoveryRepository.launchApp(app.packageName, app.activityName)
                      onClosePanel()
                    }
                  },
                )
              }
            }

            EdgePanelSection.TOOLS -> {
              val enabledTools = activeProfile?.enabledTools() ?: QuickToolType.entries.toSet()
              val tools =
                container.toolsExecutor.getToolsCatalog(enabledTools, torchOn).filter {
                  it.isEnabledInProfile
                }
              LazyVerticalGrid(
                columns = GridCells.Fixed(2),
                verticalArrangement = Arrangement.spacedBy(settings.panelItemSpacingDp.dp),
                horizontalArrangement = Arrangement.spacedBy(settings.panelItemSpacingDp.dp),
                modifier = Modifier.fillMaxSize(),
              ) {
                items(tools, key = { it.type.name }) { tool ->
                  Surface(
                    shape = RoundedCornerShape(14.dp),
                    color =
                      if (tool.isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.25f)
                      else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                    modifier =
                      Modifier.fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .clickable {
                          when (tool.type) {
                            QuickToolType.FLASHLIGHT -> container.toolsExecutor.toggleFlashlight()
                            QuickToolType.CALCULATOR -> {
                              if (!container.toolsExecutor.launchExternalCalculator()) {
                                subOverlay = PanelSubOverlay.CALCULATOR
                              } else {
                                onClosePanel()
                              }
                            }
                            QuickToolType.CAMERA -> {
                              container.toolsExecutor.launchCamera()
                              onClosePanel()
                            }
                            QuickToolType.VOICE_RECORDER -> {
                              container.toolsExecutor.launchVoiceRecorder()
                              onClosePanel()
                            }
                            QuickToolType.SCREENSHOT -> {
                              onClosePanel()
                              container.toolsExecutor.triggerScreenshot()
                            }
                            QuickToolType.TIMER -> subOverlay = PanelSubOverlay.TIMER
                            QuickToolType.NOTES -> subOverlay = PanelSubOverlay.NOTES
                            QuickToolType.VOLUME_SETTINGS -> {
                              container.toolsExecutor.openVolumePanel()
                              onClosePanel()
                            }
                            QuickToolType.WIFI_SETTINGS -> {
                              container.toolsExecutor.openWifiSettings()
                              onClosePanel()
                            }
                            QuickToolType.BLUETOOTH_SETTINGS -> {
                              container.toolsExecutor.openBluetoothSettings()
                              onClosePanel()
                            }
                            QuickToolType.SYSTEM_SETTINGS -> {
                              container.toolsExecutor.openSystemSettings()
                              onClosePanel()
                            }
                          }
                        },
                  ) {
                    Column(
                      modifier = Modifier.padding(12.dp),
                      horizontalAlignment = Alignment.CenterHorizontally,
                      verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                      Icon(
                        imageVector = toolIcon(tool.type),
                        contentDescription = LocaleHelper.toolLabel(tool.type, isArabic),
                        tint =
                          if (tool.isActive) MaterialTheme.colorScheme.primary else contentColor,
                        modifier = Modifier.size(24.dp),
                      )
                      Text(
                        text = LocaleHelper.toolLabel(tool.type, isArabic),
                        style = MaterialTheme.typography.labelMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                      )
                    }
                  }
                }
              }
            }

            EdgePanelSection.CONTACTS -> {
              if (contacts.isEmpty()) {
                PanelEmptyHint(
                  text =
                    if (isArabic) "أضف جهات اتصال من شاشة جهات الاتصال داخل التطبيق"
                    else "Add quick contacts from the Contacts screen",
                )
              } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(contacts, key = { it.id }) { contact ->
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                      modifier = Modifier.fillMaxWidth(),
                    ) {
                      Row(
                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                      ) {
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = contact.displayName,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = contact.phoneNumber,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                          )
                        }
                        IconButton(
                          onClick = {
                            container.contactsRepository.dialContact(contact.phoneNumber)
                            onClosePanel()
                          }
                        ) {
                          Icon(
                            Icons.Default.Call,
                            contentDescription = if (isArabic) "اتصال" else "Dial",
                            modifier = Modifier.size(18.dp),
                          )
                        }
                        IconButton(
                          onClick = {
                            container.contactsRepository.messageContact(contact.phoneNumber)
                            onClosePanel()
                          }
                        ) {
                          Icon(
                            Icons.Default.Sms,
                            contentDescription = if (isArabic) "رسالة" else "Message",
                            modifier = Modifier.size(18.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            EdgePanelSection.CLIPBOARD -> {
              Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                FilledTonalButton(
                  onClick = {
                    scope.launch {
                      container.clipboardRepository.saveCurrentClipboardManually(
                        settings.clipboardMaxItems
                      )
                    }
                  },
                  modifier = Modifier.fillMaxWidth(),
                ) {
                  Icon(Icons.Default.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                  Spacer(Modifier.width(6.dp))
                  Text(if (isArabic) "حفظ المنسوخ الآن" else "Save Current Clip")
                }
                if (clipboard.isEmpty()) {
                  PanelEmptyHint(
                    text =
                      if (isArabic) "الحافظة فارغة — انسخ نصاً ثم اضغط حفظ"
                      else "No clips saved — copy text and tap Save",
                  )
                } else {
                  LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(clipboard, key = { it.id }) { clip ->
                      Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                        modifier =
                          Modifier.fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                              container.clipboardRepository.copyToSystemClipboard(clip.content)
                              onClosePanel()
                            },
                      ) {
                        Row(
                          modifier = Modifier.padding(10.dp),
                          verticalAlignment = Alignment.CenterVertically,
                        ) {
                          if (clip.isPinned) {
                            Icon(
                              Icons.Default.PushPin,
                              contentDescription = null,
                              tint = MaterialTheme.colorScheme.primary,
                              modifier = Modifier.size(14.dp).padding(end = 4.dp),
                            )
                          }
                          Text(
                            text = clip.content,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                          )
                          Icon(
                            Icons.Default.ContentCopy,
                            contentDescription = null,
                            modifier = Modifier.size(16.dp),
                          )
                        }
                      }
                    }
                  }
                }
              }
            }

            EdgePanelSection.SHORTCUTS -> {
              val validShortcuts = shortcuts.filter { it.isValid }
              if (validShortcuts.isEmpty()) {
                PanelEmptyHint(
                  text =
                    if (isArabic) "أنشئ اختصارات ذكية من شاشة الاختصارات"
                    else "Create smart shortcuts from the Shortcuts screen",
                )
              } else {
                LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                  items(validShortcuts, key = { it.id }) { sc ->
                    Surface(
                      shape = RoundedCornerShape(14.dp),
                      color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                      modifier =
                        Modifier.fillMaxWidth()
                          .clip(RoundedCornerShape(14.dp))
                          .clickable {
                            container.shortcutRepository.executeShortcut(sc)
                            onClosePanel()
                          },
                    ) {
                      Row(
                        modifier = Modifier.padding(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                      ) {
                        Icon(
                          Icons.Default.Link,
                          contentDescription = null,
                          tint = MaterialTheme.colorScheme.primary,
                          modifier = Modifier.size(18.dp),
                        )
                        Column(modifier = Modifier.weight(1f)) {
                          Text(
                            text = sc.title,
                            style = MaterialTheme.typography.labelLarge,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                          Text(
                            text = sc.targetValue,
                            style = MaterialTheme.typography.bodyMedium,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                          )
                        }
                        Icon(
                          Icons.AutoMirrored.Filled.OpenInNew,
                          contentDescription = null,
                          modifier = Modifier.size(16.dp),
                        )
                      }
                    }
                  }
                }
              }
            }
          }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun PanelAppsGrid(
  apps: List<AppEntry>,
  columns: Int,
  iconSizeDp: Int,
  spacingDp: Int,
  container: AppContainer,
  onLaunch: (AppEntry) -> Unit,
) {
  LazyVerticalGrid(
    columns = GridCells.Fixed(columns.coerceIn(2, 4)),
    verticalArrangement = Arrangement.spacedBy(spacingDp.dp),
    horizontalArrangement = Arrangement.spacedBy(spacingDp.dp),
    modifier = Modifier.fillMaxSize(),
  ) {
    items(apps, key = { it.packageName }) { app ->
      Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .clickable { onLaunch(app) }
            .padding(vertical = 4.dp, horizontal = 2.dp),
      ) {
        LazyAppIcon(
          packageName = app.packageName,
          label = app.label,
          appRepository = container.appDiscoveryRepository,
          size = iconSizeDp.dp,
        )
        Spacer(Modifier.height(4.dp))
        Text(
          text = app.label,
          style = MaterialTheme.typography.labelMedium,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          textAlign = TextAlign.Center,
        )
      }
    }
  }
}

@Composable
private fun PanelEmptyHint(text: String) {
  Box(modifier = Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
    Text(
      text = text,
      style = MaterialTheme.typography.bodyMedium,
      textAlign = TextAlign.Center,
    )
  }
}

private fun sectionIcon(section: EdgePanelSection): ImageVector =
  when (section) {
    EdgePanelSection.APPS -> Icons.Default.Apps
    EdgePanelSection.RECENT -> Icons.Default.History
    EdgePanelSection.FAVORITES -> Icons.Default.Star
    EdgePanelSection.TOOLS -> Icons.Default.Build
    EdgePanelSection.CONTACTS -> Icons.Default.Person
    EdgePanelSection.CLIPBOARD -> Icons.Default.ContentPaste
    EdgePanelSection.SHORTCUTS -> Icons.Default.Link
  }

fun toolIcon(type: QuickToolType): ImageVector =
  when (type) {
    QuickToolType.FLASHLIGHT -> Icons.Default.FlashlightOn
    QuickToolType.CALCULATOR -> Icons.Default.Calculate
    QuickToolType.CAMERA -> Icons.Default.CameraAlt
    QuickToolType.VOICE_RECORDER -> Icons.Default.Mic
    QuickToolType.SCREENSHOT -> Icons.Default.Screenshot
    QuickToolType.TIMER -> Icons.Default.Timer
    QuickToolType.NOTES -> Icons.Default.Notes
    QuickToolType.VOLUME_SETTINGS -> Icons.Default.VolumeUp
    QuickToolType.WIFI_SETTINGS -> Icons.Default.Wifi
    QuickToolType.BLUETOOTH_SETTINGS -> Icons.Default.Bluetooth
    QuickToolType.SYSTEM_SETTINGS -> Icons.Default.Settings
  }
