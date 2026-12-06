package com.archak.tessera.core.blueprint

import com.archak.tessera.core.model.WidgetRenderData
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import kotlin.math.roundToInt

object BlueprintEvaluator {

  private val tokenRegex = Regex("\\{([a-zA-Z0-9_.]+)\\}")

  fun evaluate(expression: String, data: WidgetRenderData): String {
    if (!expression.contains('{')) return expression
    return tokenRegex.replace(expression) { match ->
      resolveToken(match.groupValues[1], data)
    }
  }

  private fun resolveToken(key: String, data: WidgetRenderData): String {
    val now = Date(data.nowEpochMs)
    return when (key) {
      "time.hhmm" -> SimpleDateFormat("HH:mm", Locale.getDefault()).format(now)
      "time.hhmm12" -> SimpleDateFormat("h:mm", Locale.getDefault()).format(now)
      "time.ampm" -> SimpleDateFormat("a", Locale.getDefault()).format(now)
      "time.ss" -> SimpleDateFormat("ss", Locale.getDefault()).format(now)
      "date.full" -> SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now)
      "date.day" -> SimpleDateFormat("EEEE", Locale.getDefault()).format(now)
      "date.short" -> SimpleDateFormat("MMM d", Locale.getDefault()).format(now)

      "weather.temp" -> "${data.weather.currentTempC.roundToInt()}°"
      "weather.feels" -> "${data.weather.feelsLikeC.roundToInt()}°"
      "weather.high" -> "${data.weather.highTempC.roundToInt()}°"
      "weather.low" -> "${data.weather.lowTempC.roundToInt()}°"
      "weather.cond" -> data.weather.conditionLabel
      "weather.city" -> data.weather.locationName
      "weather.aqi" -> "AQI ${data.weather.airQuality.aqi} · ${data.weather.airQuality.categoryLabel}"
      "weather.uv" -> "UV ${String.format(Locale.US, "%.1f", data.weather.uvIndex)}"
      "weather.humidity" -> "${data.weather.humidityPercent}%"
      "weather.wind" -> "${data.weather.windSpeedKmh.roundToInt()} km/h"
      "weather.latlon" -> String.format(
        Locale.US,
        "%.2f°N %.2f°E",
        data.weather.latitude,
        data.weather.longitude,
      )

      "media.title" -> data.media.title
      "media.artist" -> data.media.artist
      "media.status" -> if (data.media.isPlaying) "PLAYING" else "PAUSED"

      "battery.phone" -> "${data.battery.phonePercent}%"
      "battery.status" -> when {
        data.battery.isCharging && data.battery.timeToFullMinutes != null ->
          "Charging · ${data.battery.timeToFullMinutes}m left"
        data.battery.isCharging -> "Charging · ${String.format(Locale.US, "%.1f", data.battery.chargeWatts)}W"
        else -> "Discharging · ${String.format(Locale.US, "%.1f", data.battery.temperatureC)}°C"
      }
      "battery.temp" -> "${String.format(Locale.US, "%.1f", data.battery.temperatureC)}°C"
      "battery.accessory" -> data.battery.bleDevices.firstOrNull()?.let { "${it.name} ${it.batteryPercent}%" }
        ?: data.battery.companionAccessories.firstOrNull()?.let { "${it.name} ${it.batteryPercent}%" }
        ?: "No BLE accessory"

      "steps.today" -> data.steps.stepsToday.toString()
      "steps.goal" -> data.steps.dailyGoal.toString()
      "steps.pct" -> {
        val pct = ((data.steps.stepsToday.toFloat() / data.steps.dailyGoal.coerceAtLeast(1)) * 100f)
          .roundToInt()
          .coerceIn(0, 999)
        "$pct%"
      }

      "screentime.total" -> {
        val h = data.screenTime.totalMinutesToday / 60
        val m = data.screenTime.totalMinutesToday % 60
        if (h > 0) "${h}h ${m}m" else "${m}m"
      }
      "screentime.unlocks" -> "${data.screenTime.unlockCountToday} unlocks"
      "screentime.topapp" -> data.screenTime.topApps.firstOrNull()?.let {
        "${it.appLabel} (${it.minutesToday}m)"
      } ?: "Grant Usage Access"

      "timer.remaining" -> {
        val mins = data.focusTimer.remainingSeconds / 60
        val secs = data.focusTimer.remainingSeconds % 60
        String.format(Locale.US, "%02d:%02d", mins, secs)
      }
      "timer.label" -> data.focusTimer.label
      "timer.state" -> if (data.focusTimer.isRunning) "RUNNING" else "PAUSED"

      "habits.done" -> data.habits.count { it.completedToday }.toString()
      "habits.total" -> data.habits.size.toString()
      "habits.summary" -> {
        val done = data.habits.count { it.completedToday }
        val total = data.habits.size
        "$done/$total done today"
      }
      "habits.top" -> data.habits.firstOrNull()?.let {
        "${it.title} · ${it.streakDays}d"
      } ?: "Add a habit"

      "agenda.next" -> data.events.firstOrNull()?.title ?: "Clear schedule"
      "agenda.time" -> data.events.firstOrNull()?.let { ev ->
        SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(ev.startEpochMs))
      } ?: "All day free"

      "note.title" -> data.notes.firstOrNull()?.title ?: "Quick Note"
      "note.body" -> data.notes.firstOrNull()?.body?.ifBlank { "Tap to jot down a thought" }
        ?: "Tap to jot down a thought"

      "ataglance.headline" -> data.events.firstOrNull()?.title ?: "${data.weather.conditionLabel} · ${data.weather.currentTempC.roundToInt()}°"
      "ataglance.subline" -> data.events.firstOrNull()?.let {
        val t = SimpleDateFormat("h:mm a", Locale.getDefault()).format(Date(it.startEpochMs))
        "$t · ${data.weather.currentTempC.roundToInt()}° ${data.weather.locationName}"
      } ?: "${data.date.let { SimpleDateFormat("EEE, MMM d", Locale.getDefault()).format(now) }} · ${data.battery.phonePercent}% battery"

      "flashlight.state" -> if (data.flashlightOn) "TORCH ON" else "TORCH OFF"
      else -> ""
    }
  }

  private val WidgetRenderData.date: Long get() = nowEpochMs
}
