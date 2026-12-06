package com.archak.tessera.core.renderer

import org.junit.Assert.assertTrue
import org.junit.Test

class BinderBudgetGuardTest {

  @Test
  fun clampsOversizedWidgetsBelowScreenBudget() {
    val screenW = 1080
    val screenH = 2400
    val maxAllowed = BinderBudgetGuard.maxBytesForScreen(screenW, screenH)

    val single = BinderBudgetGuard.clampDimensions(2200, 2200, screenW, screenH, widgetCountInPayload = 1)
    assertTrue(single.estimatedBytes <= maxAllowed)
    assertTrue(single.scaleApplied < 1f)

    val stack7 = BinderBudgetGuard.clampDimensions(1200, 600, screenW, screenH, widgetCountInPayload = 7)
    assertTrue(stack7.estimatedBytes * 7L <= maxAllowed + 4096L)
  }
}
