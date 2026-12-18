package com.example.ui.screens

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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Memory
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.SettingsApplications
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarOutline
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.repository.AppDiscoveryRepository
import com.example.domain.model.AppEntry
import com.example.domain.model.EdgeProfile
import com.example.domain.model.EdgeSettings
import com.example.ui.components.LazyAppIcon
import com.example.ui.viewmodel.PermissionStatus
import com.example.util.LocaleHelper
import java.util.Locale

data class ControlCenterDestination(
  val route: String,
  val labelRes: Int,
  val icon: ImageVector,
)

@Composable
fun HomeScreen(
  settings: EdgeSettings,
  profiles: List<EdgeProfile>,
  permissions: PermissionStatus,
  serviceRunning: Boolean,
  heapMb: Double,
  cachedIcons: Int,
  isArabic: Boolean,
  onStartEdge: () -> Unit,
  onStopEdge: () -> Unit,
  onPreviewPanel: () -> Unit,
  onActivateProfile: (String) -> Unit,
  onNavigate: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val destinations =
    listOf(
      ControlCenterDestination("favorites", R.string.card_favorites, Icons.Default.Star),
      ControlCenterDestination("shortcuts", R.string.card_shortcuts, Icons.Default.Link),
      ControlCenterDestination("profiles", R.string.card_profiles, Icons.Default.Person),
      ControlCenterDestination("clipboard", R.string.card_clipboard, Icons.Default.ContentPaste),
      ControlCenterDestination("contacts", R.string.card_contacts, Icons.Default.Contacts),
      ControlCenterDestination("service_settings", R.string.card_service, Icons.Default.SettingsApplications),
      ControlCenterDestination("permissions", R.string.card_permissions, Icons.Default.Security),
      ControlCenterDestination("app_info", R.string.card_about, Icons.Default.Info),
    )

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(16.dp),
  ) {
    // Primary Service Status Card
    Card(
      colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
      shape = RoundedCornerShape(22.dp),
      modifier = Modifier.fillMaxWidth(),
    ) {
      Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = stringResource(R.string.app_name),
              style = MaterialTheme.typography.headlineMedium,
            )
            Text(
              text =
                if (serviceRunning) stringResource(R.string.edge_service_active)
                else stringResource(R.string.edge_service_inactive),
              style = MaterialTheme.typography.labelLarge,
              color =
                if (serviceRunning) MaterialTheme.colorScheme.tertiary
                else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          Surface(
            shape = RoundedCornerShape(14.dp),
            color =
              if (serviceRunning) MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)
              else MaterialTheme.colorScheme.surfaceVariant,
            modifier = Modifier.size(46.dp),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Icon(
                imageVector = Icons.Default.Layers,
                contentDescription = null,
                tint =
                  if (serviceRunning) MaterialTheme.colorScheme.tertiary
                  else MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (serviceRunning) {
            Button(
              onClick = onStopEdge,
              colors =
                ButtonDefaults.buttonColors(
                  containerColor = MaterialTheme.colorScheme.error,
                  contentColor = MaterialTheme.colorScheme.onError,
                ),
              modifier = Modifier.weight(1f).testTag("home_stop_service_btn"),
            ) {
              Icon(Icons.Default.Stop, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text(stringResource(R.string.btn_stop_edge))
            }
          } else {
            Button(
              onClick = {
                if (permissions.overlayGranted) {
                  onStartEdge()
                } else {
                  onNavigate("permissions")
                }
              },
              modifier = Modifier.weight(1f).testTag("home_start_service_btn"),
            ) {
              Icon(Icons.Default.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(Modifier.size(6.dp))
              Text(
                if (permissions.overlayGranted) stringResource(R.string.btn_start_edge)
                else stringResource(R.string.card_permissions)
              )
            }
          }

          OutlinedButton(
            onClick = onPreviewPanel,
            modifier = Modifier.weight(1f).testTag("home_preview_panel_btn"),
          ) {
            Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.size(6.dp))
            Text(stringResource(R.string.btn_open_panel_preview), maxLines = 1, overflow = TextOverflow.Ellipsis)
          }
        }

        // Lightweight Telemetry Row
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          MetricPill(
            icon = Icons.Default.Memory,
            label = stringResource(R.string.memory_footprint_label),
            value = String.format(Locale.US, "%.1f MB", heapMb),
            modifier = Modifier.weight(1f),
          )
          MetricPill(
            icon = Icons.Default.Layers,
            label = stringResource(R.string.cached_icons_label),
            value = cachedIcons.toString(),
            modifier = Modifier.weight(1f),
          )
        }
      }
    }

    // Active Profile Quick Switcher
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Text(
        text = stringResource(R.string.active_profile_label),
        style = MaterialTheme.typography.titleMedium,
      )
      LazyRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        contentPadding = PaddingValues(vertical = 2.dp),
      ) {
        items(profiles, key = { it.id }) { profile ->
          val selected = profile.id == settings.activeProfileId
          FilterChip(
            selected = selected,
            onClick = { onActivateProfile(profile.id) },
            label = { Text(LocaleHelper.profileDisplayName(profile, isArabic)) },
            modifier = Modifier.testTag("home_profile_chip_${profile.id}"),
          )
        }
      }
    }

    // Control Center Grid (2 columns -> great on 720x1504!)
    Text(
      text = stringResource(R.string.quick_access_grid),
      style = MaterialTheme.typography.titleMedium,
    )

    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
      destinations.chunked(2).forEach { pair ->
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          pair.forEach { dest ->
            Card(
              colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
              shape = RoundedCornerShape(18.dp),
              modifier =
                Modifier.weight(1f)
                  .clip(RoundedCornerShape(18.dp))
                  .clickable { onNavigate(dest.route) }
                  .testTag("home_card_${dest.route}"),
            ) {
              Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Surface(
                  shape = RoundedCornerShape(12.dp),
                  color = MaterialTheme.colorScheme.primaryContainer,
                  modifier = Modifier.size(38.dp),
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Icon(
                      imageVector = dest.icon,
                      contentDescription = null,
                      tint = MaterialTheme.colorScheme.onPrimaryContainer,
                      modifier = Modifier.size(20.dp),
                    )
                  }
                }
                Text(
                  text = stringResource(dest.labelRes),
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
}

@Composable
private fun MetricPill(
  icon: ImageVector,
  label: String,
  value: String,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = MaterialTheme.colorScheme.surfaceVariant,
    modifier = modifier,
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(18.dp),
      )
      Column {
        Text(text = label, style = MaterialTheme.typography.labelMedium)
        Text(
          text = value,
          style = MaterialTheme.typography.labelLarge,
          fontWeight = FontWeight.Bold,
        )
      }
    }
  }
}

