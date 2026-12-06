package com.archak.tessera.feature.studio

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.archak.tessera.core.model.WidgetColorPreset
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.Button
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedCard
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.designsystem.MdSpacing
import com.archak.tessera.core.designsystem.expressiveBounceClick
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetSizeBucket
import com.archak.tessera.core.model.WidgetWorld
import kotlin.math.absoluteValue

private enum class ExplorePartition(val label: String) {
  ALL("All"),
  FAVORITES("Favorites"),
  CUSTOM("My Custom"),
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun GalleryScreen(
  customBlueprints: List<WidgetBlueprint>,
  favoriteIds: Set<String>,
  renderData: WidgetRenderData,
  onToggleFavorite: (String) -> Unit,
  onOpenInStudio: (WidgetBlueprint) -> Unit,
  onPinMessage: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  var searchQuery by remember { mutableStateOf("") }
  var partition by remember { mutableStateOf(ExplorePartition.ALL) }
  var selectedWorld by remember { mutableStateOf<WidgetWorld?>(null) }
  var selectedCategory by remember { mutableStateOf<WidgetCategory?>(null) }
  var detailBlueprint by remember { mutableStateOf<WidgetBlueprint?>(null) }

  val filteredBlueprints = remember(
    customBlueprints,
    favoriteIds,
    searchQuery,
    partition,
    selectedWorld,
    selectedCategory,
  ) {
    val base = when (partition) {
      ExplorePartition.ALL -> customBlueprints + BuiltInBlueprints.all
      ExplorePartition.FAVORITES -> (customBlueprints + BuiltInBlueprints.all).filter { it.id in favoriteIds }
      ExplorePartition.CUSTOM -> customBlueprints
    }
    base.filter { bp ->
      val matchesWorld = selectedWorld == null || bp.world == selectedWorld
      val matchesCat = selectedCategory == null || bp.category == selectedCategory
      val matchesQuery = searchQuery.isBlank() ||
        bp.title.contains(searchQuery, ignoreCase = true) ||
        bp.world.displayName.contains(searchQuery, ignoreCase = true) ||
        bp.category.displayName.contains(searchQuery, ignoreCase = true)
      matchesWorld && matchesCat && matchesQuery
    }
  }

  val featuredWorlds = remember {
    listOf(
      WidgetWorld.MATERIAL_EXPRESSIVE,
      WidgetWorld.PIXEL_AMBIENT,
      WidgetWorld.NOTHING_DOT_MATRIX,
      WidgetWorld.RETRO_DECK,
      WidgetWorld.PASTEL_FEAST,
    )
  }
  val pagerState = rememberPagerState { featuredWorlds.size }

  LazyColumn(
    modifier = modifier.fillMaxSize(),
    contentPadding = PaddingValues(horizontal = MdSpacing.sm, vertical = MdSpacing.xs),
    verticalArrangement = Arrangement.spacedBy(MdSpacing.sm),
  ) {
    // 1. Live Search Bar
    item(key = "search_bar") {
      OutlinedTextField(
        value = searchQuery,
        onValueChange = { searchQuery = it },
        placeholder = { Text("Search widgets, worlds…", maxLines = 1) },
        leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = null) },
        trailingIcon = {
          if (searchQuery.isNotEmpty()) {
            IconButton(onClick = { searchQuery = "" }) {
              Icon(Icons.Rounded.Close, contentDescription = "Clear search")
            }
          }
        },
        singleLine = true,
        shape = RoundedCornerShape(28.dp),
        colors = OutlinedTextFieldDefaults.colors(
          focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
          unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
          focusedBorderColor = MaterialTheme.colorScheme.primary,
          unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
        ),
        modifier = Modifier.fillMaxWidth(),
      )
    }

