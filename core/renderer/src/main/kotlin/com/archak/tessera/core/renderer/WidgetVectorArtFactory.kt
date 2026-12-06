package com.archak.tessera.core.renderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.text.TextPaint
import com.archak.tessera.core.designsystem.ExpressiveShapeRegistry
import com.archak.tessera.core.designsystem.WidgetPaletteArgb
import com.archak.tessera.core.model.ExpressiveShapeId
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Aspect-locked 2D vector graphic primitives for native `RemoteViews` widgets.
 * Every 1:1 shape/ring/illustration uses uniform scaling so nothing ever squishes into an oval.
 */
object WidgetVectorArtFactory {

  fun drawPolygonBackdrop(
    sizePx: Int,
    shapeId: ExpressiveShapeId,
    fillColor: Int,
    strokeColor: Int? = null,
    strokeWidthPx: Float = 0f,
  ): Bitmap {
    val s = sizePx.coerceIn(64, 720)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val inset = (strokeWidthPx / 2f + 2f)
    val path = ExpressiveShapeRegistry.androidPath(shapeId, s.toFloat(), s.toFloat(), inset = inset, uniformAspect = true)
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = fillColor
      style = Paint.Style.FILL
    }
    canvas.drawPath(path, fillPaint)
    if (strokeColor != null && strokeWidthPx > 0f) {
      val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = strokeColor
        style = Paint.Style.STROKE
        strokeWidth = strokeWidthPx
      }
      canvas.drawPath(path, strokePaint)
    }
    return bmp
  }

  fun drawWeatherArt(
    sizePx: Int,
    weatherCode: Int,
    palette: WidgetPaletteArgb,
    dotMatrix: Boolean = false,
  ): Bitmap {
    val s = sizePx.coerceIn(72, 420)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val sunColor = 0xFFF59E0B.toInt()
    val cloudColor = palette.onPrimaryContainer
    val rainColor = palette.primary

    if (dotMatrix) {
      val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.onSurface }
      val accentDot = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
      val step = s / 9f
      val r = step * 0.34f
      // Dot-matrix cloud + sun rays
      val cloudPts = listOf(
        3 to 3, 4 to 3, 5 to 3,
        2 to 4, 3 to 4, 4 to 4, 5 to 4, 6 to 4,
        1 to 5, 2 to 5, 3 to 5, 4 to 5, 5 to 5, 6 to 5, 7 to 5,
      )
      for ((gx, gy) in cloudPts) {
        canvas.drawCircle(gx * step + step * 0.5f, gy * step + step * 0.5f, r, dotPaint)
      }
      if (weatherCode in 51..99) {
        for (rx in listOf(2, 4, 6)) {
          canvas.drawCircle(rx * step + step * 0.5f, 7 * step, r * 0.85f, accentDot)
        }
      } else {
        canvas.drawCircle(6.5f * step, 2.2f * step, r * 1.15f, accentDot)
      }
      return bmp
    }

    // Layered Pixel / M3 Expressive Weather Art
    val sunPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = sunColor }
    val cloudPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = cloudColor }

    when {
      weatherCode == 0 -> {
        val sunPath = ExpressiveShapeRegistry.androidPath(ExpressiveShapeId.VERY_SUNNY, s * 0.76f, s * 0.76f, uniformAspect = true)
        canvas.save()
        canvas.translate(s * 0.12f, s * 0.12f)
        canvas.drawPath(sunPath, sunPaint)
        canvas.restore()
      }
      weatherCode in 1..3 -> {
        canvas.drawCircle(s * 0.64f, s * 0.34f, s * 0.20f, sunPaint)
        drawSoftCloud(canvas, s * 0.14f, s * 0.38f, s * 0.72f, s * 0.42f, cloudPaint)
      }
      else -> {
        drawSoftCloud(canvas, s * 0.14f, s * 0.24f, s * 0.72f, s * 0.40f, cloudPaint)
        val dropPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
          color = rainColor
          strokeCap = Paint.Cap.ROUND
          strokeWidth = s * 0.065f
        }
        for (i in 0..2) {
          val x = s * (0.30f + i * 0.20f)
          canvas.drawLine(x, s * 0.70f, x - s * 0.04f, s * 0.84f, dropPaint)
        }
      }
    }
    return bmp
  }

  private fun drawSoftCloud(canvas: Canvas, left: Float, top: Float, w: Float, h: Float, paint: Paint) {
    canvas.drawCircle(left + w * 0.32f, top + h * 0.45f, h * 0.38f, paint)
    canvas.drawCircle(left + w * 0.58f, top + h * 0.34f, h * 0.44f, paint)
    canvas.drawRoundRect(RectF(left + w * 0.08f, top + h * 0.42f, left + w * 0.92f, top + h * 0.92f), h * 0.28f, h * 0.28f, paint)
  }

  fun drawCircularProgressRing(
    sizePx: Int,
    progress: Float,
    centerText: String,
    subText: String,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val s = sizePx.coerceIn(96, 480)
    val bmp = Bitmap.createBitmap(s, s, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val stroke = s * 0.105f
    val inset = stroke * 0.75f
    val oval = RectF(inset, inset, s - inset, s - inset)

    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.surfaceVariant
      style = Paint.Style.STROKE
      strokeWidth = stroke
    }
    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.primary
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeWidth = stroke
    }
    canvas.drawArc(oval, 0f, 360f, false, trackPaint)
    canvas.drawArc(oval, -90f, 360f * progress.coerceIn(0.03f, 1f), false, fillPaint)

    val mainPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onSurface
      textSize = s * 0.23f
      isFakeBoldText = true
      textAlign = Paint.Align.CENTER
    }
    val subPaint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onSurfaceVariant
      textSize = s * 0.11f
      textAlign = Paint.Align.CENTER
    }
    val yCenter = s * 0.50f
    canvas.drawText(centerText, s / 2f, yCenter + (if (subText.isEmpty()) s * 0.07f else 0f), mainPaint)
    if (subText.isNotEmpty()) {
      canvas.drawText(subText, s / 2f, yCenter + s * 0.17f, subPaint)
    }
    return bmp
  }

  fun drawWavyProgressBar(
    widthPx: Int,
    heightPx: Int,
    progress: Float,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val w = widthPx.coerceIn(120, 960)
    val h = heightPx.coerceIn(24, 96)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cy = h / 2f
    val stroke = (h * 0.16f).coerceIn(4f, 10f)
    val pad = stroke
    val usableW = w - pad * 2f
    val splitX = pad + usableW * progress.coerceIn(0.05f, 0.98f)

    // Track (straight line after playhead)
    val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.surfaceVariant
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeWidth = stroke
    }
    canvas.drawLine(splitX, cy, w - pad, cy, trackPaint)

    // M3 Expressive Wavy active segment
    val wavePath = Path()
    val amp = h * 0.24f
    val wavelength = (h * 1.15f).coerceAtLeast(18f)
    var x = pad
    wavePath.moveTo(x, cy)
    while (x <= splitX) {
      val y = cy + sin(((x - pad) / wavelength) * 2.0 * PI).toFloat() * amp
      wavePath.lineTo(x, y)
      x += 3f
    }
    val wavePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.primary
      style = Paint.Style.STROKE
      strokeCap = Paint.Cap.ROUND
      strokeWidth = stroke
    }
    canvas.drawPath(wavePath, wavePaint)

    // Vertical pill thumb
    val thumbPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
    canvas.drawRoundRect(RectF(splitX - stroke * 0.6f, cy - h * 0.36f, splitX + stroke * 0.6f, cy + h * 0.36f), stroke, stroke, thumbPaint)
    return bmp
  }

  fun drawDiagonalBoltBattery(
    widthPx: Int,
    heightPx: Int,
    percent: Int,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val w = widthPx.coerceIn(120, 640)
    val h = heightPx.coerceIn(96, 480)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val boltPath = Path().apply {
      moveTo(w * 0.62f, h * 0.08f)
      lineTo(w * 0.36f, h * 0.54f)
      lineTo(w * 0.54f, h * 0.54f)
      lineTo(w * 0.42f, h * 0.94f)
      lineTo(w * 0.74f, h * 0.44f)
      lineTo(w * 0.56f, h * 0.44f)
      close()
    }
    val boltPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.primaryContainer
      style = Paint.Style.FILL
    }
    canvas.drawPath(boltPath, boltPaint)

    val fillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.primary
      style = Paint.Style.FILL
    }
    canvas.save()
    canvas.clipPath(boltPath)
    val fillTop = h * (1f - (percent.coerceIn(0, 100) / 100f))
    canvas.drawRect(0f, fillTop, w.toFloat(), h.toFloat(), fillPaint)
    canvas.restore()
    return bmp
  }

  /**
   * Procedural Bauhaus geometric modular digits (`15:59` aesthetic from Reference Image 11):
   * solid geometric blocks + bold dark circular dot cutouts.
   */
  fun drawBauhausClockDigits(
    widthPx: Int,
    heightPx: Int,
    hhmm: String,
    palette: WidgetPaletteArgb,
  ): Bitmap {
    val w = widthPx.coerceIn(200, 900)
    val h = heightPx.coerceIn(80, 360)
    val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)

    val blockPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.onSurface }
    val dotPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = palette.accent }
    val clean = hhmm.filter { it.isDigit() }.padEnd(4, '0').take(4)

    val cellW = (w * 0.82f) / 4f
    val gap = (w * 0.18f) / 5f
    val digitH = h * 0.76f
    val top = (h - digitH) / 2f

    clean.forEachIndexed { idx, ch ->
      val extraColon = if (idx >= 2) gap * 0.9f else 0f
      val left = gap + idx * (cellW + gap * 0.7f) + extraColon
      val unit = min(cellW, digitH)
      val r = unit * 0.24f
      val rect = RectF(left, top, left + cellW * 0.88f, top + digitH)
      canvas.drawRoundRect(rect, r, r, blockPaint)
      // Bauhaus signature circular cutout dot
      val dotY = when (ch) {
        '0', '8', '9' -> top + digitH * 0.34f
        '1', '7' -> top + digitH * 0.24f
        else -> top + digitH * 0.64f
      }
      canvas.drawCircle(rect.centerX(), dotY, unit * 0.18f, dotPaint)
    }

    // Center colon dots
    val cx = w * 0.50f
    val cr = h * 0.048f
    canvas.drawCircle(cx, h * 0.38f, cr, dotPaint)
    canvas.drawCircle(cx, h * 0.62f, cr, dotPaint)
    return bmp
  }
}
