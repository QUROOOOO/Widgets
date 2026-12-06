package com.archak.tessera.feature.widgets

import android.content.Context
import com.archak.tessera.core.data.OpenMeteoWeatherClient
import com.archak.tessera.core.data.TesseraDatabaseHelper
import com.archak.tessera.core.data.TesseraRepository
import com.archak.tessera.core.renderer.HybridWidgetRenderer
import com.archak.tessera.core.sensors.WidgetDataAggregator

object WidgetServiceLocator {
  @Volatile private var db: TesseraDatabaseHelper? = null
  @Volatile private var repo: TesseraRepository? = null
  @Volatile private var weatherClient: OpenMeteoWeatherClient? = null
  @Volatile private var aggregator: WidgetDataAggregator? = null
  @Volatile private var renderer: HybridWidgetRenderer? = null

  fun repository(context: Context): TesseraRepository {
    val appCtx = context.applicationContext
    return repo ?: synchronized(this) {
      repo ?: TesseraRepository(
        context = appCtx,
        db = db ?: TesseraDatabaseHelper(appCtx).also { db = it },
      ).also { repo = it }
    }
  }

  fun weatherClient(): OpenMeteoWeatherClient =
    weatherClient ?: synchronized(this) {
      weatherClient ?: OpenMeteoWeatherClient().also { weatherClient = it }
    }

  fun aggregator(context: Context): WidgetDataAggregator {
    val appCtx = context.applicationContext
    return aggregator ?: synchronized(this) {
      aggregator ?: WidgetDataAggregator(appCtx, repository(appCtx)).also { aggregator = it }
    }
  }

  fun renderer(context: Context): HybridWidgetRenderer {
    val appCtx = context.applicationContext
    return renderer ?: synchronized(this) {
      renderer ?: HybridWidgetRenderer(appCtx).also { renderer = it }
    }
  }
}
