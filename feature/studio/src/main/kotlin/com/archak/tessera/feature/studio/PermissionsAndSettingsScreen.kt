package com.archak.tessera.feature.studio

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.provider.Settings
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.alpha
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.BarChart
import androidx.compose.material.icons.rounded.Bluetooth
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.CloudDownload
import androidx.compose.material.icons.rounded.CloudUpload
import androidx.compose.material.icons.rounded.DirectionsWalk
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.LocationOn
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.data.GeocodingCity
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.designsystem.expressiveBounceClick
import com.archak.tessera.core.model.AppThemeMode
import com.archak.tessera.core.sensors.BatteryAndBleRepository
import com.archak.tessera.core.sensors.CalendarAndTorchRepository
import com.archak.tessera.core.sensors.MediaBridgeService
import com.archak.tessera.core.sensors.ScreenTimeAndStepsRepository
import com.archak.tessera.feature.widgets.WeatherSyncWorker
import com.archak.tessera.feature.widgets.WidgetServiceLocator
import kotlinx.coroutines.launch

private data class PermissionEntry(
  val title: String,
  val subtitle: String,
  val icon: ImageVector,
  val containerTint: Color,
  val iconTint: Color,
  val granted: Boolean,
  val onClick: () -> Unit,
)

/**
 * Borderless Google Pixel / Material 3 Expressive Settings screen.
 * Uses pure tonal surface layering (surface -> surfaceContainerLow -> primary/secondary/tertiary)
 * and grouped 28dp outer / 4dp inner corner geometry with ZERO harsh box outlines.
 */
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
  @Suppress("DEPRECATION")
  val clipboard = LocalClipboardManager.current
  val scope = rememberCoroutineScope()
  val repo = remember { WidgetServiceLocator.repository(context) }
  val weatherClient = remember { WidgetServiceLocator.weatherClient() }

  var cityQuery by remember { mutableStateOf("") }
  var cityResults by remember { mutableStateOf<List<GeocodingCity>>(emptyList()) }
  var refreshTick by remember { mutableIntStateOf(0) }
  val lifecycleOwner = LocalLifecycleOwner.current
  DisposableEffect(lifecycleOwner) {
    val obs = LifecycleEventObserver { _, event ->
      if (event == Lifecycle.Event.ON_RESUME) refreshTick++
    }
    lifecycleOwner.lifecycle.addObserver(obs)
    onDispose { lifecycleOwner.lifecycle.removeObserver(obs) }
  }

  val openAppPermissionSettings = {
    context.startActivity(
      Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
        data = Uri.fromParts("package", context.packageName, null)
        addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
      },
    )
  }

  val mediaGranted = remember(refreshTick) { MediaBridgeService.hasNotificationListenerAccess(context) }
  val usageGranted = remember(refreshTick) { ScreenTimeAndStepsRepository(context).hasUsageAccess() }
  val stepsGranted = remember(refreshTick) { ScreenTimeAndStepsRepository(context).hasActivityRecognitionPermission() }
  val calendarGranted = remember(refreshTick) { CalendarAndTorchRepository(context).hasCalendarPermission() }
  val bleGranted = remember(refreshTick) { BatteryAndBleRepository(context).hasBluetoothPermission() }
  val dndGranted = remember(refreshTick) {
    (context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)
      ?.isNotificationPolicyAccessGranted == true
  }

  val runtimePermLauncher = rememberLauncherForActivityResult(
    ActivityResultContracts.RequestMultiplePermissions(),
  ) { results ->
    refreshTick++
    val anyGranted = results.values.any { it }
    onStatusMessage(if (anyGranted) "Permissions updated" else "Permission denied — widgets stay safe")
  }

  // Disabled permissions first, Enabled permissions moved cleanly to the bottom
  val permissions = listOf(
    PermissionEntry(
      title = "Media & Music",
      subtitle = if (mediaGranted) "Enabled · Tap to manage or turn off" else "Allow notification access",
      icon = Icons.Rounded.MusicNote,
      containerTint = MaterialTheme.colorScheme.primaryContainer,
      iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
      granted = mediaGranted,
      onClick = {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      },
    ),
    PermissionEntry(
      title = "Screen Time",
      subtitle = if (usageGranted) "Enabled · Tap to manage or turn off" else "Allow usage access",
      icon = Icons.Rounded.BarChart,
      containerTint = MaterialTheme.colorScheme.tertiaryContainer,
      iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
      granted = usageGranted,
      onClick = {
        context.startActivity(Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      },
    ),
    PermissionEntry(
      title = "Steps & Activity",
      subtitle = if (stepsGranted) "Enabled · Tap to manage or turn off" else "Allow activity recognition",
      icon = Icons.Rounded.DirectionsWalk,
      containerTint = MaterialTheme.colorScheme.secondaryContainer,
      iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
      granted = stepsGranted,
      onClick = {
        if (stepsGranted) openAppPermissionSettings()
        else runtimePermLauncher.launch(arrayOf(Manifest.permission.ACTIVITY_RECOGNITION))
      },
    ),
    PermissionEntry(
      title = "Calendar Events",
      subtitle = if (calendarGranted) "Enabled · Tap to manage or turn off" else "Allow calendar access",
      icon = Icons.Rounded.CalendarMonth,
      containerTint = MaterialTheme.colorScheme.primaryContainer,
      iconTint = MaterialTheme.colorScheme.onPrimaryContainer,
      granted = calendarGranted,
      onClick = {
        if (calendarGranted) openAppPermissionSettings()
        else runtimePermLauncher.launch(arrayOf(Manifest.permission.READ_CALENDAR))
      },
    ),
    PermissionEntry(
      title = "Bluetooth Battery",
      subtitle = if (bleGranted) "Enabled · Tap to manage or turn off" else "Allow nearby devices",
      icon = Icons.Rounded.Bluetooth,
      containerTint = MaterialTheme.colorScheme.secondaryContainer,
      iconTint = MaterialTheme.colorScheme.onSecondaryContainer,
      granted = bleGranted,
      onClick = {
        if (bleGranted) openAppPermissionSettings()
        else runtimePermLauncher.launch(arrayOf(Manifest.permission.BLUETOOTH_CONNECT))
      },
    ),
    PermissionEntry(
      title = "DND & Ringer",
      subtitle = if (dndGranted) "Enabled · Tap to manage or turn off" else "Allow Do Not Disturb access",
      icon = Icons.Rounded.DoNotDisturbOn,
      containerTint = MaterialTheme.colorScheme.tertiaryContainer,
      iconTint = MaterialTheme.colorScheme.onTertiaryContainer,
      granted = dndGranted,
      onClick = {
        context.startActivity(Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
      },
    ),
  ).sortedBy { if (it.granted) 1 else 0 }

  LazyColumn(
    modifier = modifier
      .fillMaxSize()
      .background(MaterialTheme.colorScheme.surface),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(22.dp),
  ) {
    // 1. Appearance — tonal borderless grouped section
    item(key = "section_appearance") {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SettingsSectionLabel("Appearance")

        // Theme Mode pill switcher
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
              TonalIconBadge(
                icon = Icons.Rounded.Palette,
                bg = MaterialTheme.colorScheme.primaryContainer,
                tint = MaterialTheme.colorScheme.onPrimaryContainer,
              )
              Text("Theme", style = MaterialTheme.typography.titleMedium)
            }
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              AppThemeMode.entries.forEach { mode ->
                val selected = themeMode == mode
                val bg by animateColorAsState(
                  targetValue = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceContainerHigh,
                  animationSpec = M3ExpressiveMotion.fastEffects(),
                  label = "themeModeBg",
                )
                val fg = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                val corner by animateDpAsState(
                  targetValue = if (selected) 14.dp else 22.dp,
                  animationSpec = M3ExpressiveMotion.fastSpatial(),
                  label = "themeModeCorner",
                )
                Surface(
                  color = bg,
                  shape = RoundedCornerShape(corner),
                  modifier = Modifier
                    .weight(1f)
                    .height(42.dp)
                    .expressiveBounceClick(pressedScale = 0.94f) { onThemeModeChange(mode) },
                ) {
                  Box(contentAlignment = Alignment.Center) {
                    Text(mode.label, style = MaterialTheme.typography.labelLarge, color = fg)
                  }
                }
              }
            }
          }
        }

        // Dynamic Color toggle
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(horizontal = 18.dp, vertical = 14.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
              Text("Dynamic wallpaper colors", style = MaterialTheme.typography.titleMedium)
              Text(
                "Turn off to use Tessera’s curated Pixel palette",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Spacer(Modifier.width(12.dp))
            Switch(checked = dynamicColor, onCheckedChange = onDynamicColorChange)
          }
        }
      }
    }

    // 2. Weather Location — clean borderless pill search
    item(key = "section_weather") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionLabel("Weather Location")
        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerLow,
          shape = RoundedCornerShape(26.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              TextField(
                value = cityQuery,
                onValueChange = { cityQuery = it },
                placeholder = { Text("Search city…") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(22.dp),
                colors = TextFieldDefaults.colors(
                  focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                  focusedIndicatorColor = Color.Transparent,
                  unfocusedIndicatorColor = Color.Transparent,
                ),
                modifier = Modifier.weight(1f),
              )
              Button(
                onClick = {
                  scope.launch {
                    cityResults = weatherClient.searchCities(cityQuery)
                    if (cityResults.isEmpty()) onStatusMessage("No cities matched '$cityQuery'")
                  }
                },
                shape = RoundedCornerShape(22.dp),
                modifier = Modifier.height(52.dp),
              ) { Text("Find") }
            }

            cityResults.forEach { city ->
              Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(18.dp),
                modifier = Modifier
                  .fillMaxWidth()
                  .expressiveBounceClick {
                    scope.launch {
                      repo.setCityCoordinates(city.name, city.latitude, city.longitude)
                      WeatherSyncWorker.enqueueImmediate(context)
                      cityResults = emptyList()
                      cityQuery = ""
                      onStatusMessage("City set to ${city.name}")
                    }
                  },
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  Icon(
                    Icons.Rounded.LocationOn,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    "${city.name}, ${city.admin1} ${city.country}",
                    style = MaterialTheme.typography.bodyMedium,
                  )
                }
              }
            }
          }
        }
      }
    }

    // 3. Connected Data & Permissions — borderless M3 Expressive grouped stack
    item(key = "section_permissions") {
      Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        SettingsSectionLabel("Connected Data")
        permissions.forEachIndexed { idx, entry ->
          val shape = when {
            permissions.size == 1 -> RoundedCornerShape(26.dp)
            idx == 0 -> RoundedCornerShape(topStart = 26.dp, topEnd = 26.dp, bottomStart = 6.dp, bottomEnd = 6.dp)
            idx == permissions.lastIndex -> RoundedCornerShape(topStart = 6.dp, topEnd = 6.dp, bottomStart = 26.dp, bottomEnd = 26.dp)
            else -> RoundedCornerShape(6.dp)
          }
          Surface(
            color = if (entry.granted) MaterialTheme.colorScheme.surfaceContainer else MaterialTheme.colorScheme.surfaceContainerLow,
            shape = shape,
            modifier = Modifier
              .fillMaxWidth()
              .alpha(if (entry.granted) 0.62f else 1f)
              .expressiveBounceClick(pressedScale = 0.98f) { entry.onClick() },
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 14.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(14.dp),
            ) {
              TonalIconBadge(
                icon = entry.icon,
                bg = if (entry.granted) MaterialTheme.colorScheme.surfaceContainerHighest else entry.containerTint,
                tint = if (entry.granted) MaterialTheme.colorScheme.onSurfaceVariant else entry.iconTint,
              )
              Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                  entry.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = if (entry.granted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                )
                Text(
                  text = entry.subtitle,
                  style = MaterialTheme.typography.bodySmall,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
              if (entry.granted) {
                Surface(
                  color = MaterialTheme.colorScheme.surfaceContainerHighest,
                  shape = RoundedCornerShape(50),
                ) {
                  Text(
                    text = "Enabled",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                  )
                }
              } else {
                Icon(
                  Icons.Rounded.ChevronRight,
                  contentDescription = "Enable",
                  tint = MaterialTheme.colorScheme.onSurfaceVariant,
                  modifier = Modifier.size(22.dp),
                )
              }
            }
          }
        }
      }
    }

    // 4. Backup & Restore — clean side-by-side tonal buttons
    item(key = "section_backup") {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        SettingsSectionLabel("Backup & Restore")
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          FilledTonalButton(
            onClick = {
              val bundle = repo.exportBackupJson()
              clipboard.setText(AnnotatedString(bundle))
              onStatusMessage("Backup JSON copied")
            },
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .weight(1f)
              .height(50.dp),
          ) {
            Icon(Icons.Rounded.CloudUpload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Copy Backup")
          }
          FilledTonalButton(
            onClick = {
              val clip = clipboard.getText()?.text.orEmpty()
              if (clip.isBlank()) {
                onStatusMessage("Clipboard is empty")
              } else {
                repo.restoreBackupJson(clip)
                  .onSuccess { count -> onStatusMessage("Restored $count items") }
                  .onFailure { onStatusMessage("Invalid backup JSON") }
              }
            },
            shape = RoundedCornerShape(22.dp),
            modifier = Modifier
              .weight(1f)
              .height(50.dp),
          ) {
            Icon(Icons.Rounded.CloudDownload, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(8.dp))
            Text("Restore")
          }
        }
      }
    }

    item(key = "settings_bottom_spacer") {
      Spacer(Modifier.height(16.dp))
    }
  }
}

@Composable
private fun SettingsSectionLabel(text: String) {
  Text(
    text = text,
    style = MaterialTheme.typography.labelLarge,
    fontWeight = FontWeight.Bold,
    color = MaterialTheme.colorScheme.primary,
    modifier = Modifier.padding(start = 12.dp, bottom = 6.dp),
  )
}

@Composable
private fun TonalIconBadge(
  icon: ImageVector,
  bg: Color,
  tint: Color,
) {
  Box(
    modifier = Modifier
      .size(40.dp)
      .clip(CircleShape)
      .background(bg),
    contentAlignment = Alignment.Center,
  ) {
    Icon(
      imageVector = icon,
      contentDescription = null,
      tint = tint,
      modifier = Modifier.size(20.dp),
    )
  }
}
