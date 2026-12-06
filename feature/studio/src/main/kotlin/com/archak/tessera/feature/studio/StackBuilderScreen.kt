package com.archak.tessera.feature.studio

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.model.SmartContextRule
import com.archak.tessera.core.model.StackCardConfig
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.StackMode
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.feature.widgets.UniversalStackProvider

@Composable
fun StackBuilderScreen(
  stacks: List<StackConfig>,
  renderData: WidgetRenderData,
  onSaveStack: (StackConfig) -> Unit,
  onStatusMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var editingStack by remember(stacks) {
    mutableStateOf(stacks.firstOrNull() ?: UniversalStackProvider.defaultStack(0))
  }
  var showAddCardDialog by remember { mutableStateOf(false) }

  val activeCard = editingStack.cards.getOrNull(editingStack.activeIndex.coerceIn(0, (editingStack.cards.size - 1).coerceAtLeast(0)))

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(MdSpacing.sm),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
  ) {
    item {
      Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
        Text("Universal Smart Stack", style = MaterialTheme.typography.headlineMedium)
        Text(
          "Samsung One UI–style stack for ANY launcher. Combine up to 7 mixed widgets in a single slot.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (activeCard != null) {
      item {
        val bp = BuiltInBlueprints.findById(activeCard.blueprintId)
        BlueprintPreviewSurface(
          blueprint = bp,
          instance = WidgetInstance(
            appWidgetId = editingStack.appWidgetId,
            blueprintId = bp.id,
            category = bp.category,
            world = bp.world,
            shapeId = bp.containerShape,
          ),
          renderData = renderData,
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
          Text("Stack Interaction Mode", style = MaterialTheme.typography.titleSmall)
          Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
            StackMode.entries.forEach { mode ->
              FilterChip(
                selected = editingStack.mode == mode,
                onClick = {
                  val next = editingStack.copy(mode = mode)
                  editingStack = next
                  onSaveStack(next)
                },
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
              Text("Smart Context Auto-Promote", style = MaterialTheme.typography.bodyMedium)
              Text(
                "Auto-surfaces Media when playing, Battery when charging, or Agenda before meetings",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
            Switch(
              checked = editingStack.smartContextEnabled,
              onCheckedChange = { enabled ->
                val next = editingStack.copy(smartContextEnabled = enabled)
                editingStack = next
                onSaveStack(next)
              },
            )
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            OutlinedButton(
              onClick = { showAddCardDialog = true },
              enabled = editingStack.cards.size < 7,
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
            ) {
              Icon(Icons.Rounded.Add, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Add Card (${editingStack.cards.size}/7)")
            }
            Button(
              onClick = {
                val ok = WidgetPinHelper.requestPin(context, WidgetCategory.STACK)
                onStatusMessage(
                  if (ok) "Smart Stack pin prompt sent to launcher"
                  else "Add 'Tessera Smart Stack' from your launcher's widget picker",
                )
              },
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
            ) {
              Icon(Icons.Rounded.PushPin, contentDescription = null)
              Spacer(Modifier.width(6.dp))
              Text("Pin Stack")
            }
          }
        }
      }
    }

    itemsIndexed(editingStack.cards, key = { _, c -> c.cardId }) { index, card ->
      ElevatedCard(
        colors = CardDefaults.elevatedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        shape = MaterialTheme.shapes.large,
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f)) {
            Text("${index + 1}. ${card.label}", style = MaterialTheme.typography.titleSmall)
            Text(
              "${card.world.displayName} · ${card.contextRule.label}",
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
          IconButton(
            onClick = {
              if (index > 0) {
                val mutable = editingStack.cards.toMutableList()
                val item = mutable.removeAt(index)
                mutable.add(index - 1, item)
                val next = editingStack.copy(cards = mutable)
                editingStack = next
                onSaveStack(next)
              }
            },
            enabled = index > 0,
          ) {
            Icon(Icons.Rounded.ArrowUpward, contentDescription = "Move up")
          }
          IconButton(
            onClick = {
              if (index < editingStack.cards.lastIndex) {
                val mutable = editingStack.cards.toMutableList()
                val item = mutable.removeAt(index)
                mutable.add(index + 1, item)
                val next = editingStack.copy(cards = mutable)
                editingStack = next
                onSaveStack(next)
              }
            },
            enabled = index < editingStack.cards.lastIndex,
          ) {
            Icon(Icons.Rounded.ArrowDownward, contentDescription = "Move down")
          }
          IconButton(
            onClick = {
              if (editingStack.cards.size > 1) {
                val mutable = editingStack.cards.toMutableList().apply { removeAt(index) }
                val next = editingStack.copy(
                  cards = mutable,
                  activeIndex = editingStack.activeIndex.coerceAtMost(mutable.lastIndex),
                )
                editingStack = next
                onSaveStack(next)
              }
            },
            enabled = editingStack.cards.size > 1,
          ) {
            Icon(Icons.Rounded.Delete, contentDescription = "Remove card")
          }
        }
      }
    }
  }

  if (showAddCardDialog) {
    AlertDialog(
      onDismissRequest = { showAddCardDialog = false },
      title = { Text("Add Widget to Stack") },
      text = {
        LazyColumn(verticalArrangement = Arrangement.spacedBy(6.dp)) {
          itemsIndexed(BuiltInBlueprints.all) { _, bp ->
            TextButton(
              onClick = {
                val newCard = StackCardConfig(
                  cardId = "card_${System.currentTimeMillis()}",
                  blueprintId = bp.id,
                  category = bp.category,
                  world = bp.world,
                  label = bp.title,
                  contextRule = SmartContextRule.ALWAYS,
                  orderIndex = editingStack.cards.size,
                )
                val next = editingStack.copy(cards = editingStack.cards + newCard)
                editingStack = next
                onSaveStack(next)
                showAddCardDialog = false
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("${bp.title} (${bp.world.displayName})", modifier = Modifier.fillMaxWidth())
            }
          }
        }
      },
      confirmButton = {
        TextButton(onClick = { showAddCardDialog = false }) { Text("Cancel") }
      },
    )
  }
}
