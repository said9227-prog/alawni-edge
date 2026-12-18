package com.example.ui.screens

import android.Manifest
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.filled.BatteryChargingFull
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Layers
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.ui.viewmodel.PermissionStatus

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun WelcomeScreen(
  isArabic: Boolean,
  onGetStarted: () -> Unit,
  onSkipToHome: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 16.dp),
    verticalArrangement = Arrangement.spacedBy(18.dp),
  ) {
    // Hero Banner Card
    Box(
      modifier =
        Modifier.fillMaxWidth()
          .height(210.dp)
          .clip(RoundedCornerShape(24.dp))
    ) {
      Image(
        painter = painterResource(id = R.drawable.img_edge_hero_banner_1797576696129),
        contentDescription = stringResource(R.string.app_name),
        contentScale = ContentScale.Crop,
        modifier = Modifier.fillMaxSize(),
      )
      Box(
        modifier =
          Modifier.fillMaxSize()
            .background(
              Brush.verticalGradient(
                colors = listOf(Color(0x330B1120), Color(0xDD0B1120)),
              )
            )
            .padding(20.dp),
        contentAlignment = Alignment.BottomStart,
      ) {
        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = if (isArabic) "العوني إيدج • ALAWNI EDGE" else "ALAWNI EDGE • العوني إيدج",
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
          )
          Text(
            text = stringResource(R.string.welcome_title),
            style = MaterialTheme.typography.headlineMedium,
            color = Color.White,
          )
        }
      }
    }

    Text(
      text = stringResource(R.string.welcome_desc),
      style = MaterialTheme.typography.bodyLarge,
      color = MaterialTheme.colorScheme.onSurfaceVariant,
    )

    FlowRow(
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AssistChip(
        onClick = {},
        leadingIcon = { Icon(Icons.Default.Speed, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text(stringResource(R.string.welcome_pill_lightweight)) },
      )
      AssistChip(
        onClick = {},
        leadingIcon = { Icon(Icons.Default.Shield, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text(stringResource(R.string.welcome_pill_offline)) },
      )
      AssistChip(
        onClick = {},
        leadingIcon = { Icon(Icons.Default.Tune, contentDescription = null, modifier = Modifier.size(18.dp)) },
        label = { Text(stringResource(R.string.welcome_pill_profiles)) },
      )
    }

    Spacer(Modifier.height(8.dp))

    Button(
      onClick = onGetStarted,
      modifier = Modifier.fillMaxWidth().height(54.dp).testTag("welcome_get_started_btn"),
    ) {
      Text(stringResource(R.string.btn_get_started))
      Spacer(Modifier.size(8.dp))
      Icon(Icons.AutoMirrored.Filled.ArrowForward, contentDescription = null)
    }

    OutlinedButton(
      onClick = onSkipToHome,
      modifier = Modifier.fillMaxWidth().height(50.dp).testTag("welcome_skip_btn"),
    ) {
      Text(stringResource(R.string.btn_skip_to_home))
    }
  }
}

@Composable
fun PermissionsScreen(
  permissions: PermissionStatus,
  onRefresh: () -> Unit,
  onContinue: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current

  val notifLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefresh()
    }
  val contactsLauncher =
    rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {
      onRefresh()
    }

  Column(
    modifier =
      modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    Text(
      text = stringResource(R.string.screen_permissions),
      style = MaterialTheme.typography.headlineMedium,
    )

    PermissionCard(
      icon = Icons.Default.Layers,
      title = stringResource(R.string.perm_overlay_title),
      description = stringResource(R.string.perm_overlay_desc),
      granted = permissions.overlayGranted,
      required = true,
      actionLabel = stringResource(R.string.btn_open_settings),
      testTag = "perm_overlay_btn",
      onAction = {
        val intent =
          Intent(
            Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
            Uri.parse("package:${context.packageName}"),
          )
        runCatching { context.startActivity(intent) }
      },
    )

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
      PermissionCard(
        icon = Icons.Default.Notifications,
        title = stringResource(R.string.perm_notif_title),
        description = stringResource(R.string.perm_notif_desc),
        granted = permissions.notificationsGranted,
        required = false,
        actionLabel = stringResource(R.string.btn_grant),
        testTag = "perm_notif_btn",
        onAction = { notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
      )
    }

    PermissionCard(
      icon = Icons.Default.Contacts,
      title = stringResource(R.string.perm_contacts_title),
      description = stringResource(R.string.perm_contacts_desc),
      granted = permissions.contactsGranted,
      required = false,
      actionLabel = stringResource(R.string.btn_grant),
      testTag = "perm_contacts_btn",
      onAction = { contactsLauncher.launch(Manifest.permission.READ_CONTACTS) },
    )

    PermissionCard(
      icon = Icons.Default.BatteryChargingFull,
      title = stringResource(R.string.perm_battery_title),
      description = stringResource(R.string.perm_battery_desc),
      granted = permissions.batteryOptimizationIgnored,
      required = false,
      actionLabel = stringResource(R.string.btn_open_settings),
      testTag = "perm_battery_btn",
      onAction = {
        val intent = Intent(Settings.ACTION_IGNORE_BATTERY_OPTIMIZATION_SETTINGS)
        runCatching { context.startActivity(intent) }
      },
    )

    Spacer(Modifier.height(6.dp))

    Button(
      onClick = onContinue,
      modifier = Modifier.fillMaxWidth().height(52.dp).testTag("permissions_continue_btn"),
    ) {
      Text(stringResource(R.string.btn_continue))
    }
  }
}

@Composable
private fun PermissionCard(
  icon: ImageVector,
  title: String,
  description: String,
  granted: Boolean,
  required: Boolean,
  actionLabel: String,
  testTag: String,
  onAction: () -> Unit,
) {
  Card(
    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
    shape = RoundedCornerShape(18.dp),
    modifier = Modifier.fillMaxWidth(),
  ) {
    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = MaterialTheme.colorScheme.primaryContainer,
          modifier = Modifier.size(42.dp),
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = icon,
              contentDescription = null,
              tint = MaterialTheme.colorScheme.onPrimaryContainer,
            )
          }
        }
        Column(modifier = Modifier.weight(1f)) {
          Text(title, style = MaterialTheme.typography.titleMedium)
          Text(
            text =
              when {
                granted -> stringResource(R.string.status_granted)
                required -> stringResource(R.string.status_needed)
                else -> stringResource(R.string.status_optional)
              },
            style = MaterialTheme.typography.labelMedium,
            color =
              if (granted) MaterialTheme.colorScheme.tertiary
              else if (required) MaterialTheme.colorScheme.error
              else MaterialTheme.colorScheme.primary,
            fontWeight = FontWeight.SemiBold,
          )
        }
        if (granted) {
          Icon(
            imageVector = Icons.Default.CheckCircle,
            contentDescription = stringResource(R.string.status_granted),
            tint = MaterialTheme.colorScheme.tertiary,
          )
        } else {
          FilledTonalButton(onClick = onAction, modifier = Modifier.testTag(testTag)) {
            Text(actionLabel)
          }
        }
      }
      Text(
        text = description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}
