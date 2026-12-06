package com.archak.tessera.core.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import com.archak.tessera.core.blueprint.WidgetBlueprint
import com.archak.tessera.core.model.HabitItem
import com.archak.tessera.core.model.StackConfig
import com.archak.tessera.core.model.StickyNote
import com.archak.tessera.core.model.WidgetInstance
import kotlinx.serialization.json.Json

class TesseraDatabaseHelper(context: Context) :
  SQLiteOpenHelper(context, "tessera.db", null, 1) {

  private val json = Json { ignoreUnknownKeys = true; encodeDefaults = true }

  override fun onCreate(db: SQLiteDatabase) {
    db.execSQL("CREATE TABLE widget_instances (app_widget_id INTEGER PRIMARY KEY, json TEXT NOT NULL)")
    db.execSQL("CREATE TABLE stack_configs (app_widget_id INTEGER PRIMARY KEY, json TEXT NOT NULL)")
    db.execSQL("CREATE TABLE custom_blueprints (id TEXT PRIMARY KEY, json TEXT NOT NULL, updated_at INTEGER NOT NULL)")
    db.execSQL("CREATE TABLE habits (id TEXT PRIMARY KEY, json TEXT NOT NULL, sort_order INTEGER NOT NULL)")
    db.execSQL("CREATE TABLE notes (id TEXT PRIMARY KEY, json TEXT NOT NULL, updated_at INTEGER NOT NULL)")

    seedDefaults(db)
  }

  override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) = Unit

  private fun seedDefaults(db: SQLiteDatabase) {
    val defaultHabits = listOf(
      HabitItem("h_hydrate", "Hydrate 2L", completedToday = false, streakDays = 6, last7Days = listOf(true, true, true, true, true, true, false)),
      HabitItem("h_read", "Deep Read 20m", completedToday = true, streakDays = 11, last7Days = listOf(true, true, false, true, true, true, true)),
      HabitItem("h_move", "Outdoor Walk", completedToday = false, streakDays = 3, last7Days = listOf(false, true, true, false, true, true, false)),
    )
    defaultHabits.forEachIndexed { idx, habit ->
      val cv = ContentValues().apply {
        put("id", habit.id)
        put("json", json.encodeToString(HabitItem.serializer(), habit))
        put("sort_order", idx)
      }
      db.insert("habits", null, cv)
    }

    val defaultNote = StickyNote(
      id = "note_default",
      title = "Today's Focus",
      body = "Ship clean widgets • Keep home screen calm",
      updatedAtEpochMs = System.currentTimeMillis(),
    )
    db.insert(
      "notes",
      null,
      ContentValues().apply {
        put("id", defaultNote.id)
        put("json", json.encodeToString(StickyNote.serializer(), defaultNote))
        put("updated_at", defaultNote.updatedAtEpochMs)
      },
    )
  }

  fun getWidgetInstance(appWidgetId: Int): WidgetInstance? {
    readableDatabase.rawQuery(
      "SELECT json FROM widget_instances WHERE app_widget_id = ?",
      arrayOf(appWidgetId.toString()),
    ).use { cursor ->
      if (cursor.moveToFirst()) {
        return runCatching { json.decodeFromString(WidgetInstance.serializer(), cursor.getString(0)) }.getOrNull()
      }
    }
    return null
  }

  fun saveWidgetInstance(instance: WidgetInstance) {
    val cv = ContentValues().apply {
      put("app_widget_id", instance.appWidgetId)
      put("json", json.encodeToString(WidgetInstance.serializer(), instance))
    }
    writableDatabase.insertWithOnConflict("widget_instances", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun deleteWidgetInstance(appWidgetId: Int) {
    writableDatabase.delete("widget_instances", "app_widget_id = ?", arrayOf(appWidgetId.toString()))
  }

  fun getAllWidgetInstances(): List<WidgetInstance> {
    val list = mutableListOf<WidgetInstance>()
    readableDatabase.rawQuery("SELECT json FROM widget_instances", null).use { c ->
      while (c.moveToNext()) {
        runCatching { json.decodeFromString(WidgetInstance.serializer(), c.getString(0)) }.getOrNull()?.let(list::add)
      }
    }
    return list
  }

  fun getStackConfig(appWidgetId: Int): StackConfig? {
    readableDatabase.rawQuery(
      "SELECT json FROM stack_configs WHERE app_widget_id = ?",
      arrayOf(appWidgetId.toString()),
    ).use { c ->
      if (c.moveToFirst()) {
        return runCatching { json.decodeFromString(StackConfig.serializer(), c.getString(0)) }.getOrNull()
      }
    }
    return null
  }

  fun getAllStackConfigs(): List<StackConfig> {
    val list = mutableListOf<StackConfig>()
    readableDatabase.rawQuery("SELECT json FROM stack_configs", null).use { c ->
      while (c.moveToNext()) {
        runCatching { json.decodeFromString(StackConfig.serializer(), c.getString(0)) }.getOrNull()?.let(list::add)
      }
    }
    return list
  }

  fun saveStackConfig(config: StackConfig) {
    val cv = ContentValues().apply {
      put("app_widget_id", config.appWidgetId)
      put("json", json.encodeToString(StackConfig.serializer(), config))
    }
    writableDatabase.insertWithOnConflict("stack_configs", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun deleteStackConfig(appWidgetId: Int) {
    writableDatabase.delete("stack_configs", "app_widget_id = ?", arrayOf(appWidgetId.toString()))
  }

  fun getCustomBlueprints(): List<WidgetBlueprint> {
    val list = mutableListOf<WidgetBlueprint>()
    readableDatabase.rawQuery("SELECT json FROM custom_blueprints ORDER BY updated_at DESC", null).use { c ->
      while (c.moveToNext()) {
        runCatching { json.decodeFromString(WidgetBlueprint.serializer(), c.getString(0)) }.getOrNull()?.let(list::add)
      }
    }
    return list
  }

  fun saveCustomBlueprint(blueprint: WidgetBlueprint) {
    val cv = ContentValues().apply {
      put("id", blueprint.id)
      put("json", json.encodeToString(WidgetBlueprint.serializer(), blueprint))
      put("updated_at", System.currentTimeMillis())
    }
    writableDatabase.insertWithOnConflict("custom_blueprints", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun getHabits(): List<HabitItem> {
    val list = mutableListOf<HabitItem>()
    readableDatabase.rawQuery("SELECT json FROM habits ORDER BY sort_order ASC", null).use { c ->
      while (c.moveToNext()) {
        runCatching { json.decodeFromString(HabitItem.serializer(), c.getString(0)) }.getOrNull()?.let(list::add)
      }
    }
    return list
  }

  fun saveHabit(habit: HabitItem, sortOrder: Int = 0) {
    val cv = ContentValues().apply {
      put("id", habit.id)
      put("json", json.encodeToString(HabitItem.serializer(), habit))
      put("sort_order", sortOrder)
    }
    writableDatabase.insertWithOnConflict("habits", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
  }

  fun getNotes(): List<StickyNote> {
    val list = mutableListOf<StickyNote>()
    readableDatabase.rawQuery("SELECT json FROM notes ORDER BY updated_at DESC", null).use { c ->
      while (c.moveToNext()) {
        runCatching { json.decodeFromString(StickyNote.serializer(), c.getString(0)) }.getOrNull()?.let(list::add)
      }
    }
    return list
  }

  fun saveNote(note: StickyNote) {
    val cv = ContentValues().apply {
      put("id", note.id)
      put("json", json.encodeToString(StickyNote.serializer(), note))
      put("updated_at", note.updatedAtEpochMs)
    }
    writableDatabase.insertWithOnConflict("notes", null, cv, SQLiteDatabase.CONFLICT_REPLACE)
  }
}
