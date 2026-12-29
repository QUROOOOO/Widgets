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

  @Test
  fun computesOfficialAndroidCellDpAndConcentricInnerRadius() {
    // Portrait: (73n - 16) x (118m - 16)
    assertEquals(57f, WidgetSizeSpec.cellWidthDp(1, landscape = false), 0.01f)
    assertEquals(130f, WidgetSizeSpec.cellWidthDp(2, landscape = false), 0.01f)
    assertEquals(276f, WidgetSizeSpec.cellWidthDp(4, landscape = false), 0.01f)
    assertEquals(102f, WidgetSizeSpec.cellHeightDp(1, landscape = false), 0.01f)
    assertEquals(220f, WidgetSizeSpec.cellHeightDp(2, landscape = false), 0.01f)

    // Landscape: (142n - 15) x (66m - 15)
    assertEquals(51f, WidgetSizeSpec.cellHeightDp(1, landscape = true), 0.01f)
    assertEquals(117f, WidgetSizeSpec.cellHeightDp(2, landscape = true), 0.01f)

    // Concentric radius: systemRadius - innerPadding (min 8dp)
    assertEquals(14f, WidgetSizeSpec.innerCornerRadiusDp(outerRadiusDp = 28f, paddingDp = 14f), 0.01f)
    assertEquals(8f, WidgetSizeSpec.innerCornerRadiusDp(outerRadiusDp = 20f, paddingDp = 16f), 0.01f)
  }
}
