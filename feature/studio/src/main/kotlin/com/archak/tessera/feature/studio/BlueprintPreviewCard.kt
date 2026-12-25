package com.archak.tessera.feature.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.renderer.HybridWidgetRenderer
import com.archak.tessera.feature.widgets.AgendaNotesWidgetReceiver
import com.archak.tessera.feature.widgets.AtAGlanceWidgetReceiver
import com.archak.tessera.feature.widgets.BatteryWidgetReceiver
import com.archak.tessera.feature.widgets.ClockWidgetReceiver
import com.archak.tessera.feature.widgets.FocusTimerWidgetReceiver
import com.archak.tessera.feature.widgets.HabitsWidgetReceiver
import com.archak.tessera.feature.widgets.MediaWidgetReceiver
import com.archak.tessera.feature.widgets.QuickControlsWidgetReceiver
import com.archak.tessera.feature.widgets.ScreenTimeWidgetReceiver
import com.archak.tessera.feature.widgets.StepsWidgetReceiver
import com.archak.tessera.feature.widgets.UniversalStackProvider
import com.archak.tessera.feature.widgets.WeatherWidgetReceiver
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

enum class WallpaperBackdrop(val label: String) {
  AUTO("Auto"),
  DAYLIGHT("Daylight"),
  AURORA("Aurora"),
  OBSIDIAN("Obsidian"),
}

@Composable
fun BlueprintPreviewSurface(
  blueprint: WidgetBlueprint,
  instance: WidgetInstance,
  renderData: WidgetRenderData,
  backdrop: WallpaperBackdrop = WallpaperBackdrop.AUTO,
  modifier: Modifier = Modifier,
  maxPreviewHeightDp: Int = 168,
  showBackdrop: Boolean = true,
) {
  val context = LocalContext.current
  val isDark = isSystemInDarkTheme()
  val renderer = remember(context) { HybridWidgetRenderer(context) }
  val widthDp = (blueprint.defaultSize.cols * 76).coerceIn(156, 320)
  val heightDp = (blueprint.defaultSize.rows * 74).coerceIn(78, 192)

  val initialCached = remember(blueprint, instance, renderData, widthDp, heightDp) {
    renderer.peekCachedPreview(blueprint, instance, renderData, widthDp, heightDp)
  }

  val bitmap by produceState<Bitmap?>(
    initialValue = initialCached,
    key1 = blueprint,
    key2 = instance,
    key3 = renderData,
  ) {
    value = withContext(Dispatchers.Default) {
      renderer.renderBlueprintBitmap(
        blueprint = blueprint,
        instance = instance,
        data = renderData,
        widthDp = widthDp,
        heightDp = heightDp,
        preferHardware = false,
      ).bitmap
    }
  }

  val effectiveBackdrop = if (backdrop == WallpaperBackdrop.AUTO) {
    if (isDark) WallpaperBackdrop.AURORA else WallpaperBackdrop.DAYLIGHT
  } else backdrop

  val bgBrush = when (effectiveBackdrop) {
    WallpaperBackdrop.OBSIDIAN -> Brush.linearGradient(listOf(Color(0xFF14161D), Color(0xFF212633)))
    WallpaperBackdrop.AURORA, WallpaperBackdrop.AUTO ->
      Brush.linearGradient(listOf(Color(0xFF23385B), Color(0xFF4B3766), Color(0xFF224B4D)))
    WallpaperBackdrop.DAYLIGHT -> Brush.linearGradient(listOf(Color(0xFFE3EBFF), Color(0xFFF3E4F5)))
  }

  val imgAlpha by animateFloatAsState(
    targetValue = if (bitmap != null) 1f else 0f,
    animationSpec = M3ExpressiveMotion.defaultEffects(),
    label = "previewBitmapAlpha",
  )

  val previewHeight = heightDp.dp.coerceAtMost(maxPreviewHeightDp.dp)

  val containerModifier = if (showBackdrop) {
    modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(bgBrush)
      .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f), RoundedCornerShape(20.dp))
      .padding(14.dp)
  } else {
    modifier
      .fillMaxWidth()
      .padding(vertical = 4.dp)
  }

  Box(
    modifier = containerModifier,
    contentAlignment = Alignment.Center,
  ) {
    val bmp = bitmap
    if (bmp != null) {
      Image(
        bitmap = bmp.asImageBitmap(),
        contentDescription = blueprint.title,
        contentScale = ContentScale.Fit,
        modifier = Modifier
          .fillMaxWidth()
          .height(previewHeight)
          .graphicsLayer { alpha = imgAlpha },
      )
    } else {
      Box(
        modifier = Modifier
          .fillMaxWidth()
          .height(previewHeight)
          .clip(RoundedCornerShape(16.dp))
          .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.25f)),
      )
    }
  }
}

object WidgetPinHelper {
  fun requestPin(
    context: Context,
    category: WidgetCategory,
    blueprintId: String? = null,
    colorPresetName: String? = null,
  ): Boolean {
    if (blueprintId != null) {
      val prefs = context.getSharedPreferences("tessera_pin_handoff", Context.MODE_PRIVATE)
      prefs.edit()
        .putString("blueprint_${category.name}", blueprintId)
        .apply {
          if (colorPresetName != null) {
            putString("preset_${category.name}", colorPresetName)
          }
        }
        .apply()
    }
    val mgr = AppWidgetManager.getInstance(context)
    if (!mgr.isRequestPinAppWidgetSupported) return false
    val receiverCls = when (category) {
      WidgetCategory.STACK -> UniversalStackProvider::class.java
      WidgetCategory.AT_A_GLANCE -> AtAGlanceWidgetReceiver::class.java
      WidgetCategory.CLOCK -> ClockWidgetReceiver::class.java
      WidgetCategory.WEATHER -> WeatherWidgetReceiver::class.java
      WidgetCategory.MEDIA -> MediaWidgetReceiver::class.java
      WidgetCategory.BATTERY -> BatteryWidgetReceiver::class.java
      WidgetCategory.HABITS -> HabitsWidgetReceiver::class.java
      WidgetCategory.AGENDA_NOTES -> AgendaNotesWidgetReceiver::class.java
      WidgetCategory.SCREEN_TIME -> ScreenTimeWidgetReceiver::class.java
      WidgetCategory.STEPS -> StepsWidgetReceiver::class.java
      WidgetCategory.FOCUS_TIMER -> FocusTimerWidgetReceiver::class.java
      WidgetCategory.PHOTO_CONTROLS -> QuickControlsWidgetReceiver::class.java
    }
    return mgr.requestPinAppWidget(ComponentName(context, receiverCls), null, null)
  }
}
