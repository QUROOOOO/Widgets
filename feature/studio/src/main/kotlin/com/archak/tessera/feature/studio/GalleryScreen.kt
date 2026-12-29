package com.archak.tessera.feature.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.designsystem.TesseraBrandFontFamily
import com.archak.tessera.core.designsystem.expressiveBounceClick
import com.archak.tessera.core.model.AppThemeMode
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetColorPreset
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetWorld

private enum class ThemeFilter(val label: String) {
  ALL("All Themes"),
  M3_EXPRESSIVE("Material 3 Expressive"),
  NOTHING_UI("Nothing UI"),
}

private enum class CollectionFilter(val label: String) {
  ALL("All"),
  FAVORITES("Favorites"),
  CUSTOM("Custom"),
}

private enum class WidgetTypeTab(val label: String) {
  ALL("All"),
  CLOCK("Clock"),
  WEATHER("Weather"),
  MUSIC("Music"),
  CALENDAR("Calendar"),
  TOOLS("Tools"),
  BATTERY("Battery"),
  NOTES("Notes"),
  EVENTS("Events"),
  HABITS("Habits"),
  STEPS("Steps"),
  FOCUS("Focus"),
  SCREEN_TIME("Screen Time"),
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun GalleryScreen(
  customBlueprints: List<WidgetBlueprint>,
  favoriteIds: Set<String>,
  renderData: WidgetRenderData,
  onToggleFavorite: (String) -> Unit,
  onOpenInStudio: (WidgetBlueprint) -> Unit,
  onPinMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
  onOpenSettings: () -> Unit = {},
  themeMode: AppThemeMode = AppThemeMode.SYSTEM,
  onThemeModeChange: (AppThemeMode) -> Unit = {},
) {
  val context = LocalContext.current
  var themeFilter by remember { mutableStateOf(ThemeFilter.ALL) }
  var collectionFilter by remember { mutableStateOf(CollectionFilter.ALL) }
  var selectedType by remember { mutableStateOf(WidgetTypeTab.ALL) }
  var showFilterSheet by remember { mutableStateOf(false) }
  var detailBlueprint by remember { mutableStateOf<WidgetBlueprint?>(null) }

  val activeFilterCount = (if (themeFilter != ThemeFilter.ALL) 1 else 0) +
    (if (collectionFilter != CollectionFilter.ALL) 1 else 0)

  val filteredBlueprints = remember(
    customBlueprints,
    favoriteIds,
    themeFilter,
    collectionFilter,
    selectedType,
  ) {
    val pool = when (collectionFilter) {
      CollectionFilter.ALL -> customBlueprints + BuiltInBlueprints.all
      CollectionFilter.FAVORITES -> (customBlueprints + BuiltInBlueprints.all).filter { it.id in favoriteIds }
      CollectionFilter.CUSTOM -> customBlueprints
    }

    pool.filter { bp ->
      val matchesTheme = when (themeFilter) {
        ThemeFilter.ALL -> true
        ThemeFilter.M3_EXPRESSIVE -> bp.world != WidgetWorld.NOTHING_DOT_MATRIX
        ThemeFilter.NOTHING_UI -> bp.world == WidgetWorld.NOTHING_DOT_MATRIX
      }
      val matchesType = when (selectedType) {
        WidgetTypeTab.ALL -> true
        WidgetTypeTab.CLOCK -> bp.category == WidgetCategory.CLOCK
        WidgetTypeTab.WEATHER -> bp.category == WidgetCategory.WEATHER
        WidgetTypeTab.MUSIC -> bp.category == WidgetCategory.MEDIA
        WidgetTypeTab.CALENDAR -> bp.category == WidgetCategory.AGENDA_NOTES &&
          (bp.title.contains("calendar", true) || bp.title.contains("split", true) || bp.title.contains("agenda", true))
        WidgetTypeTab.EVENTS -> bp.category == WidgetCategory.AT_A_GLANCE ||
          (bp.category == WidgetCategory.AGENDA_NOTES && bp.title.contains("agenda", true))
        WidgetTypeTab.NOTES -> bp.category == WidgetCategory.AGENDA_NOTES &&
          (bp.title.contains("note", true) || bp.title.contains("quote", true) || bp.id.contains("note"))
        WidgetTypeTab.TOOLS -> bp.category == WidgetCategory.PHOTO_CONTROLS
        WidgetTypeTab.BATTERY -> bp.category == WidgetCategory.BATTERY
        WidgetTypeTab.HABITS -> bp.category == WidgetCategory.HABITS
        WidgetTypeTab.STEPS -> bp.category == WidgetCategory.STEPS
        WidgetTypeTab.FOCUS -> bp.category == WidgetCategory.FOCUS_TIMER
        WidgetTypeTab.SCREEN_TIME -> bp.category == WidgetCategory.SCREEN_TIME
      }
      matchesTheme && matchesType
    }
  }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    // 1. Top Row: Wide airy Pixel "Tessera" + bouncy rotating Settings Icon
    item(key = "home_header") {
      var gearSpun by remember { mutableStateOf(false) }
      val gearRotation by animateFloatAsState(
        targetValue = if (gearSpun) 60f else 0f,
        animationSpec = M3ExpressiveMotion.fastSpatial(),
        label = "settingsGearSpin",
      )
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(top = 8.dp, bottom = 4.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tessera",
          fontFamily = TesseraBrandFontFamily,
          fontWeight = FontWeight.Medium,
          fontSize = 26.sp,
          letterSpacing = 2.6.sp,
          color = MaterialTheme.colorScheme.onSurface,
        )

        Surface(
          color = MaterialTheme.colorScheme.surfaceContainerHigh,
          shape = CircleShape,
          modifier = Modifier
            .size(44.dp)
            .expressiveBounceClick(pressedScale = 0.88f) {
              gearSpun = !gearSpun
              onOpenSettings()
            },
        ) {
          Box(contentAlignment = Alignment.Center) {
            Icon(
              imageVector = Icons.Rounded.Settings,
              contentDescription = "Settings",
              tint = MaterialTheme.colorScheme.onSurface,
              modifier = Modifier
                .size(22.dp)
                .graphicsLayer { rotationZ = gearRotation },
            )
          }
        }
      }
    }

