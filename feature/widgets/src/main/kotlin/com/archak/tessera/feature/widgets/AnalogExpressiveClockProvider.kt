package com.archak.tessera.feature.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.res.Configuration
import android.os.Bundle
import android.util.SizeF
import android.util.TypedValue
import android.widget.RemoteViews
import com.archak.tessera.core.blueprint.TapActionType
import com.archak.tessera.core.designsystem.WidgetPaletteResolver
import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetWorld
import com.archak.tessera.core.renderer.NativeClockFactory

/**
 * Native API 31+ AnalogClock widget using custom generated Icon dial & hands.
 * Locks `AnalogClock` to an exact 1:1 square per `OPTION_APPWIDGET_SIZES` so the
 * scalloped wave border is ALWAYS a true circle with zero oval squishing.
 */
class AnalogExpressiveClockProvider : AppWidgetProvider() {

  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES
    val palette = WidgetPaletteResolver.resolve(context, WidgetWorld.MATERIAL_EXPRESSIVE, dark, true)
    val icons = NativeClockFactory.createClockIcons(360, ExpressiveShapeId.COOKIE_12, palette)

    for (id in appWidgetIds) {
      val options = appWidgetManager.getAppWidgetOptions(id)
      val sizes = WidgetSizeSpec.extractSizes(options, fallbackWidthDp = 156f, fallbackHeightDp = 156f)
      val map = LinkedHashMap<SizeF, RemoteViews>(sizes.size)
      for (spec in sizes) {
        val sideDp = minOf(spec.sizeF.width, spec.sizeF.height).coerceAtLeast(96f)
        val rv = RemoteViews(context.packageName, R.layout.tessera_analog_clock_widget).apply {
          setViewLayoutWidth(R.id.native_analog_clock, sideDp, TypedValue.COMPLEX_UNIT_DIP)
          setViewLayoutHeight(R.id.native_analog_clock, sideDp, TypedValue.COMPLEX_UNIT_DIP)
          setIcon(R.id.native_analog_clock, "setDial", icons.dial)
          setIcon(R.id.native_analog_clock, "setHourHand", icons.hourHand)
          setIcon(R.id.native_analog_clock, "setMinuteHand", icons.minuteHand)
          setIcon(R.id.native_analog_clock, "setSecondHand", icons.secondHand)
          setOnClickPendingIntent(
            R.id.analog_clock_root,
            TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_ALARM, id),
          )
        }
        map[spec.sizeF] = rv
      }
      val finalRv = if (map.size == 1) map.values.first() else RemoteViews(map)
      appWidgetManager.updateAppWidget(id, finalRv)
    }
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
  }
}
