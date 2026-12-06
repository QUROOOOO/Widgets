package com.archak.tessera.feature.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.blueprint.KwgtPresetInspector
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetWorld
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

@Composable
fun StudioEditorScreen(
  initialBlueprint: WidgetBlueprint,
  renderData: WidgetRenderData,
  onSaveBlueprint: (WidgetBlueprint) -> Unit,
  onStatusMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val json = remember { Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true } }

  var activeBlueprint by remember(initialBlueprint) { mutableStateOf(initialBlueprint) }
  var world by remember(initialBlueprint) { mutableStateOf(initialBlueprint.world) }
  var shapeId by remember(initialBlueprint) { mutableStateOf(initialBlueprint.containerShape) }
  var usePolygon by remember(initialBlueprint) { mutableStateOf(initialBlueprint.usePolygonContainer) }
  var cornerRadiusDp by remember(initialBlueprint) { mutableFloatStateOf(24f) }
  var transparency by remember(initialBlueprint) { mutableFloatStateOf(0.94f) }
  var fontWeight by remember(initialBlueprint) { mutableIntStateOf(600) }
  var useDynamicColor by remember(initialBlueprint) { mutableStateOf(true) }
  var highContrastScrim by remember(initialBlueprint) { mutableStateOf(initialBlueprint.showHighContrastScrim) }
  var backdrop by remember { mutableStateOf(WallpaperBackdrop.AURORA) }

  var showJsonDialog by remember { mutableStateOf(false) }
  var jsonDraft by remember { mutableStateOf("") }

  val kwgtPicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
    if (uri != null) {
      runCatching {
        context.contentResolver.openInputStream(uri)?.use { stream ->
          KwgtPresetInspector.inspectArchive(stream).getOrThrow()
        } ?: error("Cannot open file")
      }.onSuccess { report ->
        activeBlueprint = report.blueprint
        world = report.blueprint.world
        shapeId = report.blueprint.containerShape
        onSaveBlueprint(report.blueprint)
        onStatusMessage("Imported '${report.presetName}' (${report.convertedModules} modules, ${report.discoveredGlobals} globals)")
      }.onFailure { err ->
        onStatusMessage("Import failed: ${err.message}")
      }
    }
  }

  val workingBlueprint = remember(activeBlueprint, world, shapeId, usePolygon, highContrastScrim) {
    activeBlueprint.copy(
      world = world,
      containerShape = shapeId,
      usePolygonContainer = usePolygon,
      showHighContrastScrim = highContrastScrim,
    )
  }

  val previewInstance = remember(workingBlueprint, cornerRadiusDp, transparency, fontWeight, useDynamicColor, highContrastScrim) {
    WidgetInstance(
      appWidgetId = -1,
      blueprintId = workingBlueprint.id,
      category = workingBlueprint.category,
      world = workingBlueprint.world,
      shapeId = workingBlueprint.containerShape,
      cornerRadiusDp = cornerRadiusDp,
      transparency = transparency,
      fontWeight = fontWeight,
      useDynamicColor = useDynamicColor,
      highContrastScrim = highContrastScrim,
    )
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(MdSpacing.sm),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
        Text("Blueprint Studio", style = MaterialTheme.typography.headlineMedium)
        Text(
          "Tune M3 Expressive shapes, variable weights, dynamic Monet, or import a .kwgt / JSON design.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    item {
      BlueprintPreviewSurface(
        blueprint = workingBlueprint,
        instance = previewInstance,
        renderData = renderData,
        backdrop = backdrop,
      )
    }

    item {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
      ) {
        OutlinedButton(
          onClick = { kwgtPicker.launch(arrayOf("*/*")) },
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Icon(Icons.Rounded.FileOpen, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("Import .kwgt")
        }
        OutlinedButton(
          onClick = {
            jsonDraft = json.encodeToString(WidgetBlueprint.serializer(), workingBlueprint)
            showJsonDialog = true
          },
          modifier = Modifier
            .weight(1f)
            .height(48.dp),
        ) {
          Icon(Icons.Rounded.Code, contentDescription = null)
          Spacer(Modifier.width(6.dp))
          Text("JSON DSL")
        }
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
          Text("Aesthetic World", style = MaterialTheme.typography.titleSmall)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            WidgetWorld.entries.forEach { w ->
              FilterChip(
                selected = world == w,
                onClick = { world = w },
                label = { Text(w.displayName) },
              )
            }
          }

          Text("M3 Expressive Shape (35 Polygons)", style = MaterialTheme.typography.titleSmall)
          Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            ExpressiveShapeId.entries.forEach { s ->
              FilterChip(
                selected = shapeId == s,
                onClick = {
                  shapeId = s
                  usePolygon = true
                },
                label = { Text(s.label) },
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Clip Container to Polygon", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = usePolygon, onCheckedChange = { usePolygon = it })
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("Dynamic Wallpaper Color (Monet)", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = useDynamicColor, onCheckedChange = { useDynamicColor = it })
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Text("High-Contrast Scrim", style = MaterialTheme.typography.bodyMedium)
            Switch(checked = highContrastScrim, onCheckedChange = { highContrastScrim = it })
          }

          Text("Corner Radius: ${cornerRadiusDp.roundToInt()}dp", style = MaterialTheme.typography.labelLarge)
          Slider(value = cornerRadiusDp, onValueChange = { cornerRadiusDp = it }, valueRange = 0f..40f)

          Text("Opacity: ${(transparency * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
          Slider(value = transparency, onValueChange = { transparency = it }, valueRange = 0.25f..1f)

          Text("Display Font Weight: $fontWeight", style = MaterialTheme.typography.labelLarge)
          Slider(
            value = fontWeight.toFloat(),
            onValueChange = { fontWeight = (it / 100f).roundToInt() * 100 },
            valueRange = 200f..900f,
          )

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            FilledTonalButton(
              onClick = {
                val custom = workingBlueprint.copy(
                  id = "custom_${workingBlueprint.id}_${System.currentTimeMillis() % 1000}",
                  title = "${workingBlueprint.title} (Custom)",
                )
                onSaveBlueprint(custom)
                onStatusMessage("Saved '${custom.title}' to your Gallery")
              },
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
            ) {
              Icon(Icons.Rounded.Save, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Save Preset")
            }
            Button(
              onClick = {
                val ok = WidgetPinHelper.requestPin(context, workingBlueprint.category)
                onStatusMessage(
                  if (ok) "Pin prompt sent for ${workingBlueprint.title}"
                  else "Use launcher widget picker to pin ${workingBlueprint.category.displayName}",
                )
              },
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
            ) {
              Icon(Icons.Rounded.PushPin, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Pin")
            }
          }
        }
      }
    }
  }

  if (showJsonDialog) {
    AlertDialog(
      onDismissRequest = { showJsonDialog = false },
      title = { Text("WidgetBlueprint JSON") },
      text = {
        OutlinedTextField(
          value = jsonDraft,
          onValueChange = { jsonDraft = it },
          modifier = Modifier
            .fillMaxWidth()
            .height(260.dp),
          textStyle = MaterialTheme.typography.bodySmall,
        )
      },
      confirmButton = {
        TextButton(onClick = {
          runCatching {
            json.decodeFromString(WidgetBlueprint.serializer(), jsonDraft)
          }.onSuccess { parsed ->
            activeBlueprint = parsed
            world = parsed.world
            shapeId = parsed.containerShape
            onSaveBlueprint(parsed)
            showJsonDialog = false
            onStatusMessage("Applied & saved JSON blueprint '${parsed.title}'")
          }.onFailure {
            onStatusMessage("Invalid Blueprint JSON: ${it.message}")
          }
        }) { Text("Apply JSON") }
      },
      dismissButton = {
        TextButton(onClick = { showJsonDialog = false }) { Text("Close") }
      },
    )
  }
}
