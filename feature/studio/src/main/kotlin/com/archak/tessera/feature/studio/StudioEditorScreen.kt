package com.archak.tessera.feature.studio

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.FileOpen
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Save
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.blueprint.KwgtPresetInspector
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.ExpressiveShapeRegistry
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.designsystem.expressiveBounceClick
import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetColorPreset
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetWorld
import kotlinx.serialization.json.Json
import kotlin.math.roundToInt

private enum class StudioTab(val label: String) {
  STYLE("Style"),
  SHAPE("Shape"),
  TYPE("Type"),
  IMPORT("Import"),
}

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

  var activeTab by remember { mutableStateOf(StudioTab.STYLE) }
  var activeBlueprint by remember(initialBlueprint) { mutableStateOf(initialBlueprint) }
  var world by remember(initialBlueprint) { mutableStateOf(initialBlueprint.world) }
  var colorPreset by remember(initialBlueprint) { mutableStateOf(initialBlueprint.defaultColorPreset) }
  var shapeId by remember(initialBlueprint) { mutableStateOf(initialBlueprint.containerShape) }
  var usePolygon by remember(initialBlueprint) { mutableStateOf(initialBlueprint.usePolygonContainer) }
  var cornerRadiusDp by remember(initialBlueprint) { mutableFloatStateOf(24f) }
  var transparency by remember(initialBlueprint) { mutableFloatStateOf(0.94f) }
  var fontWeight by remember(initialBlueprint) { mutableIntStateOf(600) }
  var useDynamicColor by remember(initialBlueprint) { mutableStateOf(true) }
  var accentOverrideHex by remember(initialBlueprint) { mutableStateOf<String?>(null) }
  var highContrastScrim by remember(initialBlueprint) { mutableStateOf(initialBlueprint.showHighContrastScrim) }
  var backdrop by remember { mutableStateOf(WallpaperBackdrop.AUTO) }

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
        onStatusMessage("Imported '${report.presetName}' (${report.convertedModules} modules)")
      }.onFailure { err ->
        onStatusMessage("Import failed: ${err.message}")
      }
    }
  }

  val workingBlueprint = remember(activeBlueprint, world, colorPreset, shapeId, usePolygon, highContrastScrim) {
    activeBlueprint.copy(
      world = world,
      defaultColorPreset = colorPreset,
      containerShape = shapeId,
      usePolygonContainer = usePolygon,
      showHighContrastScrim = highContrastScrim,
    )
  }

  val previewInstance = remember(
    workingBlueprint,
    colorPreset,
    cornerRadiusDp,
    transparency,
    fontWeight,
    useDynamicColor,
    accentOverrideHex,
    highContrastScrim,
  ) {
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
      accentOverrideHex = accentOverrideHex,
      highContrastScrim = highContrastScrim,
      colorPreset = colorPreset,
    )
  }

  Column(
    modifier = modifier
      .fillMaxSize()
      .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
  ) {
    // Sticky Live Preview
    BlueprintPreviewSurface(
      blueprint = workingBlueprint,
      instance = previewInstance,
      renderData = renderData,
      backdrop = backdrop,
      maxPreviewHeightDp = 156,
    )

    // Backdrop Quick Toggle Row
    Row(
      modifier = Modifier.horizontalScroll(rememberScrollState()),
      horizontalArrangement = Arrangement.spacedBy(6.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Text("Backdrop:", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
      WallpaperBackdrop.entries.forEach { b ->
        FilterChip(
          selected = backdrop == b,
          onClick = { backdrop = b },
          label = { Text(b.label) },
        )
      }
    }

    // 4 Partitioned Control Tabs
    SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
      StudioTab.entries.forEachIndexed { idx, tab ->
        SegmentedButton(
          selected = activeTab == tab,
          onClick = { activeTab = tab },
          shape = SegmentedButtonDefaults.itemShape(index = idx, count = StudioTab.entries.size),
          label = { Text(tab.label, maxLines = 1) },
        )
      }
    }

    // Partitioned Panel Content
    OutlinedCard(
      colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
      border = BorderStroke(0.dp, MaterialTheme.colorScheme.surfaceContainerLow),
      shape = RoundedCornerShape(26.dp),
      modifier = Modifier
        .weight(1f)
        .fillMaxWidth(),
    ) {
      AnimatedContent(
        targetState = activeTab,
        transitionSpec = {
          fadeIn(M3ExpressiveMotion.fastEffects()) togetherWith fadeOut(M3ExpressiveMotion.fastEffects())
        },
        label = "studioTabContent",
      ) { tab ->
        when (tab) {
          StudioTab.STYLE -> Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(MdSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            Text("Aesthetic World", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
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

            Text("Color Harmony", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Row(
              modifier = Modifier.horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
            ) {
              WidgetColorPreset.entries.forEach { preset ->
                FilterChip(
                  selected = colorPreset == preset,
                  onClick = { colorPreset = preset },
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

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("Dynamic Wallpaper Color", style = MaterialTheme.typography.bodyMedium)
                Text("Adapts to Material You palette", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = useDynamicColor, onCheckedChange = { useDynamicColor = it })
            }

            Text("Quick Accent Override", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            val swatches = listOf(null to "Auto", "#3959B8" to "Cobalt", "#E5251A" to "Nothing", "#2A9D8F" to "Mint", "#D95F76" to "Coral", "#E89B2D" to "Amber")
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
              swatches.forEach { (hex, label) ->
                val isSelected = accentOverrideHex == hex
                val swatchColor = hex?.let { Color(android.graphics.Color.parseColor(it)) } ?: MaterialTheme.colorScheme.primary
                Box(
                  modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(swatchColor)
                    .border(
                      width = if (isSelected) 3.dp else 1.dp,
                      color = if (isSelected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.outlineVariant,
                      shape = CircleShape,
                    )
                    .expressiveBounceClick { accentOverrideHex = hex },
                  contentAlignment = Alignment.Center,
                ) {
                  if (hex == null) Text("A", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onPrimary)
                }
              }
            }
          }

          StudioTab.SHAPE -> Column(
            modifier = Modifier
              .fillMaxSize()
              .padding(MdSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Text("Clip to M3 Expressive Polygon", style = MaterialTheme.typography.bodyMedium)
              Switch(checked = usePolygon, onCheckedChange = { usePolygon = it })
            }

            Text("Corner Radius: ${cornerRadiusDp.roundToInt()}dp", style = MaterialTheme.typography.labelLarge)
            Slider(value = cornerRadiusDp, onValueChange = { cornerRadiusDp = it }, valueRange = 0f..40f)

            LazyVerticalGrid(
              columns = GridCells.Adaptive(72.dp),
              contentPadding = PaddingValues(vertical = 4.dp),
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
              modifier = Modifier.weight(1f),
            ) {
              items(ExpressiveShapeId.entries, key = { it.name }) { s ->
                val selected = shapeId == s
                val polygonShape = ExpressiveShapeRegistry.composeShape(s)
                Column(
                  horizontalAlignment = Alignment.CenterHorizontally,
                  modifier = Modifier
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                      if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceContainer,
                    )
                    .border(
                      width = if (selected) 1.5.dp else 1.dp,
                      color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant,
                      shape = RoundedCornerShape(14.dp),
                    )
                    .expressiveBounceClick {
                      shapeId = s
                      usePolygon = true
                    }
                    .padding(6.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .size(28.dp)
                      .clip(polygonShape)
                      .background(if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant),
                  )
                  Spacer(Modifier.height(4.dp))
                  Text(
                    text = s.label,
                    style = MaterialTheme.typography.labelSmall,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          StudioTab.TYPE -> Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(MdSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            Text("Display Font Weight: $fontWeight", style = MaterialTheme.typography.labelLarge)
            Slider(
              value = fontWeight.toFloat(),
              onValueChange = { fontWeight = (it / 100f).roundToInt() * 100 },
              valueRange = 200f..900f,
            )

            Text("Surface Opacity: ${(transparency * 100).roundToInt()}%", style = MaterialTheme.typography.labelLarge)
            Slider(value = transparency, onValueChange = { transparency = it }, valueRange = 0.25f..1f)

            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text("High-Contrast Wallpaper Scrim", style = MaterialTheme.typography.bodyMedium)
                Text("Improves legibility over bright wallpapers", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
              }
              Switch(checked = highContrastScrim, onCheckedChange = { highContrastScrim = it })
            }
          }

          StudioTab.IMPORT -> Column(
            modifier = Modifier
              .fillMaxSize()
              .verticalScroll(rememberScrollState())
              .padding(MdSpacing.sm),
            verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
          ) {
            Text("Import Custom Designs", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
            Text(
              "Load a .kwgt preset archive or edit the declarative WidgetBlueprint JSON directly.",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            OutlinedButton(
              onClick = { kwgtPicker.launch(arrayOf("*/*")) },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            ) {
              Icon(Icons.Rounded.FileOpen, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("Import .kwgt Archive")
            }
            OutlinedButton(
              onClick = {
                jsonDraft = json.encodeToString(WidgetBlueprint.serializer(), workingBlueprint)
                showJsonDialog = true
              },
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            ) {
              Icon(Icons.Rounded.Code, contentDescription = null)
              Spacer(Modifier.width(8.dp))
              Text("Edit Blueprint JSON")
            }
          }
        }
      }
    }

    // Sticky Bottom Action Bar
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
    ) {
      FilledTonalButton(
        onClick = {
          val custom = workingBlueprint.copy(
            id = if (workingBlueprint.id.startsWith("custom_")) workingBlueprint.id
            else "custom_${workingBlueprint.id}_${System.currentTimeMillis() % 10000}",
            title = if (workingBlueprint.title.endsWith("(Custom)")) workingBlueprint.title
            else "${workingBlueprint.title} (Custom)",
          )
          activeBlueprint = custom
          onSaveBlueprint(custom)
          onStatusMessage("Saved '${custom.title}' & refreshed home screen")
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp),
      ) {
        Icon(Icons.Rounded.Save, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Save")
      }
      Button(
        onClick = {
          val custom = workingBlueprint.copy(
            id = if (workingBlueprint.id.startsWith("custom_")) workingBlueprint.id
            else "custom_${workingBlueprint.id}_${System.currentTimeMillis() % 10000}",
          )
          onSaveBlueprint(custom)
          val ok = WidgetPinHelper.requestPin(
            context = context,
            category = custom.category,
            blueprintId = custom.id,
            colorPresetName = colorPreset.name,
          )
          onStatusMessage(
            if (ok) "Pin prompt sent for ${custom.title}"
            else "Use launcher widget picker → Tessera → ${custom.category.displayName}",
          )
        },
        modifier = Modifier
          .weight(1f)
          .height(48.dp),
      ) {
        Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
        Spacer(Modifier.width(6.dp))
        Text("Pin")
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
            onStatusMessage("Applied & saved '${parsed.title}'")
          }.onFailure {
            onStatusMessage("Invalid JSON: ${it.message}")
          }
        }) { Text("Apply") }
      },
      dismissButton = {
        TextButton(onClick = { showJsonDialog = false }) { Text("Close") }
      },
    )
  }
}
