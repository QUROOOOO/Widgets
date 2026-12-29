package com.archak.tessera.feature.widgets

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.widget.RemoteViews
import android.widget.RemoteViewsService
import androidx.core.net.toUri
import com.archak.tessera.core.blueprint.BuiltInBlueprints
import com.archak.tessera.core.model.SmartContextRule
import com.archak.tessera.core.model.StackCardConfig
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.StackMode
import com.archak.tessera.core.model.WidgetCategory
import com.archak.tessera.core.model.WidgetInstance
import com.archak.tessera.core.model.WidgetWorld
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking

/**
 * Samsung One UI–inspired Universal Widget Stack that works on ANY Android launcher.
 * Supports Native Vertical `StackView` swipe mode AND Paged `AdapterViewFlipper` + dot indicator mode.
 */
class UniversalStackProvider : AppWidgetProvider() {

  override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
    val pending = goAsync()
    CoroutineScope(Dispatchers.IO).launch {
      try {
        val repo = WidgetServiceLocator.repository(context)
        val data = WidgetServiceLocator.aggregator(context).collectSnapshot()
        for (id in appWidgetIds) {
          val existing = repo.getStack(id)
          val stack = existing ?: run {
            val template = repo.getStack(0)
            val cloned = if (template != null && template.cards.isNotEmpty()) {
              template.copy(appWidgetId = id)
            } else {
              defaultStack(id)
            }
            repo.saveStack(cloned)
            cloned
          }
          val targetIdx = SmartContextEvaluator.resolveTargetIndex(stack, data)
          val effectiveStack = if (targetIdx != stack.activeIndex) {
            stack.copy(activeIndex = targetIdx).also { repo.saveStack(it) }
          } else stack

          val serviceIntent = Intent(context, StackRemoteViewsService::class.java).apply {
            putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id)
            setData(toUri(Intent.URI_INTENT_SCHEME).toUri())
          }

          val rv = when (effectiveStack.mode) {
            StackMode.ROLODEX_SWIPE -> {
              RemoteViews(context.packageName, R.layout.tessera_stack_swipe).apply {
                setRemoteAdapter(R.id.widget_stack_view, serviceIntent)
                setEmptyView(R.id.widget_stack_view, R.id.widget_stack_empty)
                setPendingIntentTemplate(
                  R.id.widget_stack_view,
                  buildTemplatePendingIntent(context, id),
                )
              }
            }
            StackMode.ANIMATED_FLIPPER -> {
              val dots = effectiveStack.cards.indices.joinToString(" ") { idx ->
                if (idx == effectiveStack.activeIndex) "●" else "○"
              }
              RemoteViews(context.packageName, R.layout.tessera_stack_flipper).apply {
                setRemoteAdapter(R.id.widget_adapter_flipper, serviceIntent)
                setDisplayedChild(R.id.widget_adapter_flipper, effectiveStack.activeIndex)
                setTextViewText(R.id.stack_page_indicator, dots)
                setOnClickPendingIntent(
                  R.id.stack_prev_tap,
                  buildStackStepIntent(context, id, WidgetActionReceiver.ACTION_STACK_PREV, id * 10 + 1),
                )
                setOnClickPendingIntent(
                  R.id.stack_next_tap,
                  buildStackStepIntent(context, id, WidgetActionReceiver.ACTION_STACK_NEXT, id * 10 + 2),
                )
              }
            }
          }

          appWidgetManager.updateAppWidget(id, rv)
          val viewId = if (effectiveStack.mode == StackMode.ROLODEX_SWIPE) {
            R.id.widget_stack_view
          } else R.id.widget_adapter_flipper
          @Suppress("DEPRECATION")
          appWidgetManager.notifyAppWidgetViewDataChanged(id, viewId)
        }
      } finally {
        pending.finish()
      }
    }
  }

  override fun onAppWidgetOptionsChanged(
    context: Context,
    appWidgetManager: AppWidgetManager,
    appWidgetId: Int,
    newOptions: Bundle,
  ) {
    onUpdate(context, appWidgetManager, intArrayOf(appWidgetId))
  }

  override fun onDeleted(context: Context, appWidgetIds: IntArray) {
    val db = WidgetServiceLocator.repository(context).db
    appWidgetIds.forEach { db.deleteStackConfig(it) }
  }

  private fun buildTemplatePendingIntent(context: Context, appWidgetId: Int): PendingIntent {
    val intent = Intent(context, WidgetActionReceiver::class.java).apply {
      action = WidgetActionReceiver.ACTION_STACK_CARD_CLICK
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }
    return PendingIntent.getBroadcast(
      context,
      appWidgetId,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE,
    )
  }

  private fun buildStackStepIntent(context: Context, appWidgetId: Int, action: String, reqCode: Int): PendingIntent {
    val intent = Intent(context, WidgetActionReceiver::class.java).apply {
      this.action = action
      putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, appWidgetId)
    }
    return PendingIntent.getBroadcast(
      context,
      reqCode,
      intent,
      PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
    )
  }

  companion object {
    fun defaultStack(appWidgetId: Int): StackConfig = StackConfig(
      appWidgetId = appWidgetId,
      name = "Daily Smart Stack",
      mode = StackMode.ROLODEX_SWIPE,
      cards = listOf(
        StackCardConfig("c1", "pixel_at_a_glance_pro", WidgetCategory.AT_A_GLANCE, WidgetWorld.PIXEL_AMBIENT, "At a Glance", SmartContextRule.UPCOMING_MEETING, 0),
        StackCardConfig("c2", "atmosphere_weather_spline", WidgetCategory.WEATHER, WidgetWorld.MATERIAL_EXPRESSIVE, "Weather", SmartContextRule.MORNING_ROUTINE, 1),
        StackCardConfig("c3", "retro_media_deck", WidgetCategory.MEDIA, WidgetWorld.RETRO_DECK, "Media Deck", SmartContextRule.MEDIA_PLAYING, 2),
        StackCardConfig("c4", "pixel_battery_hub", WidgetCategory.BATTERY, WidgetWorld.PIXEL_AMBIENT, "Battery Hub", SmartContextRule.CHARGING, 3),
        StackCardConfig("c5", "pastel_habit_heatmap", WidgetCategory.HABITS, WidgetWorld.PASTEL_FEAST, "Habits", SmartContextRule.ALWAYS, 4),
      ),
    )
  }
}

