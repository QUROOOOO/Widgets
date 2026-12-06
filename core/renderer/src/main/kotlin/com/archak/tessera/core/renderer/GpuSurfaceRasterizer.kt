package com.archak.tessera.core.renderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.HardwareRenderer
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PixelFormat
import android.graphics.RectF
import android.graphics.RenderEffect
import android.graphics.RenderNode
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.hardware.HardwareBuffer
import android.media.ImageReader
import android.os.Build
import android.text.TextPaint
import android.text.TextUtils
import android.util.LruCache
import com.archak.tessera.core.blueprint.BlueprintEvaluator
import com.archak.tessera.core.blueprint.BlueprintNode
import com.archak.tessera.core.blueprint.ChartKind
import com.archak.tessera.core.blueprint.ColorRole
import com.archak.tessera.core.blueprint.TextAlignMode
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.designsystem.ExpressiveShapeRegistry
import com.archak.tessera.core.designsystem.WidgetPaletteArgb
import com.archak.tessera.core.designsystem.WidgetPaletteResolver
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetRenderData
import com.archak.tessera.core.model.WidgetWorld
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Dual-Layer Vector/GPU Widget Rasterizer:
 * Uses HardwareRenderer + RenderNode + ImageReader (with AGSL glass shader on API 33+)
 * and falls back cleanly to software Canvas when needed.
 */
object GpuSurfaceRasterizer {

  private const val GLASS_NOISE_AGSL = """
    uniform shader inputShader;
    uniform float2 resolution;
    float hash(float2 p) {
      return fract(sin(dot(p, float2(127.1, 311.7))) * 43758.5453123);
    }
    half4 main(float2 coord) {
      half4 c = inputShader.eval(coord);
      float n = (hash(coord) - 0.5) * 0.035;
      return half4(clamp(c.rgb + half3(n), 0.0, 1.0), c.a);
    }
  """

  private val cache = object : LruCache<String, Bitmap>(24 * 1024 * 1024) {
    override fun sizeOf(key: String, value: Bitmap): Int = value.byteCount
  }

  fun clearCache() {
    cache.evictAll()
  }

  fun peekCached(
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    widthPx: Int,
    heightPx: Int,
  ): Bitmap? {
    val cacheKey = buildCacheKey(blueprint, instance, data, palette, widthPx, heightPx)
    return cache.get(cacheKey)?.takeIf { !it.isRecycled }
  }

  fun render(
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    widthPx: Int,
    heightPx: Int,
    density: Float,
    preferHardware: Boolean = true,
  ): Bitmap {
    val cacheKey = buildCacheKey(blueprint, instance, data, palette, widthPx, heightPx)
    cache.get(cacheKey)?.let { if (!it.isRecycled) return it }

    val bitmap = if (preferHardware && Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
      runCatching {
        renderHardware(blueprint, instance, data, palette, widthPx, heightPx, density)
      }.getOrElse {
        renderSoftware(blueprint, instance, data, palette, widthPx, heightPx, density)
      }
    } else {
      renderSoftware(blueprint, instance, data, palette, widthPx, heightPx, density)
    }

    cache.put(cacheKey, bitmap)
    return bitmap
  }

  private fun renderHardware(
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    widthPx: Int,
    heightPx: Int,
    density: Float,
  ): Bitmap {
    val imageReader = ImageReader.newInstance(
      widthPx,
      heightPx,
      PixelFormat.RGBA_8888,
      2,
      HardwareBuffer.USAGE_GPU_SAMPLED_IMAGE or HardwareBuffer.USAGE_GPU_COLOR_OUTPUT,
    )
    val renderer = HardwareRenderer()
    val rootNode = RenderNode("tessera_widget")
    rootNode.setPosition(0, 0, widthPx, heightPx)

    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
      (blueprint.showGlassBorder || instance.world == WidgetWorld.GLASS_BENTO)
    ) {
      val shader = RuntimeShader(GLASS_NOISE_AGSL)
      shader.setFloatUniform("resolution", widthPx.toFloat(), heightPx.toFloat())
      rootNode.setRenderEffect(RenderEffect.createRuntimeShaderEffect(shader, "inputShader"))
    }

    val canvas = rootNode.beginRecording(widthPx, heightPx)
    drawWidgetScene(canvas, blueprint, instance, data, palette, widthPx.toFloat(), heightPx.toFloat(), density)
    rootNode.endRecording()

    renderer.setSurface(imageReader.surface)
    renderer.setContentRoot(rootNode)
    renderer.createRenderRequest().setWaitForPresent(true).syncAndDraw()

