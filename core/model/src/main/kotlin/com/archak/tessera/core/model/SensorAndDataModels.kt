package com.archak.tessera.core.model

import kotlinx.serialization.Serializable

@Serializable
data class HourlyPoint(
  val hourLabel: String,
  val tempC: Double,
  val precipProb: Int,
  val uvIndex: Double,
  val weatherCode: Int,
)

@Serializable
data class DailyForecast(
  val dayLabel: String,
  val weatherCode: Int,
  val maxTempC: Double,
  val minTempC: Double,
)

@Serializable
data class AirQualitySnapshot(
  val aqi: Int = 28,
  val pm25: Double = 6.4,
  val pm10: Double = 12.1,
  val ozone: Double = 42.0,
  val categoryLabel: String = "Good",
)

@Serializable
data class WeatherSnapshot(
  val locationName: String = "Bengaluru",
  val latitude: Double = 12.9716,
  val longitude: Double = 77.5946,
  val currentTempC: Double = 24.5,
  val feelsLikeC: Double = 25.0,
  val weatherCode: Int = 2,
  val conditionLabel: String = "Partly Cloudy",
  val humidityPercent: Int = 62,
  val windSpeedKmh: Double = 11.4,
  val uvIndex: Double = 4.2,
  val highTempC: Double = 27.0,
  val lowTempC: Double = 18.0,
  val sunrise: String = "06:24",
  val sunset: String = "17:56",
  val hourly: List<HourlyPoint> = emptyList(),
  val daily: List<DailyForecast> = emptyList(),
  val airQuality: AirQualitySnapshot = AirQualitySnapshot(),
  val fetchedAtEpochMs: Long = 0L,
  val isSampleData: Boolean = true,
)

@Serializable
data class MediaState(
  val title: String = "Nothing Playing",
  val artist: String = "Tap to open music",
  val album: String = "",
  val packageName: String = "",
  val isPlaying: Boolean = false,
  val positionMs: Long = 0L,
  val durationMs: Long = 0L,
  val accentColorArgb: Int? = null,
  val artworkPath: String? = null,
  val hasPermission: Boolean = false,
)

@Serializable
data class BleBatteryDevice(
  val address: String,
  val name: String,
  val batteryPercent: Int,
)

@Serializable
data class AccessoryBattery(
  val name: String,
  val batteryPercent: Int,
  val source: String,
)

@Serializable
data class BatterySnapshot(
  val phonePercent: Int = 84,
  val isCharging: Boolean = false,
  val chargeWatts: Double = 0.0,
  val temperatureC: Double = 31.2,
  val timeToFullMinutes: Int? = null,
  val bleDevices: List<BleBatteryDevice> = emptyList(),
  val companionAccessories: List<AccessoryBattery> = emptyList(),
)

@Serializable
data class HabitItem(
  val id: String,
  val title: String,
  val completedToday: Boolean = false,
  val streakDays: Int = 0,
  val last7Days: List<Boolean> = List(7) { false },
  val accentRole: String = "primary",
)

@Serializable
data class ChecklistItem(
  val id: String,
  val text: String,
  val checked: Boolean = false,
)

@Serializable
data class StickyNote(
  val id: String,
  val title: String,
  val body: String = "",
  val isChecklist: Boolean = false,
  val items: List<ChecklistItem> = emptyList(),
  val updatedAtEpochMs: Long = 0L,
)

@Serializable
data class CalendarEventItem(
  val id: Long,
  val title: String,
  val startEpochMs: Long,
  val endEpochMs: Long,
  val location: String = "",
  val calendarColorArgb: Int = 0xFF4285F4.toInt(),
  val allDay: Boolean = false,
)

@Serializable
data class AppUsageEntry(
  val packageName: String,
  val appLabel: String,
  val minutesToday: Int,
)

@Serializable
data class ScreenTimeSummary(
  val totalMinutesToday: Int = 0,
  val unlockCountToday: Int = 0,
  val yesterdayDeltaPercent: Int = 0,
  val topApps: List<AppUsageEntry> = emptyList(),
  val hasPermission: Boolean = false,
)

@Serializable
data class StepsSummary(
  val stepsToday: Int = 0,
  val dailyGoal: Int = 8000,
  val weeklySteps: List<Int> = List(7) { 0 },
  val hasPermission: Boolean = false,
)

@Serializable
data class FocusTimerState(
  val label: String = "Deep Focus",
  val durationSeconds: Int = 25 * 60,
  val remainingSeconds: Int = 25 * 60,
  val isRunning: Boolean = false,
  val endEpochMs: Long = 0L,
  val completedSessionsToday: Int = 0,
)

@Serializable
data class WidgetRenderData(
  val weather: WeatherSnapshot = WeatherSnapshot(),
  val media: MediaState = MediaState(),
  val battery: BatterySnapshot = BatterySnapshot(),
  val habits: List<HabitItem> = emptyList(),
  val notes: List<StickyNote> = emptyList(),
  val events: List<CalendarEventItem> = emptyList(),
  val screenTime: ScreenTimeSummary = ScreenTimeSummary(),
  val steps: StepsSummary = StepsSummary(),
  val focusTimer: FocusTimerState = FocusTimerState(),
  val flashlightOn: Boolean = false,
  val nowEpochMs: Long = System.currentTimeMillis(),
)