@Composable
fun FavoritesScreen(
  apps: List<AppEntry>,
  appRepository: AppDiscoveryRepository,
  isArabic: Boolean,
  onLaunchApp: (AppEntry) -> Unit,
  onToggleFavorite: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val favoriteApps = apps.filter { it.isFavorite }
  val mostUsed = apps.filter { it.launchCount > 0 }.sortedByDescending { it.launchCount }.take(6)

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.card_favorites),
        style = MaterialTheme.typography.headlineMedium,
      )
    }

    if (favoriteApps.isEmpty()) {
      item {
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(18.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.fillMaxWidth().padding(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Icon(
              imageVector = Icons.Default.StarOutline,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.primary,
              modifier = Modifier.size(36.dp),
            )
            Text(
              text =
                if (isArabic) "لا توجد تطبيقات مفضلة في هذا الملف الشخصي بعد."
                else "No favorite apps in this profile yet.",
              style = MaterialTheme.typography.bodyLarge,
            )
          }
        }
      }
    } else {
      items(favoriteApps, key = { it.packageName }) { app ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onLaunchApp(app) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LazyAppIcon(
              packageName = app.packageName,
              label = app.label,
              appRepository = appRepository,
              size = 44.dp,
            )
            Column(modifier = Modifier.weight(1f)) {
              Text(app.label, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
              Text(app.packageName, style = MaterialTheme.typography.bodyMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            IconButton(onClick = { onToggleFavorite(app.packageName) }) {
              Icon(
                imageVector = Icons.Default.Star,
                contentDescription = stringResource(R.string.action_remove_favorite),
                tint = MaterialTheme.colorScheme.primary,
              )
            }
          }
        }
      }
    }

    if (mostUsed.isNotEmpty()) {
      item {
        Spacer(Modifier.height(6.dp))
        Text(
          text = stringResource(R.string.most_used_title),
          style = MaterialTheme.typography.titleLarge,
        )
      }
      items(mostUsed, key = { "most_${it.packageName}" }) { app ->
        Card(
          colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
          shape = RoundedCornerShape(16.dp),
          modifier =
            Modifier.fillMaxWidth()
              .clip(RoundedCornerShape(16.dp))
              .clickable { onLaunchApp(app) },
        ) {
          Row(
            modifier = Modifier.fillMaxWidth().padding(12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            LazyAppIcon(
              packageName = app.packageName,
              label = app.label,
              appRepository = appRepository,
              size = 40.dp,
            )
            Text(
              app.label,
              style = MaterialTheme.typography.titleMedium,
              modifier = Modifier.weight(1f),
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = "${app.launchCount}×",
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.primary,
            )
          }
        }
      }
    }
  }
}
