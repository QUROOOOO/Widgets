package com.archak.tessera.core.blueprint

import com.archak.tessera.core.blueprint.BlueprintNode.ChartNode
import com.archak.tessera.core.blueprint.BlueprintNode.ColumnNode
import com.archak.tessera.core.blueprint.BlueprintNode.PillBadgeNode
import com.archak.tessera.core.blueprint.BlueprintNode.RowNode
import com.archak.tessera.core.blueprint.BlueprintNode.ShapeBadgeNode
import com.archak.tessera.core.blueprint.BlueprintNode.SpacerNode
import com.archak.tessera.core.blueprint.BlueprintNode.TextNode
import com.archak.tessera.core.model.ExpressiveShapeId
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetSizeBucket
import com.archak.tessera.core.model.WidgetWorld

object BuiltInBlueprints {

  val all: List<WidgetBlueprint> by lazy {
    listOf(
      // 1. Pixel Ambient — At a Glance Pro
      WidgetBlueprint(
        id = "pixel_at_a_glance_pro",
        title = "At a Glance Pro",
        subtitle = "Pixel scallop weather badge + contextual event & battery pill",
        category = WidgetCategory.AT_A_GLANCE,
        world = WidgetWorld.PIXEL_AMBIENT,
        defaultSize = WidgetSizeBucket.WIDE_4X1,
        containerShape = ExpressiveShapeId.PILL,
        showHighContrastScrim = true,
        paddingDp = 14f,
        root = RowNode(
          spacingDp = 12f,
          children = listOf(
            ShapeBadgeNode(
              shapeId = ExpressiveShapeId.COOKIE_12,
              fillRole = ColorRole.PRIMARY_CONTAINER,
              labelExpression = "{weather.temp}",
              labelRole = ColorRole.ON_PRIMARY_CONTAINER,
              sizeDp = 54f,
              fontSizeSp = 17f,
              tapAction = TapActionType.REFRESH_WEATHER,
            ),
            ColumnNode(
              spacingDp = 2f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{ataglance.headline}",
                  fontSizeSp = 17f,
                  fontWeight = 700,
                  colorRole = ColorRole.ON_SURFACE,
                  tapAction = TapActionType.OPEN_CALENDAR,
                ),
                TextNode(
                  expression = "{ataglance.subline}",
                  fontSizeSp = 13f,
                  fontWeight = 500,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
              ),
            ),
            PillBadgeNode(
              textExpression = "{battery.phone}",
              backgroundRole = ColorRole.SECONDARY_CONTAINER,
              textRole = ColorRole.ON_SECONDARY_CONTAINER,
              tapAction = TapActionType.OPEN_BATTERY_SETTINGS,
            ),
          ),
        ),
      ),

      // 2. Material 3 Expressive — Scalloped Cookie Clock
      WidgetBlueprint(
        id = "m3_expressive_cookie_clock",
        title = "Expressive Cookie Clock",
        subtitle = "Polygon-clipped M3 Expressive clock with dynamic Monet tones",
        category = WidgetCategory.CLOCK,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        containerShape = ExpressiveShapeId.COOKIE_12,
        usePolygonContainer = true,
        backgroundRole = ColorRole.PRIMARY_CONTAINER,
        paddingDp = 20f,
        root = ColumnNode(
          spacingDp = 4f,
          children = listOf(
            TextNode(
              expression = "{date.short}",
              fontSizeSp = 12f,
              fontWeight = 600,
              colorRole = ColorRole.ON_PRIMARY_CONTAINER,
              align = TextAlignMode.CENTER,
            ),
            TextNode(
              expression = "{time.hhmm}",
              fontSizeSp = 40f,
              fontWeight = 800,
              useDisplayFont = true,
              colorRole = ColorRole.ON_PRIMARY_CONTAINER,
              align = TextAlignMode.CENTER,
              tapAction = TapActionType.OPEN_ALARM,
            ),
            TextNode(
              expression = "{weather.temp} · {weather.cond}",
              fontSizeSp = 12f,
              fontWeight = 500,
              colorRole = ColorRole.ON_PRIMARY_CONTAINER,
              align = TextAlignMode.CENTER,
            ),
          ),
        ),
      ),

      // 3. Nothing Dot-Matrix — Industrial World Clock
      WidgetBlueprint(
        id = "nothing_dot_clock",
        title = "Dot-Matrix Clock",
        subtitle = "Nothing OS inspired monospace matrix digits + red status dot",
        category = WidgetCategory.CLOCK,
        world = WidgetWorld.NOTHING_DOT_MATRIX,
        defaultSize = WidgetSizeBucket.WIDE_4X1,
        containerShape = ExpressiveShapeId.PILL,
        showGlassBorder = true,
        paddingDp = 16f,
        root = RowNode(
          spacingDp = 12f,
          children = listOf(
            ColumnNode(
              spacingDp = 2f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{time.hhmm}",
                  fontSizeSp = 36f,
                  fontWeight = 700,
                  useDisplayFont = true,
                  colorRole = ColorRole.ON_SURFACE,
                  letterSpacingEm = 0.06f,
                  tapAction = TapActionType.OPEN_ALARM,
                ),
                TextNode(
                  expression = "{date.full}",
                  fontSizeSp = 12f,
                  fontWeight = 500,
                  useDisplayFont = true,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
              ),
            ),
            PillBadgeNode(
              textExpression = "● {weather.temp}",
              backgroundRole = ColorRole.ACCENT,
              textRole = ColorRole.ON_PRIMARY,
              fontSizeSp = 13f,
              tapAction = TapActionType.REFRESH_WEATHER,
            ),
          ),
        ),
      ),

