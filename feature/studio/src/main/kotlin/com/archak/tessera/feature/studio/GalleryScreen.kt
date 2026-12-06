package com.archak.tessera.feature.studio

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetWorld

@Composable
fun GalleryScreen(
  customBlueprints: List<WidgetBlueprint>,
  renderData: WidgetRenderData,
  onOpenInStudio: (WidgetBlueprint) -> Unit,
  onPinMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var selectedWorld by remember { mutableStateOf<WidgetWorld?>(null) }
  var backdrop by remember { mutableStateOf(WallpaperBackdrop.AURORA) }

  val allBlueprints = remember(customBlueprints, selectedWorld) {
    val combined = customBlueprints + BuiltInBlueprints.all
    if (selectedWorld == null) combined else combined.filter { it.world == selectedWorld }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(MdSpacing.sm),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
        Text(
          text = "Widget Packs",
          style = MaterialTheme.typography.headlineMedium,
        )
        Text(
          text = "Pixel Ambient, M3 Expressive, Nothing Dot-Matrix, Minimal & Retro — live rendered.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          FilterChip(
            selected = selectedWorld == null,
            onClick = { selectedWorld = null },
            label = { Text("All (${customBlueprints.size + BuiltInBlueprints.all.size})") },
          )
          WidgetWorld.entries.forEach { world ->
            FilterChip(
              selected = selectedWorld == world,
              onClick = { selectedWorld = if (selectedWorld == world) null else world },
              label = { Text(world.displayName) },
            )
          }
        }

        Row(
          horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Backdrop:",
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          WallpaperBackdrop.entries.forEach { b ->
            FilterChip(
              selected = backdrop == b,
              onClick = { backdrop = b },
              label = { Text(b.label) },
            )
          }
        }
      }
    }

    items(allBlueprints, key = { it.id }) { bp ->
      val previewInstance = remember(bp) {
        WidgetInstance(
          appWidgetId = -1,
          blueprintId = bp.id,
          category = bp.category,
          world = bp.world,
          shapeId = bp.containerShape,
        )
      }
      ElevatedCard(
        colors = CardDefaults.elevatedCardColors(
          containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
        ),
        shape = MaterialTheme.shapes.extraLarge,
      ) {
        Column(
          modifier = Modifier.padding(MdSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Column(modifier = Modifier.weight(1f)) {
              Text(text = bp.title, style = MaterialTheme.typography.titleMedium)
              Text(
                text = "${bp.world.displayName} · ${bp.defaultSize.label}",
                style = MaterialTheme.typography.labelMedium,
                color = MaterialTheme.colorScheme.primary,
              )
            }
          }
          Text(
            text = bp.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          BlueprintPreviewSurface(
            blueprint = bp,
            instance = previewInstance,
            renderData = renderData,
            backdrop = backdrop,
          )
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            FilledTonalButton(
              onClick = { onOpenInStudio(bp) },
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
            ) {
              Icon(Icons.Rounded.Edit, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Customize")
            }
            Button(
              onClick = {
                val ok = WidgetPinHelper.requestPin(context, bp.category)
                onPinMessage(
                  if (ok) "Pin prompt sent to launcher for ${bp.title}"
                  else "Add '${bp.category.displayName}' from your launcher's widget picker",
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
}
