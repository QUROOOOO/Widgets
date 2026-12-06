package com.archak.tessera.core.sensors

import android.content.Context
import com.archak.tessera.core.data.TesseraRepository
import com.archak.tessera.core.model.WidgetRenderData
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext

class WidgetDataAggregator(
  private val context: Context,
  private val repository: TesseraRepository,
  val batteryRepo: BatteryAndBleRepository = BatteryAndBleRepository(context),
  val screenTimeAndStepsRepo: ScreenTimeAndStepsRepository = ScreenTimeAndStepsRepository(context),
  val calendarAndTorchRepo: CalendarAndTorchRepository = CalendarAndTorchRepository(context),
) {
  suspend fun collectSnapshot(): WidgetRenderData = withContext(Dispatchers.IO) {
    coroutineScope {
      val weatherDeferred = async { repository.getCachedWeather() }
      val timerDeferred = async { repository.getFocusTimer() }
      val stepsDeferred = async { screenTimeAndStepsRepo.readStepsToday() }

      WidgetRenderData(
        weather = weatherDeferred.await(),
        media = MediaBridgeService.readActiveMediaState(context),
        battery = batteryRepo.readPhoneBattery(),
        habits = repository.db.getHabits(),
        notes = repository.db.getNotes(),
        events = calendarAndTorchRepo.readUpcomingEvents(),
        screenTime = screenTimeAndStepsRepo.readScreenTimeToday(),
        steps = stepsDeferred.await(),
        focusTimer = timerDeferred.await(),
        flashlightOn = calendarAndTorchRepo.isTorchOn(),
        nowEpochMs = System.currentTimeMillis(),
      )
    }
  }
}
