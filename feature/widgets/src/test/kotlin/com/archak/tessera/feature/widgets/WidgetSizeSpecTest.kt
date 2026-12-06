package com.archak.tessera.feature.widgets

import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetSizeSpecTest {

  @Test
  fun classifiesWidgetBucketsAccurately() {
    assertEquals(WidgetLayoutBucket.COMPACT_STRIP, WidgetSizeSpec.classify(320f, 72f))
    assertEquals(WidgetLayoutBucket.SQUARE_2X2, WidgetSizeSpec.classify(160f, 150f))
    assertEquals(WidgetLayoutBucket.WIDE_4X2, WidgetSizeSpec.classify(320f, 150f))
    assertEquals(WidgetLayoutBucket.LARGE_4X3, WidgetSizeSpec.classify(320f, 250f))
  }
}
