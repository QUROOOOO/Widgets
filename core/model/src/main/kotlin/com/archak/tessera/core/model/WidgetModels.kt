package com.archak.tessera.core.model

import kotlinx.serialization.Serializable

@Serializable
enum class AppThemeMode(val label: String) {
  SYSTEM("System"),
  LIGHT("Light"),
  DARK("Dark"),
}

@Serializable
enum class WidgetColorPreset(
  val displayName: String,
  val previewHex: Long,
  val containerHex: Long,
  val accentHex: Long,
) {
  DYNAMIC_MONET("Dynamic", 0xFF3959B8, 0xFFDCE2FF, 0xFF7B526E),
  SAGE_PINE("Sage", 0xFF0F6E47, 0xFFC7F2DC, 0xFF23B574),
  HONEY_ESPRESSO("Honey", 0xFFF2C94C, 0xFFFFF0C9, 0xFF594314),
  PEACH_MAHOGANY("Peach", 0xFFE07A2B, 0xFFFFE6D5, 0xFF6E3219),
  ROSE_BERRY("Rose", 0xFFF05A7E, 0xFFFFD8E2, 0xFF782C44),
  LAVENDER_PLUM("Lavender", 0xFFB58AE8, 0xFFEFE6FF, 0xFFE87CE2),
  SKY_NAVY("Sky", 0xFF3B82F6, 0xFFDCEBFF, 0xFFF59E0B),
  NOTHING_TRITONE("Nothing", 0xFFD71921, 0xFF111214, 0xFFF5F6F8),
}

@Serializable
enum class WidgetWorld(val displayName: String, val tagline: String) {
  MATERIAL_EXPRESSIVE("M3 Expressive", "Organic shapes, spring motion, dynamic Monet"),
  PIXEL_AMBIENT("Pixel Ambient", "Scallop pills, high-contrast scrims, clean clarity"),
  NOTHING_DOT_MATRIX("Nothing Dot-Matrix", "Doto matrix type, monochrome, single red accent"),
  MINIMAL_EDITORIAL("Minimal Editorial", "Achromatic typography, generous breathing room"),
  PASTEL_FEAST("Pastel Feast", "Soft tonal blocks, playful rounded geometry"),
  RETRO_DECK("Retro Deck", "Cassette reels, click-wheel media, flip clocks"),
  GLASS_BENTO("Glass Bento", "Frosted translucent cards, hairline grids"),
  CUSTOM_BLUEPRINT("Custom Studio", "User-authored JSON & KWGT-inspired blueprints"),
}

@Serializable
enum class WidgetCategory(val displayName: String) {
  STACK("Smart Stack"),
  AT_A_GLANCE("At a Glance"),
  CLOCK("Clock"),
  WEATHER("Weather & AQI"),
  MEDIA("Media Deck"),
  BATTERY("Battery Hub"),
  HABITS("Habit Streaks"),
  AGENDA_NOTES("Agenda & Notes"),
  SCREEN_TIME("Screen Time"),
  STEPS("Steps & Activity"),
  FOCUS_TIMER("Focus Timer"),
  PHOTO_CONTROLS("Photo & Quick Controls"),
}

@Serializable
enum class WidgetSizeBucket(val cols: Int, val rows: Int, val label: String) {
  COMPACT_2X1(2, 1, "2×1"),
  SQUARE_2X2(2, 2, "2×2"),
  WIDE_4X1(4, 1, "4×1"),
  MEDIUM_4X2(4, 2, "4×2"),
  LARGE_4X3(4, 3, "4×3"),
  EXPANDED_4X4(4, 4, "4×4"),
}

@Serializable
enum class ExpressiveShapeId(val label: String) {
  CIRCLE("Circle"),
  SQUARE("Square"),
  SLANTED("Slanted"),
  ARCH("Arch"),
  FAN("Fan"),
  ARROW("Arrow"),
  SEMI_CIRCLE("Semi-Circle"),
  OVAL("Oval"),
  PILL("Pill"),
  TRIANGLE("Triangle"),
  DIAMOND("Diamond"),
  CLAM_SHELL("Clam Shell"),
  PENTAGON("Pentagon"),
  GEM("Gem"),
  SUNNY("Sunny"),
  VERY_SUNNY("Very Sunny"),
  COOKIE_4("Cookie 4"),
  COOKIE_6("Cookie 6"),
  COOKIE_7("Cookie 7"),
  COOKIE_9("Cookie 9"),
  COOKIE_12("Cookie 12"),
  GHOSTISH("Ghost-ish"),
  CLOVER_4("Clover 4"),
  CLOVER_8("Clover 8"),
  BURST("Burst"),
  SOFT_BURST("Soft Burst"),
  BOOM("Boom"),
  SOFT_BOOM("Soft Boom"),
  FLOWER("Flower"),
  PUFFY("Puffy"),
  PUFFY_DIAMOND("Puffy Diamond"),
  PIXEL_CIRCLE("Pixel Circle"),
  PIXEL_TRIANGLE("Pixel Triangle"),
  BUN("Bun"),
  HEART("Heart"),
}

@Serializable
data class WidgetInstance(
  val appWidgetId: Int,
  val blueprintId: String,
  val category: WidgetCategory,
  val world: WidgetWorld,
  val customTitle: String = "",
  val shapeId: ExpressiveShapeId = ExpressiveShapeId.PILL,
  val cornerRadiusDp: Float = 24f,
  val transparency: Float = 0.94f,
  val useDynamicColor: Boolean = true,
  val colorPreset: WidgetColorPreset = WidgetColorPreset.DYNAMIC_MONET,
  val accentOverrideHex: String? = null,
  val fontWeight: Int = 500,
  val fontRoundness: Float = 50f,
  val highContrastScrim: Boolean = false,
  val photoUri: String? = null,
)

@Serializable
enum class StackMode(val label: String, val description: String) {
  ROLODEX_SWIPE("Vertical Swipe Deck", "Native StackView vertical flick gestures across all launchers"),
  ANIMATED_FLIPPER("Paged Flipper + Dots", "Animated transitions with bottom dot indicators & tap controls"),
}

@Serializable
enum class SmartContextRule(val label: String) {
  ALWAYS("Always eligible"),
  MEDIA_PLAYING("Promote when media is playing"),
  CHARGING("Promote while charging"),
  MORNING_ROUTINE("Promote 06:00–10:00"),
  UPCOMING_MEETING("Promote 30m before calendar event"),
}

@Serializable
data class StackCardConfig(
  val cardId: String,
  val blueprintId: String,
  val category: WidgetCategory,
  val world: WidgetWorld,
  val label: String,
  val contextRule: SmartContextRule = SmartContextRule.ALWAYS,
  val orderIndex: Int = 0,
  val colorPreset: WidgetColorPreset = WidgetColorPreset.DYNAMIC_MONET,
)

@Serializable
data class StackConfig(
  val appWidgetId: Int,
  val name: String = "My Smart Stack",
  val mode: StackMode = StackMode.ROLODEX_SWIPE,
  val autoRotateEnabled: Boolean = true,
  val autoRotateIntervalMinutes: Int = 30,
  val smartContextEnabled: Boolean = true,
  val activeIndex: Int = 0,
  val cards: List<StackCardConfig> = emptyList(),
)
