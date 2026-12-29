package com.archak.tessera.feature.widgets

import android.app.AlarmManager
import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import java.util.Calendar

/**
 * Battery-friendly real-time refresh coordinator for pinned Tessera widgets.
 * - Schedules next-minute clock ticks ONLY when bitmap-based clock widgets are pinned.
 * - Dispatches targeted broadcasts when media, battery, ringer, or focus timer states change.
 */
object WidgetLiveSyncScheduler {

  const val ACTION_CLOCK_TICK = "com.archak.tessera.ACTION_CLOCK_TICK"
  const val ACTION_TIMER_FINISHED = "com.archak.tessera.ACTION_TIMER_FINISHED"
  private const val REQ_CLOCK_TICK = 4001
  private const val REQ_TIMER_FINISHED = 4002

  fun syncClockTickAlarm(context: Context) {
    val appCtx = context.applicationContext
    val mgr = AppWidgetManager.getInstance(appCtx)
    val hasClocks = mgr.getAppWidgetIds(ComponentName(appCtx, ClockWidgetReceiver::class.java)).isNotEmpty() ||
      mgr.getAppWidgetIds(ComponentName(appCtx, UniversalStackProvider::class.java)).isNotEmpty()

    val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = PendingIntent.getBroadcast(
      appCtx,
      REQ_CLOCK_TICK,
      Intent(appCtx, WidgetActionReceiver::class.java).apply { action = ACTION_CLOCK_TICK },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )

    if (!hasClocks) {
      am.cancel(pi)
      return
    }

    val nextMinute = Calendar.getInstance().apply {
      add(Calendar.MINUTE, 1)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 250)
    }.timeInMillis

    runCatching {
      am.setAndAllowWhileIdle(AlarmManager.RTC, nextMinute, pi)
    }
  }

  fun scheduleTimerFinish(context: Context, endEpochMs: Long) {
    val appCtx = context.applicationContext
    val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = PendingIntent.getBroadcast(
      appCtx,
      REQ_TIMER_FINISHED,
      Intent(appCtx, WidgetActionReceiver::class.java).apply { action = ACTION_TIMER_FINISHED },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    if (endEpochMs <= System.currentTimeMillis()) {
      am.cancel(pi)
      return
    }
    runCatching {
      am.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, endEpochMs, pi)
    }
  }

  fun cancelTimerFinish(context: Context) {
    val appCtx = context.applicationContext
    val am = appCtx.getSystemService(Context.ALARM_SERVICE) as? AlarmManager ?: return
    val pi = PendingIntent.getBroadcast(
      appCtx,
      REQ_TIMER_FINISHED,
      Intent(appCtx, WidgetActionReceiver::class.java).apply { action = ACTION_TIMER_FINISHED },
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
    am.cancel(pi)
  }

  fun refreshTargets(context: Context, vararg classes: Class<*>) {
    val appCtx = context.applicationContext
    val mgr = AppWidgetManager.getInstance(appCtx)
    for (cls in classes) {
      val cn = ComponentName(appCtx, cls)
      val ids = mgr.getAppWidgetIds(cn)
      if (ids.isNotEmpty()) {
        appCtx.sendBroadcast(
          Intent(appCtx, cls).apply {
            action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
          },
        )
      }
    }
  }
}
