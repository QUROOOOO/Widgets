package com.archak.tessera.core.blueprint

import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetColorPreset
import com.archak.tessera.core.model.WidgetSizeBucket
import com.archak.tessera.core.model.WidgetWorld
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

@Serializable
enum class ColorRole {
  BACKGROUND,
  SURFACE_VARIANT,
  PRIMARY,
  ON_PRIMARY,
  PRIMARY_CONTAINER,
  ON_PRIMARY_CONTAINER,
  SECONDARY_CONTAINER,
  ON_SECONDARY_CONTAINER,
  ON_SURFACE,
  ON_SURFACE_VARIANT,
  ACCENT,
  OUTLINE,
}

@Serializable
enum class TapActionType {
  NONE,
  OPEN_STUDIO,
  REFRESH_WEATHER,
  MEDIA_PLAY_PAUSE,
  MEDIA_NEXT,
  MEDIA_PREV,
  TOGGLE_FIRST_HABIT,
  TIMER_TOGGLE,
  TIMER_RESET,
  TOGGLE_FLASHLIGHT,
  STACK_NEXT,
  STACK_PREV,
  OPEN_ALARM,
  OPEN_CALENDAR,
  OPEN_BATTERY_SETTINGS,
  OPEN_DIGITAL_WELLBEING,
  CYCLE_RINGER_MODE,
  TOGGLE_DND,
  VOLUME_UP,
  VOLUME_DOWN,
  OPEN_INTERNET_PANEL,
  OPEN_BLUETOOTH_SETTINGS,
  OPEN_HOTSPOT_SETTINGS,
  OPEN_NFC_PANEL,
  OPEN_VOLUME_PANEL,
}

@Serializable
enum class ChartKind {
  HOURLY_TEMP_SPLINE,
  WEEKLY_STEPS_BARS,
  CIRCULAR_RING,
  DOT_MATRIX_PROGRESS,
  HABIT_7DAY_HEATMAP,
}

@Serializable
enum class TextAlignMode {
  START,
  CENTER,
  END,
}

@Serializable
sealed interface BlueprintNode {
  val weight: Float
  val tapAction: TapActionType

  @Serializable
  @SerialName("column")
  data class ColumnNode(
    val children: List<BlueprintNode>,
    val spacingDp: Float = 8f,
    val paddingDp: Float = 0f,
    override val weight: Float = 0f,
    override val tapAction: TapActionType = TapActionType.NONE,
  ) : BlueprintNode

  @Serializable
  @SerialName("row")
  data class RowNode(
    val children: List<BlueprintNode>,
    val spacingDp: Float = 8f,
    val paddingDp: Float = 0f,
    val centerVertically: Boolean = true,
    override val weight: Float = 0f,
    override val tapAction: TapActionType = TapActionType.NONE,
  ) : BlueprintNode

  @Serializable
  @SerialName("pill_badge")
  data class PillBadgeNode(
    val textExpression: String,
    val backgroundRole: ColorRole = ColorRole.PRIMARY_CONTAINER,
    val textRole: ColorRole = ColorRole.ON_PRIMARY_CONTAINER,
    val shapeId: ExpressiveShapeId = ExpressiveShapeId.PILL,
    val fontSizeSp: Float = 12f,
    override val weight: Float = 0f,
    override val tapAction: TapActionType = TapActionType.NONE,
  ) : BlueprintNode

  @Serializable
  @SerialName("text")
  data class TextNode(
    val expression: String,
    val fontSizeSp: Float = 16f,
    val fontWeight: Int = 500,
    val colorRole: ColorRole = ColorRole.ON_SURFACE,
    val useDisplayFont: Boolean = false,
    val maxLines: Int = 1,
    val align: TextAlignMode = TextAlignMode.START,
    val letterSpacingEm: Float = 0f,
    override val weight: Float = 0f,
    override val tapAction: TapActionType = TapActionType.NONE,
  ) : BlueprintNode

  @Serializable
  @SerialName("shape_badge")
  data class ShapeBadgeNode(
    val shapeId: ExpressiveShapeId = ExpressiveShapeId.COOKIE_12,
    val fillRole: ColorRole = ColorRole.PRIMARY_CONTAINER,
    val labelExpression: String = "",
    val labelRole: ColorRole = ColorRole.ON_PRIMARY_CONTAINER,
    val sizeDp: Float = 56f,
    val fontSizeSp: Float = 16f,
    override val weight: Float = 0f,
    override val tapAction: TapActionType = TapActionType.NONE,
  ) : BlueprintNode

  @Serializable
  @SerialName("chart")
  data class ChartNode(
    val kind: ChartKind,
    val primaryRole: ColorRole = ColorRole.PRIMARY,
    val trackRole: ColorRole = ColorRole.SURFACE_VARIANT,
    val heightDp: Float = 44f,
    override val weight: Float = 0f,
    override val tapAction: TapActionType = TapActionType.NONE,
  ) : BlueprintNode

  @Serializable
  @SerialName("spacer")
  data class SpacerNode(
    val sizeDp: Float = 8f,
    override val weight: Float = 0f,
    override val tapAction: TapActionType = TapActionType.NONE,
  ) : BlueprintNode
}

@Serializable
data class WidgetBlueprint(
  val id: String,
  val title: String,
  val subtitle: String,
  val category: WidgetCategory,
  val world: WidgetWorld,
  val defaultSize: WidgetSizeBucket = WidgetSizeBucket.MEDIUM_4X2,
  val supportedSizes: List<WidgetSizeBucket> = listOf(defaultSize),
  val defaultColorPreset: WidgetColorPreset = WidgetColorPreset.DYNAMIC_MONET,
  val containerShape: ExpressiveShapeId = ExpressiveShapeId.PILL,
  val usePolygonContainer: Boolean = false,
  val showGlassBorder: Boolean = false,
  val showHighContrastScrim: Boolean = false,
  val backgroundRole: ColorRole = ColorRole.BACKGROUND,
  val paddingDp: Float = 16f,
  val root: BlueprintNode,
)
