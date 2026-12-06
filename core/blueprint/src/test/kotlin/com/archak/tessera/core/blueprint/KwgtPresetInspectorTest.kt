package com.archak.tessera.core.blueprint

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class KwgtPresetInspectorTest {

  @Test
  fun parsesPresetJsonAndMapsKustomFormulas() {
    val sampleJson = """
      {
        "preset": {
          "info": { "name": "Nothing Minimal", "author": "Tester" },
          "globals": [{ "name": "accent", "type": "COLOR", "value": "#FF2D20" }],
          "root": {
            "type": "STACK_GROUP",
            "items": [
              { "type": "TEXT_MODULE", "text": "${'$'}df(HH:mm)${'$'}" },
              { "type": "TEXT_MODULE", "text": "${'$'}wi(temp)${'$'} · ${'$'}custom(foo)${'$'}" }
            ]
          }
        }
      }
    """.trimIndent()

    val report = KwgtPresetInspector.parsePresetJson(sampleJson)
    assertEquals("Nothing Minimal", report.presetName)
    assertEquals(1, report.discoveredGlobals)
    assertEquals(2, report.convertedModules)
    assertTrue(report.unsupportedFormulas.contains("\$custom(foo)\$"))
  }
}
