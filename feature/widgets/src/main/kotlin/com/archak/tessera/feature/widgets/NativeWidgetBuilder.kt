package com.archak.tessera.feature.widgets

import android.content.Context
import android.content.res.ColorStateList
import android.content.res.Configuration
import android.os.Bundle
import android.os.SystemClock
import android.util.SizeF
import android.view.View
import android.widget.RemoteViews
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.TapActionType
import com.archak.tessera.core.designsystem.WidgetPaletteArgb
import com.archak.tessera.core.designsystem.WidgetPaletteResolver
import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetColorPreset
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetWorld
import com.archak.tessera.core.renderer.WidgetVectorArtFactory
import kotlin.math.roundToInt

/**
 * Builds crisp, native `RemoteViews` per `SizeF` from `OPTION_APPWIDGET_SIZES`
 * so widgets fill launcher cells cleanly with zero stretching or squeezing.
 */
object NativeWidgetBuilder {

  fun buildResponsive(
    context: Context,
    appWidgetId: Int,
    defaultBlueprintId: String,
    options: Bundle,
    data: WidgetRenderData,
    widgetCountInPayload: Int = 1,
  ): RemoteViews {
    val repo = WidgetServiceLocator.repository(context)
    var instance = repo.getWidgetInstance(appWidgetId)
    val defaultBp = BuiltInBlueprints.findById(defaultBlueprintId)
    if (instance == null && appWidgetId != android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) {
      val prefs = context.getSharedPreferences("tessera_pin_handoff", Context.MODE_PRIVATE)
      val pendingBpId = prefs.getString("blueprint_${defaultBp.category.name}", null)
      val pendingPresetName = prefs.getString("preset_${defaultBp.category.name}", null)
      if (pendingBpId != null) {
        val pendingBp = BuiltInBlueprints.findById(pendingBpId)
        val pendingPreset = WidgetColorPreset.entries.firstOrNull { it.name == pendingPresetName }
          ?: pendingBp.defaultColorPreset
        instance = WidgetInstance(
          appWidgetId = appWidgetId,
          blueprintId = pendingBp.id,
          category = pendingBp.category,
          world = pendingBp.world,
          shapeId = pendingBp.containerShape,
          colorPreset = pendingPreset,
        )
        repo.saveWidgetInstance(instance)
        prefs.edit()
          .remove("blueprint_${defaultBp.category.name}")
          .remove("preset_${defaultBp.category.name}")
          .apply()
      }
    }
    val blueprint = BuiltInBlueprints.findById(instance?.blueprintId ?: defaultBlueprintId)
    val effectiveInstance = instance ?: WidgetInstance(
      appWidgetId = appWidgetId,
      blueprintId = blueprint.id,
      category = blueprint.category,
      world = blueprint.world,
      shapeId = blueprint.containerShape,
      colorPreset = blueprint.defaultColorPreset,
    )

    val sizes = WidgetSizeSpec.extractSizes(
      options = options,
      fallbackWidthDp = (blueprint.defaultSize.cols * 76f),
      fallbackHeightDp = (blueprint.defaultSize.rows * 74f),
    )

    val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES
    val palette = WidgetPaletteResolver.resolve(
      context = context,
      world = effectiveInstance.world,
      darkTheme = dark,
      useDynamicColor = effectiveInstance.useDynamicColor,
      accentOverrideHex = effectiveInstance.accentOverrideHex,
      preset = effectiveInstance.colorPreset,
    )

    val map = LinkedHashMap<SizeF, RemoteViews>(sizes.size)
    for (spec in sizes) {
      map[spec.sizeF] = buildSingleSize(
        context = context,
        appWidgetId = appWidgetId,
        blueprintId = blueprint.id,
        category = blueprint.category,
        instance = effectiveInstance,
        palette = palette,
        sizeSpec = spec,
        data = data,
        widgetCountInPayload = widgetCountInPayload,
      )
    }
    return if (map.size == 1) map.values.first() else RemoteViews(map)
  }