    val image = imageReader.acquireLatestImage()
    return try {
      val hwBuffer = image?.hardwareBuffer ?: return renderSoftware(blueprint, instance, data, palette, widthPx, heightPx, density)
      val wrapped = Bitmap.wrapHardwareBuffer(hwBuffer, null)
      val softCopy = wrapped?.copy(Bitmap.Config.ARGB_8888, false)
      wrapped?.recycle()
      hwBuffer.close()
      softCopy ?: renderSoftware(blueprint, instance, data, palette, widthPx, heightPx, density)
    } finally {
      image?.close()
      renderer.destroy()
      imageReader.close()
    }
  }

  private fun renderSoftware(
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    widthPx: Int,
    heightPx: Int,
    density: Float,
  ): Bitmap {
    val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bitmap)
    drawWidgetScene(canvas, blueprint, instance, data, palette, widthPx.toFloat(), heightPx.toFloat(), density)
    return bitmap
  }

  private fun drawWidgetScene(
    canvas: Canvas,
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    width: Float,
    height: Float,
    density: Float,
  ) {
    val bgColor = applyAlpha(resolveColor(blueprint.backgroundRole, palette), instance.transparency)
    val cornerPx = instance.cornerRadiusDp * density
    val shapeToUse = instance.shapeId

    val containerPath = if (blueprint.usePolygonContainer) {
      ExpressiveShapeRegistry.androidPath(shapeToUse, width, height, inset = 2f * density, uniformAspect = true)
    } else {
      Path().apply {
        addRoundRect(RectF(0f, 0f, width, height), cornerPx, cornerPx, Path.Direction.CW)
      }
    }

    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = bgColor
      style = Paint.Style.FILL
    }
    canvas.save()
    canvas.clipPath(containerPath)
    canvas.drawPath(containerPath, bgPaint)

    if (blueprint.showHighContrastScrim || instance.highContrastScrim) {
      val scrimPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        shader = LinearGradient(
          0f,
          0f,
          0f,
          height,
          Color.argb(38, 0, 0, 0),
          Color.argb(82, 0, 0, 0),
          Shader.TileMode.CLAMP,
        )
      }
      canvas.drawRect(0f, 0f, width, height, scrimPaint)
    }

    if (blueprint.showGlassBorder || instance.world == WidgetWorld.GLASS_BENTO || instance.world == WidgetWorld.NOTHING_DOT_MATRIX) {
      val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.outline
        style = Paint.Style.STROKE
        strokeWidth = 1.25f * density
      }
      canvas.drawPath(containerPath, borderPaint)
    }

    val pad = blueprint.paddingDp * density
    val contentBounds = RectF(pad, pad, (width - pad).coerceAtLeast(pad + 1f), (height - pad).coerceAtLeast(pad + 1f))
    drawNode(canvas, blueprint.root, contentBounds, instance, data, palette, density)
    canvas.restore()
  }

  private fun drawNode(
    canvas: Canvas,
    node: BlueprintNode,
    bounds: RectF,
    instance: WidgetInstance,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    density: Float,
  ) {
    if (bounds.width() <= 1f || bounds.height() <= 1f) return
    when (node) {
      is BlueprintNode.ColumnNode -> {
        val pad = node.paddingDp * density
        val inner = RectF(bounds.left + pad, bounds.top + pad, bounds.right - pad, bounds.bottom - pad)
        val gap = node.spacingDp * density
        val totalGap = gap * (node.children.size - 1).coerceAtLeast(0)
        val totalWeight = node.children.sumOf { it.weight.toDouble() }.toFloat()
        val fixedHeights = node.children.map { child ->
          if (child.weight > 0f) 0f else estimateHeightPx(child, inner.width(), density)
        }
        val fixedSum = fixedHeights.sum() + totalGap
        val remaining = (inner.height() - fixedSum).coerceAtLeast(0f)

        var y = inner.top
        node.children.forEachIndexed { idx, child ->
          val h = if (child.weight > 0f && totalWeight > 0f) {
            remaining * (child.weight / totalWeight)
          } else {
            fixedHeights[idx].coerceAtMost((inner.bottom - y).coerceAtLeast(0f))
          }
          drawNode(canvas, child, RectF(inner.left, y, inner.right, y + h), instance, data, palette, density)
          y += h + gap
        }
      }

      is BlueprintNode.RowNode -> {
        val pad = node.paddingDp * density
        val inner = RectF(bounds.left + pad, bounds.top + pad, bounds.right - pad, bounds.bottom - pad)
        val gap = node.spacingDp * density
        val totalGap = gap * (node.children.size - 1).coerceAtLeast(0)
        val totalWeight = node.children.sumOf { it.weight.toDouble() }.toFloat()
        val fixedWidths = node.children.map { child ->
          if (child.weight > 0f) 0f else estimateWidthPx(child, data, density).coerceAtMost(inner.width() * 0.55f)
        }
        val fixedSum = fixedWidths.sum() + totalGap
        val remaining = (inner.width() - fixedSum).coerceAtLeast(0f)

        var x = inner.left
        node.children.forEachIndexed { idx, child ->
          val w = if (child.weight > 0f && totalWeight > 0f) {
            remaining * (child.weight / totalWeight)
          } else {
            fixedWidths[idx].coerceAtMost((inner.right - x).coerceAtLeast(0f))
          }
          val childH = estimateHeightPx(child, w, density).coerceAtMost(inner.height())
          val top = if (node.centerVertically && child.weight == 0f) {
            inner.top + (inner.height() - childH) / 2f
          } else {
            inner.top
          }
          val bottom = if (child.weight > 0f) inner.bottom else (top + childH).coerceAtMost(inner.bottom)
          drawNode(canvas, child, RectF(x, top, x + w, bottom), instance, data, palette, density)
          x += w + gap
        }
      }

      is BlueprintNode.TextNode -> {
        val text = BlueprintEvaluator.evaluate(node.expression, data)
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = resolveColor(node.colorRole, palette)
          textSize = node.fontSizeSp * density
          letterSpacing = node.letterSpacingEm
          typeface = if (node.useDisplayFont) {
            WidgetPaletteResolver.loadDisplayTypeface(instance.world, instance.fontWeight, instance.fontRoundness)
          } else {
            WidgetPaletteResolver.loadDisplayTypeface(WidgetWorld.PIXEL_AMBIENT, node.fontWeight, 50f)
          }
        }
        val availW = bounds.width().coerceAtLeast(10f)
        val clipped = TextUtils.ellipsize(text, paint, availW, TextUtils.TruncateAt.END).toString()
        val textW = paint.measureText(clipped)
        val x = when (node.align) {
          TextAlignMode.START -> bounds.left
          TextAlignMode.CENTER -> bounds.left + (bounds.width() - textW) / 2f
          TextAlignMode.END -> (bounds.right - textW).coerceAtLeast(bounds.left)
        }
        val fm = paint.fontMetrics
        val baseline = bounds.top - fm.ascent
        canvas.drawText(clipped, x, baseline.coerceAtMost(bounds.bottom - fm.descent), paint)
      }

      is BlueprintNode.PillBadgeNode -> {
        val text = BlueprintEvaluator.evaluate(node.textExpression, data)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = resolveColor(node.backgroundRole, palette)
          style = Paint.Style.FILL
        }
        val radius = bounds.height() / 2f
        canvas.drawRoundRect(bounds, radius, radius, bgPaint)

        val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
          color = resolveColor(node.textRole, palette)
          textSize = node.fontSizeSp * density
          typeface = WidgetPaletteResolver.loadDisplayTypeface(instance.world, 600, instance.fontRoundness)
        }
        val clipped = TextUtils.ellipsize(text, textPaint, (bounds.width() - 16f * density).coerceAtLeast(8f), TextUtils.TruncateAt.END).toString()
        val textW = textPaint.measureText(clipped)
        val fm = textPaint.fontMetrics
        val tx = bounds.left + (bounds.width() - textW) / 2f
        val ty = bounds.centerY() - (fm.ascent + fm.descent) / 2f
        canvas.drawText(clipped, tx, ty, textPaint)
      }

      is BlueprintNode.ShapeBadgeNode -> {
        val side = min(bounds.width(), bounds.height())
        val left = bounds.left + (bounds.width() - side) / 2f
        val top = bounds.top + (bounds.height() - side) / 2f
        canvas.save()
        canvas.translate(left, top)
        val path = ExpressiveShapeRegistry.androidPath(node.shapeId, side, side)
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = resolveColor(node.fillRole, palette)
          style = Paint.Style.FILL
        }
        canvas.drawPath(path, fillPaint)
        val label = BlueprintEvaluator.evaluate(node.labelExpression, data)
        if (label.isNotEmpty()) {
          val textPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = resolveColor(node.labelRole, palette)
            textSize = node.fontSizeSp * density
            typeface = WidgetPaletteResolver.loadDisplayTypeface(instance.world, 700, instance.fontRoundness)
          }
          val tw = textPaint.measureText(label)
          val fm = textPaint.fontMetrics
          canvas.drawText(label, (side - tw) / 2f, side / 2f - (fm.ascent + fm.descent) / 2f, textPaint)
        }
        canvas.restore()
      }

      is BlueprintNode.ChartNode -> drawChart(canvas, node, bounds, data, palette, density)
      is BlueprintNode.SpacerNode -> Unit
    }
  }

  private fun drawChart(
    canvas: Canvas,
    node: BlueprintNode.ChartNode,
    bounds: RectF,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    density: Float,
  ) {
    val primary = resolveColor(node.primaryRole, palette)
    val track = resolveColor(node.trackRole, palette)
    when (node.kind) {
      ChartKind.HOURLY_TEMP_SPLINE -> {
        val temps = data.weather.hourly.take(8).map { it.tempC.toFloat() }
          .ifEmpty { listOf(21f, 22f, 24f, 26f, 27f, 25f, 23f, 21f) }
        val minT = temps.minOrNull() ?: 0f
        val maxT = (temps.maxOrNull() ?: 1f).let { if (it == minT) minT + 1f else it }
        val linePath = Path()
        val pts = temps.mapIndexed { idx, t ->
          val x = bounds.left + (idx.toFloat() / (temps.size - 1).coerceAtLeast(1)) * bounds.width()
          val norm = (t - minT) / (maxT - minT)
          val y = bounds.bottom - 6f * density - norm * (bounds.height() - 12f * density)
          x to y
        }
        pts.forEachIndexed { idx, (x, y) ->
          if (idx == 0) linePath.moveTo(x, y) else {
            val (px, py) = pts[idx - 1]
            val midX = (px + x) / 2f
            linePath.cubicTo(midX, py, midX, y, x, y)
          }
        }
        val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = primary
          style = Paint.Style.STROKE
          strokeWidth = 2.8f * density
          strokeCap = Paint.Cap.ROUND
        }
        canvas.drawPath(linePath, strokePaint)
        val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
        pts.lastOrNull()?.let { (lx, ly) -> canvas.drawCircle(lx, ly, 4f * density, dotPaint) }
      }

      ChartKind.WEEKLY_STEPS_BARS -> {
        val bars = data.steps.weeklySteps.ifEmpty { listOf(4200, 6800, 7900, 5100, 8400, 9200, 6500) }
        val maxVal = (bars.maxOrNull() ?: 8000).coerceAtLeast(1).toFloat()
        val barWidth = (bounds.width() / bars.size) * 0.56f
        val stepX = bounds.width() / bars.size
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track }
        val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
        bars.forEachIndexed { i, v ->
          val left = bounds.left + i * stepX + (stepX - barWidth) / 2f
          val trackRect = RectF(left, bounds.top, left + barWidth, bounds.bottom)
          canvas.drawRoundRect(trackRect, barWidth / 2f, barWidth / 2f, trackPaint)
          val fillH = (v / maxVal).coerceIn(0.08f, 1f) * bounds.height()
          val fillRect = RectF(left, bounds.bottom - fillH, left + barWidth, bounds.bottom)
          canvas.drawRoundRect(fillRect, barWidth / 2f, barWidth / 2f, fillPaint)
        }
      }

      ChartKind.DOT_MATRIX_PROGRESS -> {
        val pct = (data.battery.phonePercent / 100f).coerceIn(0f, 1f)
        val dots = 14
        val active = (dots * pct).roundToInt()
        val radius = (bounds.height() * 0.34f).coerceAtMost(bounds.width() / (dots * 2.6f))
        val spacing = bounds.width() / dots
        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track }
        for (i in 0 until dots) {
          val cx = bounds.left + i * spacing + spacing / 2f
          canvas.drawCircle(cx, bounds.centerY(), radius, if (i < active) onPaint else offPaint)
        }
      }

      ChartKind.HABIT_7DAY_HEATMAP -> {
        val days = data.habits.firstOrNull()?.last7Days ?: listOf(true, true, false, true, true, true, false)
        val cols = days.size.coerceAtLeast(1)
        val cellW = bounds.width() / cols
        val radius = min(cellW * 0.34f, bounds.height() * 0.42f)
        val onPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = primary }
        val offPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = track }
        days.forEachIndexed { i, done ->
          val cx = bounds.left + i * cellW + cellW / 2f
          canvas.drawCircle(cx, bounds.centerY(), radius, if (done) onPaint else offPaint)
        }
      }

      ChartKind.CIRCULAR_RING -> {
        val side = min(bounds.width(), bounds.height())
        val oval = RectF(bounds.centerX() - side / 2f, bounds.centerY() - side / 2f, bounds.centerX() + side / 2f, bounds.centerY() + side / 2f)
        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = track
          style = Paint.Style.STROKE
          strokeWidth = 5f * density
        }
        val sweepPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = primary
          style = Paint.Style.STROKE
          strokeCap = Paint.Cap.ROUND
          strokeWidth = 5f * density
        }
        canvas.drawArc(oval, 0f, 360f, false, trackPaint)
        canvas.drawArc(oval, -90f, 270f, false, sweepPaint)
      }
    }
  }

  private fun estimateHeightPx(node: BlueprintNode, availW: Float, density: Float): Float = when (node) {
    is BlueprintNode.TextNode -> (node.fontSizeSp * 1.24f * node.maxLines) * density
    is BlueprintNode.PillBadgeNode -> (node.fontSizeSp * 1.35f + 14f) * density
    is BlueprintNode.ShapeBadgeNode -> node.sizeDp * density
    is BlueprintNode.ChartNode -> node.heightDp * density
    is BlueprintNode.SpacerNode -> node.sizeDp * density
    is BlueprintNode.ColumnNode -> {
      val gap = node.spacingDp * density * (node.children.size - 1).coerceAtLeast(0)
      node.paddingDp * 2f * density + gap + node.children.sumOf { estimateHeightPx(it, availW, density).toDouble() }.toFloat()
    }
    is BlueprintNode.RowNode -> {
      val maxChild = node.children.maxOfOrNull { estimateHeightPx(it, availW, density) } ?: (32f * density)
      node.paddingDp * 2f * density + maxChild
    }
  }

  private fun estimateWidthPx(node: BlueprintNode, data: WidgetRenderData, density: Float): Float = when (node) {
    is BlueprintNode.ShapeBadgeNode -> node.sizeDp * density
    is BlueprintNode.SpacerNode -> node.sizeDp * density
    is BlueprintNode.PillBadgeNode -> {
      val text = BlueprintEvaluator.evaluate(node.textExpression, data)
      (text.length * node.fontSizeSp * 0.62f + 24f) * density
    }
    is BlueprintNode.TextNode -> {
      val text = BlueprintEvaluator.evaluate(node.expression, data)
      (text.length * node.fontSizeSp * 0.62f + 8f) * density
    }
    else -> 120f * density
  }

  private fun resolveColor(role: ColorRole, p: WidgetPaletteArgb): Int = when (role) {
    ColorRole.BACKGROUND -> p.background
    ColorRole.SURFACE_VARIANT -> p.surfaceVariant
    ColorRole.PRIMARY -> p.primary
    ColorRole.ON_PRIMARY -> p.onPrimary
    ColorRole.PRIMARY_CONTAINER -> p.primaryContainer
    ColorRole.ON_PRIMARY_CONTAINER -> p.onPrimaryContainer
    ColorRole.SECONDARY_CONTAINER -> p.secondaryContainer
    ColorRole.ON_SECONDARY_CONTAINER -> p.onSecondaryContainer
    ColorRole.ON_SURFACE -> p.onSurface
    ColorRole.ON_SURFACE_VARIANT -> p.onSurfaceVariant
    ColorRole.ACCENT -> p.accent
    ColorRole.OUTLINE -> p.outline
  }

  private fun applyAlpha(color: Int, alphaFraction: Float): Int {
    val a = (Color.alpha(color) * alphaFraction.coerceIn(0.15f, 1f)).roundToInt().coerceIn(0, 255)
    return Color.argb(a, Color.red(color), Color.green(color), Color.blue(color))
  }

  private fun buildCacheKey(
    blueprint: WidgetBlueprint,
    instance: WidgetInstance,
    data: WidgetRenderData,
    palette: WidgetPaletteArgb,
    widthPx: Int,
    heightPx: Int,
  ): String {
    val minuteBucket = data.nowEpochMs / 60_000L
    val dataSig = listOf(
      minuteBucket,
      data.weather.currentTempC.roundToInt(),
      data.weather.conditionLabel,
      data.media.title,
      data.media.isPlaying,
      data.battery.phonePercent,
      data.battery.isCharging,
      data.steps.stepsToday,
      data.focusTimer.remainingSeconds,
      data.habits.count { it.completedToday },
      data.events.firstOrNull()?.id,
      data.flashlightOn,
    ).hashCode()
    return "${blueprint.id}_${instance.world}_${instance.shapeId}_${instance.transparency}_${widthPx}x${heightPx}_${palette.hashCode()}_$dataSig"
  }
}
