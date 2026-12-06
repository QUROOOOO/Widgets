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

object WidgetSizeSpec {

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