    // 2. Hero M3 Expressive Spotlight Carousel
    item(key = "hero_carousel") {
      Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
        Text(
          text = "Design Worlds",
          style = MaterialTheme.typography.titleMedium,
          fontWeight = FontWeight.SemiBold,
        )
        HorizontalPager(
          state = pagerState,
          contentPadding = PaddingValues(end = 48.dp),
          pageSpacing = 12.dp,
        ) { page ->
          val world = featuredWorlds[page]
          val isSelected = selectedWorld == world
          val worldPreset = when (world) {
            WidgetWorld.MATERIAL_EXPRESSIVE -> WidgetColorPreset.SAGE_PINE
            WidgetWorld.PIXEL_AMBIENT -> WidgetColorPreset.SKY_NAVY
            WidgetWorld.NOTHING_DOT_MATRIX -> WidgetColorPreset.NOTHING_TRITONE
            WidgetWorld.PASTEL_FEAST -> WidgetColorPreset.ROSE_BERRY
            WidgetWorld.RETRO_DECK -> WidgetColorPreset.HONEY_ESPRESSO
            WidgetWorld.GLASS_BENTO -> WidgetColorPreset.LAVENDER_PLUM
            WidgetWorld.MINIMAL_EDITORIAL -> WidgetColorPreset.PEACH_MAHOGANY
            else -> WidgetColorPreset.DYNAMIC_MONET
          }
          val pageOffset = ((pagerState.currentPage - page) + pagerState.currentPageOffsetFraction).absoluteValue
          val scale = lerp(0.93f, 1f, 1f - pageOffset.coerceIn(0f, 1f))
          val baseTint = Color(worldPreset.containerHex).copy(alpha = 0.35f)
          val cardColor by animateColorAsState(
            targetValue = if (isSelected) Color(worldPreset.containerHex) else MaterialTheme.colorScheme.surfaceContainerHigh,
            animationSpec = M3ExpressiveMotion.defaultEffects(),
            label = "worldCardColor",
          )
          val textColor = if (isSelected) Color(worldPreset.previewHex) else MaterialTheme.colorScheme.onSurface

          OutlinedCard(
            colors = CardDefaults.outlinedCardColors(containerColor = cardColor),
            border = BorderStroke(
              width = if (isSelected) 2.dp else 1.dp,
              color = if (isSelected) Color(worldPreset.accentHex) else Color(worldPreset.accentHex).copy(alpha = 0.45f),
            ),
            shape = RoundedCornerShape(24.dp),
            modifier = Modifier
              .fillMaxWidth()
              .graphicsLayer {
                scaleX = scale
                scaleY = scale
              }
              .expressiveBounceClick {
                selectedWorld = if (selectedWorld == world) null else world
              },
          ) {
            Column(
              modifier = Modifier
                .background(if (isSelected) Color.Transparent else baseTint)
                .padding(MdSpacing.sm),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = world.displayName,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.Bold,
                  color = textColor,
                )
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                  Box(Modifier.size(10.dp).clip(CircleShape).background(Color(worldPreset.accentHex)))
                  Box(Modifier.size(10.dp).clip(CircleShape).background(Color(worldPreset.containerHex)))
                  Box(Modifier.size(10.dp).clip(CircleShape).background(Color(worldPreset.previewHex)))
                }
              }
              Text(
                text = world.tagline,
                style = MaterialTheme.typography.bodySmall,
                color = textColor.copy(alpha = 0.85f),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
              )
            }
          }
        }
      }
    }

    // 3. Partition Segmented Control + Category Chips
    item(key = "filters") {
      Column(verticalArrangement = Arrangement.spacedBy(MdSpacing.xs)) {
        SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
          ExplorePartition.entries.forEachIndexed { idx, part ->
            SegmentedButton(
              selected = partition == part,
              onClick = { partition = part },
              shape = SegmentedButtonDefaults.itemShape(index = idx, count = ExplorePartition.entries.size),
              label = { Text(part.label, maxLines = 1) },
            )
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(MdSpacing.xs),
        ) {
          FilterChip(
            selected = selectedCategory == null,
            onClick = { selectedCategory = null },
            label = { Text("All Types") },
          )
          WidgetCategory.entries.filter { it != WidgetCategory.STACK }.forEach { cat ->
            FilterChip(
              selected = selectedCategory == cat,
              onClick = { selectedCategory = if (selectedCategory == cat) null else cat },
              label = { Text(cat.displayName) },
            )
          }
        }
      }
    }

    // 4. Clean Widget Feed
    if (filteredBlueprints.isEmpty()) {
      item(key = "empty_state") {
        OutlinedCard(
          colors = CardDefaults.outlinedCardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier.fillMaxWidth(),
        ) {
          Column(
            modifier = Modifier
              .fillMaxWidth()
              .padding(MdSpacing.lg),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(MdSpacing.xs),
          ) {
            Text(
              text = if (partition == ExplorePartition.CUSTOM) "No custom blueprints yet" else "No matching widgets",
              style = MaterialTheme.typography.titleMedium,
            )
            Text(
              text = if (partition == ExplorePartition.CUSTOM) {
                "Open Studio to customize a design or import a .kwgt preset."
              } else {
                "Try clearing your search or switching Design World filters."
              },
              style = MaterialTheme.typography.bodySmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
          }
        }
      }
    } else {
      items(
        items = filteredBlueprints,
        key = { it.id },
        contentType = { "widget_card" },
      ) { bp ->
        val isFav = bp.id in favoriteIds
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
        val favScale by animateFloatAsState(
          targetValue = if (isFav) 1.15f else 1f,
          animationSpec = M3ExpressiveMotion.fastSpatial(),
          label = "favHeartScale",
        )

        OutlinedCard(
          colors = CardDefaults.outlinedCardColors(
            containerColor = MaterialTheme.colorScheme.surfaceContainer,
          ),
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
          shape = RoundedCornerShape(24.dp),
          modifier = Modifier
            .fillMaxWidth()
            .expressiveBounceClick(pressedScale = 0.98f) {
              detailBlueprint = bp
            },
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
                Text(
                  text = bp.title,
                  style = MaterialTheme.typography.titleMedium,
                  fontWeight = FontWeight.SemiBold,
                )
                Row(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Surface(
                    color = Color(bp.defaultColorPreset.containerHex).copy(alpha = 0.7f),
                    shape = RoundedCornerShape(50),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp),
                      horizontalArrangement = Arrangement.spacedBy(5.dp),
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      Box(
                        modifier = Modifier
                          .size(8.dp)
                          .clip(CircleShape)
                          .background(Color(bp.defaultColorPreset.accentHex)),
                      )
                      Text(
                        text = bp.defaultColorPreset.displayName,
                        style = MaterialTheme.typography.labelSmall,
                        color = Color(bp.defaultColorPreset.previewHex),
                      )
                    }
                  }
                  Text(
                    text = bp.defaultSize.label,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                  )
                }
              }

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

            BlueprintPreviewSurface(
              blueprint = bp,
              instance = previewInstance,
              renderData = renderData,
            )
          }
        }
      }
    }

    item(key = "bottom_spacer") {
      Spacer(Modifier.height(MdSpacing.md))
    }
  }

  // Clean Widget Detail & Pin Sheet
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
        Text(bp.title, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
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
            FilterChip(
              selected = chosenPreset == preset,
              onClick = { chosenPreset = preset },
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
            val corner by animateDpAsState(
              targetValue = if (chosenSize == sz) 24.dp else 10.dp,
              animationSpec = M3ExpressiveMotion.fastSpatial(),
              label = "sizeChipCorner",
            )
            FilterChip(
              selected = chosenSize == sz,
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
              val ok = WidgetPinHelper.requestPin(context, bp.category)
              detailBlueprint = null
              onPinMessage(
                if (ok) "Pin prompt sent for ${bp.title}"
                else "Open your launcher's Widget Picker → Tessera → ${bp.category.displayName}",
              )
            },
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
