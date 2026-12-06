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
import com.archak.tessera.core.model.WidgetColorPreset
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
        supportedSizes = listOf(WidgetSizeBucket.WIDE_4X1, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.DYNAMIC_MONET,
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
        supportedSizes = listOf(WidgetSizeBucket.WIDE_4X1, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.SAGE_PINE,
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

      // 15. Bauhaus Modular 15:59 Clock
      WidgetBlueprint(
        id = "bauhaus_modular_clock",
        title = "Bauhaus Modular Clock",
        subtitle = "Bold geometric rounded-block digits with warm espresso-honey contrast",
        category = WidgetCategory.CLOCK,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.HONEY_ESPRESSO,
        paddingDp = 14f,
        root = ColumnNode(
          spacingDp = 4f,
          children = listOf(
            TextNode(
              expression = "{time.hhmm}",
              fontSizeSp = 44f,
              fontWeight = 900,
              useDisplayFont = true,
              colorRole = ColorRole.PRIMARY,
              align = TextAlignMode.CENTER,
              tapAction = TapActionType.OPEN_ALARM,
            ),
            TextNode(
              expression = "{date.short} · {weather.temp}",
              fontSizeSp = 12f,
              fontWeight = 600,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
              align = TextAlignMode.CENTER,
            ),
          ),
        ),
      ),

      // 16. Nothing 02:22 Dot-Matrix Stacked Clock
      WidgetBlueprint(
        id = "nothing_dot_clock_0222",
        title = "Nothing 02:22 Matrix",
        subtitle = "Stacked Doto dot-matrix hours & minutes with signature red status pill",
        category = WidgetCategory.CLOCK,
        world = WidgetWorld.NOTHING_DOT_MATRIX,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.NOTHING_TRITONE,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 4f,
          children = listOf(
            TextNode(
              expression = "{date.day}",
              fontSizeSp = 11f,
              fontWeight = 700,
              letterSpacingEm = 0.08f,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
            TextNode(
              expression = "{time.hhmm}",
              fontSizeSp = 42f,
              fontWeight = 900,
              useDisplayFont = true,
              colorRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.OPEN_ALARM,
            ),
            PillBadgeNode(
              textExpression = "● {weather.temp}",
              backgroundRole = ColorRole.PRIMARY_CONTAINER,
              textRole = ColorRole.ON_PRIMARY_CONTAINER,
              fontSizeSp = 12f,
            ),
          ),
        ),
      ),

      // 17. Clover 4-Leaf Weather Tile
      WidgetBlueprint(
        id = "clover_weather_tile",
        title = "Clover Weather Tile",
        subtitle = "4-leaf clover polygon frame with live sky condition & temperature",
        category = WidgetCategory.WEATHER,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2),
        defaultColorPreset = WidgetColorPreset.SAGE_PINE,
        containerShape = ExpressiveShapeId.CLOVER_4,
        usePolygonContainer = true,
        backgroundRole = ColorRole.PRIMARY_CONTAINER,
        paddingDp = 18f,
        root = ColumnNode(
          spacingDp = 4f,
          children = listOf(
            TextNode(
              expression = "{weather.temp}",
              fontSizeSp = 36f,
              fontWeight = 800,
              useDisplayFont = true,
              colorRole = ColorRole.ON_PRIMARY_CONTAINER,
              align = TextAlignMode.CENTER,
              tapAction = TapActionType.REFRESH_WEATHER,
            ),
            TextNode(
              expression = "{weather.cond}",
              fontSizeSp = 13f,
              fontWeight = 600,
              colorRole = ColorRole.ON_PRIMARY_CONTAINER,
              align = TextAlignMode.CENTER,
            ),
          ),
        ),
      ),

      // 18. Nothing REALFEEL Red-Accent Weather
      WidgetBlueprint(
        id = "nothing_realfeel_weather",
        title = "REALFEEL Weather",
        subtitle = "Nothing Tri-Tone dot-matrix weather card with high-contrast REALFEEL badge",
        category = WidgetCategory.WEATHER,
        world = WidgetWorld.NOTHING_DOT_MATRIX,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.NOTHING_TRITONE,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            TextNode(
              expression = "REALFEEL",
              fontSizeSp = 11f,
              fontWeight = 800,
              letterSpacingEm = 0.12f,
              colorRole = ColorRole.PRIMARY,
            ),
            TextNode(
              expression = "{weather.temp}",
              fontSizeSp = 40f,
              fontWeight = 900,
              useDisplayFont = true,
              colorRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.REFRESH_WEATHER,
            ),
            TextNode(
              expression = "{weather.city} · {weather.cond}",
              fontSizeSp = 12f,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
          ),
        ),
      ),

      // 19. Lavender & Plum Weather Telemetry
      WidgetBlueprint(
        id = "lavender_weather_card",
        title = "Lavender Forecast",
        subtitle = "Soft lavender & deep plum weather card with UV, AQI & high-low range",
        category = WidgetCategory.WEATHER,
        world = WidgetWorld.PASTEL_FEAST,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.LAVENDER_PLUM,
        paddingDp = 16f,
        root = RowNode(
          spacingDp = 12f,
          children = listOf(
            ShapeBadgeNode(
              shapeId = ExpressiveShapeId.SUNNY,
              fillRole = ColorRole.PRIMARY_CONTAINER,
              labelExpression = "{weather.temp}",
              labelRole = ColorRole.ON_PRIMARY_CONTAINER,
              sizeDp = 68f,
              fontSizeSp = 20f,
              tapAction = TapActionType.REFRESH_WEATHER,
            ),
            ColumnNode(
              spacingDp = 4f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{weather.cond}",
                  fontSizeSp = 18f,
                  fontWeight = 700,
                  colorRole = ColorRole.ON_SURFACE,
                ),
                TextNode(
                  expression = "{weather.city} · {weather.hi_lo}",
                  fontSizeSp = 13f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
                PillBadgeNode(
                  textExpression = "{weather.aqi}",
                  backgroundRole = ColorRole.SECONDARY_CONTAINER,
                  textRole = ColorRole.ON_SECONDARY_CONTAINER,
                ),
              ),
            ),
          ),
        ),
      ),

      // 20. Rose & Berry Wavy Media Pill
      WidgetBlueprint(
        id = "wavy_media_pill",
        title = "Wavy Scrubber Media",
        subtitle = "Material 3 Expressive wavy progress scrubber + squircle play control",
        category = WidgetCategory.MEDIA,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        supportedSizes = listOf(WidgetSizeBucket.WIDE_4X1, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.ROSE_BERRY,
        paddingDp = 14f,
        root = RowNode(
          spacingDp = 12f,
          children = listOf(
            ShapeBadgeNode(
              shapeId = ExpressiveShapeId.COOKIE_12,
              fillRole = ColorRole.PRIMARY_CONTAINER,
              labelExpression = "♫",
              labelRole = ColorRole.ON_PRIMARY_CONTAINER,
              sizeDp = 52f,
              fontSizeSp = 20f,
            ),
            ColumnNode(
              spacingDp = 4f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{media.title}",
                  fontSizeSp = 15f,
                  fontWeight = 700,
                  colorRole = ColorRole.ON_SURFACE,
                ),
                TextNode(
                  expression = "{media.artist}",
                  fontSizeSp = 12f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
              ),
            ),
            PillBadgeNode(
              textExpression = "⏯",
              backgroundRole = ColorRole.PRIMARY,
              textRole = ColorRole.ON_PRIMARY,
              tapAction = TapActionType.MEDIA_PLAY_PAUSE,
            ),
          ),
        ),
      ),

      // 21. Honey & Espresso Vinyl Player
      WidgetBlueprint(
        id = "vinyl_spin_player",
        title = "Vinyl Deck Tile",
        subtitle = "Warm amber & espresso square music deck with quick transport controls",
        category = WidgetCategory.MEDIA,
        world = WidgetWorld.RETRO_DECK,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.HONEY_ESPRESSO,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 8f,
          children = listOf(
            TextNode(
              expression = "{media.title}",
              fontSizeSp = 16f,
              fontWeight = 800,
              colorRole = ColorRole.ON_SURFACE,
            ),
            TextNode(
              expression = "{media.artist}",
              fontSizeSp = 12f,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
            RowNode(
              spacingDp = 8f,
              children = listOf(
                PillBadgeNode(
                  textExpression = "⏮",
                  backgroundRole = ColorRole.SECONDARY_CONTAINER,
                  textRole = ColorRole.ON_SECONDARY_CONTAINER,
                  tapAction = TapActionType.MEDIA_PREV,
                  weight = 1f,
                ),
                PillBadgeNode(
                  textExpression = "⏯",
                  backgroundRole = ColorRole.PRIMARY,
                  textRole = ColorRole.ON_PRIMARY,
                  tapAction = TapActionType.MEDIA_PLAY_PAUSE,
                  weight = 1f,
                ),
                PillBadgeNode(
                  textExpression = "⏭",
                  backgroundRole = ColorRole.SECONDARY_CONTAINER,
                  textRole = ColorRole.ON_SECONDARY_CONTAINER,
                  tapAction = TapActionType.MEDIA_NEXT,
                  weight = 1f,
                ),
              ),
            ),
          ),
        ),
      ),

      // 22. Sky & Navy Diagonal-Bolt Battery
      WidgetBlueprint(
        id = "diagonal_bolt_battery",
        title = "Bolt Charge Tile",
        subtitle = "Diagonal-cut charging tile with Sky & Navy tonal contrast",
        category = WidgetCategory.BATTERY,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.SKY_NAVY,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            TextNode(
              expression = "⚡ {battery.phone}",
              fontSizeSp = 32f,
              fontWeight = 900,
              useDisplayFont = true,
              colorRole = ColorRole.PRIMARY,
              tapAction = TapActionType.OPEN_BATTERY_SETTINGS,
            ),
            TextNode(
              expression = "{battery.watts} · {battery.temp}",
              fontSizeSp = 12f,
              fontWeight = 600,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
            ),
            PillBadgeNode(
              textExpression = "{battery.ble1}",
              backgroundRole = ColorRole.PRIMARY_CONTAINER,
              textRole = ColorRole.ON_PRIMARY_CONTAINER,
            ),
          ),
        ),
      ),

      // 23. Sage & Pine Device Battery Hub
      WidgetBlueprint(
        id = "sage_device_battery",
        title = "Sage Battery Hub",
        subtitle = "Phone + Watch + Buds telemetry in soothing Sage & Pine tones",
        category = WidgetCategory.BATTERY,
        world = WidgetWorld.PIXEL_AMBIENT,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        supportedSizes = listOf(WidgetSizeBucket.MEDIUM_4X2, WidgetSizeBucket.SQUARE_2X2),
        defaultColorPreset = WidgetColorPreset.SAGE_PINE,
        paddingDp = 16f,
        root = RowNode(
          spacingDp = 12f,
          children = listOf(
            ShapeBadgeNode(
              shapeId = ExpressiveShapeId.PILL,
              fillRole = ColorRole.PRIMARY_CONTAINER,
              labelExpression = "{battery.phone}",
              labelRole = ColorRole.ON_PRIMARY_CONTAINER,
              sizeDp = 64f,
              fontSizeSp = 18f,
              tapAction = TapActionType.OPEN_BATTERY_SETTINGS,
            ),
            ColumnNode(
              spacingDp = 4f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{battery.ble1}",
                  fontSizeSp = 14f,
                  fontWeight = 700,
                  colorRole = ColorRole.ON_SURFACE,
                ),
                TextNode(
                  expression = "{battery.ble2}",
                  fontSizeSp = 13f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
                TextNode(
                  expression = "{battery.temp} · {battery.watts}",
                  fontSizeSp = 12f,
                  colorRole = ColorRole.PRIMARY,
                ),
              ),
            ),
          ),
        ),
      ),

      // 24. Peach & Mahogany Month Calendar Grid
      WidgetBlueprint(
        id = "monthly_calendar_grid",
        title = "Month Calendar Grid",
        subtitle = "Warm peach & mahogany week strip with highlighted today & next event",
        category = WidgetCategory.AGENDA_NOTES,
        world = WidgetWorld.PASTEL_FEAST,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        supportedSizes = listOf(WidgetSizeBucket.MEDIUM_4X2, WidgetSizeBucket.LARGE_4X3),
        defaultColorPreset = WidgetColorPreset.PEACH_MAHOGANY,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            RowNode(
              spacingDp = 8f,
              children = listOf(
                TextNode(
                  expression = "{date.day}",
                  fontSizeSp = 16f,
                  fontWeight = 800,
                  colorRole = ColorRole.ON_SURFACE,
                  weight = 1f,
                ),
                PillBadgeNode(
                  textExpression = "{date.short}",
                  backgroundRole = ColorRole.PRIMARY_CONTAINER,
                  textRole = ColorRole.ON_PRIMARY_CONTAINER,
                ),
              ),
            ),
            TextNode(
              expression = "{event.next} · {event.time}",
              fontSizeSp = 13f,
              fontWeight = 600,
              colorRole = ColorRole.PRIMARY,
              tapAction = TapActionType.OPEN_CALENDAR,
            ),
          ),
        ),
      ),

      // 25. Lavender & Plum Split Clock + Calendar
      WidgetBlueprint(
        id = "split_clock_calendar",
        title = "Split Clock & Agenda",
        subtitle = "Dual-pane digital time + next calendar meeting in Lavender & Plum",
        category = WidgetCategory.AGENDA_NOTES,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        supportedSizes = listOf(WidgetSizeBucket.MEDIUM_4X2, WidgetSizeBucket.LARGE_4X3),
        defaultColorPreset = WidgetColorPreset.LAVENDER_PLUM,
        paddingDp = 16f,
        root = RowNode(
          spacingDp = 14f,
          children = listOf(
            ColumnNode(
              spacingDp = 2f,
              children = listOf(
                TextNode(
                  expression = "{time.hhmm}",
                  fontSizeSp = 32f,
                  fontWeight = 900,
                  useDisplayFont = true,
                  colorRole = ColorRole.PRIMARY,
                ),
                TextNode(
                  expression = "{date.short}",
                  fontSizeSp = 12f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
              ),
            ),
            ColumnNode(
              spacingDp = 4f,
              weight = 1f,
              children = listOf(
                TextNode(
                  expression = "{event.next}",
                  fontSizeSp = 15f,
                  fontWeight = 700,
                  colorRole = ColorRole.ON_SURFACE,
                  tapAction = TapActionType.OPEN_CALENDAR,
                ),
                TextNode(
                  expression = "{event.time}",
                  fontSizeSp = 12f,
                  colorRole = ColorRole.ON_SURFACE_VARIANT,
                ),
              ),
            ),
          ),
        ),
      ),

      // 26. Peach & Mahogany 4-City World Clock
      WidgetBlueprint(
        id = "world_clock_quad",
        title = "World Clock Quad",
        subtitle = "Four-column global time strip in warm Peach & Mahogany",
        category = WidgetCategory.CLOCK,
        world = WidgetWorld.MINIMAL_EDITORIAL,
        defaultSize = WidgetSizeBucket.WIDE_4X1,
        supportedSizes = listOf(WidgetSizeBucket.WIDE_4X1, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.PEACH_MAHOGANY,
        paddingDp = 14f,
        root = RowNode(
          spacingDp = 8f,
          children = listOf(
            PillBadgeNode(
              textExpression = "LOCAL {time.hhmm}",
              backgroundRole = ColorRole.PRIMARY_CONTAINER,
              textRole = ColorRole.ON_PRIMARY_CONTAINER,
              weight = 1f,
            ),
            PillBadgeNode(
              textExpression = "{date.short}",
              backgroundRole = ColorRole.SECONDARY_CONTAINER,
              textRole = ColorRole.ON_SECONDARY_CONTAINER,
              weight = 1f,
            ),
          ),
        ),
      ),

      // 27. Nothing Dot-Matrix Compass Dial
      WidgetBlueprint(
        id = "nothing_compass_dial",
        title = "Dot-Matrix Compass",
        subtitle = "Industrial circular dial with high-contrast red north pointer",
        category = WidgetCategory.AT_A_GLANCE,
        world = WidgetWorld.NOTHING_DOT_MATRIX,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2),
        defaultColorPreset = WidgetColorPreset.NOTHING_TRITONE,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            TextNode(
              expression = "N · 0°",
              fontSizeSp = 28f,
              fontWeight = 900,
              useDisplayFont = true,
              colorRole = ColorRole.PRIMARY,
              align = TextAlignMode.CENTER,
            ),
            TextNode(
              expression = "{weather.city} · {weather.temp}",
              fontSizeSp = 12f,
              colorRole = ColorRole.ON_SURFACE_VARIANT,
              align = TextAlignMode.CENTER,
            ),
          ),
        ),
      ),

      // 28. Sage & Pine Scallop Focus Timer
      WidgetBlueprint(
        id = "sage_pomodoro_circle",
        title = "Sage Focus Scallop",
        subtitle = "Compact 2×2 Pomodoro timer with scalloped organic container",
        category = WidgetCategory.FOCUS_TIMER,
        world = WidgetWorld.MATERIAL_EXPRESSIVE,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2),
        defaultColorPreset = WidgetColorPreset.SAGE_PINE,
        containerShape = ExpressiveShapeId.COOKIE_12,
        usePolygonContainer = true,
        backgroundRole = ColorRole.PRIMARY_CONTAINER,
        paddingDp = 18f,
        root = ColumnNode(
          spacingDp = 4f,
          children = listOf(
            TextNode(
              expression = "{timer.label}",
              fontSizeSp = 11f,
              fontWeight = 700,
              colorRole = ColorRole.ON_PRIMARY_CONTAINER,
              align = TextAlignMode.CENTER,
            ),
            TextNode(
              expression = "{timer.remaining}",
              fontSizeSp = 30f,
              fontWeight = 900,
              useDisplayFont = true,
              colorRole = ColorRole.ON_PRIMARY_CONTAINER,
              align = TextAlignMode.CENTER,
              tapAction = TapActionType.TIMER_TOGGLE,
            ),
          ),
        ),
      ),

      // 29. Rose & Berry Habit Streak Card
      WidgetBlueprint(
        id = "rose_habit_streak",
        title = "Rose Habit Streak",
        subtitle = "Playful Rose & Berry 7-day habit consistency card",
        category = WidgetCategory.HABITS,
        world = WidgetWorld.PASTEL_FEAST,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.ROSE_BERRY,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 8f,
          children = listOf(
            TextNode(
              expression = "DAILY HABITS",
              fontSizeSp = 11f,
              fontWeight = 800,
              letterSpacingEm = 0.08f,
              colorRole = ColorRole.PRIMARY,
            ),
            ChartNode(
              kind = ChartKind.HABIT_7DAY_HEATMAP,
              primaryRole = ColorRole.PRIMARY,
              trackRole = ColorRole.SURFACE_VARIANT,
              heightDp = 52f,
            ),
          ),
        ),
      ),

      // 30. Sky & Navy Steps Burst Tile
      WidgetBlueprint(
        id = "sky_steps_ring",
        title = "Sky Steps Ring",
        subtitle = "Crisp Sky & Navy daily step progress tile with burst badge",
        category = WidgetCategory.STEPS,
        world = WidgetWorld.PIXEL_AMBIENT,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.SKY_NAVY,
        paddingDp = 16f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            ShapeBadgeNode(
              shapeId = ExpressiveShapeId.SOFT_BURST,
              fillRole = ColorRole.PRIMARY_CONTAINER,
              labelExpression = "{steps.pct}",
              labelRole = ColorRole.ON_PRIMARY_CONTAINER,
              sizeDp = 62f,
              fontSizeSp = 16f,
            ),
            TextNode(
              expression = "{steps.today} steps",
              fontSizeSp = 14f,
              fontWeight = 700,
              colorRole = ColorRole.ON_SURFACE,
            ),
          ),
        ),
      ),

      // 31. Honey & Espresso 2x2 Quick Toggles
      WidgetBlueprint(
        id = "honey_toggles_grid",
        title = "Honey Toggles 2×2",
        subtitle = "Instant Torch, Weather, Alarm & Studio pills in Honey & Espresso",
        category = WidgetCategory.PHOTO_CONTROLS,
        world = WidgetWorld.RETRO_DECK,
        defaultSize = WidgetSizeBucket.SQUARE_2X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.HONEY_ESPRESSO,
        paddingDp = 14f,
        root = ColumnNode(
          spacingDp = 8f,
          children = listOf(
            RowNode(
              spacingDp = 8f,
              children = listOf(
                PillBadgeNode(
                  textExpression = "{flashlight.state}",
                  backgroundRole = ColorRole.PRIMARY,
                  textRole = ColorRole.ON_PRIMARY,
                  tapAction = TapActionType.TOGGLE_FLASHLIGHT,
                  weight = 1f,
                ),
                PillBadgeNode(
                  textExpression = "Weather",
                  backgroundRole = ColorRole.SECONDARY_CONTAINER,
                  textRole = ColorRole.ON_SECONDARY_CONTAINER,
                  tapAction = TapActionType.REFRESH_WEATHER,
                  weight = 1f,
                ),
              ),
            ),
            RowNode(
              spacingDp = 8f,
              children = listOf(
                PillBadgeNode(
                  textExpression = "Alarm",
                  backgroundRole = ColorRole.SECONDARY_CONTAINER,
                  textRole = ColorRole.ON_SECONDARY_CONTAINER,
                  tapAction = TapActionType.OPEN_ALARM,
                  weight = 1f,
                ),
                PillBadgeNode(
                  textExpression = "Studio",
                  backgroundRole = ColorRole.PRIMARY_CONTAINER,
                  textRole = ColorRole.ON_PRIMARY_CONTAINER,
                  tapAction = TapActionType.OPEN_STUDIO,
                  weight = 1f,
                ),
              ),
            ),
          ),
        ),
      ),

      // 32. Peach & Mahogany Editorial Quote Card
      WidgetBlueprint(
        id = "peach_quote_card",
        title = "Editorial Quote Note",
        subtitle = "Warm Peach & Mahogany typography note card for daily focus",
        category = WidgetCategory.AGENDA_NOTES,
        world = WidgetWorld.MINIMAL_EDITORIAL,
        defaultSize = WidgetSizeBucket.MEDIUM_4X2,
        supportedSizes = listOf(WidgetSizeBucket.SQUARE_2X2, WidgetSizeBucket.MEDIUM_4X2),
        defaultColorPreset = WidgetColorPreset.PEACH_MAHOGANY,
        paddingDp = 18f,
        root = ColumnNode(
          spacingDp = 6f,
          children = listOf(
            TextNode(
              expression = "{note.title}",
              fontSizeSp = 12f,
              fontWeight = 800,
              letterSpacingEm = 0.08f,
              colorRole = ColorRole.PRIMARY,
            ),
            TextNode(
              expression = "{note.body}",
              fontSizeSp = 15f,
              maxLines = 3,
              colorRole = ColorRole.ON_SURFACE,
              tapAction = TapActionType.OPEN_STUDIO,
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
