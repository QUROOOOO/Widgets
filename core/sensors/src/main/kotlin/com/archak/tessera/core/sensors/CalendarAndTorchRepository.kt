package com.archak.tessera.core.sensors

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.content.pm.PackageManager
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Handler
import android.os.Looper
import android.provider.CalendarContract
import androidx.core.content.ContextCompat
import com.archak.tessera.core.model.CalendarEventItem
import java.util.concurrent.atomic.AtomicBoolean

class CalendarAndTorchRepository(private val context: Context) {

  companion object {
    private val torchState = AtomicBoolean(false)
    private val callbackRegistered = AtomicBoolean(false)
    @Volatile private var cachedRearFlashId: String? = null
  }

  init {
    ensureTorchCallbackRegistered()
  }

  private fun findRearFlashId(cm: CameraManager): String? {
    cachedRearFlashId?.let { return it }
    return runCatching {
      cm.cameraIdList.firstOrNull { id ->
        val chars = cm.getCameraCharacteristics(id)
        val hasFlash = chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        val facing = chars.get(CameraCharacteristics.LENS_FACING)
        hasFlash && facing == CameraCharacteristics.LENS_FACING_BACK
      }
    }.getOrNull()?.also { cachedRearFlashId = it }
  }

  private fun ensureTorchCallbackRegistered() {
    if (!callbackRegistered.compareAndSet(false, true)) return
    val cm = context.applicationContext.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return
    val targetId = findRearFlashId(cm)
    runCatching {
      cm.registerTorchCallback(
        object : CameraManager.TorchCallback() {
          override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (targetId == null || cameraId == targetId) {
              torchState.set(enabled)
            }
          }

          override fun onTorchModeUnavailable(cameraId: String) {
            if (targetId == null || cameraId == targetId) {
              torchState.set(false)
            }
          }
        },
        Handler(Looper.getMainLooper()),
      )
    }.onFailure { callbackRegistered.set(false) }
  }

  fun hasCalendarPermission(): Boolean =
    ContextCompat.checkSelfPermission(context, Manifest.permission.READ_CALENDAR) ==
      PackageManager.PERMISSION_GRANTED

  fun readUpcomingEvents(limit: Int = 5): List<CalendarEventItem> {
    if (!hasCalendarPermission()) return emptyList()
    val now = System.currentTimeMillis()
    val horizon = now + 24 * 60 * 60 * 1000L
    val uriBuilder = CalendarContract.Instances.CONTENT_URI.buildUpon()
    ContentUris.appendId(uriBuilder, now)
    ContentUris.appendId(uriBuilder, horizon)

    val projection = arrayOf(
      CalendarContract.Instances.EVENT_ID,
      CalendarContract.Instances.TITLE,
      CalendarContract.Instances.BEGIN,
      CalendarContract.Instances.END,
      CalendarContract.Instances.EVENT_LOCATION,
      CalendarContract.Instances.DISPLAY_COLOR,
      CalendarContract.Instances.ALL_DAY,
    )
    val events = mutableListOf<CalendarEventItem>()
    runCatching {
      context.contentResolver.query(
        uriBuilder.build(),
        projection,
        null,
        null,
        "${CalendarContract.Instances.BEGIN} ASC",
      )?.use { c ->
        while (c.moveToNext() && events.size < limit) {
          events += CalendarEventItem(
            id = c.getLong(0),
            title = c.getString(1).orEmpty().ifBlank { "Untitled Event" },
            startEpochMs = c.getLong(2),
            endEpochMs = c.getLong(3),
            location = c.getString(4).orEmpty(),
            calendarColorArgb = c.getInt(5),
            allDay = c.getInt(6) == 1,
          )
        }
      }
    }
    return events
  }

  fun isTorchOn(): Boolean {
    ensureTorchCallbackRegistered()
    return torchState.get()
  }

  fun toggleTorch(): Boolean {
    ensureTorchCallbackRegistered()
    val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
    val rearFlashId = findRearFlashId(cm) ?: return false

    val next = !torchState.get()
    return runCatching {
      cm.setTorchMode(rearFlashId, next)
      torchState.set(next)
      next
    }.getOrDefault(false)
  }
}
