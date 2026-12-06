package com.archak.tessera.feature.widgets

import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.res.Configuration
import android.widget.RemoteViews
import com.archak.tessera.core.blueprint.TapActionType
import com.archak.tessera.core.designsystem.WidgetPaletteResolver
import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetWorld
import com.archak.tessera.core.renderer.NativeClockFactory

/**
 * Native API 31+ AnalogClock widget using custom generated Icon dial & hands.
 * Runs at 60fps inside the launcher process with zero periodic background wakeups.
 */
class AnalogExpressiveClockProvider : AppWidgetProvider() {

  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    val dark = (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
      Configuration.UI_MODE_NIGHT_YES
    val palette = WidgetPaletteResolver.resolve(context, WidgetWorld.MATERIAL_EXPRESSIVE, dark, true)
    val icons = NativeClockFactory.createClockIcons(360, ExpressiveShapeId.COOKIE_12, palette)

    for (id in appWidgetIds) {
      val rv = RemoteViews(context.packageName, R.layout.tessera_analog_clock_widget).apply {
        setIcon(R.id.native_analog_clock, "setDial", icons.dial)
        setIcon(R.id.native_analog_clock, "setHourHand", icons.hourHand)
        setIcon(R.id.native_analog_clock, "setMinuteHand", icons.minuteHand)
        setIcon(R.id.native_analog_clock, "setSecondHand", icons.secondHand)
        setOnClickPendingIntent(
          R.id.analog_clock_root,
          TesseraBlueprintWidgetProvider.buildActionPendingIntent(context, TapActionType.OPEN_ALARM, id),
        )
      }
      appWidgetManager.updateAppWidget(id, rv)
    }
  }
}
