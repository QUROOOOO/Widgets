package com.archak.tessera.core.renderer

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.drawable.Icon
import com.archak.tessera.core.designsystem.ExpressiveShapeRegistry
import com.archak.tessera.core.designsystem.WidgetPaletteArgb
import com.archak.tessera.core.model.ExpressiveShapeId
import kotlin.math.cos
import kotlin.math.sin

data class AnalogClockIcons(
  val dial: Icon,
  val hourHand: Icon,
  val minuteHand: Icon,
  val secondHand: Icon,
)

/**
 * Generates custom API 31+ `AnalogClock` Icon layers so home-screen analog clocks tick
 * smoothly at 60fps in the launcher process with zero periodic `AppWidgetManager` wakeups.
 */
object NativeClockFactory {

  fun createClockIcons(
    sizePx: Int,
    shapeId: ExpressiveShapeId,
    palette: WidgetPaletteArgb,
  ): AnalogClockIcons {
    val s = sizePx.coerceIn(180, 512)
    return AnalogClockIcons(
      dial = Icon.createWithBitmap(drawDial(s, shapeId, palette)),
      hourHand = Icon.createWithBitmap(drawHand(s, lengthRatio = 0.28f, strokeRatio = 0.042f, color = palette.onPrimaryContainer)),
      minuteHand = Icon.createWithBitmap(drawHand(s, lengthRatio = 0.39f, strokeRatio = 0.028f, color = palette.primary)),
      secondHand = Icon.createWithBitmap(drawHand(s, lengthRatio = 0.43f, strokeRatio = 0.012f, color = palette.accent, tailRatio = 0.08f)),
    )
  }

  private fun drawDial(size: Int, shapeId: ExpressiveShapeId, palette: WidgetPaletteArgb): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val path = ExpressiveShapeRegistry.androidPath(shapeId, size.toFloat(), size.toFloat(), inset = size * 0.03f)
    val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.primaryContainer
      style = Paint.Style.FILL
    }
    canvas.drawPath(path, bgPaint)

    val tickPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      color = palette.onPrimaryContainer
      alpha = 140
      strokeCap = Paint.Cap.ROUND
      strokeWidth = size * 0.016f
    }
    val cx = size / 2f
    val cy = size / 2f
    val outer = size * 0.40f
    val inner = size * 0.34f
    for (i in 0 until 12) {
      val angle = Math.toRadians((i * 30.0) - 90.0)
      val x1 = cx + (inner * cos(angle)).toFloat()
      val y1 = cy + (inner * sin(angle)).toFloat()
      val x2 = cx + (outer * cos(angle)).toFloat()
      val y2 = cy + (outer * sin(angle)).toFloat()
      canvas.drawLine(x1, y1, x2, y2, tickPaint)
    }
    return bmp
  }

  private fun drawHand(
    size: Int,
    lengthRatio: Float,
    strokeRatio: Float,
    color: Int,
    tailRatio: Float = 0.04f,
  ): Bitmap {
    val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val cx = size / 2f
    val cy = size / 2f
    val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
      this.color = color
      strokeCap = Paint.Cap.ROUND
      strokeWidth = size * strokeRatio
    }
    canvas.drawLine(cx, cy + size * tailRatio, cx, cy - size * lengthRatio, paint)
    canvas.drawCircle(cx, cy, size * strokeRatio * 0.7f, paint)
    return bmp
  }
}
