package com.archak.tessera.feature.widgets

import com.archak.tessera.core.model.SmartContextRule
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.WidgetRenderData
import java.util.Calendar

object SmartContextEvaluator {

  /**
   * Returns the index of the highest-priority card matching live device context,
   * or `config.activeIndex` when smart context is disabled or no rule triggers.
   */
  fun resolveTargetIndex(config: StackConfig, data: WidgetRenderData): Int {
    if (config.cards.isEmpty()) return 0
    if (!config.smartContextEnabled) {
      return config.activeIndex.coerceIn(0, config.cards.lastIndex)
    }

    val now = data.nowEpochMs
    val hourOfDay = Calendar.getInstance().apply { timeInMillis = now }.get(Calendar.HOUR_OF_DAY)
    val hasImminentMeeting = data.events.any { ev ->
      val delta = ev.startEpochMs - now
      delta in -(5 * 60_000L)..(30 * 60_000L)
    }

    val priorityOrder = listOf(
      SmartContextRule.MEDIA_PLAYING to data.media.isPlaying,
      SmartContextRule.UPCOMING_MEETING to hasImminentMeeting,
      SmartContextRule.CHARGING to data.battery.isCharging,
      SmartContextRule.MORNING_ROUTINE to (hourOfDay in 6..9),
    )

    for ((rule, active) in priorityOrder) {
      if (active) {
        val idx = config.cards.indexOfFirst { it.contextRule == rule }
        if (idx >= 0) return idx
      }
    }
    return config.activeIndex.coerceIn(0, config.cards.lastIndex)
  }
}