    // 2. Compact Filter Trigger Row (small & clearly visible, expands to sheet)
    item(key = "compact_filter_row") {
      val filterCorner by animateDpAsState(
        targetValue = if (showFilterSheet || activeFilterCount > 0) 12.dp else 22.dp,
        animationSpec = M3ExpressiveMotion.fastSpatial(),
        label = "filterPillCorner",
      )
      val filterBg by animateColorAsState(
        targetValue = if (activeFilterCount > 0) MaterialTheme.colorScheme.primaryContainer
        else MaterialTheme.colorScheme.surfaceContainerHigh,
        animationSpec = M3ExpressiveMotion.fastEffects(),
        label = "filterPillBg",
      )
      val filterFg = if (activeFilterCount > 0) MaterialTheme.colorScheme.onPrimaryContainer
      else MaterialTheme.colorScheme.onSurface

      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Surface(
          color = filterBg,
          shape = RoundedCornerShape(filterCorner),
          modifier = Modifier
            .height(36.dp)
            .expressiveBounceClick(pressedScale = 0.93f) { showFilterSheet = true },
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.Tune,
              contentDescription = "Filters",
              tint = filterFg,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = if (activeFilterCount > 0) "Filter · $activeFilterCount" else "Filter",
              style = MaterialTheme.typography.labelLarge,
              color = filterFg,
            )
          }
        }

        if (themeFilter != ThemeFilter.ALL) {
          ActiveMiniPill(
            text = if (themeFilter == ThemeFilter.M3_EXPRESSIVE) "M3 Expressive" else "Nothing UI",
            onClear = { themeFilter = ThemeFilter.ALL },
          )
        }
        if (collectionFilter != CollectionFilter.ALL) {
          ActiveMiniPill(
            text = collectionFilter.label,
            onClear = { collectionFilter = CollectionFilter.ALL },
          )
        }

        Spacer(Modifier.weight(1f))

        Text(
          text = "${filteredBlueprints.size}",
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    }

    // 3. Horizontally Scrollable Widget Type Bar (M3 Expressive morphing chips)
    item(key = "widget_type_strip") {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        WidgetTypeTab.entries.forEach { tab ->
          val selected = selectedType == tab
          val corner by animateDpAsState(
            targetValue = if (selected) 12.dp else 22.dp,
            animationSpec = M3ExpressiveMotion.fastSpatial(),
            label = "typeChipCorner",
          )
          FilterChip(
            selected = selected,
            onClick = { selectedType = tab },
            shape = RoundedCornerShape(corner),
            colors = FilterChipDefaults.filterChipColors(
              containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
              selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
              labelColor = MaterialTheme.colorScheme.onSurfaceVariant,
              selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
            ),
            border = null,
            label = {
              Text(
                text = tab.label,
                maxLines = 1,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            },
          )
        }
      }
    }

    // 4. Pure Widget-Only Feed (ZERO cards, ZERO titles, ZERO clutter!)
    if (filteredBlueprints.isEmpty()) {
      item(key = "empty_state") {
        Column(
          modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 48.dp, horizontal = 24.dp),
          horizontalAlignment = Alignment.CenterHorizontally,
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = when (collectionFilter) {
              CollectionFilter.CUSTOM -> "No custom widgets yet"
              CollectionFilter.FAVORITES -> "No favorites yet"
              CollectionFilter.ALL -> "No matching widgets"
            },
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Text(
            text = if (collectionFilter == CollectionFilter.FAVORITES) {
              "Tap any widget and hit the heart to save it here."
            } else {
              "Try switching the theme or widget type filter."
            },
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
          if (activeFilterCount > 0 || selectedType != WidgetTypeTab.ALL) {
            TextButton(onClick = {
              themeFilter = ThemeFilter.ALL
              collectionFilter = CollectionFilter.ALL
              selectedType = WidgetTypeTab.ALL
            }) {
              Text("Reset filters")
            }
          }
        }
      }
    } else {
      items(
        items = filteredBlueprints,
        key = { it.id },
        contentType = { "widget_design" },
      ) { bp ->
        val previewInstance = remember(bp) {
          WidgetInstance(
            appWidgetId = -1,
            blueprintId = bp.id,
            category = bp.category,
            world = bp.world,
            shapeId = bp.containerShape,
            colorPreset = bp.defaultColorPreset,
          )
        }

        Box(
          modifier = Modifier
            .fillMaxWidth()
            .animateItem(
              fadeInSpec = M3ExpressiveMotion.fastEffects(),
              placementSpec = M3ExpressiveMotion.defaultSpatial(),
              fadeOutSpec = M3ExpressiveMotion.fastEffects(),
            )
            .padding(vertical = 4.dp)
            .expressiveBounceClick(pressedScale = 0.95f) {
              detailBlueprint = bp
            },
          contentAlignment = Alignment.Center,
        ) {
          BlueprintPreviewSurface(
            blueprint = bp,
            instance = previewInstance,
            renderData = renderData,
            showBackdrop = false,
          )
        }
      }
    }

    item(key = "bottom_spacer") {
      Spacer(Modifier.height(16.dp))
    }
  }

  // Compact Filter Bottom Sheet (Themes + Collection + Appearance)
  if (showFilterSheet) {
    ModalBottomSheet(
      onDismissRequest = { showFilterSheet = false },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 20.dp)
          .padding(bottom = 28.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text("Filter Widgets", style = MaterialTheme.typography.headlineSmall)
          if (activeFilterCount > 0) {
            TextButton(onClick = {
              themeFilter = ThemeFilter.ALL
              collectionFilter = CollectionFilter.ALL
            }) { Text("Clear all") }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Theme", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
          FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            ThemeFilter.entries.forEach { tf ->
              val sel = themeFilter == tf
              val corner by animateDpAsState(
                targetValue = if (sel) 12.dp else 22.dp,
                animationSpec = M3ExpressiveMotion.fastSpatial(),
                label = "themeChipCorner",
              )
              FilterChip(
                selected = sel,
                onClick = { themeFilter = tf },
                shape = RoundedCornerShape(corner),
                label = { Text(tf.label) },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Collection", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            CollectionFilter.entries.forEachIndexed { idx, cf ->
              SegmentedButton(
                selected = collectionFilter == cf,
                onClick = { collectionFilter = cf },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = CollectionFilter.entries.size),
                label = { Text(cf.label, maxLines = 1) },
              )
            }
          }
        }

        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          Text("Appearance", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
          SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
            AppThemeMode.entries.forEachIndexed { idx, mode ->
              SegmentedButton(
                selected = themeMode == mode,
                onClick = { onThemeModeChange(mode) },
                shape = SegmentedButtonDefaults.itemShape(index = idx, count = AppThemeMode.entries.size),
                label = { Text(mode.label, maxLines = 1) },
              )
            }
          }
        }

        Button(
          onClick = { showFilterSheet = false },
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        ) {
          Text("Show ${filteredBlueprints.size} widgets")
        }
      }
    }
  }

  // Widget Detail & Apply Bottom Sheet
  detailBlueprint?.let { bp ->
    var chosenSize by remember(bp) { mutableStateOf(bp.defaultSize) }
    var chosenPreset by remember(bp) { mutableStateOf(bp.defaultColorPreset) }
    val sizedBp = remember(bp, chosenSize, chosenPreset) {
      bp.copy(defaultSize = chosenSize, defaultColorPreset = chosenPreset)
    }
    val sizedInstance = remember(sizedBp) {
      WidgetInstance(
        appWidgetId = -1,
        blueprintId = sizedBp.id,
        category = sizedBp.category,
        world = sizedBp.world,
        shapeId = sizedBp.containerShape,
        colorPreset = sizedBp.defaultColorPreset,
      )
    }
    val isFav = bp.id in favoriteIds
    val favScale by animateFloatAsState(
      targetValue = if (isFav) 1.18f else 1f,
      animationSpec = M3ExpressiveMotion.fastSpatial(),
      label = "sheetFavHeartScale",
    )

    ModalBottomSheet(
      onDismissRequest = { detailBlueprint = null },
      sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
      containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = MdSpacing.md)
          .padding(bottom = MdSpacing.lg),
        verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            bp.title,
            style = MaterialTheme.typography.headlineSmall,
            modifier = Modifier.weight(1f),
          )
          IconButton(onClick = { onToggleFavorite(bp.id) }) {
            Icon(
              imageVector = if (isFav) Icons.Rounded.Favorite else Icons.Rounded.FavoriteBorder,
              contentDescription = if (isFav) "Remove from favorites" else "Save to favorites",
              tint = if (isFav) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
              modifier = Modifier.graphicsLayer {
                scaleX = favScale
                scaleY = favScale
              },
            )
          }
        }
        Text(bp.subtitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

        BlueprintPreviewSurface(
          blueprint = sizedBp,
          instance = sizedInstance,
          renderData = renderData,
          maxPreviewHeightDp = 190,
        )

        Text("Color Harmony", style = MaterialTheme.typography.labelLarge)
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          WidgetColorPreset.entries.forEach { preset ->
            val sel = chosenPreset == preset
            val corner by animateDpAsState(
              targetValue = if (sel) 12.dp else 22.dp,
              animationSpec = M3ExpressiveMotion.fastSpatial(),
              label = "presetChipCorner",
            )
            FilterChip(
              selected = sel,
              onClick = { chosenPreset = preset },
              shape = RoundedCornerShape(corner),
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

        Text(
          if (bp.supportedSizes.size <= 1) "Supported Size (1:1 Locked)" else "Preview Size",
          style = MaterialTheme.typography.labelLarge,
        )
        Row(horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
          bp.supportedSizes.forEach { sz ->
            val sel = chosenSize == sz
            val corner by animateDpAsState(
              targetValue = if (sel) 12.dp else 22.dp,
              animationSpec = M3ExpressiveMotion.fastSpatial(),
              label = "sizeChipCorner",
            )
            FilterChip(
              selected = sel,
              onClick = { chosenSize = sz },
              shape = RoundedCornerShape(corner),
              label = { Text(sz.label) },
            )
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          FilledTonalButton(
            onClick = {
              detailBlueprint = null
              onOpenInStudio(sizedBp)
            },
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .weight(1f)
              .height(50.dp),
          ) {
            Icon(Icons.Rounded.Edit, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Customize")
          }
          Button(
            onClick = {
              val ok = WidgetPinHelper.requestPin(
                context = context,
                category = bp.category,
                blueprintId = sizedBp.id,
                colorPresetName = chosenPreset.name,
              )
              detailBlueprint = null
              onPinMessage(
                if (ok) "Pin prompt sent for ${bp.title}"
                else "Open your launcher's Widget Picker → Tessera → ${bp.category.displayName}",
              )
            },
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .weight(1f)
              .height(50.dp),
          ) {
            Icon(Icons.Rounded.PushPin, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(Modifier.width(6.dp))
            Text("Pin Widget")
          }
        }
      }
    }
  }
}

@Composable
private fun ActiveMiniPill(
  text: String,
  onClear: () -> Unit,
) {
  Surface(
    color = MaterialTheme.colorScheme.secondaryContainer,
    shape = RoundedCornerShape(50),
    modifier = Modifier
      .height(30.dp)
      .expressiveBounceClick(pressedScale = 0.92f) { onClear() },
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = text,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.onSecondaryContainer,
      )
      Icon(
        imageVector = Icons.Rounded.Close,
        contentDescription = "Clear $text",
        tint = MaterialTheme.colorScheme.onSecondaryContainer,
        modifier = Modifier.size(13.dp),
      )
    }
  }
}
