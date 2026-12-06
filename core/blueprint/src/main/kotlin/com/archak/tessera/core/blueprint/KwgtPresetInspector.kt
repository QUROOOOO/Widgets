package com.archak.tessera.core.blueprint

import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetSizeBucket
import com.archak.tessera.core.model.WidgetWorld
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.InputStream
import java.util.zip.ZipInputStream

@Serializable
data class KwgtImportReport(
  val presetName: String,
  val author: String,
  val discoveredGlobals: Int,
  val convertedModules: Int,
  val unsupportedFormulas: List<String>,
  val bundledFonts: List<String>,
  val blueprint: WidgetBlueprint,
)

/**
 * Inspects `.kwgt` ZIP archives (`preset.json` + fonts/assets) and translates
 * compatible Kustom module trees & `$formula$` expressions into native Tessera blueprints.
 */
object KwgtPresetInspector {

  private val json = Json { ignoreUnknownKeys = true }

  fun inspectArchive(inputStream: InputStream): Result<KwgtImportReport> = runCatching {
    var presetJsonText: String? = null
    val fonts = mutableListOf<String>()

    ZipInputStream(inputStream).use { zip ->
      var entry = zip.nextEntry
      while (entry != null) {
        val name = entry.name
        when {
          name.equals("preset.json", ignoreCase = true) || name.endsWith("/preset.json") -> {
            presetJsonText = zip.bufferedReader().readText()
          }
          name.endsWith(".ttf", ignoreCase = true) || name.endsWith(".otf", ignoreCase = true) -> {
            fonts += name.substringAfterLast('/')
          }
        }
        zip.closeEntry()
        entry = zip.nextEntry
      }
    }

    val rawJson = presetJsonText ?: error("Archive does not contain preset.json")
    parsePresetJson(rawJson, fonts)
  }

  fun parsePresetJson(
    rawJson: String,
    bundledFonts: List<String> = emptyList(),
  ): KwgtImportReport {
    val rootObj = json.parseToJsonElement(rawJson).jsonObject
    val preset = rootObj["preset"]?.jsonObject ?: rootObj
    val info = preset["info"]?.jsonObject
    val name = info?.get("name")?.jsonPrimitive?.contentOrNull?.ifBlank { "Imported KWGT" } ?: "Imported KWGT"
    val author = info?.get("author")?.jsonPrimitive?.contentOrNull ?: "Unknown"
    val globalsCount = preset["globals"]?.jsonArray?.size ?: 0

    val unsupported = mutableListOf<String>()
    val children = mutableListOf<BlueprintNode>()
    val rootModule = preset["root"]?.jsonObject

    if (rootModule != null) {
      collectModules(rootModule, children, unsupported)
    }
    if (children.isEmpty()) {
      children += BlueprintNode.TextNode(
        expression = name,
        fontSizeSp = 20f,
        fontWeight = 700,
      )
    }

    val blueprint = WidgetBlueprint(
      id = "kwgt_${name.lowercase().replace(Regex("[^a-z0-9]+"), "_")}_${System.currentTimeMillis() % 10000}",
      title = name,
      subtitle = "Imported KWGT blueprint · by $author",
      category = WidgetCategory.CLOCK,
      world = WidgetWorld.CUSTOM_BLUEPRINT,
      defaultSize = WidgetSizeBucket.MEDIUM_4X2,
      containerShape = ExpressiveShapeId.PILL,
      root = BlueprintNode.ColumnNode(
        spacingDp = 6f,
        children = children.take(8),
      ),
    )

    return KwgtImportReport(
      presetName = name,
      author = author,
      discoveredGlobals = globalsCount,
      convertedModules = children.size,
      unsupportedFormulas = unsupported.distinct(),
      bundledFonts = bundledFonts,
      blueprint = blueprint,
    )
  }

  private fun collectModules(
    module: JsonObject,
    out: MutableList<BlueprintNode>,
    unsupported: MutableList<String>,
  ) {
    val type = module["type"]?.jsonPrimitive?.contentOrNull.orEmpty()
    when (type) {
      "TEXT_MODULE" -> {
        val rawText = module["text"]?.jsonPrimitive?.contentOrNull.orEmpty()
        val mapped = mapKustomFormula(rawText, unsupported)
        out += BlueprintNode.TextNode(
          expression = mapped,
          fontSizeSp = 18f,
          fontWeight = 600,
        )
      }
      "SHAPE_MODULE" -> {
        out += BlueprintNode.ShapeBadgeNode(
          shapeId = ExpressiveShapeId.PILL,
          sizeDp = 42f,
        )
      }
    }
    val items: JsonArray? = module["items"]?.jsonArray
    items?.forEach { elem ->
      if (elem is JsonObject) collectModules(elem, out, unsupported)
    }
  }

  private fun mapKustomFormula(raw: String, unsupported: MutableList<String>): String {
    var result = raw
    val replacements = listOf(
      Regex("\\u0024df\\(hh:mm\\)\\u0024") to "{time.hhmm12}",
      Regex("\\u0024df\\(HH:mm\\)\\u0024") to "{time.hhmm}",
      Regex("\\u0024df\\(EEE,?\\s*MMM d\\)\\u0024") to "{date.full}",
      Regex("\\u0024wi\\(temp\\)\\u0024") to "{weather.temp}",
      Regex("\\u0024wi\\(cond\\)\\u0024") to "{weather.cond}",
      Regex("\\u0024bi\\(level\\)\\u0024") to "{battery.phone}",
      Regex("\\u0024mi\\(title\\)\\u0024") to "{media.title}",
      Regex("\\u0024mi\\(artist\\)\\u0024") to "{media.artist}",
    )
    for ((pattern, token) in replacements) {
      result = result.replace(pattern, token)
    }
    Regex("\\u0024[^\\u0024]+\\u0024").findAll(result).forEach { match ->
      unsupported += match.value
    }
    return result.ifBlank { "Text" }
  }
}
