package com.archak.tessera.core.renderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PorterDuff
import android.graphics.PorterDuffXfermode
import android.graphics.RectF
import android.graphics.Typeface
import com.archak.tessera.core.designsystem.WidgetPaletteArgb
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

enum class PixelClockFace {
  TUCKED,
  FLOATING,
  CUTOUT,
  DATE_HUB,
}

/**
 * Researched signature vector & dot-matrix renderers inspired by:
 * - Google Pixel (Tucked, Floating, Cut-out & Date Hub analog clocks)
 * - Material 3 Expressive (Overlap clock, Hour-Petal dial, Stepped forecast, Squiggly battery ring)
 * - Nothing OS 3.0–4.0 (60-Dot analog, Hour-Fill 60-dot tile, Pip Tank 100-dot battery,
 *   Dotwave media scrubber, Red-Pip weather range, 25-Pill focus sprint grid)
 */
object SignatureWidgetArt {

  private const val NOTHING_RED = 0xFFD71921.toInt()
  private const val LOW_BATTERY_RED = 0xFFE53935.toInt()

  fun drawPixelAnalogClock(
    sizePx: Int,
    hour24: Int,
    minute: Int,
    second: Int,
    dayLabel: String,
    face: PixelClockFace,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val safeSize = sizePx.coerceIn(64, 1024)
    val bmp = Bitmap.createBitmap(safeSize, safeSize, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = safeSize / 2f
    val cy = safeSize / 2f
    val r = safeSize * 0.46f

    // Disc background (skipped on FLOATING)
    if (face != PixelClockFace.FLOATING) {
      val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.primaryContainer
        style = Paint.Style.FILL
      }
      canvas.drawCircle(cx, cy, r, bgPaint)
    }

    // Numerals 12 / 3 / 6 / 9
    val numPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      textSize = if (face == PixelClockFace.TUCKED) safeSize * 0.24f else safeSize * 0.19f
      if (face == PixelClockFace.CUTOUT) {
        xfermode = PorterDuffXfermode(PorterDuff.Mode.CLEAR)
      } else {
        color = if (face == PixelClockFace.FLOATING) palette.onSurface else palette.onPrimaryContainer
        alpha = if (face == PixelClockFace.TUCKED) 235 else 255
      }
    }
    if (face != PixelClockFace.DATE_HUB) {
      val dist = if (face == PixelClockFace.TUCKED) r * 0.48f else r * 0.65f
      val fm = numPaint.fontMetrics
      val baselineOffset = -(fm.ascent + fm.descent) / 2f
      canvas.drawText("12", cx, cy - dist + baselineOffset, numPaint)
      canvas.drawText("6", cx, cy + dist + baselineOffset, numPaint)
      canvas.drawText("3", cx + dist, cy + baselineOffset, numPaint)
      canvas.drawText("9", cx - dist, cy + baselineOffset, numPaint)
    }

    // Hands
    val hourAngle = (((hour24 % 12) + minute / 60f) / 12f * 2.0 * PI - PI / 2.0).toFloat()
    val minAngle = ((minute + second / 60f) / 60f * 2.0 * PI - PI / 2.0).toFloat()
    val secAngle = (second / 60f * 2.0 * PI - PI / 2.0).toFloat()

