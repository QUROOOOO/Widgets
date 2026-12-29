package com.archak.tessera.core.renderer

import android.content.Context
import android.content.res.Configuration
import android.graphics.Bitmap
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.WidgetPaletteResolver
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import kotlin.math.roundToInt

data class RenderedWidgetBitmap(
  val bitmap: Bitmap,
  val widthPx: Int,
  val heightPx: Int,
)

class HybridWidgetRenderer(private val context: Context) {

  fun peekCachedPreview(
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    widthDp: Int,
    heightDp: Int,
    darkThemeOverride: Boolean? = null,
  ): Bitmap? {
    val dm = context.resources.displayMetrics
    val density = dm.density.coerceAtLeast(1f)
    val darkTheme = darkThemeOverride ?: (
      (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
      )
    val palette = WidgetPaletteResolver.resolve(
      context = context,
      world = instance.world,
      darkTheme = darkTheme,
      useDynamicColor = instance.useDynamicColor,
      accentOverrideHex = instance.accentOverrideHex,
      preset = instance.colorPreset,
    )
    val safeSize = BinderBudgetGuard.clampDimensions(
      requestedWidthPx = (widthDp * density).roundToInt(),
      requestedHeightPx = (heightDp * density).roundToInt(),
      screenWidthPx = dm.widthPixels,
      screenHeightPx = dm.heightPixels,
      widgetCountInPayload = 1,
    )
    return GpuSurfaceRasterizer.peekCached(blueprint, instance, data, palette, safeSize.widthPx, safeSize.heightPx)
  }

  fun renderBlueprintBitmap(
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    widthDp: Int,
    heightDp: Int,
    widgetCountInPayload: Int = 1,
    preferHardware: Boolean = true,
    darkThemeOverride: Boolean? = null,
  ): RenderedWidgetBitmap {
    val dm = context.resources.displayMetrics
    val density = dm.density.coerceAtLeast(1f)
    val darkTheme = darkThemeOverride ?: (
      (context.resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
        Configuration.UI_MODE_NIGHT_YES
      )
    val palette = WidgetPaletteResolver.resolve(
      context = context,
      world = instance.world,
      darkTheme = darkTheme,
      useDynamicColor = instance.useDynamicColor,
      accentOverrideHex = instance.accentOverrideHex,
      preset = instance.colorPreset,
    )
    val safeSize = BinderBudgetGuard.clampDimensions(
      requestedWidthPx = (widthDp * density).roundToInt(),
      requestedHeightPx = (heightDp * density).roundToInt(),
      screenWidthPx = dm.widthPixels,
      screenHeightPx = dm.heightPixels,
      widgetCountInPayload = widgetCountInPayload,
    )
    val effectiveDensity = density * safeSize.scaleApplied
    val bitmap = GpuSurfaceRasterizer.render(
      blueprint = blueprint,
      instance = instance,
      data = data,
      palette = palette,
      widthPx = safeSize.widthPx,
      heightPx = safeSize.heightPx,
      density = effectiveDensity,
      preferHardware = preferHardware,
    )
    return RenderedWidgetBitmap(bitmap, safeSize.widthPx, safeSize.heightPx)
  }
}
