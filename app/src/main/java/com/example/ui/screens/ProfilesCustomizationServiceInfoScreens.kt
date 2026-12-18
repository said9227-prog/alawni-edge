package com.example.ui.screens

import android.content.Intent
import android.provider.Settings
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BatterySaver
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Forum
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.RestartAlt
import androidx.compose.material.icons.filled.School
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SportsEsports
import androidx.compose.material.icons.filled.Work
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.BuildConfig
import com.example.R
import com.example.domain.model.AppLanguage
import com.example.domain.model.EdgeGestureAction
import com.example.domain.model.EdgeGestureType
import com.example.domain.model.EdgePanelSection
import com.example.domain.model.EdgeProfile
import com.example.domain.model.EdgeSettings
import com.example.domain.model.HandleShape
import com.example.domain.model.HandleSide
import com.example.domain.model.PanelBackgroundStyle
import com.example.domain.model.QuickToolType
import com.example.domain.model.ThemeMode
import com.example.ui.theme.AccentPalette
import com.example.ui.viewmodel.PermissionStatus
import com.example.util.LocaleHelper
import kotlin.math.roundToInt

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ProfilesScreen(
  profiles: List<EdgeProfile>,
  activeProfileId: String,
  isArabic: Boolean,
  onActivateProfile: (String) -> Unit,
  onToggleSection: (EdgeProfile, EdgePanelSection) -> Unit,
  onToggleTool: (EdgeProfile, QuickToolType) -> Unit,
  modifier: Modifier = Modifier,
) {
  var expandedProfileId by remember { mutableStateOf<String?>(activeProfileId) }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.profiles_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    items(profiles, key = { it.id }) { profile ->
      val isActive = profile.id == activeProfileId
      val isExpanded = expandedProfileId == profile.id
      val enabledSections = profile.enabledSections().toSet()
      val enabledTools = profile.enabledTools()

      Card(
        colors =
          CardDefaults.cardColors(
            containerColor =
              if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.35f)
              else MaterialTheme.colorScheme.surface,
          ),
        shape = RoundedCornerShape(18.dp),
        modifier =
          Modifier.fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable { expandedProfileId = if (isExpanded) null else profile.id },
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = Color(profile.accentColorArgb.toInt()).copy(alpha = 0.2f),
              modifier = Modifier.size(42.dp),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Icon(
                  imageVector = profileIcon(profile.iconKey),
                  contentDescription = null,
                  tint = Color(profile.accentColorArgb.toInt()),
                )
              }
            }
            Column(modifier = Modifier.weight(1f)) {
              Text(
                text = LocaleHelper.profileDisplayName(profile, isArabic),
                style = MaterialTheme.typography.titleLarge,
              )
              Text(
                text =
                  if (isArabic) "${enabledSections.size} أقسام • ${enabledTools.size} أدوات"
                  else "${enabledSections.size} sections • ${enabledTools.size} tools",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            if (isActive) {
              Surface(
                shape = RoundedCornerShape(10.dp),
                color = MaterialTheme.colorScheme.primary,
              ) {
                Text(
                  text = stringResource(R.string.profile_active_badge),
                  style = MaterialTheme.typography.labelMedium,
                  color = MaterialTheme.colorScheme.onPrimary,
                  modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                )
              }
            } else {
              Button(
                onClick = { onActivateProfile(profile.id) },
                modifier = Modifier.testTag("activate_profile_${profile.id}"),
              ) {
                Text(stringResource(R.string.btn_activate_profile))
              }
            }
          }

          if (isExpanded) {
            Text(
              text = if (isArabic) "الأقسام المفعلة" else "Enabled Sections",
              style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              EdgePanelSection.entries.forEach { sec ->
                FilterChip(
                  selected = enabledSections.contains(sec),
                  onClick = { onToggleSection(profile, sec) },
                  label = { Text(LocaleHelper.sectionLabel(sec, isArabic)) },
                )
              }
            }

            Text(
              text = if (isArabic) "الأدوات المفعلة" else "Enabled Quick Tools",
              style = MaterialTheme.typography.labelLarge,
            )
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              QuickToolType.entries.forEach { tool ->
                FilterChip(
                  selected = enabledTools.contains(tool),
                  onClick = { onToggleTool(profile, tool) },
                  label = { Text(LocaleHelper.toolLabel(tool, isArabic)) },
                )
              }
            }
          }
        }
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun CustomizationScreen(
  settings: EdgeSettings,
  isArabic: Boolean,
  onUpdateSettings: ((EdgeSettings) -> EdgeSettings) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier.fillMaxSize().testTag("customization_list"),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.customization_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    // Theme & Language & Accent
    item {
      SectionCard(title = stringResource(R.string.cat_appearance)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          ThemeMode.entries.forEach { mode ->
            val label =
              when (mode) {
                ThemeMode.SYSTEM -> stringResource(R.string.theme_system)
                ThemeMode.LIGHT -> stringResource(R.string.theme_light)
                ThemeMode.DARK -> stringResource(R.string.theme_dark)
              }
            FilterChip(
              selected = settings.themeMode == mode,
              onClick = { onUpdateSettings { it.copy(themeMode = mode) } },
              label = { Text(label) },
              modifier = Modifier.testTag("theme_${mode.name.lowercase()}"),
            )
          }
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          AppLanguage.entries.forEach { lang ->
            val label =
              when (lang) {
                AppLanguage.SYSTEM -> stringResource(R.string.lang_system)
                AppLanguage.EN -> stringResource(R.string.lang_en)
                AppLanguage.AR -> stringResource(R.string.lang_ar)
              }
            FilterChip(
              selected = settings.appLanguage == lang,
              onClick = { onUpdateSettings { it.copy(appLanguage = lang) } },
              label = { Text(label) },
              modifier = Modifier.testTag("lang_${lang.name.lowercase()}"),
            )
          }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
          AccentPalette.forEach { argb ->
            val selected = settings.accentColorArgb == argb
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(48.dp)
                  .clip(CircleShape)
                  .clickable {
                    onUpdateSettings { it.copy(accentColorArgb = argb, handleColorArgb = argb) }
                  }
                  .padding(6.dp)
                  .clip(CircleShape)
                  .background(Color(argb.toInt()))
                  .then(
                    if (selected) Modifier.border(2.5.dp, MaterialTheme.colorScheme.onSurface, CircleShape)
                    else Modifier
                  ),
            ) {
              if (selected) {
                Icon(Icons.Default.Check, contentDescription = null, tint = Color.White, modifier = Modifier.size(18.dp))
              }
            }
          }
        }
      }
    }

    // Edge Handle Customization
    item {
      SectionCard(title = stringResource(R.string.cat_handle)) {
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = settings.handleSide == HandleSide.LEFT,
            onClick = { onUpdateSettings { it.copy(handleSide = HandleSide.LEFT) } },
            label = { Text(stringResource(R.string.handle_side_left)) },
            modifier = Modifier.testTag("handle_side_left"),
          )
          FilterChip(
            selected = settings.handleSide == HandleSide.RIGHT,
            onClick = { onUpdateSettings { it.copy(handleSide = HandleSide.RIGHT) } },
            label = { Text(stringResource(R.string.handle_side_right)) },
            modifier = Modifier.testTag("handle_side_right"),
          )
        }

        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          HandleShape.entries.forEach { shape ->
            val label =
              when (shape) {
                HandleShape.PILL -> stringResource(R.string.shape_pill)
                HandleShape.CAPSULE -> stringResource(R.string.shape_capsule)
                HandleShape.TAB -> stringResource(R.string.shape_tab)
              }
            FilterChip(
              selected = settings.handleShape == shape,
              onClick = { onUpdateSettings { it.copy(handleShape = shape) } },
              label = { Text(label) },
            )
          }
        }

        LabeledSlider(
          label = "${stringResource(R.string.label_handle_position)} (${(settings.handleVerticalPosition * 100).roundToInt()}%)",
          value = settings.handleVerticalPosition,
          range = 0.1f..0.9f,
          onChange = { v -> onUpdateSettings { it.copy(handleVerticalPosition = v) } },
        )
        LabeledSlider(
          label = "${stringResource(R.string.label_handle_size)} (${settings.handleHeightDp} dp)",
          value = settings.handleHeightDp.toFloat(),
          range = 56f..180f,
          onChange = { v -> onUpdateSettings { it.copy(handleHeightDp = v.roundToInt()) } },
        )
        LabeledSlider(
          label = "${stringResource(R.string.label_handle_opacity)} (${(settings.handleOpacity * 100).roundToInt()}%)",
          value = settings.handleOpacity,
          range = 0.25f..1f,
          onChange = { v -> onUpdateSettings { it.copy(handleOpacity = v) } },
        )

        ToggleRow(
          title = stringResource(R.string.label_hide_handle_temp),
          checked = settings.handleTemporarilyHidden,
          onCheckedChange = { checked ->
            onUpdateSettings { it.copy(handleTemporarilyHidden = checked) }
          },
        )
      }
    }

    // Panel Customization
    item {
      SectionCard(title = stringResource(R.string.cat_panel)) {
        LabeledSlider(
          label = "${stringResource(R.string.label_panel_width)} (${settings.panelWidthDp} dp)",
          value = settings.panelWidthDp.toFloat(),
          range = 200f..340f,
          onChange = { v -> onUpdateSettings { it.copy(panelWidthDp = v.roundToInt()) } },
        )
        LabeledSlider(
          label = "${stringResource(R.string.label_panel_height)} (${(settings.panelHeightFraction * 100).roundToInt()}%)",
          value = settings.panelHeightFraction,
          range = 0.45f..0.92f,
          onChange = { v -> onUpdateSettings { it.copy(panelHeightFraction = v) } },
        )
        LabeledSlider(
          label = "${stringResource(R.string.label_panel_columns)} (${settings.panelColumns})",
          value = settings.panelColumns.toFloat(),
          range = 2f..4f,
          steps = 1,
          onChange = { v -> onUpdateSettings { it.copy(panelColumns = v.roundToInt()) } },
        )
        LabeledSlider(
          label = "${stringResource(R.string.label_icon_size)} (${settings.panelIconSizeDp} dp)",
          value = settings.panelIconSizeDp.toFloat(),
          range = 32f..60f,
          onChange = { v -> onUpdateSettings { it.copy(panelIconSizeDp = v.roundToInt()) } },
        )
        LabeledSlider(
          label = "${stringResource(R.string.label_item_spacing)} (${settings.panelItemSpacingDp} dp)",
          value = settings.panelItemSpacingDp.toFloat(),
          range = 4f..20f,
          onChange = { v -> onUpdateSettings { it.copy(panelItemSpacingDp = v.roundToInt()) } },
        )
        LabeledSlider(
          label = "${stringResource(R.string.label_panel_opacity)} (${(settings.panelOpacity * 100).roundToInt()}%)",
          value = settings.panelOpacity,
          range = 0.55f..1f,
          onChange = { v -> onUpdateSettings { it.copy(panelOpacity = v) } },
        )
        FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          PanelBackgroundStyle.entries.forEach { bg ->
            FilterChip(
              selected = settings.panelBackgroundStyle == bg,
              onClick = { onUpdateSettings { it.copy(panelBackgroundStyle = bg) } },
              label = { Text(bg.name.replace("_", " ")) },
            )
          }
        }
      }
    }

    // Gesture Engine
    item {
      SectionCard(title = stringResource(R.string.cat_gestures)) {
        EdgeGestureType.entries.forEach { gesture ->
          var expanded by remember { mutableStateOf(false) }
          val currentAction = settings.actionFor(gesture)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text(
              text = LocaleHelper.gestureLabel(gesture, isArabic),
              style = MaterialTheme.typography.bodyLarge,
            )
            Box {
              OutlinedButton(onClick = { expanded = true }) {
                Text(LocaleHelper.gestureActionLabel(currentAction, isArabic))
              }
              DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                EdgeGestureAction.entries.forEach { action ->
                  DropdownMenuItem(
                    text = { Text(LocaleHelper.gestureActionLabel(action, isArabic)) },
                    onClick = {
                      expanded = false
                      onUpdateSettings { s ->
                        when (gesture) {
                          EdgeGestureType.SWIPE_IN -> s.copy(swipeInAction = action)
                          EdgeGestureType.SWIPE_OUT -> s.copy(swipeOutAction = action)
                          EdgeGestureType.TAP -> s.copy(tapAction = action)
                          EdgeGestureType.LONG_PRESS -> s.copy(longPressAction = action)
                          EdgeGestureType.DOUBLE_TAP -> s.copy(doubleTapAction = action)
                          EdgeGestureType.SWIPE_DOWN -> s.copy(swipeDownAction = action)
                          EdgeGestureType.SWIPE_UP -> s.copy(swipeUpAction = action)
                        }
                      }
                    },
                  )
                }
              }
            }
          }
        }
      }
    }

    // Feedback & Power
    item {
      SectionCard(title = stringResource(R.string.cat_power)) {
        ToggleRow(
          title = stringResource(R.string.label_haptic_feedback),
          checked = settings.hapticFeedbackEnabled,
          onCheckedChange = { checked ->
            onUpdateSettings { it.copy(hapticFeedbackEnabled = checked) }
          },
        )
        ToggleRow(
          title = stringResource(R.string.label_animations),
          checked = settings.animationsEnabled,
          onCheckedChange = { checked ->
            onUpdateSettings { it.copy(animationsEnabled = checked) }
          },
        )
        ToggleRow(
          title = stringResource(R.string.label_low_power),
          checked = settings.lowPowerMode,
          onCheckedChange = { checked ->
            onUpdateSettings { it.copy(lowPowerMode = checked) }
          },
        )
      }
    }
  }
}

