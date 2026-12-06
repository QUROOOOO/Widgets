package com.archak.tessera.feature.studio

import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.graphics.Bitmap
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.archak.tessera.core.blueprint.WidgetBlueprint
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

enum class WallpaperBackdrop(val label: String) {
  OBSIDIAN("Obsidian"),
  AURORA("Aurora"),
  DAYLIGHT("Daylight"),
}

@Composable
fun BlueprintPreviewSurface(
  blueprint: WidgetBlueprint,
  instance: WidgetInstance,
  renderData: WidgetRenderData,
  backdrop: WallpaperBackdrop = WallpaperBackdrop.AURORA,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val widthDp = (blueprint.defaultSize.cols * 76).coerceIn(156, 320)
  val heightDp = (blueprint.defaultSize.rows * 74).coerceIn(78, 200)

  val bitmap: Bitmap = remember(blueprint, instance, renderData, widthDp, heightDp) {
    HybridWidgetRenderer(context).renderBlueprintBitmap(
      blueprint = blueprint,
      instance = instance,
      data = renderData,
      widthDp = widthDp,
      heightDp = heightDp,
    ).bitmap
  }

  val bgBrush = when (backdrop) {
    WallpaperBackdrop.OBSIDIAN -> Brush.linearGradient(listOf(Color(0xFF0E1015), Color(0xFF1A1E28)))
    WallpaperBackdrop.AURORA -> Brush.linearGradient(listOf(Color(0xFF1D2B44), Color(0xFF3E2D54), Color(0xFF1C3B3D)))
    WallpaperBackdrop.DAYLIGHT -> Brush.linearGradient(listOf(Color(0xFFE5ECFF), Color(0xFFF6E6F2)))
  }

  Box(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(20.dp))
      .background(bgBrush)
      .padding(16.dp),
    contentAlignment = Alignment.Center,
  ) {
    Image(
      bitmap = bitmap.asImageBitmap(),
      contentDescription = blueprint.title,
      contentScale = ContentScale.Fit,
      modifier = Modifier
        .fillMaxWidth()
        .height(heightDp.dp.coerceAtMost(184.dp)),
    )
  }
}

object WidgetPinHelper {
  fun requestPin(context: Context, category: WidgetCategory): Boolean {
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
