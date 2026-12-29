package com.archak.tessera.feature.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.appwidget.AppWidgetProviderInfo
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.AlarmClock
import android.provider.Settings
import android.view.View
import android.widget.RemoteViews
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.blueprint.TapActionType
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

abstract class TesseraBlueprintWidgetProvider : AppWidgetProvider() {

  protected abstract val defaultBlueprintId: String

  protected open val useFastSnapshot: Boolean = false

  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repo = WidgetServiceLocator.repository(context)
        val agg = WidgetServiceLocator.aggregator(context)
        val data = if (useFastSnapshot) agg.collectFastSnapshot() else agg.collectSnapshot()
        for (id in appWidgetIds) {
          val options = appWidgetManager.getAppWidgetOptions(id)
          val rv = buildRemoteViews(context, id, options, data)
          appWidgetManager.updateAppWidget(id, rv)
        }
        if (Build.VERSION.SDK_INT >= 35 && repo.shouldPushWidgetPreviews()) {
          val previewRv = buildRemoteViews(context, AppWidgetManager.INVALID_APPWIDGET_ID, Bundle(), data)
          runCatching {
            appWidgetManager.setWidgetPreview(
              ComponentName(context, this@TesseraBlueprintWidgetProvider::class.java),
              AppWidgetProviderInfo.WIDGET_CATEGORY_HOME_SCREEN or AppWidgetProviderInfo.WIDGET_CATEGORY_KEYGUARD,
              previewRv,
            )
            repo.markWidgetPreviewsPushed()
          }
        }
      } finally {
        WidgetLiveSyncScheduler.syncClockTickAlarm(context)
        pending.finish()
      }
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

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    val db = WidgetServiceLocator.repository(context).db
    appWidgetIds.forEach { db.deleteWidgetInstance(it) }
    WidgetLiveSyncScheduler.syncClockTickAlarm(context)
  }

  private fun buildRemoteViews(
    context: Context,
    appWidgetId: Int,
    options: Bundle,
    data: WidgetRenderData,
  ): RemoteViews = NativeWidgetBuilder.buildResponsive(
    context = context,
    appWidgetId = appWidgetId,
    defaultBlueprintId = defaultBlueprintId,
    options = options,
    data = data,
  )

  private fun collectTapActions(blueprintId: String): List<TapActionType> = when (blueprintId) {
    "retro_media_deck" -> listOf(TapActionType.MEDIA_PREV, TapActionType.MEDIA_PLAY_PAUSE, TapActionType.MEDIA_NEXT)
    "quick_controls_bar" -> listOf(TapActionType.TOGGLE_FLASHLIGHT, TapActionType.REFRESH_WEATHER, TapActionType.OPEN_STUDIO)
    "pomodoro_focus_pill" -> listOf(TapActionType.OPEN_STUDIO, TapActionType.TIMER_TOGGLE, TapActionType.TIMER_RESET)
    "pastel_habit_heatmap" -> listOf(TapActionType.TOGGLE_FIRST_HABIT)
    "atmosphere_weather_spline", "nothing_coord_weather" -> listOf(TapActionType.REFRESH_WEATHER)
    "m3_expressive_cookie_clock", "nothing_dot_clock", "minimal_editorial_clock" -> listOf(TapActionType.OPEN_ALARM)
    "pixel_battery_hub" -> listOf(TapActionType.OPEN_BATTERY_SETTINGS)
    else -> listOf(TapActionType.OPEN_STUDIO)
  }

  companion object {
    private fun resolveFirstLaunchable(context: Context, vararg actions: String): Intent {
      val pm = context.packageManager
      for (action in actions) {
        val candidate = Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        if (candidate.resolveActivity(pm) != null) return candidate
      }
      return Intent(Settings.ACTION_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    }

    fun buildActionPendingIntent(context: Context, actionType: TapActionType, requestCode: Int): PendingIntent {
      val launchIntent: Intent? = when (actionType) {
        TapActionType.OPEN_ALARM -> Intent(AlarmClock.ACTION_SHOW_ALARMS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        TapActionType.OPEN_BATTERY_SETTINGS -> Intent(Intent.ACTION_POWER_USAGE_SUMMARY).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        TapActionType.OPEN_DIGITAL_WELLBEING -> Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        TapActionType.OPEN_CALENDAR -> Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_APP_CALENDAR).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        TapActionType.OPEN_INTERNET_PANEL -> resolveFirstLaunchable(
          context,
          Settings.Panel.ACTION_INTERNET_CONNECTIVITY,
          Settings.ACTION_WIFI_SETTINGS,
        )
        TapActionType.OPEN_BLUETOOTH_SETTINGS -> resolveFirstLaunchable(
          context,
          Settings.ACTION_BLUETOOTH_SETTINGS,
        )
        TapActionType.OPEN_HOTSPOT_SETTINGS -> resolveFirstLaunchable(
          context,
          Settings.ACTION_WIRELESS_SETTINGS,
        )
        TapActionType.OPEN_NFC_PANEL -> resolveFirstLaunchable(
          context,
          Settings.Panel.ACTION_NFC,
          Settings.ACTION_NFC_SETTINGS,
        )
        TapActionType.OPEN_VOLUME_PANEL -> resolveFirstLaunchable(
          context,
          Settings.Panel.ACTION_VOLUME,
          Settings.ACTION_SOUND_SETTINGS,
        )
        TapActionType.OPEN_STUDIO, TapActionType.NONE ->
          context.packageManager.getLaunchIntentForPackage(context.packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        else -> null
      }

      if (launchIntent != null) {
        return PendingIntent.getActivity(
          context,
          requestCode,
          launchIntent,
          PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
        )
      }

      val broadcastAction = when (actionType) {
        TapActionType.REFRESH_WEATHER -> WidgetActionReceiver.ACTION_REFRESH_WEATHER
        TapActionType.MEDIA_PLAY_PAUSE -> WidgetActionReceiver.ACTION_MEDIA_PLAY_PAUSE
        TapActionType.MEDIA_NEXT -> WidgetActionReceiver.ACTION_MEDIA_NEXT
        TapActionType.MEDIA_PREV -> WidgetActionReceiver.ACTION_MEDIA_PREV
        TapActionType.TOGGLE_FIRST_HABIT -> WidgetActionReceiver.ACTION_TOGGLE_HABIT
        TapActionType.TIMER_TOGGLE -> WidgetActionReceiver.ACTION_TIMER_TOGGLE
        TapActionType.TIMER_RESET -> WidgetActionReceiver.ACTION_TIMER_RESET
        TapActionType.TOGGLE_FLASHLIGHT -> WidgetActionReceiver.ACTION_TOGGLE_FLASHLIGHT
        TapActionType.CYCLE_RINGER_MODE -> WidgetActionReceiver.ACTION_CYCLE_RINGER
        TapActionType.TOGGLE_DND -> WidgetActionReceiver.ACTION_TOGGLE_DND
        TapActionType.VOLUME_UP -> WidgetActionReceiver.ACTION_VOLUME_UP
        TapActionType.VOLUME_DOWN -> WidgetActionReceiver.ACTION_VOLUME_DOWN
        else -> WidgetActionReceiver.ACTION_REFRESH_WEATHER
      }
      val intent = Intent(context, WidgetActionReceiver::class.java).apply { action = broadcastAction }
      return PendingIntent.getBroadcast(
        context,
        requestCode,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
      )
    }
  }
}

class AtAGlanceWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "pixel_at_a_glance_pro"
}

class ClockWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "m3_expressive_cookie_clock"
  override val useFastSnapshot = true
}

class WeatherWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "atmosphere_weather_spline"
}

class MediaWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "media_album_art_player"
  override val useFastSnapshot = true
}

class BatteryWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "pixel_battery_hub"
  override val useFastSnapshot = true
}

class HabitsWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "pastel_habit_heatmap"
  override val useFastSnapshot = true
}

class AgendaNotesWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "minimal_agenda_notes"
}

class ScreenTimeWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "glass_screen_time"
}

class StepsWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "expressive_steps_burst"
}

class FocusTimerWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "pomodoro_focus_pill"
  override val useFastSnapshot = true
}

class QuickControlsWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "tools_quick_panel"
  override val useFastSnapshot = true
}

class SingleToolWidgetReceiver : TesseraBlueprintWidgetProvider() {
  override val defaultBlueprintId = "tool_single_torch"
  override val useFastSnapshot = true
}