@Composable
fun ServiceSettingsScreen(
  settings: EdgeSettings,
  permissions: PermissionStatus,
  serviceRunning: Boolean,
  onUpdateSettings: ((EdgeSettings) -> EdgeSettings) -> Unit,
  onRestartService: () -> Unit,
  onTrimMemory: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.service_settings_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          ToggleRow(
            title = stringResource(R.string.label_start_on_boot),
            checked = settings.startOnBoot,
            onCheckedChange = { checked ->
              onUpdateSettings { it.copy(startOnBoot = checked) }
            },
          )
          Text(
            text = stringResource(R.string.label_start_on_boot_desc),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text =
              if (serviceRunning) stringResource(R.string.edge_service_active)
              else stringResource(R.string.edge_service_inactive),
            style = MaterialTheme.typography.titleMedium,
          )
          Button(
            onClick = onRestartService,
            modifier = Modifier.fillMaxWidth().testTag("service_restart_btn"),
          ) {
            Icon(Icons.Default.RestartAlt, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.btn_restart_service))
          }
          OutlinedButton(
            onClick = onTrimMemory,
            modifier = Modifier.fillMaxWidth().testTag("service_trim_cache_btn"),
          ) {
            Icon(Icons.Default.CleaningServices, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(stringResource(R.string.btn_trim_memory))
          }
          OutlinedButton(
            onClick = {
              val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
              runCatching { context.startActivity(intent) }
            },
            modifier = Modifier.fillMaxWidth(),
          ) {
            Icon(Icons.Default.BatterySaver, contentDescription = null)
            Spacer(Modifier.size(8.dp))
            Text(
              "${stringResource(R.string.perm_battery_title)}: " +
                if (permissions.batteryOptimizationIgnored) stringResource(R.string.status_granted)
                else stringResource(R.string.status_optional)
            )
          }
        }
      }
    }
  }
}

