package com.archak.tessera.feature.widgets

import android.appwidget.AppWidgetManager
import android.os.Bundle
import android.util.SizeF

enum class WidgetLayoutBucket {
  COMPACT_STRIP,
  SQUARE_2X2,
  WIDE_4X2,
  LARGE_4X3,
}

data class ResolvedWidgetSize(
  val sizeF: SizeF,
  val bucket: WidgetLayoutBucket,
)

/**
 * Exact Android AppWidget grid math from developer.android.com:
 * - Portrait cell formula: (73n - 16) x (118m - 16) dp
 * - Landscape cell formula: (142n - 15) x (66m - 15) dp
 * - Concentric inner radius: systemRadius - innerPadding
 */
object WidgetSizeSpec {

  const val MAX_SYSTEM_CORNER_RADIUS_DP = 28f

  fun cellWidthDp(cols: Int, landscape: Boolean = false): Float =
    (if (landscape) (142 * cols - 15) else (73 * cols - 16)).coerceAtLeast(57).toFloat()

  fun cellHeightDp(rows: Int, landscape: Boolean = false): Float =
    (if (landscape) (66 * rows - 15) else (118 * rows - 16)).coerceAtLeast(51).toFloat()

  fun innerCornerRadiusDp(outerRadiusDp: Float = MAX_SYSTEM_CORNER_RADIUS_DP, paddingDp: Float = 14f): Float =
    (outerRadiusDp - paddingDp).coerceAtLeast(8f)

  fun classify(widthDp: Float, heightDp: Float): WidgetLayoutBucket = when {
    heightDp < 105f -> WidgetLayoutBucket.COMPACT_STRIP
    widthDp < 210f -> WidgetLayoutBucket.SQUARE_2X2
    heightDp <= 210f -> WidgetLayoutBucket.WIDE_4X2
    else -> WidgetLayoutBucket.LARGE_4X3
  }

  fun extractSizes(
    options: Bundle,
    fallbackWidthDp: Float,
    fallbackHeightDp: Float,
  ): List<ResolvedWidgetSize> {
    @Suppress("DEPRECATION")
    val rawList: ArrayList<SizeF>? = options.getParcelableArrayList(AppWidgetManager.OPTION_APPWIDGET_SIZES)
    if (!rawList.isNullOrEmpty()) {
      return rawList.map { sf -> ResolvedWidgetSize(sf, classify(sf.width, sf.height)) }
    }
    val minW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH).takeIf { it > 0 }?.toFloat() ?: fallbackWidthDp
    val maxH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT).takeIf { it > 0 }?.toFloat() ?: fallbackHeightDp
    val maxW = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_WIDTH).takeIf { it > 0 }?.toFloat() ?: minW
    val minH = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT).takeIf { it > 0 }?.toFloat() ?: maxH

    val portrait = SizeF(minW, maxH)
    val landscape = SizeF(maxW, minH)
    return if (portrait == landscape) {
      listOf(ResolvedWidgetSize(portrait, classify(portrait.width, portrait.height)))
    } else {
      listOf(
        ResolvedWidgetSize(portrait, classify(portrait.width, portrait.height)),
        ResolvedWidgetSize(landscape, classify(landscape.width, landscape.height)),
      )
    }
  }
}
