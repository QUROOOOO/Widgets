package com.archak.tessera.core.sensors

import android.Manifest
import android.app.AppOpsManager
import android.app.usage.UsageEvents
import android.app.usage.UsageStatsManager
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Process
import androidx.core.content.ContextCompat
import com.archak.tessera.core.model.AppUsageEntry
import com.archak.tessera.core.model.ScreenTimeSummary
import com.archak.tessera.core.model.StepsSummary
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withTimeoutOrNull
import java.util.Calendar
import kotlin.coroutines.resume
import kotlin.math.roundToInt

class ScreenTimeAndStepsRepository(private val context: Context) {

  private val stepPrefs by lazy {
    context.getSharedPreferences("tessera_steps", Context.MODE_PRIVATE)
  }

  fun hasUsageAccess(): Boolean {
    val appOps = context.getSystemService(Context.APP_OPS_SERVICE) as? AppOpsManager ?: return false
    val mode = appOps.unsafeCheckOpNoThrow(
      AppOpsManager.OPSTR_GET_USAGE_STATS,
      Process.myUid(),
      context.packageName,
    )
    return mode == AppOpsManager.MODE_ALLOWED
  }

  fun readScreenTimeToday(): ScreenTimeSummary {
    if (!hasUsageAccess()) return ScreenTimeSummary(hasPermission = false)
    val usm = context.getSystemService(Context.USAGE_STATS_SERVICE) as? UsageStatsManager
      ?: return ScreenTimeSummary(hasPermission = true)

    val cal = Calendar.getInstance().apply {
      set(Calendar.HOUR_OF_DAY, 0)
      set(Calendar.MINUTE, 0)
      set(Calendar.SECOND, 0)
      set(Calendar.MILLISECOND, 0)
    }
    val start = cal.timeInMillis
    val end = System.currentTimeMillis()
    val stats = usm.queryUsageStats(UsageStatsManager.INTERVAL_DAILY, start, end).orEmpty()
    val pm = context.packageManager

    val merged = stats
      .filter { it.totalTimeInForeground > 60_000L }
      .groupBy { it.packageName }
      .mapValues { (_, entries) -> entries.sumOf { it.totalTimeInForeground } }

    val totalMin = (merged.values.sum() / 60_000L).toInt()
    val top = merged.entries
      .sortedByDescending { it.value }
      .take(4)
      .map { (pkg, ms) ->
        val label = runCatching {
          pm.getApplicationLabel(pm.getApplicationInfo(pkg, 0)).toString()
        }.getOrDefault(pkg.substringAfterLast('.'))
        AppUsageEntry(pkg, label, (ms / 60_000L).toInt())
      }

    // Count real unlocks today using UsageEvents KEYGUARD_HIDDEN
    var unlocks = 0
    runCatching {
      val events = usm.queryEvents(start, end)
      val ev = UsageEvents.Event()
      while (events.hasNextEvent()) {
        events.getNextEvent(ev)
        if (ev.eventType == UsageEvents.Event.KEYGUARD_HIDDEN) {
          unlocks++
        }
      }
    }

    return ScreenTimeSummary(
      totalMinutesToday = totalMin,
      unlockCountToday = unlocks,
      yesterdayDeltaPercent = 0,
      topApps = top,
      hasPermission = true,
    )
  }

  fun hasActivityRecognitionPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.ACTIVITY_RECOGNITION) ==
      PackageManager.PERMISSION_GRANTED

  suspend fun readStepsToday(): StepsSummary {
    if (!hasActivityRecognitionPermission()) return StepsSummary(hasPermission = false)
    val sm = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
      ?: return StepsSummary(hasPermission = true)
    val stepSensor = sm.getDefaultSensor(Sensor.TYPE_STEP_COUNTER)
      ?: return StepsSummary(hasPermission = true)

    val rawTotal = withTimeoutOrNull(800L) {
      suspendCancellableCoroutine<Int?> { cont ->
        val listener = object : SensorEventListener {
          override fun onSensorChanged(event: SensorEvent) {
            sm.unregisterListener(this)
            if (cont.isActive) cont.resume(event.values.firstOrNull()?.roundToInt())
          }

          override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
        }
        sm.registerListener(listener, stepSensor, SensorManager.SENSOR_DELAY_NORMAL)
        cont.invokeOnCancellation { sm.unregisterListener(listener) }
      }
    }

    val cal = Calendar.getInstance()
    val dayKey = "${cal.get(Calendar.YEAR)}-${cal.get(Calendar.DAY_OF_YEAR)}"
    val savedDay = stepPrefs.getString("day_key", "")
    val currentTotal = rawTotal ?: stepPrefs.getInt("last_raw", 0)
    var baseline = stepPrefs.getInt("baseline", currentTotal)
    if (savedDay != dayKey || currentTotal < baseline) {
      baseline = currentTotal
      stepPrefs.edit()
        .putString("day_key", dayKey)
        .putInt("baseline", baseline)
        .apply()
    }
    val today = (currentTotal - baseline).coerceAtLeast(0)
    stepPrefs.edit()
      .putInt("last_raw", currentTotal)
      .putInt("steps_$dayKey", today)
      .apply()

    // Read real last 7 days from SharedPreferences history (0 for days not yet recorded)
    val history = (6 downTo 0).map { daysAgo ->
      val dCal = (cal.clone() as Calendar).apply { add(Calendar.DAY_OF_YEAR, -daysAgo) }
      val key = "steps_${dCal.get(Calendar.YEAR)}-${dCal.get(Calendar.DAY_OF_YEAR)}"
      if (daysAgo == 0) today else stepPrefs.getInt(key, 0)
    }

    return StepsSummary(
      stepsToday = today,
      dailyGoal = 8000,
      weeklySteps = history,
      hasPermission = true,
    )
  }
}
