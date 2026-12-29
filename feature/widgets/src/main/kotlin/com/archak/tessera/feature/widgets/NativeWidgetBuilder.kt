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
import com.archak.tessera.core.renderer.PixelClockFace
import com.archak.tessera.core.renderer.SignatureWidgetArt
import com.archak.tessera.core.renderer.WidgetVectorArtFactory
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.util.Calendar
import java.util.Locale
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
    val defaultBp = repo.findBlueprintById(defaultBlueprintId) ?: BuiltInBlueprints.findById(defaultBlueprintId)
    if (instance == null && appWidgetId != android.appwidget.AppWidgetManager.INVALID_APPWIDGET_ID) {
      val prefs = context.getSharedPreferences("tessera_pin_handoff", Context.MODE_PRIVATE)
      val pendingBpId = prefs.getString("blueprint_${defaultBp.category.name}", null)
      val pendingPresetName = prefs.getString("preset_${defaultBp.category.name}", null)
      if (pendingBpId != null) {
        val pendingBp = repo.findBlueprintById(pendingBpId) ?: BuiltInBlueprints.findById(pendingBpId)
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
    val blueprint = instance?.blueprintId?.let { repo.findBlueprintById(it) ?: BuiltInBlueprints.findById(it) }
      ?: defaultBp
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
      fallbackWidthDp = WidgetSizeSpec.cellWidthDp(blueprint.defaultSize.cols),
      fallbackHeightDp = WidgetSizeSpec.cellHeightDp(blueprint.defaultSize.rows),
    )

    val themeMode = runBlocking { repo.themeModeFlow.first() }
    val dark = when (themeMode) {
      com.archak.tessera.core.model.AppThemeMode.DARK -> true
      com.archak.tessera.core.model.AppThemeMode.LIGHT -> false
      com.archak.tessera.core.model.AppThemeMode.SYSTEM ->
        (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
          Configuration.UI_MODE_NIGHT_YES
    }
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
    val artViews = buildResearchedSignatureWidget(context, appWidgetId, blueprintId, palette, data, sizeSpec, density)
    if (artViews != null) return artViews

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
      WidgetCategory.HABITS -> buildHabits(context, appWidgetId, palette, data)
      WidgetCategory.STEPS -> buildSteps(context, appWidgetId, palette, data)
      WidgetCategory.SCREEN_TIME -> buildScreenTime(context, appWidgetId, palette, data)
      WidgetCategory.PHOTO_CONTROLS -> buildToolsPanel(context, appWidgetId, palette, data)
      else -> buildHybridFallback(context, appWidgetId, blueprintId, instance, sizeSpec, data, widgetCountInPayload)
    }
  }

  private fun buildResearchedSignatureWidget(
    context: Context,
    appWidgetId: Int,
    blueprintId: String,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
    sizeSpec: ResolvedWidgetSize,
    density: Float,
  ): RemoteViews? {
    val cal = Calendar.getInstance()
    val h24 = cal.get(Calendar.HOUR_OF_DAY)
    val h12 = cal.get(Calendar.HOUR)
    val min = cal.get(Calendar.MINUTE)
    val sec = cal.get(Calendar.SECOND)
    val dayShort = java.text.SimpleDateFormat("EEE d", Locale.getDefault()).format(cal.time)
    val squarePx = (minOf(sizeSpec.sizeF.width, sizeSpec.sizeF.height).coerceAtLeast(96f) * density).roundToInt()
    val wideW = (sizeSpec.sizeF.width.coerceAtLeast(140f) * density).roundToInt()
    val wideH = ((sizeSpec.sizeF.height - 28f).coerceAtLeast(80f) * density).roundToInt()

    return when (blueprintId) {
      "pixel_tucked_clock" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawPixelAnalogClock(squarePx, h24, min, sec, dayShort, PixelClockFace.TUCKED, palette),
        dayShort, TapActionType.OPEN_ALARM, transparentBg = false,
      )
      "pixel_floating_clock" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawPixelAnalogClock(squarePx, h24, min, sec, dayShort, PixelClockFace.FLOATING, palette),
        "", TapActionType.OPEN_ALARM, transparentBg = true,
      )
      "pixel_cutout_clock" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawPixelAnalogClock(squarePx, h24, min, sec, dayShort, PixelClockFace.CUTOUT, palette),
        dayShort, TapActionType.OPEN_ALARM, transparentBg = true,
      )
      "pixel_date_hub_clock" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawPixelAnalogClock(squarePx, h24, min, sec, dayShort, PixelClockFace.DATE_HUB, palette),
        "", TapActionType.OPEN_ALARM, transparentBg = true,
      )
      "nothing_60dot_analog" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawNothing60DotAnalogClock(squarePx, h24, min, sec, palette),
        dayShort.uppercase(Locale.getDefault()), TapActionType.OPEN_ALARM, transparentBg = true,
      )
      "nothing_hour_fill_clock" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawHourFill60DotTile(wideW, wideH, min, palette),
        String.format(Locale.US, "%02d:%02d  ·  %d/60m", h24, min, min), TapActionType.OPEN_ALARM, transparentBg = false,
      )
      "m3_overlap_clock" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawOverlapClock(wideW, wideH, String.format(Locale.US, "%02d", h24), String.format(Locale.US, "%02d", min), palette),
        dayShort, TapActionType.OPEN_ALARM, transparentBg = false,
      )
      "m3_hour_petal_clock" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawHourPetalClock(squarePx, h12, min, palette),
        dayShort, TapActionType.OPEN_ALARM, transparentBg = false,
      )
      "nothing_pip_tank_battery" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawPipTankBattery(squarePx, data.battery.phonePercent, palette),
        "${data.battery.phonePercent}% · ${if (data.battery.isCharging) "CHG" else String.format(Locale.US, "%.1f°C", data.battery.temperatureC)}",
        TapActionType.OPEN_BATTERY_SETTINGS, transparentBg = false,
      )
      "m3_squiggly_battery" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawSquigglyBatteryRing(squarePx, data.battery.phonePercent, palette),
        if (data.battery.isCharging) "Fast Charge" else "Phone Battery",
        TapActionType.OPEN_BATTERY_SETTINGS, transparentBg = false,
      )
      "nothing_dotwave_media" -> {
        val progress = if (data.media.durationMs > 0L) (data.media.positionMs.toFloat() / data.media.durationMs).coerceIn(0.02f, 1f) else 0.45f
        artCard(
          context, appWidgetId, palette,
          SignatureWidgetArt.drawDotwaveMediaBar(wideW, (wideH * 0.65f).roundToInt(), progress, palette),
          "${data.media.title} — ${data.media.artist}",
          TapActionType.MEDIA_PLAY_PAUSE, transparentBg = false,
        )
      }
      "nothing_pill_pace_focus" -> {
        val elapsed = ((data.focusTimer.durationSeconds - data.focusTimer.remainingSeconds) / 60).coerceIn(0, 25)
        artCard(
          context, appWidgetId, palette,
          SignatureWidgetArt.drawPillPaceFocusGrid(squarePx, elapsed, 25, palette),
          "${data.focusTimer.remainingSeconds / 60}:${String.format(Locale.US, "%02d", data.focusTimer.remainingSeconds % 60)} · ${data.focusTimer.label}",
          TapActionType.TIMER_TOGGLE, transparentBg = false,
        )
      }
      "m3_stepped_forecast" -> {
        val temps = data.weather.hourly.take(6).map { it.tempC.roundToInt() }
        artCard(
          context, appWidgetId, palette,
          SignatureWidgetArt.drawSteppedForecastBars(wideW, wideH, temps, palette),
          "${data.weather.locationName} · ${data.weather.currentTempC.roundToInt()}° ${data.weather.conditionLabel}",
          TapActionType.REFRESH_WEATHER, transparentBg = false,
        )
      }
      "nothing_red_pip_weather" -> artCard(
        context, appWidgetId, palette,
        SignatureWidgetArt.drawRedPipWeatherRange(
          wideW, (44f * density).roundToInt(),
          data.weather.lowTempC.roundToInt(), data.weather.highTempC.roundToInt(),
          data.weather.currentTempC.roundToInt(), palette,
        ),
        "${data.weather.currentTempC.roundToInt()}° · L:${data.weather.lowTempC.roundToInt()}° H:${data.weather.highTempC.roundToInt()}°",
        TapActionType.REFRESH_WEATHER, transparentBg = false,
      )
      "tools_quick_panel", "nothing_bellburst_tools", "honey_toggles_grid" ->
        buildToolsPanel(context, appWidgetId, palette, data)
      "media_album_art_player" ->
        buildAlbumArtMediaWidget(context, appWidgetId, palette, data, sizeSpec, density)
      "tool_single_torch" ->
        buildSingleToolWidget(context, appWidgetId, palette, "⚡", if (data.flashlightOn) "Torch ON" else "Torch", data.flashlightOn, TapActionType.TOGGLE_FLASHLIGHT)
      "tool_single_ringer" -> {
        val label = ToolsController.ringerLabel(context)
        buildSingleToolWidget(context, appWidgetId, palette, if (label == "Silent") "🔇" else if (label == "Vibrate") "📳" else "🔔", label, label != "Ring", TapActionType.CYCLE_RINGER_MODE)
      }
      "tool_single_dnd" -> {
        val on = ToolsController.isDndActive(context)
        buildSingleToolWidget(context, appWidgetId, palette, "⛔", if (on) "DND ON" else "DND", on, TapActionType.TOGGLE_DND)
      }
      "tool_single_wifi" ->
        buildSingleToolWidget(context, appWidgetId, palette, "📶", "Wi-Fi ↗", false, TapActionType.OPEN_INTERNET_PANEL)
      "tool_single_bluetooth" ->
        buildSingleToolWidget(context, appWidgetId, palette, "ᛒ", "BT ↗", false, TapActionType.OPEN_BLUETOOTH_SETTINGS)
      "tool_single_hotspot" ->
        buildSingleToolWidget(context, appWidgetId, palette, "◉", "Hotspot ↗", false, TapActionType.OPEN_HOTSPOT_SETTINGS)
      else -> null
    }
  }

  private fun buildAlbumArtMediaWidget(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
    sizeSpec: ResolvedWidgetSize,
    density: Float,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_media_album_art)
    rv.setColorStateList(R.id.album_media_root, "setBackgroundTintList", ColorStateList.valueOf(palette.primaryContainer))
    val cover = com.archak.tessera.core.sensors.MediaBridgeService.loadCachedAlbumArt(context)
    if (cover != null) {
      rv.setImageViewBitmap(R.id.album_media_bg_art, cover)
      rv.setViewVisibility(R.id.album_media_bg_art, View.VISIBLE)
    } else {
      rv.setViewVisibility(R.id.album_media_bg_art, View.GONE)
    }
    rv.setImageViewBitmap(R.id.album_media_scrim, SignatureWidgetArt.drawDarkBottomScrim(180, 120))
    rv.setTextViewText(R.id.album_media_title, data.media.title)
    rv.setTextViewText(R.id.album_media_artist, data.media.artist)
    rv.setTextViewText(R.id.album_media_play_btn, if (data.media.isPlaying) "⏸" else "▶")
    rv.setColorStateList(R.id.album_media_play_btn, "setBackgroundTintList", ColorStateList.valueOf(android.graphics.Color.WHITE))
    rv.setTextColor(R.id.album_media_play_btn, android.graphics.Color.BLACK)

    val progress = if (data.media.durationMs > 0L) {
      (data.media.positionMs.toFloat() / data.media.durationMs.toFloat()).coerceIn(0.02f, 1f)
    } else if (data.media.isPlaying) 0.35f else 0.02f
    val phase = ((System.currentTimeMillis() % 100_000L) / 450f).toFloat()
    val waveW = ((sizeSpec.sizeF.width - 116f).coerceAtLeast(120f) * density).roundToInt()
    val waveBmp = SignatureWidgetArt.drawAnimatedWaveProgress(
      widthPx = waveW,
      heightPx = (24f * density).roundToInt(),
      progress = progress,
      phaseRad = phase,
      isPlaying = data.media.isPlaying,
    )
    rv.setImageViewBitmap(R.id.album_media_wave, waveBmp)

    rv.setOnClickPendingIntent(R.id.album_media_prev_btn, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.MEDIA_PREV, appWidgetId * 10 + 1))
    rv.setOnClickPendingIntent(R.id.album_media_play_btn, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.MEDIA_PLAY_PAUSE, appWidgetId * 10 + 2))
    rv.setOnClickPendingIntent(R.id.album_media_next_btn, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.MEDIA_NEXT, appWidgetId * 10 + 3))
    rv.setOnClickPendingIntent(R.id.album_media_root, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_STUDIO, appWidgetId * 10 + 4))
    return rv
  }

  private fun buildSingleToolWidget(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    symbol: String,
    label: String,
    active: Boolean,
    tapAction: TapActionType,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_tool_single)
    val bg = if (active) palette.primary else palette.background
    val fg = if (active) palette.onPrimary else palette.onSurface
    rv.setColorStateList(R.id.tool_single_root, "setBackgroundTintList", ColorStateList.valueOf(bg))
    rv.setTextViewText(R.id.tool_single_symbol, symbol)
    rv.setTextColor(R.id.tool_single_symbol, fg)
    rv.setTextViewText(R.id.tool_single_label, label)
    rv.setTextColor(R.id.tool_single_label, if (active) palette.onPrimary else palette.onSurfaceVariant)
    rv.setOnClickPendingIntent(
      R.id.tool_single_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, tapAction, appWidgetId * 10 + 1),
    )
    return rv
  }

  private fun artCard(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    bitmap: android.graphics.Bitmap,
    caption: String,
    tapAction: TapActionType,
    transparentBg: Boolean,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_art_card)
    if (transparentBg) {
      rv.setColorStateList(R.id.art_card_root, "setBackgroundTintList", ColorStateList.valueOf(0x00000000))
    } else {
      rv.setColorStateList(R.id.art_card_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    }
    rv.setImageViewBitmap(R.id.art_card_image, bitmap)
    if (caption.isBlank()) {
      rv.setViewVisibility(R.id.art_card_caption, View.GONE)
    } else {
      rv.setViewVisibility(R.id.art_card_caption, View.VISIBLE)
      rv.setTextViewText(R.id.art_card_caption, caption)
      rv.setTextColor(R.id.art_card_caption, palette.onSurfaceVariant)
    }
    rv.setOnClickPendingIntent(
      R.id.art_card_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, tapAction, appWidgetId * 10 + 7),
    )
    return rv
  }

  private fun buildHabits(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val first = data.habits.firstOrNull()
    val done = first?.completedToday == true
    val rv = buildStatActionCard(
      context = context,
      appWidgetId = appWidgetId,
      palette = palette,
      eyebrow = "DAILY HABIT",
      primary = first?.title ?: "Add a habit",
      secondary = first?.let { "${it.streakDays} day streak" } ?: "Tap to open Tessera",
      pillText = if (done) "✓ Done today" else "Mark done",
      pillActive = done,
      tapAction = if (first != null) TapActionType.TOGGLE_FIRST_HABIT else TapActionType.OPEN_STUDIO,
      rootAction = TapActionType.OPEN_STUDIO,
    )
    return rv
  }

  private fun buildSteps(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val steps = data.steps
    val pct = if (steps.dailyGoal > 0) ((steps.stepsToday * 100) / steps.dailyGoal).coerceAtMost(999) else 0
    return buildStatActionCard(
      context = context,
      appWidgetId = appWidgetId,
      palette = palette,
      eyebrow = "STEPS",
      primary = if (steps.hasPermission) "${steps.stepsToday}" else "Permission needed",
      secondary = if (steps.hasPermission) "$pct% of ${steps.dailyGoal} goal" else "Allow Activity Recognition",
      pillText = if (steps.hasPermission) "${pct}% Today" else "Enable in App",
      pillActive = pct >= 100,
      tapAction = TapActionType.OPEN_STUDIO,
      rootAction = TapActionType.OPEN_STUDIO,
    )
  }

  private fun buildScreenTime(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val st = data.screenTime
    val h = st.totalMinutesToday / 60
    val m = st.totalMinutesToday % 60
    val topApp = st.topApps.firstOrNull()?.let { "${it.appLabel} (${it.minutesToday}m)" } ?: "No usage yet"
    return buildStatActionCard(
      context = context,
      appWidgetId = appWidgetId,
      palette = palette,
      eyebrow = "SCREEN TIME",
      primary = if (st.hasPermission) "${h}h ${m}m" else "Enable Access",
      secondary = if (st.hasPermission) "${st.unlockCountToday} unlocks · $topApp" else "Grant Usage Access",
      pillText = if (st.hasPermission) "Wellbeing ↗" else "Grant ↗",
      pillActive = false,
      tapAction = TapActionType.OPEN_DIGITAL_WELLBEING,
      rootAction = TapActionType.OPEN_DIGITAL_WELLBEING,
    )
  }

  private fun buildStatActionCard(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    eyebrow: String,
    primary: String,
    secondary: String,
    pillText: String,
    pillActive: Boolean,
    tapAction: TapActionType,
    rootAction: TapActionType,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_stat_action)
    rv.setColorStateList(R.id.stat_action_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))
    rv.setTextColor(R.id.stat_eyebrow, palette.onSurfaceVariant)
    rv.setTextColor(R.id.stat_primary_value, palette.onSurface)
    rv.setTextColor(R.id.stat_secondary_line, palette.onSurfaceVariant)
    rv.setColorStateList(
      R.id.stat_action_pill,
      "setBackgroundTintList",
      ColorStateList.valueOf(if (pillActive) palette.primary else palette.primaryContainer),
    )
    rv.setTextColor(R.id.stat_action_pill, if (pillActive) palette.onPrimary else palette.onPrimaryContainer)
    rv.setTextViewText(R.id.stat_eyebrow, eyebrow)
    rv.setTextViewText(R.id.stat_primary_value, primary)
    rv.setTextViewText(R.id.stat_secondary_line, secondary)
    rv.setTextViewText(R.id.stat_action_pill, pillText)
    rv.setOnClickPendingIntent(
      R.id.stat_action_root,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, rootAction, appWidgetId * 10 + 1),
    )
    rv.setOnClickPendingIntent(
      R.id.stat_action_pill,
      TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, tapAction, appWidgetId * 10 + 2),
    )
    return rv
  }

  private fun buildToolsPanel(
    context: Context,
    appWidgetId: Int,
    palette: WidgetPaletteArgb,
    data: WidgetRenderData,
  ): RemoteViews {
    val rv = RemoteViews(context.packageName, R.layout.widget_tools_panel)
    rv.setColorStateList(R.id.tools_panel_root, "setBackgroundTintList", ColorStateList.valueOf(palette.background))

    val torchOn = data.flashlightOn
    rv.setColorStateList(R.id.tool_btn_torch, "setBackgroundTintList", ColorStateList.valueOf(if (torchOn) palette.primary else palette.primaryContainer))
    rv.setTextColor(R.id.tool_btn_torch, if (torchOn) palette.onPrimary else palette.onPrimaryContainer)
    rv.setTextViewText(R.id.tool_btn_torch, if (torchOn) "Torch ON" else "Torch")

    val ringer = ToolsController.ringerLabel(context)
    rv.setColorStateList(R.id.tool_btn_ringer, "setBackgroundTintList", ColorStateList.valueOf(palette.secondaryContainer))
    rv.setTextColor(R.id.tool_btn_ringer, palette.onSecondaryContainer)
    rv.setTextViewText(R.id.tool_btn_ringer, ringer)

    val dndOn = ToolsController.isDndActive(context)
    rv.setColorStateList(R.id.tool_btn_dnd, "setBackgroundTintList", ColorStateList.valueOf(if (dndOn) palette.accent else palette.secondaryContainer))
    rv.setTextColor(R.id.tool_btn_dnd, if (dndOn) palette.onPrimary else palette.onSecondaryContainer)
    rv.setTextViewText(R.id.tool_btn_dnd, if (dndOn) "DND ON" else "DND")

    rv.setColorStateList(R.id.tool_btn_internet, "setBackgroundTintList", ColorStateList.valueOf(palette.surfaceVariant))
    rv.setTextColor(R.id.tool_btn_internet, palette.onSurface)
    rv.setTextViewText(R.id.tool_btn_internet, "Wi-Fi ↗")

    rv.setOnClickPendingIntent(R.id.tool_btn_torch, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.TOGGLE_FLASHLIGHT, appWidgetId * 10 + 1))
    rv.setOnClickPendingIntent(R.id.tool_btn_ringer, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.CYCLE_RINGER_MODE, appWidgetId * 10 + 2))
    rv.setOnClickPendingIntent(R.id.tool_btn_dnd, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.TOGGLE_DND, appWidgetId * 10 + 3))
    rv.setOnClickPendingIntent(R.id.tool_btn_internet, TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_INTERNET_PANEL, appWidgetId * 10 + 4))
    return rv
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
    val blueprint = WidgetServiceLocator.repository(context).findBlueprintById(blueprintId)
      ?: BuiltInBlueprints.findById(blueprintId)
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

  fun attachStackFillIn(rv: RemoteViews, fillIn: android.content.Intent) {
    val rootIds = intArrayOf(
      R.id.art_card_root,
      R.id.tools_panel_root,
      R.id.ataglance_root,
      R.id.clock_stacked_root,
      R.id.bauhaus_clock_root,
      R.id.calendar_root,
      R.id.weather_root,
      R.id.media_root,
      R.id.battery_root,
      R.id.focus_root,
      R.id.toggles_root,
      R.id.stat_action_root,
      R.id.album_media_root,
      R.id.tool_single_root,
      R.id.widget_primary_tap,
    )
    rootIds.forEach { rv.setOnClickFillInIntent(it, fillIn) }
  }

  fun defaultPresetForWorld(world: WidgetWorld): WidgetColorPreset = when (world) {
    WidgetWorld.NOTHING_DOT_MATRIX -> WidgetColorPreset.NOTHING_TRITONE
    WidgetWorld.PASTEL_FEAST -> WidgetColorPreset.ROSE_BERRY
    WidgetWorld.RETRO_DECK -> WidgetColorPreset.HONEY_ESPRESSO
    else -> WidgetColorPreset.DYNAMIC_MONET
  }
}
