package com.archak.tessera.feature.studio

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.data.GeocodingCity
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.model.AppThemeMode
import com.archak.tessera.core.sensors.BatteryAndBleRepository
import com.archak.tessera.core.sensors.CalendarAndTorchRepository
import com.archak.tessera.core.sensors.MediaBridgeService
import com.archak.tessera.core.sensors.ScreenTimeAndStepsRepository
import com.archak.tessera.feature.widgets.WeatherSyncWorker
import com.archak.tessera.feature.widgets.WidgetServiceLocator
import kotlinx.coroutines.launch

@Composable
fun PermissionsAndSettingsScreen(
  themeMode: AppThemeMode,
  dynamicColor: Boolean,
  onThemeModeChange: (AppThemeMode) -> Unit,
  onDynamicColorChange: (Boolean) -> Unit,
  onStatusMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val repo = remember { WidgetServiceLocator.repository(context) }
  val weatherClient = remember { WidgetServiceLocator.weatherClient() }

  var cityQuery by remember { mutableStateOf("") }
  var cityResults by remember { mutableStateOf<List<GeocodingCity>>(emptyList()) }

  val mediaGranted = MediaBridgeService.hasNotificationListenerAccess(context)
  val usageGranted = remember { ScreenTimeAndStepsRepository(context) }.hasUsageAccess()
  val stepsGranted = remember { ScreenTimeAndStepsRepository(context) }.hasActivityRecognitionPermission()
  val calendarGranted = remember { CalendarAndTorchRepository(context) }.hasCalendarPermission()
  val bleGranted = remember { BatteryAndBleRepository(context) }.hasBluetoothPermission()

  val runtimePermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    val anyGranted = results.values.any { it }
    onStatusMessage(if (anyGranted) "Permissions updated" else "Permission denied — widgets keep safe fallback")
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(MdSpacing.sm),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
  ) {
    item(key = "appearance_card") {
      OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(24.dp),
      ) {
        Column(
          modifier = Modifier.padding(MdSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          Text("Appearance", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AppThemeMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                selected = themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = AppThemeMode.entries.size),
                label = { Text(mode.label) },
              )
            }
          }
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text("Material You Dynamic Color", style = MaterialTheme.typography.bodyMedium)
              Text("Derives app colors from your wallpaper", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
            Switch(checked = dynamicColor, onCheckedChange = onDynamicColorChange)
          }
        }
      }
    }

    item(key = "weather_card") {
      OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(24.dp),
      ) {
        Column(
          modifier = Modifier.padding(MdSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          Text("Weather Location (Open-Meteo)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedTextField(
              value = cityQuery,
              onValueChange = { cityQuery = it },
              label = { Text("Search city") },
              singleLine = true,
              shape = RoundedCornerShape(16.dp),
              modifier = Modifier.weight(1f),
            )
            Button(
              onClick = {
                scope.launch {
                  cityResults = weatherClient.searchCities(cityQuery)
                  if (cityResults.isEmpty()) onStatusMessage("No cities matched '$cityQuery'")
                }
              },
              modifier = Modifier.height(52.dp),
            ) { Text("Find") }
          }
          cityResults.forEach { city ->
            FilledTonalButton(
              onClick = {
                scope.launch {
                  repo.setCityCoordinates(city.name, city.latitude, city.longitude)
                  WeatherSyncWorker.enqueueImmediate(context)
                  cityResults = emptyList()
                  onStatusMessage("Weather city set to ${city.name}; syncing…")
                }
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("${city.name}, ${city.admin1} ${city.country}")
            }
          }
        }
      }
    }

    item(key = "backup_card") {
      OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(24.dp),
      ) {
        Column(
          modifier = Modifier.padding(MdSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          Text("Backup & Restore", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
          Text(
            "Copy all custom blueprints and stacks as JSON.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            FilledTonalButton(
              onClick = {
                val bundle = repo.exportBackupJson()
                clipboard.setText(AnnotatedString(bundle))
                onStatusMessage("Backup JSON copied to clipboard")
              },
              modifier = Modifier.weight(1f),
            ) { Text("Copy Backup") }
            FilledTonalButton(
              onClick = {
                val clip = clipboard.getText()?.text.orEmpty()
                if (clip.isBlank()) {
                  onStatusMessage("Clipboard is empty")
                } else {
                  repo.restoreBackupJson(clip)
                    .onSuccess { count -> onStatusMessage("Restored $count items from backup") }
                    .onFailure { onStatusMessage("Invalid backup JSON") }
                }
              },
              modifier = Modifier.weight(1f),
            ) { Text("Restore Clipboard") }
          }
        }
      }
    }

    val rows = listOf(
      Triple("Notification Access (Media Deck)", mediaGranted) {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      },
      Triple("Usage Access (Screen Time)", usageGranted) {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      },
      Triple("Activity Recognition (Steps)", stepsGranted) {
        runtimePermLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
      },
      Triple("Calendar Access (At a Glance)", calendarGranted) {
        runtimePermLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
      },
      Triple("Bluetooth Connect (BLE Battery)", bleGranted) {
        runtimePermLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
      },
    )

    items(rows) { (title, granted, onGrant) ->
      OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLowest),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        shape = RoundedCornerShape(18.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(MdSpacing.sm),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall)
            Text(
              text = if (granted) "Connected" else "Optional · Tap to enable",
              style = MaterialTheme.typography.bodySmall,
              color = if (granted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          FilledTonalButton(onClick = onGrant) {
            Text(if (granted) "Manage" else "Enable")
          }
        }
      }
    }
  }
}
