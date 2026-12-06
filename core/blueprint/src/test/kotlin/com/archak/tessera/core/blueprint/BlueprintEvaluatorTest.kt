package com.archak.tessera.core.blueprint

import com.archak.tessera.core.model.BatterySnapshot
import com.archak.tessera.core.model.HabitItem
import com.archak.tessera.core.model.MediaState
import com.archak.tessera.core.model.WeatherSnapshot
import com.archak.tessera.core.model.WidgetRenderData
import org.junit.Assert.assertEquals
import org.junit.Test

class BlueprintEvaluatorTest {

  @Test
  fun evaluatesWeatherBatteryMediaAndHabitsTokens() {
    val data = WidgetRenderData(
      weather = WeatherSnapshot(locationName = "Tokyo", currentTempC = 21.6, conditionLabel = "Clear"),
      battery = BatterySnapshot(phonePercent = 91, isCharging = true, chargeWatts = 24.5),
      media = MediaState(title = "Midnight City", artist = "M83", isPlaying = true),
      habits = listOf(
        HabitItem(id = "1", title = "Hydrate", completedToday = true, streakDays = 12),
        HabitItem(id = "2", title = "Read", completedToday = false, streakDays = 4),
      ),
    )

    assertEquals("Tokyo · 22° Clear", BlueprintEvaluator.evaluate("{weather.city} · {weather.temp} {weather.cond}", data))
    assertEquals("91%", BlueprintEvaluator.evaluate("{battery.phone}", data))
    assertEquals("Midnight City — PLAYING", BlueprintEvaluator.evaluate("{media.title} — {media.status}", data))
    assertEquals("1/2 done today", BlueprintEvaluator.evaluate("{habits.summary}", data))
  }
}
