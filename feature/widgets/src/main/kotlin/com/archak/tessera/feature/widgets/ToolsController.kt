package com.archak.tessera.feature.widgets

import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.media.AudioManager
import android.provider.Settings
import kotlin.math.roundToInt

/**
 * Real Android 12–16 Tools controller for home-screen quick toggles.
 * Controls that Android permits silently (Torch, Ringer, DND, Volume) mutate directly;
 * restricted radios (Wi-Fi/Data/Bluetooth/Hotspot/NFC) open native system Panels/Settings.
 */
object ToolsController {

  fun ringerMode(context: Context): Int =
    (context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager)?.ringerMode
      ?: AudioManager.RINGER_MODE_NORMAL

  fun ringerLabel(context: Context): String = when (ringerMode(context)) {
    AudioManager.RINGER_MODE_VIBRATE -> "Vibrate"
    AudioManager.RINGER_MODE_SILENT -> "Silent"
    else -> "Ring"
  }

  fun isDndActive(context: Context): Boolean {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return false
    return nm.currentInterruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL
  }

  fun mediaVolumePercent(context: Context): Int {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return 0
    val max = am.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    val cur = am.getStreamVolume(AudioManager.STREAM_MUSIC)
    return ((cur.toFloat() / max.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
  }

  fun cycleRingerMode(context: Context) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (!nm.isNotificationPolicyAccessGranted) {
      openPolicyAccessSettings(context)
      return
    }
    val next = when (am.ringerMode) {
      AudioManager.RINGER_MODE_NORMAL -> AudioManager.RINGER_MODE_VIBRATE
      AudioManager.RINGER_MODE_VIBRATE -> AudioManager.RINGER_MODE_SILENT
      else -> AudioManager.RINGER_MODE_NORMAL
    }
    runCatching { am.ringerMode = next }
  }

  fun toggleDnd(context: Context) {
    val nm = context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return
    if (!nm.isNotificationPolicyAccessGranted) {
      openPolicyAccessSettings(context)
      return
    }
    val nextFilter = if (nm.currentInterruptionFilter == NotificationManager.INTERRUPTION_FILTER_ALL) {
      NotificationManager.INTERRUPTION_FILTER_PRIORITY
    } else {
      NotificationManager.INTERRUPTION_FILTER_ALL
    }
    runCatching { nm.setInterruptionFilter(nextFilter) }
  }

  fun adjustMediaVolume(context: Context, direction: Int) {
    val am = context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager ?: return
    runCatching {
      am.adjustStreamVolume(AudioManager.STREAM_MUSIC, direction, AudioManager.FLAG_SHOW_UI)
    }
  }

  private fun openPolicyAccessSettings(context: Context) {
    val intent = Intent(Settings.ACTION_NOTIFICATION_POLICY_ACCESS_SETTINGS)
      .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
    runCatching { context.startActivity(intent) }
  }
}
