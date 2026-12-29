package com.archak.tessera.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.doublePreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.model.AppThemeMode
import com.archak.tessera.core.model.FocusTimerState
import com.archak.tessera.core.model.HabitItem
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.StickyNote
import com.archak.tessera.core.model.WeatherSnapshot
import com.archak.tessera.core.model.WidgetInstance
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.json.Json

@kotlinx.serialization.Serializable
data class BackupBundle(
  val customBlueprints: List<WidgetBlueprint> = emptyList(),
  val stacks: List<StackConfig> = emptyList(),
)

private val Context.tesseraDataStore by preferencesDataStore(name = "tessera_prefs")

class TesseraRepository(
  private val context: Context,
  val db: TesseraDatabaseHelper,
) {
  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  private object Keys {
    val WEATHER_JSON = stringPreferencesKey("weather_cache_json")
    val CITY_NAME = stringPreferencesKey("weather_city_name")
    val CITY_LAT = doublePreferencesKey("weather_lat")
    val CITY_LON = doublePreferencesKey("weather_lon")
    val LAST_WEATHER_SYNC = longPreferencesKey("last_weather_sync_ms")
    val FOCUS_TIMER_JSON = stringPreferencesKey("focus_timer_json")
    val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color_enabled")
    val THEME_MODE = stringPreferencesKey("app_theme_mode")
    val FAVORITE_IDS = stringSetPreferencesKey("favorite_blueprint_ids")
    val REFRESH_INTERVAL_MIN = intPreferencesKey("refresh_interval_min")
    val LAST_PREVIEW_PUSH = longPreferencesKey("last_preview_push_ms")
  }

  val themeModeFlow: Flow<AppThemeMode> = context.tesseraDataStore.data.map { prefs ->
    prefs[Keys.THEME_MODE]?.let { raw ->
      runCatching { AppThemeMode.valueOf(raw) }.getOrNull()
    } ?: AppThemeMode.SYSTEM
  }

  val favoritesFlow: Flow<Set<String>> = context.tesseraDataStore.data.map { prefs ->
    prefs[Keys.FAVORITE_IDS] ?: setOf("pixel_at_a_glance_pro", "m3_expressive_cookie_clock")
  }

  val weatherFlow: Flow<WeatherSnapshot> = context.tesseraDataStore.data.map { prefs ->
    prefs[Keys.WEATHER_JSON]?.let { raw ->
      runCatching { json.decodeFromString(WeatherSnapshot.serializer(), raw) }.getOrNull()
    } ?: WeatherSnapshot()
  }

  val focusTimerFlow: Flow<FocusTimerState> = context.tesseraDataStore.data.map { prefs ->
    val state = prefs[Keys.FOCUS_TIMER_JSON]?.let { raw ->
      runCatching { json.decodeFromString(FocusTimerState.serializer(), raw) }.getOrNull()
    } ?: FocusTimerState()
    if (state.isRunning && state.endEpochMs > 0L) {
      val rem = ((state.endEpochMs - System.currentTimeMillis()) / 1000L).toInt().coerceAtLeast(0)
      state.copy(remainingSeconds = rem, isRunning = rem > 0)
    } else state
  }

  val dynamicColorEnabledFlow: Flow<Boolean> = context.tesseraDataStore.data.map { prefs ->
    prefs[Keys.DYNAMIC_COLOR] ?: true
  }

  suspend fun getCityCoordinates(): Triple<String, Double, Double> {
    val prefs = context.tesseraDataStore.data.first()
    return Triple(
      prefs[Keys.CITY_NAME] ?: "Bengaluru",
      prefs[Keys.CITY_LAT] ?: 12.9716,
      prefs[Keys.CITY_LON] ?: 77.5946,
    )
  }

  suspend fun setCityCoordinates(name: String, lat: Double, lon: Double) {
    context.tesseraDataStore.edit {
      it[Keys.CITY_NAME] = name
      it[Keys.CITY_LAT] = lat
      it[Keys.CITY_LON] = lon
      it[Keys.LAST_WEATHER_SYNC] = 0L
    }
  }

  suspend fun isWeatherStale(maxAgeMs: Long = 45 * 60 * 1000L): Boolean {
    val last = context.tesseraDataStore.data.first()[Keys.LAST_WEATHER_SYNC] ?: 0L
    return (System.currentTimeMillis() - last) >= maxAgeMs
  }

  suspend fun saveWeatherSnapshot(snapshot: WeatherSnapshot) {
    context.tesseraDataStore.edit {
      it[Keys.WEATHER_JSON] = json.encodeToString(WeatherSnapshot.serializer(), snapshot)
      it[Keys.LAST_WEATHER_SYNC] = System.currentTimeMillis()
    }
  }

  suspend fun getCachedWeather(): WeatherSnapshot = weatherFlow.first()

  suspend fun getFocusTimer(): FocusTimerState = focusTimerFlow.first()

  suspend fun toggleFocusTimer(): FocusTimerState {
    val cur = getFocusTimer()
    val next = if (cur.isRunning) {
      cur.copy(isRunning = false, endEpochMs = 0L)
    } else {
      val rem = if (cur.remainingSeconds <= 0) cur.durationSeconds else cur.remainingSeconds
      cur.copy(
        remainingSeconds = rem,
        isRunning = true,
        endEpochMs = System.currentTimeMillis() + rem * 1000L,
      )
    }
    context.tesseraDataStore.edit {
      it[Keys.FOCUS_TIMER_JSON] = json.encodeToString(FocusTimerState.serializer(), next)
    }
    return next
  }

  suspend fun resetFocusTimer(): FocusTimerState {
    val cur = getFocusTimer()
    val next = cur.copy(remainingSeconds = cur.durationSeconds, isRunning = false, endEpochMs = 0L)
    context.tesseraDataStore.edit {
      it[Keys.FOCUS_TIMER_JSON] = json.encodeToString(FocusTimerState.serializer(), next)
    }
    return next
  }

  suspend fun setDynamicColor(enabled: Boolean) {
    context.tesseraDataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
  }

  suspend fun setThemeMode(mode: AppThemeMode) {
    context.tesseraDataStore.edit { it[Keys.THEME_MODE] = mode.name }
  }

  suspend fun toggleFavorite(blueprintId: String) {
    context.tesseraDataStore.edit { prefs ->
      val current = prefs[Keys.FAVORITE_IDS] ?: setOf("pixel_at_a_glance_pro", "m3_expressive_cookie_clock")
      prefs[Keys.FAVORITE_IDS] = if (blueprintId in current) current - blueprintId else current + blueprintId
    }
  }

  fun exportBackupJson(): String {
    val payload = BackupBundle(
      customBlueprints = db.getCustomBlueprints(),
      stacks = db.getAllStackConfigs(),
    )
    return json.encodeToString(BackupBundle.serializer(), payload)
  }

  fun restoreBackupJson(rawJson: String): Result<Int> = runCatching {
    val bundle = json.decodeFromString(BackupBundle.serializer(), rawJson)
    bundle.customBlueprints.forEach { db.saveCustomBlueprint(it) }
    bundle.stacks.forEach { db.saveStackConfig(it) }
    bundle.customBlueprints.size + bundle.stacks.size
  }

  suspend fun shouldPushWidgetPreviews(): Boolean {
    val last = context.tesseraDataStore.data.first()[Keys.LAST_PREVIEW_PUSH] ?: 0L
    return (System.currentTimeMillis() - last) > 35 * 60 * 1000L
  }

  suspend fun markWidgetPreviewsPushed() {
    context.tesseraDataStore.edit { it[Keys.LAST_PREVIEW_PUSH] = System.currentTimeMillis() }
  }

  fun toggleFirstHabit(): List<HabitItem> {
    val habits = db.getHabits().toMutableList()
    if (habits.isNotEmpty()) {
      val first = habits[0]
      val nowDone = !first.completedToday
      val updated7 = first.last7Days.dropLast(1) + nowDone
      val updated = first.copy(
        completedToday = nowDone,
        streakDays = if (nowDone) first.streakDays + 1 else (first.streakDays - 1).coerceAtLeast(0),
        last7Days = updated7,
      )
      db.saveHabit(updated, 0)
      habits[0] = updated
    }
    return habits
  }

  fun getAllStacks(): List<StackConfig> = db.getAllStackConfigs()
  fun getStack(appWidgetId: Int): StackConfig? = db.getStackConfig(appWidgetId)
  fun saveStack(config: StackConfig) = db.saveStackConfig(config)
  fun getWidgetInstance(appWidgetId: Int): WidgetInstance? = db.getWidgetInstance(appWidgetId)
  fun saveWidgetInstance(instance: WidgetInstance) = db.saveWidgetInstance(instance)
  fun getCustomBlueprints(): List<WidgetBlueprint> = db.getCustomBlueprints()
  fun saveCustomBlueprint(blueprint: WidgetBlueprint) = db.saveCustomBlueprint(blueprint)
  fun deleteCustomBlueprint(id: String) {
    db.writableDatabase.delete("custom_blueprints", "id = ?", arrayOf(id))
  }
  fun findBlueprintById(id: String): WidgetBlueprint? =
    db.getCustomBlueprints().firstOrNull { it.id == id }
  fun getNotes(): List<StickyNote> = db.getNotes()
  fun saveNote(note: StickyNote) = db.saveNote(note)
}
