package com.archak.tessera.feature.widgets

import com.archak.tessera.core.model.CalendarEventItem
import com.archak.tessera.core.model.SmartContextRule
import com.archak.tessera.core.model.StackCardConfig
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.StackMode
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetWorld
import com.archak.tessera.core.model.MediaState
import com.archak.tessera.core.model.BatterySnapshot
import org.junit.Assert.assertEquals
import org.junit.Test

class SmartContextEvaluatorTest {

  @Test
  fun promotesMediaCardWhenPlayingAndMeetingWhenImminent() {
    val config = StackConfig(
      appWidgetId = 1,
      mode = StackMode.ROLODEX_SWIPE,
      smartContextEnabled = true,
      activeIndex = 0,
      cards = listOf(
        StackCardConfig("a", "pixel_at_a_glance_pro", WidgetCategory.AT_A_GLANCE, WidgetWorld.PIXEL_AMBIENT, "Glance", SmartContextRule.UPCOMING_MEETING, 0),
        StackCardConfig("b", "retro_media_deck", WidgetCategory.MEDIA, WidgetWorld.RETRO_DECK, "Media", SmartContextRule.MEDIA_PLAYING, 1),
        StackCardConfig("c", "pixel_battery_hub", WidgetCategory.BATTERY, WidgetWorld.PIXEL_AMBIENT, "Battery", SmartContextRule.CHARGING, 2),
      ),
    )

    val now = 1_700_000_000_000L
    val playing = WidgetRenderData(media = MediaState(isPlaying = true), nowEpochMs = now)
    assertEquals(1, SmartContextEvaluator.resolveTargetIndex(config, playing))

    val charging = WidgetRenderData(battery = BatterySnapshot(isCharging = true), nowEpochMs = now)
    assertEquals(2, SmartContextEvaluator.resolveTargetIndex(config, charging))

    val meeting = WidgetRenderData(
      events = listOf(CalendarEventItem(1L, "Standup", now + 10 * 60_000L, now + 40 * 60_000L)),
      nowEpochMs = now,
    )
    assertEquals(0, SmartContextEvaluator.resolveTargetIndex(config, meeting))
  }
}
