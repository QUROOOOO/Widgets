package com.archak.tessera.feature.widgets

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.GlanceTheme
import androidx.glance.LocalSize
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.cornerRadius
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import com.archak.tessera.core.model.WidgetRenderData
import kotlin.math.roundToInt

/**
 * Native Jetpack Glance 1.2.0 Material 3 Expressive summary widget
 * with responsive size buckets and Android 15+ `providePreview` support.
 */
class TesseraGlanceWidget : GlanceAppWidget() {

  override val sizeMode: SizeMode = SizeMode.Responsive(
    setOf(
      DpSize(140.dp, 80.dp),
      DpSize(250.dp, 110.dp),
      DpSize(280.dp, 180.dp),
    ),
  )

  override suspend fun provideGlance(context: Context, id: GlanceId) {
    val data = WidgetServiceLocator.aggregator(context).collectSnapshot()
    provideContent {
      GlanceTheme {
        GlanceSummaryCard(data)
      }
    }
  }

  override suspend fun providePreview(context: Context, widgetCategory: Int) {
    val sample = WidgetRenderData()
    provideContent {
      GlanceTheme {
        GlanceSummaryCard(sample)
      }
    }
  }
}

@Composable
private fun GlanceSummaryCard(data: WidgetRenderData) {
  val size = LocalSize.current
  Column(
    modifier = GlanceModifier
      .fillMaxSize()
      .background(GlanceTheme.colors.widgetBackground)
      .cornerRadius(24.dp)
      .padding(16.dp)
      .clickable(actionRunCallback<RefreshGlanceAction>()),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
      Text(
        text = "${data.weather.currentTempC.roundToInt()}° ${data.weather.locationName}",
        style = TextStyle(
          color = GlanceTheme.colors.onSurface,
          fontSize = 18.sp,
          fontWeight = FontWeight.Bold,
        ),
      )
      Spacer(modifier = GlanceModifier.defaultWeight())
      Text(
        text = "${data.battery.phonePercent}%",
        style = TextStyle(
          color = GlanceTheme.colors.primary,
          fontSize = 14.sp,
          fontWeight = FontWeight.Medium,
        ),
      )
    }
    if (size.height >= 100.dp) {
      Spacer(modifier = GlanceModifier.height(6.dp))
      Text(
        text = data.events.firstOrNull()?.title ?: "${data.weather.conditionLabel} · AQI ${data.weather.airQuality.aqi}",
        style = TextStyle(color = GlanceTheme.colors.onSurfaceVariant, fontSize = 13.sp),
      )
      Spacer(modifier = GlanceModifier.height(4.dp))
      val done = data.habits.count { it.completedToday }
      Text(
        text = "Habits $done/${data.habits.size} · Tap to refresh",
        style = TextStyle(color = GlanceTheme.colors.secondary, fontSize = 12.sp),
      )
    }
  }
}

class RefreshGlanceAction : ActionCallback {
  override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: androidx.glance.action.ActionParameters) {
    WeatherSyncWorker.enqueueImmediate(context)
    TesseraGlanceWidget().update(context, glanceId)
  }
}

class TesseraGlanceWidgetReceiver : GlanceAppWidgetReceiver() {
  override val glanceAppWidget: GlanceAppWidget = TesseraGlanceWidget()
}
