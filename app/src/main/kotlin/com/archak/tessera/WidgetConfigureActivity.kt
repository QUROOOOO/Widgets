package com.archak.tessera

import android.app.Activity
import android.appwidget.AppWidgetManager
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.designsystem.TesseraTheme
import com.archak.tessera.core.designsystem.expressiveBounceClick
import com.archak.tessera.core.model.AppThemeMode
import com.archak.tessera.core.model.WidgetColorPreset
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.feature.widgets.WidgetServiceLocator
import com.archak.tessera.feature.widgets.WidgetUpdateDispatcher

/**
 * Launched when a user presses & holds any Tessera home-screen widget and taps Edit (reconfigurable).
 * Lets them instantly swap the widget's design or color harmony and apply it in place.
 */
class WidgetConfigureActivity : ComponentActivity() {

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    enableEdgeToEdge()

    val appWidgetId = intent?.extras?.getInt(
      AppWidgetManager.EXTRA_APPWIDGET_ID,
      AppWidgetManager.INVALID_APPWIDGET_ID,
    ) ?: AppWidgetManager.INVALID_APPWIDGET_ID

    // Cancel by default unless user taps Apply
    setResult(Activity.RESULT_CANCELED, Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId))

    if (appWidgetId == AppWidgetManager.INVALID_APPWIDGET_ID) {
      finish()
      return
    }

    val repo = WidgetServiceLocator.repository(this)
    val existing = repo.getWidgetInstance(appWidgetId)
    val candidates = BuiltInBlueprints.all

    setContent {
      val themeMode by repo.themeModeFlow.collectAsState(initial = AppThemeMode.SYSTEM)
      val dynamicColor by repo.dynamicColorEnabledFlow.collectAsState(initial = true)
      val darkTheme = when (themeMode) {
        AppThemeMode.SYSTEM -> isSystemInDarkTheme()
        AppThemeMode.LIGHT -> false
        AppThemeMode.DARK -> true
      }

      var selectedBp by remember {
        mutableStateOf(
          existing?.let { BuiltInBlueprints.findById(it.blueprintId) } ?: candidates.first(),
        )
      }
      var selectedPreset by remember {
        mutableStateOf(existing?.colorPreset ?: selectedBp.defaultColorPreset)
      }

      TesseraTheme(darkTheme = darkTheme, dynamicColor = dynamicColor) {
        Surface(
          color = MaterialTheme.colorScheme.surface,
          modifier = Modifier.fillMaxSize(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(horizontal = 20.dp, vertical = 32.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Quick Edit Widget", style = MaterialTheme.typography.headlineSmall)
              TextButton(onClick = { finish() }) { Text("Cancel") }
            }

            Text("Color Harmony", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              WidgetColorPreset.entries.forEach { preset ->
                FilterChip(
                  selected = selectedPreset == preset,
                  onClick = { selectedPreset = preset },
                  shape = RoundedCornerShape(if (selectedPreset == preset) 12.dp else 22.dp),
                  leadingIcon = {
                    Box(
                      modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(Color(preset.accentHex)),
                    )
                  },
                  label = { Text(preset.displayName) },
                )
              }
            }

            Text("Design", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
            LazyColumn(
              modifier = Modifier.weight(1f),
              contentPadding = PaddingValues(vertical = 4.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              items(candidates, key = { it.id }) { bp ->
                val active = selectedBp.id == bp.id
                Surface(
                  color = if (active) MaterialTheme.colorScheme.primaryContainer
                  else MaterialTheme.colorScheme.surfaceContainerLow,
                  shape = RoundedCornerShape(18.dp),
                  modifier = Modifier
                    .fillMaxWidth()
                    .expressiveBounceClick { selectedBp = bp },
                ) {
                  Column(modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)) {
                    Text(
                      bp.title,
                      style = MaterialTheme.typography.titleMedium,
                      fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                      color = if (active) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurface,
                    )
                    Text(
                      "${bp.category.displayName} · ${bp.defaultSize.label}",
                      style = MaterialTheme.typography.bodySmall,
                      color = if (active) MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f)
                      else MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                  }
                }
              }
            }

            Button(
              onClick = {
                repo.saveWidgetInstance(
                  WidgetInstance(
                    appWidgetId = appWidgetId,
                    blueprintId = selectedBp.id,
                    category = selectedBp.category,
                    world = selectedBp.world,
                    shapeId = selectedBp.containerShape,
                    colorPreset = selectedPreset,
                  ),
                )
                WidgetUpdateDispatcher.refreshAll(this@WidgetConfigureActivity)
                setResult(
                  Activity.RESULT_OK,
                  Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId),
                )
                finish()
              },
              shape = RoundedCornerShape(24.dp),
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            ) {
              Text("Apply to Widget")
            }
            Spacer(Modifier.height(8.dp))
          }
        }
      }
    }
  }
}
