package com.archak.tessera.feature.studio

import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.ArrowDownward
import androidx.compose.material.icons.rounded.ArrowUpward
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.model.SmartContextRule
import com.archak.tessera.core.model.StackCardConfig
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.StackMode
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetColorPreset
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.feature.widgets.UniversalStackProvider

@Composable
fun StackBuilderScreen(
  stacks: List<StackConfig>,
  renderData: WidgetRenderData,
  onSaveStack: (StackConfig) -> Unit,
  onStatusMessage: (String) -> Unit,
  customBlueprints: List<WidgetBlueprint> = emptyList(),
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val allBlueprints = remember(customBlueprints) { customBlueprints + BuiltInBlueprints.all }
  var editingStack by remember(stacks) {
    mutableStateOf(stacks.firstOrNull { it.appWidgetId == 0 } ?: stacks.firstOrNull() ?: UniversalStackProvider.defaultStack(0))
  }
  var showAddCardDialog by remember { mutableStateOf(false) }

  val pagerState = rememberPagerState(pageCount = { editingStack.cards.size.coerceAtLeast(1) })

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
  ) {
    item(key = "stack_header") {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text("Smart Stacks", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        Text(
          "Swipe to preview cards. Mix up to 7 widgets inside one home-screen slot.",
          style = MaterialTheme.typography.bodySmall,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    if (editingStack.cards.isNotEmpty()) {
      item(key = "stack_pager") {
        Column(
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          HorizontalPager(
            state = pagerState,
            pageSpacing = 12.dp,
            modifier = Modifier.fillMaxWidth(),
          ) { page ->
            val card = editingStack.cards[page]
            val bp = remember(card.blueprintId, allBlueprints) {
              allBlueprints.firstOrNull { it.id == card.blueprintId } ?: BuiltInBlueprints.findById(card.blueprintId)
            }
            val instance = remember(editingStack.appWidgetId, bp, card.colorPreset) {
              WidgetInstance(
                appWidgetId = editingStack.appWidgetId,
                blueprintId = bp.id,
                category = bp.category,
                world = bp.world,
                shapeId = bp.containerShape,
                colorPreset = card.colorPreset,
              )
            }
            BlueprintPreviewSurface(
              blueprint = bp,
              instance = instance,
              renderData = renderData,
              maxPreviewHeightDp = 160,
            )
          }

          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            editingStack.cards.indices.forEach { idx ->
              val active = pagerState.currentPage == idx
              val pillWidth by animateDpAsState(
                targetValue = if (active) 20.dp else 7.dp,
                animationSpec = M3ExpressiveMotion.fastSpatial(),
                label = "stackDotWidth",
              )
              Box(
                modifier = Modifier
                  .height(7.dp)
                  .width(pillWidth)
                  .clip(CircleShape)
                  .background(
                    if (active) MaterialTheme.colorScheme.primary
                    else MaterialTheme.colorScheme.outlineVariant,
                  ),
              )
            }
          }
        }
      }
    }

    item(key = "stack_controls") {
      OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(0.dp, MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(26.dp),
      ) {
        Column(
          modifier = Modifier.padding(MdSpacing.sm),
          verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          Text("Home-Screen Interaction", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            StackMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                selected = editingStack.mode == mode,
                onClick = {
                  val next = editingStack.copy(mode = mode)
                  editingStack = next
                  onSaveStack(next)
                },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = StackMode.entries.size),
                label = { Text(if (mode == StackMode.ROLODEX_SWIPE) "Vertical Swipe" else "Flipper + Dots") },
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
                "Auto-surfaces Media, Charging, or Agenda when active",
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
              Text("Add (${editingStack.cards.size}/7)")
            }
            Button(
              onClick = {
                val ok = WidgetPinHelper.requestPin(context, WidgetCategory.STACK)
                onStatusMessage(
                  if (ok) "Smart Stack pin prompt sent"
                  else "Add 'Tessera Smart Stack' from your launcher widget picker",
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
      OutlinedCard(
        colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        border = BorderStroke(0.dp, MaterialTheme.colorScheme.surfaceContainerLow),
        shape = RoundedCornerShape(20.dp),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text("${index + 1}. ${card.label}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
              TextButton(
                onClick = {
                  val rules = SmartContextRule.entries
                  val nextRule = rules[(rules.indexOf(card.contextRule) + 1) % rules.size]
                  val mutable = editingStack.cards.toMutableList()
                  mutable[index] = card.copy(contextRule = nextRule)
                  val next = editingStack.copy(cards = mutable)
                  editingStack = next
                  onSaveStack(next)
                },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
              ) {
                Text(card.contextRule.label, style = MaterialTheme.typography.labelSmall)
              }
              TextButton(
                onClick = {
                  val presets = WidgetColorPreset.entries
                  val nextPreset = presets[(presets.indexOf(card.colorPreset) + 1) % presets.size]
                  val mutable = editingStack.cards.toMutableList()
                  mutable[index] = card.copy(colorPreset = nextPreset)
                  val next = editingStack.copy(cards = mutable)
                  editingStack = next
                  onSaveStack(next)
                },
                contentPadding = PaddingValues(horizontal = 6.dp, vertical = 0.dp),
              ) {
                Text(card.colorPreset.displayName, style = MaterialTheme.typography.labelSmall)
              }
            }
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
        LazyColumn(verticalArrangement = Arrangement.spacedBy(4.dp)) {
          itemsIndexed(allBlueprints) { _, bp ->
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
                  colorPreset = bp.defaultColorPreset,
                )
                val next = editingStack.copy(cards = editingStack.cards + newCard)
                editingStack = next
                onSaveStack(next)
                showAddCardDialog = false
              },
              modifier = Modifier.fillMaxWidth(),
            ) {
              Text("${bp.title} · ${bp.defaultColorPreset.displayName}", modifier = Modifier.fillMaxWidth())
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