  fun buildSingleSize(
    context: Context,
    appWidgetId: Int,
    blueprintId: String,
    category: WidgetCategory,
    instance: WidgetInstance,
    palette: WidgetPaletteArgb,
    sizeSpec: ResolvedWidgetSize,
    data: WidgetRenderData,
    widgetCountInPayload: Int = 1,
  ): RemoteViews {
    val density = context.resources.displayMetrics.density.coerceAtLeast(1f)
    return when (category) {
      WidgetCategory.AT_A_GLANCE -> buildAtAGlance(context, appWidgetId, palette, data, density)
      WidgetCategory.CLOCK -> if (blueprintId == "bauhaus_modular_clock") {
        buildBauhausClock(context, appWidgetId, palette, data, sizeSpec, density)
      } else {
        buildStackedClock(context, appWidgetId, palette, data)
      }
      WidgetCategory.AGENDA_NOTES -> buildCalendarMonth(context, appWidgetId, palette, data)
      WidgetCategory.WEATHER -> buildWeather(context, appWidgetId, instance, palette, data, density)
      WidgetCategory.MEDIA -> buildMedia(context, appWidgetId, palette, data, sizeSpec, density)
      WidgetCategory.BATTERY -> buildBattery(context, appWidgetId, palette, data, density)
      WidgetCategory.FOCUS_TIMER -> buildFocusTimer(context, appWidgetId, palette, data)
      WidgetCategory.PHOTO_CONTROLS -> buildQuickToggles(context, appWidgetId, palette, data)
      else -> buildHybridFallback(context, appWidgetId, blueprintId, instance, sizeSpec, data, widgetCountInPayload)
    }
  }

  private fun buildAtAGlance(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
    density: Float,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_at_a_glance_pixel)
    rv.setColorStateList(R.id.ataglance_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.ataglance_headline, palette.onSurface)
    rv.setTextColor(R.id.ataglance_subline, palette.onSurfaceVariant)
    rv.setTextColor(R.id.ataglance_battery_pill, palette.onPrimaryContainer)
    rv.setColorStateList(R.id.ataglance_battery_pill, "setBackgroundTintList", ColorStateList.valueOf(palette.primaryContainer))

    val badgeBmp = WidgetVectorArtFactory.drawWeatherArt(
      sizePx = (52f * density).roundToInt(),
      weatherCode = data.weather.weatherCode,
      palette = palette,
      dotMatrix = false,
    )
    rv.setImageViewBitmap(R.id.ataglance_badge_image, badgeBmp)
    val headline = data.events.firstOrNull()?.title ?: "${data.weather.conditionLabel} · ${data.weather.currentTempC.roundToInt()}°"
    val subline = "${data.weather.locationName} · H:${data.weather.highTempC.roundToInt()}° L:${data.weather.lowTempC.roundToInt()}°"
    rv.setTextViewText(R.id.ataglance_headline, headline)
    rv.setTextViewText(R.id.ataglance_subline, subline)
    rv.setTextViewText(R.id.ataglance_battery_pill, "${data.battery.phonePercent}%")

