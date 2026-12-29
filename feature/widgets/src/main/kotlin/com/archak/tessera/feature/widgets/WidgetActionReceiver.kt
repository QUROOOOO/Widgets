package com.archak.tessera.feature.widgets

import android.appwidget.AppWidgetManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.view.KeyEvent
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.sensors.MediaBridgeService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class WidgetActionReceiver : BroadcastReceiver() {

  override fun onReceive(context: Context, intent: Intent) {
    val action = intent.action ?: return
    val pendingResult = goAsync()

    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repo = WidgetServiceLocator.repository(context)
        val agg = WidgetServiceLocator.aggregator(context)

        when (action) {
          ACTION_REFRESH_WEATHER -> {
            WeatherSyncWorker.enqueueImmediate(context)
            WidgetLiveSyncScheduler.refreshTargets(context, WeatherWidgetReceiver::class.java, AtAGlanceWidgetReceiver::class.java)
            return@launch
          }
          ACTION_MEDIA_PLAY_PAUSE -> {
            MediaBridgeService.dispatchTransportCommand(context, KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE)
            WidgetLiveSyncScheduler.refreshTargets(context, MediaWidgetReceiver::class.java, UniversalStackProvider::class.java)
            return@launch
          }
          ACTION_MEDIA_NEXT -> {
            MediaBridgeService.dispatchTransportCommand(context, KeyEvent.KEYCODE_MEDIA_NEXT)
            WidgetLiveSyncScheduler.refreshTargets(context, MediaWidgetReceiver::class.java, UniversalStackProvider::class.java)
            return@launch
          }
          ACTION_MEDIA_PREV -> {
            MediaBridgeService.dispatchTransportCommand(context, KeyEvent.KEYCODE_MEDIA_PREVIOUS)
            WidgetLiveSyncScheduler.refreshTargets(context, MediaWidgetReceiver::class.java, UniversalStackProvider::class.java)
            return@launch
          }
          ACTION_TOGGLE_HABIT -> {
            repo.toggleFirstHabit()
            WidgetLiveSyncScheduler.refreshTargets(context, HabitsWidgetReceiver::class.java, UniversalStackProvider::class.java)
            return@launch
          }
          ACTION_TIMER_TOGGLE -> {
            val timer = repo.toggleFocusTimer()
            if (timer.isRunning && timer.endEpochMs > 0L) {
              WidgetLiveSyncScheduler.scheduleTimerFinish(context, timer.endEpochMs)
            } else {
              WidgetLiveSyncScheduler.cancelTimerFinish(context)
            }
            WidgetLiveSyncScheduler.refreshTargets(context, FocusTimerWidgetReceiver::class.java)
            return@launch
          }
          ACTION_TIMER_RESET, WidgetLiveSyncScheduler.ACTION_TIMER_FINISHED -> {
            repo.resetFocusTimer()
            WidgetLiveSyncScheduler.cancelTimerFinish(context)
            WidgetLiveSyncScheduler.refreshTargets(context, FocusTimerWidgetReceiver::class.java)
            return@launch
          }
          ACTION_TOGGLE_FLASHLIGHT -> {
            agg.calendarAndTorchRepo.toggleTorch()
            WidgetLiveSyncScheduler.refreshTargets(context, QuickControlsWidgetReceiver::class.java, SingleToolWidgetReceiver::class.java)
            return@launch
          }
          ACTION_CYCLE_RINGER -> {
            ToolsController.cycleRingerMode(context)
            WidgetLiveSyncScheduler.refreshTargets(context, QuickControlsWidgetReceiver::class.java, SingleToolWidgetReceiver::class.java)
            return@launch
          }
          ACTION_TOGGLE_DND -> {
            ToolsController.toggleDnd(context)
            WidgetLiveSyncScheduler.refreshTargets(context, QuickControlsWidgetReceiver::class.java, SingleToolWidgetReceiver::class.java)
            return@launch
          }
          ACTION_VOLUME_UP -> {
            ToolsController.adjustMediaVolume(context, AudioManager.ADJUST_RAISE)
            WidgetLiveSyncScheduler.refreshTargets(context, QuickControlsWidgetReceiver::class.java, SingleToolWidgetReceiver::class.java)
            return@launch
          }
          ACTION_VOLUME_DOWN -> {
            ToolsController.adjustMediaVolume(context, AudioManager.ADJUST_LOWER)
            WidgetLiveSyncScheduler.refreshTargets(context, QuickControlsWidgetReceiver::class.java, SingleToolWidgetReceiver::class.java)
            return@launch
          }
          ACTION_STACK_CARD_CLICK -> {
            val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            val cardIndex = intent.getIntExtra("card_index", -1)
            val stack = if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) repo.getStack(appWidgetId) else null
            val card = if (stack != null && cardIndex in stack.cards.indices) stack.cards[cardIndex] else null
            val bp = card?.let { repo.findBlueprintById(it.blueprintId) ?: BuiltInBlueprints.findById(it.blueprintId) }
            val launch = context.packageManager.getLaunchIntentForPackage(context.packageName)
              ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
              ?.apply { if (bp != null) putExtra("open_blueprint_id", bp.id) }
            if (launch != null) runCatching { context.startActivity(launch) }
            return@launch
          }
          WidgetLiveSyncScheduler.ACTION_CLOCK_TICK,
          Intent.ACTION_TIME_TICK -> {
            WidgetLiveSyncScheduler.refreshTargets(
              context,
              ClockWidgetReceiver::class.java,
              AtAGlanceWidgetReceiver::class.java,
              UniversalStackProvider::class.java,
            )
            WidgetLiveSyncScheduler.syncClockTickAlarm(context)
            return@launch
          }
          Intent.ACTION_POWER_CONNECTED,
          Intent.ACTION_POWER_DISCONNECTED,
          Intent.ACTION_BATTERY_LOW,
          Intent.ACTION_BATTERY_OKAY -> {
            WidgetLiveSyncScheduler.refreshTargets(
              context,
              BatteryWidgetReceiver::class.java,
              AtAGlanceWidgetReceiver::class.java,
              UniversalStackProvider::class.java,
            )
            return@launch
          }
          AudioManager.RINGER_MODE_CHANGED_ACTION -> {
            WidgetLiveSyncScheduler.refreshTargets(
              context,
              QuickControlsWidgetReceiver::class.java,
              SingleToolWidgetReceiver::class.java,
            )
            return@launch
          }
          MediaBridgeService.ACTION_MEDIA_STATE_CHANGED -> {
            WidgetLiveSyncScheduler.refreshTargets(
              context,
              MediaWidgetReceiver::class.java,
              UniversalStackProvider::class.java,
            )
            return@launch
          }
          ACTION_STACK_NEXT, ACTION_STACK_PREV -> {
            val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
            if (appWidgetId != AppWidgetManager.INVALID_APPWIDGET_ID) {
              val stack = repo.getStack(appWidgetId) ?: UniversalStackProvider.defaultStack(appWidgetId)
              if (stack.cards.isNotEmpty()) {
                val delta = if (action == ACTION_STACK_NEXT) 1 else -1
                val nextIdx = Math.floorMod(stack.activeIndex + delta, stack.cards.size)
                repo.saveStack(stack.copy(activeIndex = nextIdx))
              }
            }
            WidgetLiveSyncScheduler.refreshTargets(context, UniversalStackProvider::class.java)
            return@launch
          }
          Intent.ACTION_USER_PRESENT,
          Intent.ACTION_SCREEN_ON -> {
            if (repo.isWeatherStale()) {
              WeatherSyncWorker.enqueueImmediate(context)
            }
          }
          Intent.ACTION_BOOT_COMPLETED,
          Intent.ACTION_MY_PACKAGE_REPLACED -> {
            WeatherSyncWorker.schedulePeriodic(context)
            WidgetLiveSyncScheduler.syncClockTickAlarm(context)
          }
        }
        WidgetUpdateDispatcher.refreshAll(context)
      } finally {
        pendingResult.finish()
      }
    }
  }

  companion object {
    const val ACTION_REFRESH_WEATHER = "com.archak.tessera.ACTION_REFRESH_WEATHER"
    const val ACTION_MEDIA_PLAY_PAUSE = "com.archak.tessera.ACTION_MEDIA_PLAY_PAUSE"
    const val ACTION_MEDIA_NEXT = "com.archak.tessera.ACTION_MEDIA_NEXT"
    const val ACTION_MEDIA_PREV = "com.archak.tessera.ACTION_MEDIA_PREV"
    const val ACTION_TOGGLE_HABIT = "com.archak.tessera.ACTION_TOGGLE_HABIT"
    const val ACTION_TIMER_TOGGLE = "com.archak.tessera.ACTION_TIMER_TOGGLE"
    const val ACTION_TIMER_RESET = "com.archak.tessera.ACTION_TIMER_RESET"
    const val ACTION_TOGGLE_FLASHLIGHT = "com.archak.tessera.ACTION_TOGGLE_FLASHLIGHT"
    const val ACTION_CYCLE_RINGER = "com.archak.tessera.ACTION_CYCLE_RINGER"
    const val ACTION_TOGGLE_DND = "com.archak.tessera.ACTION_TOGGLE_DND"
    const val ACTION_VOLUME_UP = "com.archak.tessera.ACTION_VOLUME_UP"
    const val ACTION_VOLUME_DOWN = "com.archak.tessera.ACTION_VOLUME_DOWN"
    const val ACTION_STACK_NEXT = "com.archak.tessera.ACTION_STACK_NEXT"
    const val ACTION_STACK_PREV = "com.archak.tessera.ACTION_STACK_PREV"
    const val ACTION_STACK_CARD_CLICK = "com.archak.tessera.ACTION_STACK_CARD_CLICK"
  }
}

