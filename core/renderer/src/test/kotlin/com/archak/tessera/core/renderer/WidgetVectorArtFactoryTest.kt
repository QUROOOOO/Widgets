package com.archak.tessera.core.renderer

import com.archak.tessera.core.designsystem.WidgetPaletteResolver
import com.archak.tessera.core.model.WidgetColorPreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Test

class WidgetVectorArtFactoryTest {

  @Test
  fun resolvesDistinctLightAndDarkPalettesForAllEightColorHarmonies() {
    val nonDynamicPresets = WidgetColorPreset.entries.filter { it != WidgetColorPreset.DYNAMIC_MONET }
    val lightBackgrounds = mutableSetOf<Int>()
    for (preset in nonDynamicPresets) {
      val light = WidgetPaletteResolver.resolvePreset(preset = preset, darkTheme = false)
      val dark = WidgetPaletteResolver.resolvePreset(preset = preset, darkTheme = true)
      assertNotEquals(light.background, light.onSurface)
      assertNotEquals(dark.background, dark.onSurface)
      assertNotEquals(light.background, dark.background)
      lightBackgrounds += light.background
    }
    assertEquals(nonDynamicPresets.size, lightBackgrounds.size)
  }
}
