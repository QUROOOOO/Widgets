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
import com.archak.tessera.core.designsystem.LocalTesseraDarkTheme
import com.archak.tessera.core.designsystem.M3ExpressiveMotion
import com.archak.tessera.core.designsystem.WidgetPaletteResolver
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.renderer.HybridWidgetRenderer
import com.archak.tessera.core.renderer.PixelClockFace
import com.archak.tessera.core.renderer.SignatureWidgetArt
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale
import kotlin.math.roundToInt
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
  val isDark = LocalTesseraDarkTheme.current
  val renderer = remember(context) { HybridWidgetRenderer(context) }
  val widthDp = (blueprint.defaultSize.cols * 76).coerceIn(156, 320)
  val heightDp = (blueprint.defaultSize.rows * 74).coerceIn(78, 192)

  val initialCached = remember(blueprint, instance, renderData, widthDp, heightDp, isDark) {
    renderer.peekCachedPreview(blueprint, instance, renderData, widthDp, heightDp, darkThemeOverride = isDark)
  }

  val bitmap by produceState<Bitmap?>(
    initialValue = initialCached,
    keys = arrayOf(blueprint, instance, renderData, isDark),
  ) {
    value = withContext(Dispatchers.Default) {
      val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
      val palette = WidgetPaletteResolver.resolve(
        context = context,
        world = instance.world,
        darkTheme = isDark,
        useDynamicColor = instance.useDynamicColor,
        accentOverrideHex = instance.accentOverrideHex,
        preset = instance.colorPreset,
      )
      renderSignaturePreviewOrNull(context, blueprint.id, widthDp, heightDp, density, palette, renderData)
        ?: renderer.renderBlueprintBitmap(
          blueprint = blueprint,
          instance = instance,
          data = renderData,
          widthDp = widthDp,
          heightDp = heightDp,
          preferHardware = false,
          darkThemeOverride = isDark,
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

private fun renderSignaturePreviewOrNull(
  context: Context,
  blueprintId: String,
  widthDp: Int,
  heightDp: Int,
  density: Float,
  palette: com.archak.tessera.core.designsystem.WidgetPaletteArgb,
  data: WidgetRenderData,
): Bitmap? {
  val cal = Calendar.getInstance()
  val h24 = cal.get(Calendar.HOUR_OF_DAY)
  val h12 = cal.get(Calendar.HOUR)
  val min = cal.get(Calendar.MINUTE)
  val sec = cal.get(Calendar.SECOND)
  val dayShort = SimpleDateFormat("EEE d", Locale.getDefault()).format(cal.time)
  val sq = (minOf(widthDp, heightDp) * density).roundToInt().coerceIn(96, 640)
  val w = (widthDp * density).roundToInt().coerceIn(140, 800)
  val h = (heightDp * density).roundToInt().coerceIn(80, 480)
  return when (blueprintId) {
    "pixel_tucked_clock" -> SignatureWidgetArt.drawPixelAnalogClock(sq, h24, min, sec, dayShort, PixelClockFace.TUCKED, palette)
    "pixel_floating_clock" -> SignatureWidgetArt.drawPixelAnalogClock(sq, h24, min, sec, dayShort, PixelClockFace.FLOATING, palette)
    "pixel_cutout_clock" -> SignatureWidgetArt.drawPixelAnalogClock(sq, h24, min, sec, dayShort, PixelClockFace.CUTOUT, palette)
    "pixel_date_hub_clock" -> SignatureWidgetArt.drawPixelAnalogClock(sq, h24, min, sec, dayShort, PixelClockFace.DATE_HUB, palette)
    "nothing_60dot_analog" -> SignatureWidgetArt.drawNothing60DotAnalogClock(sq, h24, min, sec, palette)
    "nothing_hour_fill_clock" -> SignatureWidgetArt.drawHourFill60DotTile(w, h, min, palette)
    "m3_overlap_clock" -> SignatureWidgetArt.drawOverlapClock(w, h, String.format(Locale.US, "%02d", h24), String.format(Locale.US, "%02d", min), palette)
    "m3_hour_petal_clock" -> SignatureWidgetArt.drawHourPetalClock(sq, h12, min, palette)
    "nothing_pip_tank_battery" -> SignatureWidgetArt.drawPipTankBattery(sq, data.battery.phonePercent, palette)
    "m3_squiggly_battery" -> SignatureWidgetArt.drawSquigglyBatteryRing(sq, data.battery.phonePercent, palette)
    "nothing_dotwave_media" -> {
      val progress = if (data.media.durationMs > 0L) (data.media.positionMs.toFloat() / data.media.durationMs).coerceIn(0.02f, 1f) else 0.45f
      SignatureWidgetArt.drawDotwaveMediaBar(w, (h * 0.55f).roundToInt(), progress, palette)
    }
    "nothing_pill_pace_focus" -> {
      val elapsed = ((data.focusTimer.durationSeconds - data.focusTimer.remainingSeconds) / 60).coerceIn(0, 25)
      SignatureWidgetArt.drawPillPaceFocusGrid(sq, elapsed, 25, palette)
    }
    "m3_stepped_forecast" -> SignatureWidgetArt.drawSteppedForecastBars(w, h, data.weather.hourly.take(6).map { it.tempC.roundToInt() }, palette)
    "nothing_red_pip_weather" -> SignatureWidgetArt.drawRedPipWeatherRange(
      w, (44f * density).roundToInt(),
      data.weather.lowTempC.roundToInt(), data.weather.highTempC.roundToInt(),
      data.weather.currentTempC.roundToInt(), palette,
    )
    "media_album_art_player" -> {
      val cover = com.archak.tessera.core.sensors.MediaBridgeService.loadCachedAlbumArt(context)
      val progress = if (data.media.durationMs > 0L) (data.media.positionMs.toFloat() / data.media.durationMs).coerceIn(0.05f, 1f) else 0.42f
      SignatureWidgetArt.drawAlbumArtMediaPreview(
        widthPx = w,
        heightPx = h,
        coverArt = cover,
        title = data.media.title,
        artist = data.media.artist,
        progress = progress,
        isPlaying = data.media.isPlaying,
        palette = palette,
      )
    }
    else -> null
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
    val receiverCls = if (blueprintId != null && blueprintId.startsWith("tool_single_")) {
      com.archak.tessera.feature.widgets.SingleToolWidgetReceiver::class.java
    } else when (category) {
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
