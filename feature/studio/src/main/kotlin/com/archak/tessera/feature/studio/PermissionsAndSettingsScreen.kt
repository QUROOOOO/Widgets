package com.archak.tessera.feature.studio

import android.Manifest
import android.content.Intent
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.data.GeocodingCity
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.sensors.BatteryAndBleRepository
import com.archak.tessera.core.sensors.CalendarAndTorchRepository
import com.archak.tessera.core.sensors.MediaBridgeService
import com.archak.tessera.core.sensors.ScreenTimeAndStepsRepository
import com.archak.tessera.feature.widgets.WeatherSyncWorker
import com.archak.tessera.feature.widgets.WidgetServiceLocator
import kotlinx.coroutines.launch

@Composable
fun PermissionsAndSettingsScreen(
  onStatusMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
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
    onStatusMessage(if (anyGranted) "Permissions updated" else "Permission denied — widgets stay in graceful fallback")
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(MdSpacing.sm),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
        Text("Data & Permissions", style = MaterialTheme.typography.headlineMedium)
        Text(
          "Zero forced popups. Grant only the sensors your pinned widgets need.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        shape = MaterialTheme.shapes.extraLarge,
      ) {
        Column(
          modifier = Modifier.padding(MdSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          Text("Weather City (Open-Meteo · Free, No Key)", style = MaterialTheme.typography.titleMedium)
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
                  onStatusMessage("Weather city set to ${city.name} (${city.country}); syncing…")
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

    val rows = listOf(
      Triple("Notification Access (Media Deck)", mediaGranted) {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      },
      Triple("Usage Access (Screen Time Bento)", usageGranted) {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      },
      Triple("Activity Recognition (Steps Burst)", stepsGranted) {
        runtimePermLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
      },
      Triple("Calendar Access (At a Glance & Agenda)", calendarGranted) {
        runtimePermLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
      },
      Triple("Bluetooth Connect (BLE Battery 0x180F)", bleGranted) {
        runtimePermLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
      },
    )

    items(rows) { (title, granted, onGrant) ->
      ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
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