@Composable
fun AppInfoScreen(
  isArabic: Boolean,
  modifier: Modifier = Modifier,
) {
  val permissionsInfo =
    listOf(
      "SYSTEM_ALERT_WINDOW" to
        (if (isArabic) "عرض المقبض واللوحة الجانبية فوق التطبيقات الأخرى."
        else "Draws the floating edge handle and slide-out sidebar over other apps."),
      "FOREGROUND_SERVICE / SPECIAL_USE" to
        (if (isArabic) "تشغيل خدمة المقبض باستقرار على Android 12–15."
        else "Keeps the edge handle responsive without aggressive OS kills on Android 12+."),
      "FOREGROUND_SERVICE_MEDIA_PROJECTION" to
        (if (isArabic) "تعمل فقط لثانية واحدة أثناء التقاط لقطة شاشة بموافقتك."
        else "Used momentarily only while capturing a user-approved screenshot."),
      "POST_NOTIFICATIONS" to
        (if (isArabic) "إظهار إشعار الخدمة المستمر مع أزرار الإخفاء والإيقاف."
        else "Displays the quiet ongoing notification with Hide and Stop controls."),
      "READ_CONTACTS" to
        (if (isArabic) "اختيارية وتُطلب فقط عند إضافة اختصارات جهات الاتصال."
        else "Optional; requested only when picking a quick contact shortcut."),
      "RECEIVE_BOOT_COMPLETED" to
        (if (isArabic) "لإعادة تشغيل المقبض بعد إعادة التشغيل عند تفعيلك للخيار."
        else "Restores the edge handle after reboot only if Start on Boot is enabled."),
      "VIBRATE" to
        (if (isArabic) "اهتزاز خفيف اختياري عند تنفيذ الإيماءات."
        else "Optional subtle haptic pulse on edge gestures."),
    )

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.app_info_title),
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text("ALAWNI EDGE • العوني إيدج", style = MaterialTheme.typography.titleLarge)
          Text(
            text = "v${BuildConfig.VERSION_NAME} (${BuildConfig.APPLICATION_ID})",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.primary,
          )
        }
      }
    }

    item {
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
          verticalAlignment = Alignment.Top,
        ) {
          Icon(Icons.Default.Security, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
          Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(stringResource(R.string.app_info_privacy_title), style = MaterialTheme.typography.titleMedium)
            Text(
              text = stringResource(R.string.app_info_privacy_desc),
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    }

    item {
      Text(
        text = stringResource(R.string.app_info_permissions_title),
        style = MaterialTheme.typography.titleLarge,
      )
    }

    items(permissionsInfo) { (perm, reason) ->
      Card(
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth(),
      ) {
        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(perm, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          Text(reason, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
      }
    }
  }
}

@Composable
private fun SectionCard(
  title: String,
  content: @Composable () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
      Text(text = title, style = MaterialTheme.typography.titleLarge)
      content()
    }
  }
}

@Composable
private fun LabeledSlider(
  label: String,
  value: Float,
  range: ClosedFloatingPointRange<Float>,
  steps: Int = 0,
  onChange: (Float) -> Unit,
) {
  Column {
    Text(label, style = MaterialTheme.typography.bodyMedium)
    Slider(
      value = value.coerceIn(range.start, range.endInclusive),
      onValueChange = onChange,
      valueRange = range,
      steps = steps,
    )
  }
}

@Composable
private fun ToggleRow(
  title: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      text = title,
      style = MaterialTheme.typography.bodyLarge,
      modifier = Modifier.weight(1f).padding(end = 12.dp),
    )
    Switch(checked = checked, onCheckedChange = onCheckedChange)
  }
}

private fun profileIcon(key: String): ImageVector =
  when (key) {
    "work" -> Icons.Default.Work
    "sports_esports" -> Icons.Default.SportsEsports
    "forum" -> Icons.Default.Forum
    "school" -> Icons.Default.School
    else -> Icons.Default.Person
  }