object WidgetUpdateDispatcher {

  private val providers = listOf(
    UniversalStackProvider::class.java,
    AtAGlanceWidgetReceiver::class.java,
    ClockWidgetReceiver::class.java,
    AnalogExpressiveClockProvider::class.java,
    WeatherWidgetReceiver::class.java,
    MediaWidgetReceiver::class.java,
    BatteryWidgetReceiver::class.java,
    HabitsWidgetReceiver::class.java,
    AgendaNotesWidgetReceiver::class.java,
    ScreenTimeWidgetReceiver::class.java,
    StepsWidgetReceiver::class.java,
    FocusTimerWidgetReceiver::class.java,
    QuickControlsWidgetReceiver::class.java,
    SingleToolWidgetReceiver::class.java,
  )

  fun refreshAll(context: Context) {
    val appCtx = context.applicationContext
    val mgr = AppWidgetManager.getInstance(appCtx)
    for (cls in providers) {
      val cn = ComponentName(appCtx, cls)
      val ids = mgr.getAppWidgetIds(cn)
      if (ids.isNotEmpty()) {
        val intent = Intent(appCtx, cls).apply {
          action = AppWidgetManager.ACTION_APPWIDGET_UPDATE
          putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids)
        }
        appCtx.sendBroadcast(intent)
      }
    }
  }
}