class StackRemoteViewsService : RemoteViewsService() {
  override fun onGetViewFactory(intent: Intent): RemoteViewsFactory {
    val appWidgetId = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID)
    return StackRemoteViewsFactory(applicationContext, appWidgetId)
  }
}

private class StackRemoteViewsFactory(
  private val context: Context,
  private val appWidgetId: Int,
) : RemoteViewsService.RemoteViewsFactory {

  private var cards: List<StackCardConfig> = emptyList()

  override fun onCreate() = Unit

  override fun onDataSetChanged() {
    val stack = WidgetServiceLocator.repository(context).getStack(appWidgetId)
      ?: UniversalStackProvider.defaultStack(appWidgetId)
    cards = stack.cards.take(7)
  }

  override fun onDestroy() = Unit
  override fun getCount(): Int = cards.size
  override fun getLoadingView(): RemoteViews? = null
  override fun getViewTypeCount(): Int = 1
  override fun getItemId(position: Int): Long = cards[position].cardId.hashCode().toLong()
  override fun hasStableIds(): Boolean = true

  override fun getViewAt(position: Int): RemoteViews {
    val card = cards[position]
    val repo = WidgetServiceLocator.repository(context)
    val blueprint = repo.findBlueprintById(card.blueprintId) ?: BuiltInBlueprints.findById(card.blueprintId)
    val options = AppWidgetManager.getInstance(context).getAppWidgetOptions(appWidgetId)
    val sizes = WidgetSizeSpec.extractSizes(
      options = options,
      fallbackWidthDp = WidgetSizeSpec.cellWidthDp(blueprint.defaultSize.cols),
      fallbackHeightDp = WidgetSizeSpec.cellHeightDp(blueprint.defaultSize.rows),
    )
    val sizeSpec = sizes.first()
    val data = runBlocking { WidgetServiceLocator.aggregator(context).collectSnapshot() }
    val themeMode = runBlocking { repo.themeModeFlow.first() }
    val dark = when (themeMode) {
      com.archak.tessera.core.model.AppThemeMode.DARK -> true
      com.archak.tessera.core.model.AppThemeMode.LIGHT -> false
      com.archak.tessera.core.model.AppThemeMode.SYSTEM ->
        (context.resources.configuration.uiMode and android.content.res.Configuration.UI_MODE_NIGHT_MASK) ==
          android.content.res.Configuration.UI_MODE_NIGHT_YES
    }
    val preset = card.colorPreset
    val palette = com.archak.tessera.core.designsystem.WidgetPaletteResolver.resolve(
      context = context,
      world = card.world,
      darkTheme = dark,
      useDynamicColor = true,
      accentOverrideHex = null,
      preset = preset,
    )
    val instance = WidgetInstance(
      appWidgetId = appWidgetId,
      blueprintId = blueprint.id,
      category = card.category,
      world = card.world,
      shapeId = blueprint.containerShape,
      colorPreset = preset,
    )
    val rv = NativeWidgetBuilder.buildSingleSize(
      context = context,
      appWidgetId = appWidgetId,
      blueprintId = blueprint.id,
      category = card.category,
      instance = instance,
      palette = palette,
      sizeSpec = sizeSpec,
      data = data,
      widgetCountInPayload = cards.size.coerceAtLeast(1),
    )
    val fillIn = Intent().putExtra("card_index", position)
    NativeWidgetBuilder.attachStackFillIn(rv, fillIn)
    return rv
  }
}