    val hourPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.primary
      strokeWidth = safeSize * 0.068f
      strokeCap = Paint.Cap.ROUND
    }
    canvas.drawLine(cx, cy, cx + cos(hourAngle) * r * 0.48f, cy + sin(hourAngle) * r * 0.48f, hourPaint)

    val minPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = if (face == PixelClockFace.FLOATING) palette.onSurface else palette.onPrimaryContainer
      strokeWidth = safeSize * 0.044f
      strokeCap = Paint.Cap.ROUND
    }
    val minTipX = cx + cos(minAngle) * r * 0.74f
    val minTipY = cy + sin(minAngle) * r * 0.74f
    canvas.drawLine(cx, cy, minTipX, minTipY, minPaint)

    if (face == PixelClockFace.DATE_HUB) {
      val tipPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
      canvas.drawCircle(minTipX, minTipY, safeSize * 0.036f, tipPaint)
      val hubPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.background }
      canvas.drawCircle(cx, cy, r * 0.34f, hubPaint)
      val dayPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.onSurface
        typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
        textAlign = Paint.Align.CENTER
        textSize = safeSize * 0.12f
      }
      val fm = dayPaint.fontMetrics
      canvas.drawText(dayLabel, cx, cy - (fm.ascent + fm.descent) / 2f, dayPaint)
    } else {
      val secPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.accent
        strokeWidth = safeSize * 0.018f
        strokeCap = Paint.Cap.ROUND
      }
      canvas.drawLine(cx, cy, cx + cos(secAngle) * r * 0.80f, cy + sin(secAngle) * r * 0.80f, secPaint)
      val pinPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
      canvas.drawCircle(cx, cy, safeSize * 0.032f, pinPaint)
    }
    return bmp
  }

  fun drawNothing60DotAnalogClock(
    sizePx: Int,
    hour24: Int,
    minute: Int,
    second: Int,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val s = sizePx.coerceIn(64, 1024)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = s / 2f
    val cy = s / 2f
    val r = s * 0.46f

    canvas.drawCircle(cx, cy, r, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.background })

    val dotR = s * 0.011f
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until 60) {
      val a = (i / 60.0 * 2.0 * PI - PI / 2.0).toFloat()
      val dist = r * 0.88f
      val dx = cx + cos(a) * dist
      val dy = cy + sin(a) * dist
      dotPaint.color = if (i % 5 == 0) palette.onSurface else palette.onSurfaceVariant
      dotPaint.alpha = if (i % 5 == 0) 255 else 115
      canvas.drawCircle(dx, dy, if (i % 5 == 0) dotR * 1.45f else dotR, dotPaint)
    }

    val twelvePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onSurface
      typeface = Typeface.create(Typeface.MONOSPACE, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      textSize = s * 0.12f
    }
    canvas.drawText("12", cx, cy - r * 0.56f, twelvePaint)

    val hourAngle = (((hour24 % 12) + minute / 60f) / 12f * 2.0 * PI - PI / 2.0).toFloat()
    val minAngle = ((minute + second / 60f) / 60f * 2.0 * PI - PI / 2.0).toFloat()
    val secAngle = (second / 60f * 2.0 * PI - PI / 2.0).toFloat()

    // Hollow hour bar + crisp minute bar + red seconds needle
    canvas.drawLine(
      cx, cy,
      cx + cos(hourAngle) * r * 0.44f, cy + sin(hourAngle) * r * 0.44f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.onSurface
        strokeWidth = s * 0.056f
        strokeCap = Paint.Cap.ROUND
      },
    )
    canvas.drawLine(
      cx, cy,
      cx + cos(hourAngle) * r * 0.40f, cy + sin(hourAngle) * r * 0.40f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.background
        strokeWidth = s * 0.024f
        strokeCap = Paint.Cap.ROUND
      },
    )
    canvas.drawLine(
      cx, cy,
      cx + cos(minAngle) * r * 0.72f, cy + sin(minAngle) * r * 0.72f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.onSurface
        strokeWidth = s * 0.030f
        strokeCap = Paint.Cap.ROUND
      },
    )
    canvas.drawLine(
      cx, cy,
      cx + cos(secAngle) * r * 0.78f, cy + sin(secAngle) * r * 0.78f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = NOTHING_RED
        strokeWidth = s * 0.015f
        strokeCap = Paint.Cap.ROUND
      },
    )
    canvas.drawCircle(cx, cy, s * 0.034f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NOTHING_RED })
    return bmp
  }

  fun drawPipTankBattery(
    sizePx: Int,
    percent: Int,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val s = sizePx.coerceIn(64, 1024)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val p = percent.coerceIn(0, 100)
    val activeColor = if (p < 20) LOW_BATTERY_RED else palette.primary
    val cols = 10
    val rows = 10
    val cell = s / (cols + 1f)
    val dotR = cell * 0.34f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var index = 0
    for (row in rows - 1 downTo 0) {
      for (col in 0 until cols) {
        val x = (col + 1f) * cell
        val y = (row + 1f) * cell
        paint.color = if (index < p) activeColor else palette.surfaceVariant
        paint.alpha = if (index < p) 255 else 130
        canvas.drawCircle(x, y, dotR, paint)
        index++
      }
    }
    return bmp
  }

  fun drawHourFill60DotTile(
    widthPx: Int,
    heightPx: Int,
    minute: Int,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val w = widthPx.coerceIn(80, 800)
    val h = heightPx.coerceIn(60, 600)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cols = 10
    val rows = 6
    val gapX = w / (cols + 1f)
    val gapY = h / (rows + 1f)
    val dotR = min(gapX, gapY) * 0.30f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var idx = 0
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        paint.color = if (idx < minute) NOTHING_RED else palette.onSurfaceVariant
        paint.alpha = if (idx < minute) 255 else 95
        canvas.drawCircle((c + 1f) * gapX, (r + 1f) * gapY, dotR, paint)
        idx++
      }
    }
    return bmp
  }

  fun drawDotwaveMediaBar(widthPx: Int, heightPx: Int, progress: Float, palette: WidgetPaletteArgb): Bitmap {
    val w = widthPx.coerceIn(100, 1024)
    val h = heightPx.coerceIn(24, 160)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bars = 26
    val step = w.toFloat() / bars
    val clamped = progress.coerceIn(0.02f, 1f)
    val activeIdx = (clamped * bars).roundToInt().coerceIn(0, bars - 1)
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 0 until bars) {
      val wave = (0.32f + 0.62f * kotlin.math.abs(sin(i * 0.58 + 0.4))).toFloat()
      val barH = h * wave
      val top = (h - barH) / 2f
      val left = i * step + step * 0.25f
      val right = left + step * 0.48f
      paint.color = when {
        i == activeIdx -> NOTHING_RED
        i < activeIdx -> palette.onSurface
        else -> palette.onSurfaceVariant
      }
      paint.alpha = if (i <= activeIdx) 255 else 100
      canvas.drawRoundRect(RectF(left, top, right, top + barH), 99f, 99f, paint)
    }
    return bmp
  }

  fun drawRedPipWeatherRange(
    widthPx: Int,
    heightPx: Int,
    low: Int,
    high: Int,
    current: Int,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val w = widthPx.coerceIn(80, 600)
    val h = heightPx.coerceIn(20, 80)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cy = h / 2f
    val pad = h * 0.45f
    val trackW = (w - pad * 2f).coerceAtLeast(10f)
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.onSurfaceVariant; alpha = 140 }
    val dots = 16
    for (i in 0..dots) {
      canvas.drawCircle(pad + trackW * i / dots, cy, h * 0.08f, dotPaint)
    }
    val span = (high - low).coerceAtLeast(1)
    val frac = ((current - low).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    val px = pad + trackW * frac
    canvas.drawCircle(px, cy, h * 0.28f, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = NOTHING_RED })
    return bmp
  }

  fun drawPillPaceFocusGrid(sizePx: Int, elapsedMinutes: Int, totalMinutes: Int = 25, palette: WidgetPaletteArgb): Bitmap {
    val s = sizePx.coerceIn(64, 800)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cols = 5
    val rows = 5
    val pad = s * 0.06f
    val cellW = (s - pad * 2f) / cols
    val cellH = (s - pad * 2f) / rows
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    var idx = 0
    for (r in 0 until rows) {
      for (c in 0 until cols) {
        val left = pad + c * cellW + cellW * 0.14f
        val top = pad + r * cellH + cellH * 0.18f
        val right = pad + (c + 1) * cellW - cellW * 0.14f
        val bottom = pad + (r + 1) * cellH - cellH * 0.18f
        paint.color = when {
          idx < elapsedMinutes -> NOTHING_RED
          idx == elapsedMinutes -> palette.onSurface
          else -> palette.surfaceVariant
        }
        canvas.drawRoundRect(RectF(left, top, right, bottom), 99f, 99f, paint)
        idx++
        if (idx >= totalMinutes) break
      }
    }
    return bmp
  }

  fun drawOverlapClock(widthPx: Int, heightPx: Int, hh: String, mm: String, palette: WidgetPaletteArgb): Bitmap {
    val w = widthPx.coerceIn(100, 1024)
    val h = heightPx.coerceIn(80, 768)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val digitSize = min(w * 0.44f, h * 0.78f)
    val solidPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.primary
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textSize = digitSize
      textAlign = Paint.Align.LEFT
    }
    val outlinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onSurface
      style = Paint.Style.STROKE
      strokeWidth = digitSize * 0.055f
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textSize = digitSize
      textAlign = Paint.Align.RIGHT
    }
    val fm = solidPaint.fontMetrics
    val baseline = h / 2f - (fm.ascent + fm.descent) / 2f
    canvas.drawText(hh, w * 0.04f, baseline - h * 0.05f, solidPaint)
    canvas.drawText(mm, w * 0.96f, baseline + h * 0.08f, outlinePaint)
    return bmp
  }

  fun drawHourPetalClock(sizePx: Int, hour12: Int, minute: Int, palette: WidgetPaletteArgb): Bitmap {
    val s = sizePx.coerceIn(64, 1024)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = s / 2f
    val cy = s / 2f
    val ringR = s * 0.36f
    val petalR = s * 0.095f
    val activeHour = if (hour12 == 0) 12 else hour12
    val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    for (i in 1..12) {
      val a = ((i / 12.0) * 2.0 * PI - PI / 2.0).toFloat()
      val px = cx + cos(a) * ringR
      val py = cy + sin(a) * ringR
      paint.color = when {
        i == activeHour -> palette.accent
        i < activeHour -> palette.primary
        else -> palette.primaryContainer
      }
      canvas.drawCircle(px, py, if (i == activeHour) petalR * 1.25f else petalR, paint)
    }
    val centerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onSurface
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      textSize = s * 0.19f
    }
    val fm = centerPaint.fontMetrics
    canvas.drawText(
      String.format(java.util.Locale.US, "%d:%02d", activeHour, minute),
      cx,
      cy - (fm.ascent + fm.descent) / 2f,
      centerPaint,
    )
    return bmp
  }

  fun drawSteppedForecastBars(
    widthPx: Int,
    heightPx: Int,
    temps: List<Int>,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val w = widthPx.coerceIn(120, 1024)
    val h = heightPx.coerceIn(54, 240)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val items = if (temps.size >= 4) temps.take(6) else listOf(22, 24, 26, 25, 21, 19)
    val minT = items.minOrNull() ?: 0
    val maxT = (items.maxOrNull() ?: 1).coerceAtLeast(minT + 1)
    val slotW = w.toFloat() / items.size
    val barPaint = Paint(Paint.ANTI_ALIAS_FLAG)
    val labelPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onSurface
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      textSize = h * 0.16f
    }
    items.forEachIndexed { i, t ->
      val frac = ((t - minT).toFloat() / (maxT - minT)).coerceIn(0.2f, 1f)
      val barH = h * 0.62f * frac
      val left = i * slotW + slotW * 0.14f
      val right = (i + 1) * slotW - slotW * 0.14f
      val bottom = h * 0.94f
      val top = bottom - barH
      barPaint.color = if (t == maxT) palette.primary else palette.primaryContainer
      canvas.drawRoundRect(RectF(left, top, right, bottom), slotW * 0.25f, slotW * 0.25f, barPaint)
      canvas.drawText("${t}°", (left + right) / 2f, top - h * 0.05f, labelPaint)
    }
    return bmp
  }

  fun drawSquigglyBatteryRing(
    sizePx: Int,
    percent: Int,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val s = sizePx.coerceIn(64, 800)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = s / 2f
    val cy = s / 2f
    val baseR = s * 0.38f
    val amp = s * 0.025f
    val p = percent.coerceIn(0, 100)
    val activeColor = if (p < 20) LOW_BATTERY_RED else palette.primary

    canvas.drawCircle(
      cx, cy, baseR,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = palette.surfaceVariant
        style = Paint.Style.STROKE
        strokeWidth = s * 0.065f
      },
    )

    val path = Path()
    val steps = 120
    val sweepSteps = (steps * p / 100f).roundToInt().coerceAtLeast(2)
    for (i in 0..sweepSteps) {
      val t = i.toFloat() / steps
      val angle = (t * 2.0 * PI - PI / 2.0).toFloat()
      val r = baseR + sin(t * 2.0 * PI * 10.0).toFloat() * amp
      val x = cx + cos(angle) * r
      val y = cy + sin(angle) * r
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    canvas.drawPath(
      path,
      Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = activeColor
        style = Paint.Style.STROKE
        strokeWidth = s * 0.075f
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
      },
    )
    val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onSurface
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textAlign = Paint.Align.CENTER
      textSize = s * 0.24f
    }
    val fm = textPaint.fontMetrics
    canvas.drawText("$p%", cx, cy - (fm.ascent + fm.descent) / 2f, textPaint)
    return bmp
  }

  /**
   * Animated Material 3 Expressive wavy progress line:
   * - Flows smoothly along `phaseRad` while playing (`isPlaying = true`)
   * - Gently flattens into a calm straight line when paused (`isPlaying = false`)
   */
  fun drawAnimatedWaveProgress(
    widthPx: Int,
    heightPx: Int,
    progress: Float,
    phaseRad: Float,
    isPlaying: Boolean,
    activeColor: Int = Color.WHITE,
    trackColor: Int = 0x66FFFFFF,
  ): Bitmap {
    val w = widthPx.coerceIn(100, 1024)
    val h = heightPx.coerceIn(20, 96)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cy = h / 2f
    val stroke = (h * 0.16f).coerceIn(4f, 10f)
    val pad = stroke
    val usableW = (w - pad * 2f).coerceAtLeast(10f)
    val clamped = progress.coerceIn(0.02f, 1f)
    val splitX = pad + usableW * clamped

    // Inactive straight track
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = trackColor
      style = Paint.Style.STROKE
      strokeWidth = stroke
      strokeCap = Paint.Cap.ROUND
    }
    canvas.drawLine(splitX, cy, w - pad, cy, trackPaint)

    // Active wavy (playing) or flat (paused) line
    val waveAmp = if (isPlaying) (h * 0.28f) else 0f
    val wavelength = (h * 1.9f).coerceAtLeast(28f)
    val path = Path()
    val steps = ((splitX - pad) / 3f).roundToInt().coerceAtLeast(8)
    for (i in 0..steps) {
      val x = pad + (splitX - pad) * (i.toFloat() / steps)
      val y = cy + sin((x / wavelength) * 2.0 * PI + phaseRad).toFloat() * waveAmp
      if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    }
    val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = activeColor
      style = Paint.Style.STROKE
      strokeWidth = stroke
      strokeCap = Paint.Cap.ROUND
      strokeJoin = Paint.Join.ROUND
    }
    canvas.drawPath(path, activePaint)

    // Crisp circular thumb handle
    canvas.drawCircle(
      splitX, cy, stroke * 1.05f,
      Paint(Paint.ANTI_ALIAS_FLAG).apply { color = activeColor },
    )
    return bmp
  }

  fun drawDarkBottomScrim(widthPx: Int, heightPx: Int): Bitmap {
    val w = widthPx.coerceIn(64, 512)
    val h = heightPx.coerceIn(64, 512)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val shader = android.graphics.LinearGradient(
      0f, 0f, 0f, h.toFloat(),
      intArrayOf(0x26000000, 0x66000000, 0xD9000000.toInt()),
      floatArrayOf(0f, 0.45f, 1f),
      android.graphics.Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { this.shader = shader })
    return bmp
  }

  fun drawAlbumArtMediaPreview(
    widthPx: Int,
    heightPx: Int,
    coverArt: Bitmap?,
    title: String,
    artist: String,
    progress: Float,
    isPlaying: Boolean,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val w = widthPx.coerceIn(140, 1024)
    val h = heightPx.coerceIn(100, 640)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val clip = Path().apply {
      addRoundRect(RectF(0f, 0f, w.toFloat(), h.toFloat()), h * 0.16f, h * 0.16f, Path.Direction.CW)
    }
    canvas.clipPath(clip)

    if (coverArt != null) {
      val srcRatio = coverArt.width.toFloat() / coverArt.height.coerceAtLeast(1)
      val dstRatio = w.toFloat() / h.coerceAtLeast(1)
      val dst = RectF(0f, 0f, w.toFloat(), h.toFloat())
      val src = if (srcRatio > dstRatio) {
        val cw = coverArt.height * dstRatio
        val left = ((coverArt.width - cw) / 2f).roundToInt()
        android.graphics.Rect(left, 0, left + cw.roundToInt(), coverArt.height)
      } else {
        val ch = coverArt.width / dstRatio
        val top = ((coverArt.height - ch) / 2f).roundToInt()
        android.graphics.Rect(0, top, coverArt.width, top + ch.roundToInt())
      }
      canvas.drawBitmap(coverArt, src, dst, Paint(Paint.FILTER_BITMAP_FLAG))
    } else {
      val grad = android.graphics.LinearGradient(
        0f, 0f, w.toFloat(), h.toFloat(),
        palette.primaryContainer, palette.primary,
        android.graphics.Shader.TileMode.CLAMP,
      )
      canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = grad })
    }

    // Bottom readability scrim
    val scrim = android.graphics.LinearGradient(
      0f, 0f, 0f, h.toFloat(),
      intArrayOf(0x18000000, 0x55000000, 0xD4000000.toInt()),
      floatArrayOf(0f, 0.48f, 1f),
      android.graphics.Shader.TileMode.CLAMP,
    )
    canvas.drawRect(0f, 0f, w.toFloat(), h.toFloat(), Paint().apply { shader = scrim })

    val pad = w * 0.055f
    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.WHITE
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.BOLD)
      textSize = (h * 0.125f).coerceIn(18f, 38f)
    }
    val artistPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = 0xD9FFFFFF.toInt()
      typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
      textSize = (h * 0.088f).coerceIn(14f, 26f)
    }
    val safeTitle = if (title.length > 22) title.take(21) + "…" else title
    val safeArtist = if (artist.length > 26) artist.take(25) + "…" else artist
    canvas.drawText(safeTitle, pad, h * 0.62f, titlePaint)
    canvas.drawText(safeArtist, pad, h * 0.72f, artistPaint)

    // Play pill on right
    val btnR = h * 0.13f
    val btnCx = w - pad - btnR
    val btnCy = h * 0.63f
    canvas.drawCircle(btnCx, btnCy, btnR, Paint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.WHITE })
    val playIcon = if (isPlaying) "⏸" else "▶"
    val pPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = Color.BLACK
      textAlign = Paint.Align.CENTER
      textSize = btnR * 0.95f
    }
    val fm = pPaint.fontMetrics
    canvas.drawText(playIcon, btnCx, btnCy - (fm.ascent + fm.descent) / 2f, pPaint)

    // Animated wave progress at bottom
    val waveBmp = drawAnimatedWaveProgress(
      widthPx = (w - pad * 2f).roundToInt(),
      heightPx = (h * 0.13f).roundToInt().coerceAtLeast(20),
      progress = progress,
      phaseRad = 0.8f,
      isPlaying = isPlaying,
    )
    canvas.drawBitmap(waveBmp, pad, h * 0.81f, null)
    return bmp
  }
}
