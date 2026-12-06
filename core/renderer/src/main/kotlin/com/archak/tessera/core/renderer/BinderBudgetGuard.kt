package com.archak.tessera.core.renderer

import kotlin.math.roundToInt
import kotlin.math.sqrt

data class SafeBitmapSize(
  val widthPx: Int,
  val heightPx: Int,
  val scaleApplied: Float,
  val estimatedBytes: Long,
)

/**
 * Prevents `RemoteViews` Binder IPC crashes by keeping total serialized bitmap bytes
 * strictly below 0.45x of the device screen buffer (well under Android's ~1.5x hard cap).
 */
object BinderBudgetGuard {

  private const val MAX_SCREEN_RATIO = 0.45

  fun maxBytesForScreen(screenWidthPx: Int, screenHeightPx: Int): Long {
    val safeW = screenWidthPx.coerceAtLeast(320).toLong()
    val safeH = screenHeightPx.coerceAtLeast(480).toLong()
    return (safeW * safeH * 4L * MAX_SCREEN_RATIO).toLong()
  }

  fun clampDimensions(
    requestedWidthPx: Int,
    requestedHeightPx: Int,
    screenWidthPx: Int,
    screenHeightPx: Int,
    widgetCountInPayload: Int = 1,
  ): SafeBitmapSize {
    val w = requestedWidthPx.coerceIn(64, 2400)
    val h = requestedHeightPx.coerceIn(64, 2400)
    val perWidgetBudget = maxBytesForScreen(screenWidthPx, screenHeightPx) / widgetCountInPayload.coerceAtLeast(1)
    val rawBytes = w.toLong() * h.toLong() * 4L
    if (rawBytes <= perWidgetBudget) {
      return SafeBitmapSize(w, h, 1f, rawBytes)
    }
    val scale = sqrt(perWidgetBudget.toDouble() / rawBytes.toDouble()).toFloat().coerceIn(0.25f, 1f)
    val clampedW = (w * scale).roundToInt().coerceAtLeast(64)
    val clampedH = (h * scale).roundToInt().coerceAtLeast(64)
    return SafeBitmapSize(clampedW, clampedH, scale, clampedW.toLong() * clampedH.toLong() * 4L)
  }
}