    rv.setOnClickPendingIntent(
      R.id.ataglance_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_STUDIO, appWidgetId * 10 + 1),
    )
    rv.setOnClickPendingIntent(
      R.id.ataglance_badge_image,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.REFRESH_WEATHER, appWidgetId * 10 + 2),
    )
    return rv
  }

  private fun buildStackedClock(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_clock_stacked)
    rv.setColorStateList(R.id.clock_stacked_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.clock_date_eyebrow, palette.onSurfaceVariant)
    rv.setTextColor(R.id.clock_hours, palette.primary)
    rv.setTextColor(R.id.clock_minutes, palette.onSurface)
    rv.setTextColor(R.id.clock_sub_pill, palette.onPrimaryContainer)
    rv.setColorStateList(R.id.clock_sub_pill, "setBackgroundTintList", ColorStateList.valueOf(palette.primaryContainer))
    rv.setTextViewText(R.id.clock_sub_pill, "${data.weather.currentTempC.roundToInt()}° · ${data.weather.locationName}")

    rv.setOnClickPendingIntent(
      R.id.clock_stacked_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_ALARM, appWidgetId * 10 + 1),
    )
    return rv
  }

  private fun buildBauhausClock(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
    sizeSpec: ResolvedWidgetSize,
    density: Float,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_clock_bauhaus)
    rv.setColorStateList(R.id.bauhaus_clock_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.bauhaus_clock_caption, palette.onSurfaceVariant)

    val cal = java.util.Calendar.getInstance()
    val hhmm = String.format(java.util.Locale.US, "%02d:%02d", cal.get(java.util.Calendar.HOUR_OF_DAY), cal.get(java.util.Calendar.MINUTE))
    val wPx = (sizeSpec.sizeF.width.coerceAtLeast(120f) * density).roundToInt()
    val hPx = ((sizeSpec.sizeF.height - 28f).coerceAtLeast(80f) * density).roundToInt()
    val bmp = WidgetVectorArtFactory.drawBauhausClockDigits(wPx, hPx, hhmm, palette)
    rv.setImageViewBitmap(R.id.bauhaus_clock_image, bmp)
    rv.setTextViewText(R.id.bauhaus_clock_caption, "${data.weather.currentTempC.roundToInt()}° · ${data.weather.locationName}")
    rv.setOnClickPendingIntent(
      R.id.bauhaus_clock_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_ALARM, appWidgetId * 10 + 1),
    )
    return rv
  }

  private fun buildCalendarMonth(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_calendar_month)
    rv.setColorStateList(R.id.calendar_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.calendar_month_title, palette.onSurface)
    rv.setTextColor(R.id.calendar_today_pill, palette.onPrimaryContainer)
    rv.setColorStateList(R.id.calendar_today_pill, "setBackgroundTintList", ColorStateList.valueOf(palette.primaryContainer))
    rv.setTextColor(R.id.calendar_next_event, palette.primary)
    rv.setTextColor(R.id.calendar_week_strip, palette.onSurfaceVariant)

    val cal = java.util.Calendar.getInstance()
    val monthFmt = java.text.SimpleDateFormat("MMMM yyyy", java.util.Locale.getDefault())
    val dayFmt = java.text.SimpleDateFormat("EEE d", java.util.Locale.getDefault())
    rv.setTextViewText(R.id.calendar_month_title, monthFmt.format(cal.time))
    rv.setTextViewText(R.id.calendar_today_pill, dayFmt.format(cal.time))
    val timeFmt = java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault())
    val nextEvent = data.events.firstOrNull()?.let {
      val timeLabel = if (it.allDay) "All day" else timeFmt.format(java.util.Date(it.startEpochMs))
      "${it.title} · $timeLabel"
    } ?: "No upcoming events"
    rv.setTextViewText(R.id.calendar_next_event, nextEvent)

    val dayOfWeek = cal.get(java.util.Calendar.DAY_OF_WEEK)
    val startOfWeek = (cal.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, -(dayOfWeek - 1)) }
    val todayDom = cal.get(java.util.Calendar.DAY_OF_MONTH)
    val headers = "Su  Mo  Tu  We  Th  Fr  Sa"
    val nums = (0..6).joinToString("  ") { offset ->
      val d = (startOfWeek.clone() as java.util.Calendar).apply { add(java.util.Calendar.DAY_OF_MONTH, offset) }.get(java.util.Calendar.DAY_OF_MONTH)
      if (d == todayDom) String.format(java.util.Locale.US, "[%d]", d) else String.format(java.util.Locale.US, "%2d", d)
    }
    rv.setTextViewText(R.id.calendar_week_strip, "$headers\n$nums")
    rv.setOnClickPendingIntent(
      R.id.calendar_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_CALENDAR, appWidgetId * 10 + 1),
    )
    return rv
  }

  private fun buildWeather(
    context: Context,
    appWidgetId: Int,
    instance: WidgetInstance,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
    density: Float,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_weather_expressive)
    rv.setColorStateList(R.id.weather_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.weather_temp_text, palette.onSurface)
    rv.setTextColor(R.id.weather_cond_text, palette.primary)
    rv.setTextColor(R.id.weather_meta_text, palette.onSurfaceVariant)
    rv.setTextColor(R.id.weather_aqi_pill, palette.onPrimaryContainer)
    rv.setColorStateList(R.id.weather_aqi_pill, "setBackgroundTintList", ColorStateList.valueOf(palette.primaryContainer))

    val artBmp = WidgetVectorArtFactory.drawWeatherArt(
      sizePx = (64f * density).roundToInt(),
      weatherCode = data.weather.weatherCode,
      palette = palette,
      dotMatrix = instance.world == WidgetWorld.NOTHING_DOT_MATRIX,
    )
    rv.setImageViewBitmap(R.id.weather_art_image, artBmp)
    rv.setTextViewText(R.id.weather_temp_text, "${data.weather.currentTempC.roundToInt()}°")
    rv.setTextViewText(R.id.weather_cond_text, data.weather.conditionLabel)
    rv.setTextViewText(R.id.weather_aqi_pill, "AQI ${data.weather.airQuality.aqi}")
    rv.setTextViewText(
      R.id.weather_meta_text,
      "${data.weather.locationName} · H:${data.weather.highTempC.roundToInt()}° L:${data.weather.lowTempC.roundToInt()}° · UV ${data.weather.uvIndex.roundToInt()}",
    )
    rv.setOnClickPendingIntent(
      R.id.weather_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.REFRESH_WEATHER, appWidgetId * 10 + 1),
    )
    return rv
  }

  private fun buildMedia(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
    sizeSpec: ResolvedWidgetSize,
    density: Float,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_media_expressive)
    rv.setColorStateList(R.id.media_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.media_title, palette.onSurface)
    rv.setTextColor(R.id.media_artist, palette.onSurfaceVariant)
    rv.setTextColor(R.id.media_play_btn, palette.onPrimary)
    rv.setColorStateList(R.id.media_play_btn, "setBackgroundTintList", ColorStateList.valueOf(palette.primary))
    rv.setTextColor(R.id.media_prev_btn, palette.onSurface)
    rv.setTextColor(R.id.media_next_btn, palette.onSurface)

    val badge = WidgetVectorArtFactory.drawPolygonBackdrop(
      sizePx = (52f * density).roundToInt(),
      shapeId = ExpressiveShapeId.COOKIE_12,
      fillColor = palette.primaryContainer,
    )
    rv.setImageViewBitmap(R.id.media_art_badge, badge)

    val progress = if (data.media.durationMs > 0L) {
      (data.media.positionMs.toFloat() / data.media.durationMs.toFloat()).coerceIn(0.05f, 1f)
    } else 0.42f
    val waveW = ((sizeSpec.sizeF.width - 120f).coerceAtLeast(140f) * density).roundToInt()
    val waveBmp = WidgetVectorArtFactory.drawWavyProgressBar(waveW, (22f * density).roundToInt(), progress, palette)
    rv.setImageViewBitmap(R.id.media_wavy_progress, waveBmp)

    rv.setTextViewText(R.id.media_title, data.media.title)
    rv.setTextViewText(R.id.media_artist, data.media.artist)
    rv.setTextViewText(R.id.media_play_btn, if (data.media.isPlaying) "⏸" else "▶")

    rv.setOnClickPendingIntent(
      R.id.media_prev_btn,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.MEDIA_PREV, appWidgetId * 10 + 1),
    )
    rv.setOnClickPendingIntent(
      R.id.media_play_btn,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.MEDIA_PLAY_PAUSE, appWidgetId * 10 + 2),
    )
    rv.setOnClickPendingIntent(
      R.id.media_next_btn,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.MEDIA_NEXT, appWidgetId * 10 + 3),
    )
    return rv
  }

  private fun buildBattery(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
    density: Float,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_battery_ring)
    rv.setColorStateList(R.id.battery_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.battery_headline, palette.onSurface)
    rv.setTextColor(R.id.battery_subline, palette.onSurfaceVariant)
    rv.setTextColor(R.id.battery_accessory_pill, palette.onPrimaryContainer)
    rv.setColorStateList(R.id.battery_accessory_pill, "setBackgroundTintList", ColorStateList.valueOf(palette.primaryContainer))

    val ringBmp = WidgetVectorArtFactory.drawCircularProgressRing(
      sizePx = (92f * density).roundToInt(),
      progress = data.battery.phonePercent / 100f,
      centerText = "${data.battery.phonePercent}%",
      subText = if (data.battery.isCharging) "CHG" else "BAT",
      palette = palette,
    )
    rv.setImageViewBitmap(R.id.battery_ring_image, ringBmp)
    rv.setTextViewText(R.id.battery_headline, if (data.battery.isCharging) "Charging" else "Phone Battery")
    rv.setTextViewText(R.id.battery_subline, "${String.format(java.util.Locale.US, "%.1f", data.battery.temperatureC)}°C · ${String.format(java.util.Locale.US, "%.1f", data.battery.chargeWatts)}W")
    rv.setTextViewText(
      R.id.battery_accessory_pill,
      data.battery.bleDevices.firstOrNull()?.let { "${it.name} ${it.batteryPercent}%" } ?: "Tap for details",
    )
    rv.setOnClickPendingIntent(
      R.id.battery_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_BATTERY_SETTINGS, appWidgetId * 10 + 1),
    )
    return rv
  }

  private fun buildFocusTimer(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_focus_chronometer)
    rv.setColorStateList(R.id.focus_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.focus_label, palette.onSurfaceVariant)
    rv.setTextColor(R.id.focus_chronometer, palette.onSurface)
    rv.setTextColor(R.id.focus_play_btn, palette.onPrimary)
    rv.setColorStateList(R.id.focus_play_btn, "setBackgroundTintList", ColorStateList.valueOf(palette.primary))
    rv.setTextColor(R.id.focus_reset_btn, palette.onPrimaryContainer)
    rv.setColorStateList(R.id.focus_reset_btn, "setBackgroundTintList", ColorStateList.valueOf(palette.primaryContainer))

    rv.setTextViewText(R.id.focus_label, data.focusTimer.label)
    val baseTime = SystemClock.elapsedRealtime() + data.focusTimer.remainingSeconds * 1000L
    rv.setChronometerCountDown(R.id.focus_chronometer, true)
    rv.setChronometer(R.id.focus_chronometer, baseTime, null, data.focusTimer.isRunning)
    rv.setTextViewText(R.id.focus_play_btn, if (data.focusTimer.isRunning) "⏸" else "▶")

    rv.setOnClickPendingIntent(
      R.id.focus_play_btn,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.TIMER_TOGGLE, appWidgetId * 10 + 1),
    )
    rv.setOnClickPendingIntent(
      R.id.focus_reset_btn,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.TIMER_RESET, appWidgetId * 10 + 2),
    )
    return rv
  }

  private fun buildQuickToggles(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_toggles_grid)
    rv.setColorStateList(R.id.toggles_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))

    val torchBg = if (data.flashlightOn) palette.primary else palette.primaryContainer
    val torchFg = if (data.flashlightOn) palette.onPrimary else palette.onPrimaryContainer
    rv.setColorStateList(R.id.toggle_torch, "setBackgroundTintList", ColorStateList.valueOf(torchBg))
    rv.setTextColor(R.id.toggle_torch, torchFg)
    rv.setTextViewText(R.id.toggle_torch, if (data.flashlightOn) "Torch ON" else "Torch")

    listOf(R.id.toggle_weather, R.id.toggle_alarm, R.id.toggle_studio).forEach { id ->
      rv.setColorStateList(id, "setBackgroundTintList", ColorStateList.valueOf(palette.secondaryContainer))
      rv.setTextColor(id, palette.onSecondaryContainer)
    }

    rv.setOnClickPendingIntent(R.id.toggle_torch, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.TOGGLE_FLASHLIGHT, appWidgetId * 10 + 1))
    rv.setOnClickPendingIntent(R.id.toggle_weather, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.REFRESH_WEATHER, appWidgetId * 10 + 2))
    rv.setOnClickPendingIntent(R.id.toggle_alarm, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_ALARM, appWidgetId * 10 + 3))
    rv.setOnClickPendingIntent(R.id.toggle_studio, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_STUDIO, appWidgetId * 10 + 4))
    return rv
  }

  private fun buildHybridFallback(
    context: Context,
    appWidgetId: Int,
    blueprintId: String,
    instance: WidgetInstance,
    sizeSpec: ResolvedWidgetSize,
    data: WidgetRenderData,
    widgetCountInPayload: Int,
  ): RemoteViews {
    val blueprint = BuiltInBlueprints.findById(blueprintId)
    val rendered = WidgetServiceLocator.renderer(context).renderBlueprintBitmap(
      blueprint = blueprint,
      instance = instance,
      data = data,
      widthDp = sizeSpec.sizeF.width.roundToInt(),
      heightDp = sizeSpec.sizeF.height.roundToInt(),
      widgetCountInPayload = widgetCountInPayload,
    )
    val rv = RemoteViews(context.packageName, R.layout.tessera_hybrid_widget)
    rv.setImageViewBitmap(R.id.widget_canvas_image, rendered.bitmap)
    rv.setViewOutlinePreferredRadiusDimen(R.id.widget_root, android.R.dimen.system_app_widget_background_radius)
    rv.setViewVisibility(R.id.widget_action_strip, View.GONE)
    rv.setOnClickPendingIntent(
      R.id.widget_primary_tap,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_STUDIO, appWidgetId * 10),
    )
    return rv
  }

  fun defaultPresetForWorld(world: WidgetWorld): WidgetColorPreset = when (world) {
    WidgetWorld.NOTHING_DOT_MATRIX -> WidgetColorPreset.NOTHING_TRITONE
    WidgetWorld.PASTEL_FEAST -> WidgetColorPreset.ROSE_BERRY
    WidgetWorld.RETRO_DECK -> WidgetColorPreset.HONEY_ESPRESSO
    else -> WidgetColorPreset.DYNAMIC_MONET
  }
}