      // 4. Minimal Editorial — Typography Clock
      WidgetBlueprint(
        id = "minimal_editorial_clock",
        title = "Editorial Day & Time",
        subtitle = "Clean achromatic serif-feel balance with generous breathing room",
        category = WidgetCategory.CLOCK,
        world = WidgetWorld.MINIMAL_EDITORIAL,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        paddingDp = 20f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            TextNode(
              expression = "{date.day}",
              fontSizeSp = 14f,
              fontWeight = 400,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
              letterSpacingEm = 0.08f,
            ),
            TextNode(
              expression = "{time.hhmm}",
              fontSizeSp = 48f,
              fontWeight = 300,
              useDisplayFont = true,
              colorRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.OPEN_ALARM,
            ),
            TextNode(
              expression = "{weather.city} — {weather.temp} {weather.cond}",
              fontSizeSp = 13f,
              fontWeight = 500,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
          ),
        ),
      ),

      // 5. Atmosphere Weather — M3 Expressive Hourly Spline
      WidgetBlueprint(
        id = "atmosphere_weather_spline",
        title = "Atmosphere Forecast",
        subtitle = "Open-Meteo hourly temperature spline + UV & AQI telemetry",
        category = WidgetCategory.WEATHER,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 8f,
          children = listOf(
            RowNode(
              spacingDp = 10f,
              children = listOf(
                ColumnNode(
                  spacingDp = 2f,
                  weight = 1f,
                  children = listOf(
                    TextNode(
                      expression = "{weather.city}",
                      fontSizeSp = 14f,
                      fontWeight = 600,
                      colorRole = ColorRole.ON_SURFACE_VARIANT,
                    ),
                    TextNode(
                      expression = "{weather.temp}  {weather.cond}",
                      fontSizeSp = 22f,
                      fontWeight = 700,
                      colorRole = ColorRole.ON_SURFACE,
                      tapAction = TapActionType.REFRESH_WEATHER,
                    ),
                  ),
                ),
                PillBadgeNode(
                  textExpression = "{weather.aqi}",
                  backgroundRole = ColorRole.SECONDARY_CONTAINER,
                  textRole = ColorRole.ON_SECONDARY_CONTAINER,
                ),
              ),
            ),
            ChartNode(
              kind = ChartKind.HOURLY_TEMP_SPLINE,
              primaryRole = ColorRole.PRIMARY,
              trackRole = ColorRole.SURFACE_VARIANT,
              heightDp = 52f,
              tapAction = TapActionType.REFRESH_WEATHER,
            ),
            RowNode(
              spacingDp = 8f,
              children = listOf(
                TextNode(
                  expression = "H:{weather.high}  L:{weather.low}",
                  fontSizeSp = 12f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                  weight = 1f,
                ),
                TextNode(
                  expression = "{weather.uv} · {weather.wind}",
                  fontSizeSp = 12f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                  align = TextAlignMode.END,
                ),
              ),
            ),
          ),
        ),
      ),

      // 6. Nothing Brutalist Coordinate Weather
      WidgetBlueprint(
        id = "nothing_coord_weather",
        title = "Coordinate Weather Grid",
        subtitle = "LAT/LON telemetry + monochrome weather & UV readout",
        category = WidgetCategory.WEATHER,
        world = WidgetWorld.NOTHING_DOT_MATRIX,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        showGlassBorder = true,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            TextNode(
              expression = "{weather.latlon}",
              fontSizeSp = 11f,
              useDisplayFont = true,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
            TextNode(
              expression = "{weather.temp}",
              fontSizeSp = 40f,
              fontWeight = 800,
              useDisplayFont = true,
              colorRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.REFRESH_WEATHER,
            ),
            TextNode(
              expression = "{weather.cond}",
              fontSizeSp = 13f,
              fontWeight = 600,
              colorRole = ColorRole.ACCENT,
            ),
            TextNode(
              expression = "{weather.uv} · {weather.humidity}",
              fontSizeSp = 11f,
              useDisplayFont = true,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
          ),
        ),
      ),

      // 7. Retro Deck — Vinyl / Cassette Media Player
      WidgetBlueprint(
        id = "retro_media_deck",
        title = "Retro Media Deck",
        subtitle = "Universal MediaSession transport controls with tactile deck styling",
        category = WidgetCategory.MEDIA,
        world = WidgetWorld.RETRO_DECK,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        showGlassBorder = true,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 10f,
          children = listOf(
            RowNode(
              spacingDp = 10f,
              children = listOf(
                ShapeBadgeNode(
                  shapeId = ExpressiveShapeId.CIRCLE,
                  fillRole = ColorRole.ACCENT,
                  labelExpression = "♫",
                  labelRole = ColorRole.ON_PRIMARY,
                  sizeDp = 44f,
                  fontSizeSp = 18f,
                ),
                ColumnNode(
                  spacingDp = 2f,
                  weight = 1f,
                  children = listOf(
                    TextNode(
                      expression = "{media.title}",
                      fontSizeSp = 16f,
                      fontWeight = 700,
                      colorRole = ColorRole.ON_SURFACE,
                    ),
                    TextNode(
                      expression = "{media.artist}",
                      fontSizeSp = 13f,
                      colorRole = ColorRole.ON_SURFACE_VARIANT,
                    ),
                  ),
                ),
                PillBadgeNode(
                  textExpression = "{media.status}",
                  backgroundRole = ColorRole.PRIMARY_CONTAINER,
                  textRole = ColorRole.ON_PRIMARY_CONTAINER,
                ),
              ),
            ),
            RowNode(
              spacingDp = 8f,
              children = listOf(
                PillBadgeNode(
                  textExpression = "◀◀ Prev",
                  backgroundRole = ColorRole.SURFACE_VARIANT,
                  textRole = ColorRole.ON_SURFACE,
                  tapAction = TapActionType.MEDIA_PREV,
                  weight = 1f,
                ),
                PillBadgeNode(
                  textExpression = "⏯ Play / Pause",
                  backgroundRole = ColorRole.PRIMARY,
                  textRole = ColorRole.ON_PRIMARY,
                  tapAction = TapActionType.MEDIA_PLAY_PAUSE,
                  weight = 1f,
                ),
                PillBadgeNode(
                  textExpression = "Next ▶▶",
                  backgroundRole = ColorRole.SURFACE_VARIANT,
                  textRole = ColorRole.ON_SURFACE,
                  tapAction = TapActionType.MEDIA_NEXT,
                  weight = 1f,
                ),
              ),
            ),
          ),
        ),
      ),

      // 8. Ecosystem Battery & Charge Hub
      WidgetBlueprint(
        id = "pixel_battery_hub",
        title = "Battery & BLE Hub",
        subtitle = "Phone charge wattage + BLE peripheral battery ring",
        category = WidgetCategory.BATTERY,
        world = WidgetWorld.PIXEL_AMBIENT,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        paddingDp = 16f,
        root = RowNode(
          spacingDp = 14f,
          children = listOf(
            ShapeBadgeNode(
              shapeId = ExpressiveShapeId.CLOVER_8,
              fillRole = ColorRole.PRIMARY_CONTAINER,
              labelExpression = "{battery.phone}",
              labelRole = ColorRole.ON_PRIMARY_CONTAINER,
              sizeDp = 72f,
              fontSizeSp = 18f,
              tapAction = TapActionType.OPEN_BATTERY_SETTINGS,
            ),
            ColumnNode(
              spacingDp = 6f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{battery.status}",
                  fontSizeSp = 14f,
                  fontWeight = 600,
                  colorRole = ColorRole.ON_SURFACE,
                ),
                ChartNode(
                  kind = ChartKind.DOT_MATRIX_PROGRESS,
                  primaryRole = ColorRole.PRIMARY,
                  trackRole = ColorRole.SURFACE_VARIANT,
                  heightDp = 18f,
                ),
                TextNode(
                  expression = "{battery.accessory}",
                  fontSizeSp = 12f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
              ),
            ),
          ),
        ),
      ),

      // 9. Pastel Feast — Interactive Habit Streak Heatmap
      WidgetBlueprint(
        id = "pastel_habit_heatmap",
        title = "Habit Streak Heatmap",
        subtitle = "7-day dot heatmap + single-tap check-off right on your home screen",
        category = WidgetCategory.HABITS,
        world = WidgetWorld.PASTEL_FEAST,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 8f,
          children = listOf(
            RowNode(
              spacingDp = 8f,
              children = listOf(
                ColumnNode(
                  spacingDp = 2f,
                  weight = 1f,
                  children = listOf(
                    TextNode(
                      expression = "{habits.top}",
                      fontSizeSp = 16f,
                      fontWeight = 700,
                      colorRole = ColorRole.ON_SURFACE,
                    ),
                    TextNode(
                      expression = "{habits.summary}",
                      fontSizeSp = 12f,
                      colorRole = ColorRole.ON_SURFACE_VARIANT,
                    ),
                  ),
                ),
                PillBadgeNode(
                  textExpression = "✓ Check",
                  backgroundRole = ColorRole.PRIMARY,
                  textRole = ColorRole.ON_PRIMARY,
                  tapAction = TapActionType.TOGGLE_FIRST_HABIT,
                ),
              ),
            ),
            ChartNode(
              kind = ChartKind.HABIT_7DAY_HEATMAP,
              primaryRole = ColorRole.PRIMARY,
              trackRole = ColorRole.SURFACE_VARIANT,
              heightDp = 36f,
              tapAction = TapActionType.TOGGLE_FIRST_HABIT,
            ),
          ),
        ),
      ),

      // 10. Agenda & Sticky Note Card
      WidgetBlueprint(
        id = "minimal_agenda_notes",
        title = "Agenda & Sticky Note",
        subtitle = "Next calendar event paired with your pinned quick note",
        category = WidgetCategory.AGENDA_NOTES,
        world = WidgetWorld.MINIMAL_EDITORIAL,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 8f,
          children = listOf(
            RowNode(
              spacingDp = 8f,
              children = listOf(
                PillBadgeNode(
                  textExpression = "{agenda.time}",
                  backgroundRole = ColorRole.PRIMARY_CONTAINER,
                  textRole = ColorRole.ON_PRIMARY_CONTAINER,
                  tapAction = TapActionType.OPEN_CALENDAR,
                ),
                TextNode(
                  expression = "{agenda.next}",
                  fontSizeSp = 15f,
                  fontWeight = 600,
                  colorRole = ColorRole.ON_SURFACE,
                  weight = 1f,
                  tapAction = TapActionType.OPEN_CALENDAR,
                ),
              ),
            ),
            SpacerNode(sizeDp = 2f),
            TextNode(
              expression = "{note.title}",
              fontSizeSp = 13f,
              fontWeight = 700,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
            TextNode(
              expression = "{note.body}",
              fontSizeSp = 14f,
              maxLines = 2,
              colorRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.OPEN_STUDIO,
            ),
          ),
        ),
      ),

      // 11. Glass Bento — Digital Wellbeing Screen Time
      WidgetBlueprint(
        id = "glass_screen_time",
        title = "Screen Time Bento",
        subtitle = "Translucent glass card with daily usage, unlocks & top app",
        category = WidgetCategory.SCREEN_TIME,
        world = WidgetWorld.GLASS_BENTO,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        showGlassBorder = true,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            TextNode(
              expression = "SCREEN TIME",
              fontSizeSp = 11f,
              fontWeight = 700,
              letterSpacingEm = 0.08f,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
            TextNode(
              expression = "{screentime.total}",
              fontSizeSp = 30f,
              fontWeight = 800,
              colorRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.OPEN_DIGITAL_WELLBEING,
            ),
            TextNode(
              expression = "{screentime.unlocks}",
              fontSizeSp = 13f,
              colorRole = ColorRole.ACCENT,
            ),
            TextNode(
              expression = "{screentime.topapp}",
              fontSizeSp = 12f,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
          ),
        ),
      ),

      // 12. M3 Expressive — Steps & Activity Burst
      WidgetBlueprint(
        id = "expressive_steps_burst",
        title = "Activity Burst",
        subtitle = "SoftBurst progress badge + 7-day step bar chart",
        category = WidgetCategory.STEPS,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        paddingDp = 16f,
        root = RowNode(
          spacingDp = 12f,
          children = listOf(
            ShapeBadgeNode(
              shapeId = ExpressiveShapeId.SOFT_BURST,
              fillRole = ColorRole.PRIMARY_CONTAINER,
              labelExpression = "{steps.pct}",
              labelRole = ColorRole.ON_PRIMARY_CONTAINER,
              sizeDp = 66f,
              fontSizeSp = 16f,
            ),
            ColumnNode(
              spacingDp = 6f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{steps.today} / {steps.goal} steps",
                  fontSizeSp = 15f,
                  fontWeight = 700,
                  colorRole = ColorRole.ON_SURFACE,
                ),
                ChartNode(
                  kind = ChartKind.WEEKLY_STEPS_BARS,
                  primaryRole = ColorRole.PRIMARY,
                  trackRole = ColorRole.SURFACE_VARIANT,
                  heightDp = 42f,
                ),
              ),
            ),
          ),
        ),
      ),

      // 13. Pomodoro Focus Timer
      WidgetBlueprint(
        id = "pomodoro_focus_pill",
        title = "Deep Focus Timer",
        subtitle = "One-tap 25m focus timer with Start / Pause / Reset controls",
        category = WidgetCategory.FOCUS_TIMER,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.WIDE_4X1,
        containerShape = ExpressiveShapeId.PILL,
        paddingDp = 14f,
        root = RowNode(
          spacingDp = 10f,
          children = listOf(
            ColumnNode(
              spacingDp = 2f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{timer.label} · {timer.state}",
                  fontSizeSp = 12f,
                  fontWeight = 600,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
                TextNode(
                  expression = "{timer.remaining}",
                  fontSizeSp = 28f,
                  fontWeight = 800,
                  useDisplayFont = true,
                  colorRole = ColorRole.ON_SURFACE,
                ),
              ),
            ),
            PillBadgeNode(
              textExpression = "⏯",
              backgroundRole = ColorRole.PRIMARY,
              textRole = ColorRole.ON_PRIMARY,
              fontSizeSp = 15f,
              tapAction = TapActionType.TIMER_TOGGLE,
            ),
            PillBadgeNode(
              textExpression = "↺",
              backgroundRole = ColorRole.SECONDARY_CONTAINER,
              textRole = ColorRole.ON_SECONDARY_CONTAINER,
              fontSizeSp = 15f,
              tapAction = TapActionType.TIMER_RESET,
            ),
          ),
        ),
      ),

      // 14. Shaped Photo Frame & Quick Torch Controls
      WidgetBlueprint(
        id = "quick_controls_bar",
        title = "Quick Controls Pill",
        subtitle = "One-tap Torch, Weather Refresh & Studio Launcher",
        category = WidgetCategory.PHOTO_CONTROLS,
        world = WidgetWorld.PIXEL_AMBIENT,
        defaultSize = WidgetSizeBucket.WIDE_4X1,
        containerShape = ExpressiveShapeId.PILL,
        paddingDp = 12f,
        root = RowNode(
          spacingDp = 8f,
          children = listOf(
            PillBadgeNode(
              textExpression = "{flashlight.state}",
              backgroundRole = ColorRole.PRIMARY_CONTAINER,
              textRole = ColorRole.ON_PRIMARY_CONTAINER,
              tapAction = TapActionType.TOGGLE_FLASHLIGHT,
              weight = 1f,
            ),
            PillBadgeNode(
              textExpression = "↻ Weather",
              backgroundRole = ColorRole.SECONDARY_CONTAINER,
              textRole = ColorRole.ON_SECONDARY_CONTAINER,
              tapAction = TapActionType.REFRESH_WEATHER,
              weight = 1f,
            ),
            PillBadgeNode(
              textExpression = "✦ Studio",
              backgroundRole = ColorRole.SURFACE_VARIANT,
              textRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.OPEN_STUDIO,
              weight = 1f,
            ),
          ),
        ),
      ),
    )
  }

  fun findById(id: String): WidgetBlueprint =
    all.firstOrNull { it.id == id } ?: all.first()

  fun filterByWorld(world: WidgetWorld?): List<WidgetBlueprint> =
    if (world == null) all else all.filter { it.world == world }
}
