package com.archak.tessera

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import com.archak.tessera.core.sensors.MediaBridgeService
import com.archak.tessera.feature.widgets.WeatherSyncWorker
import com.archak.tessera.feature.widgets.WidgetActionReceiver
import com.archak.tessera.feature.widgets.WidgetLiveSyncScheduler

class TesseraApplication : Application() {

  private val liveReceiver = WidgetActionReceiver()

  override fun onCreate() {
    super.onCreate()
    WeatherSyncWorker.schedulePeriodic(this)
    WidgetLiveSyncScheduler.syncClockTickAlarm(this)

    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_USER_PRESENT)
      addAction(Intent.ACTION_SCREEN_ON)
      addAction(Intent.ACTION_TIME_TICK)
      addAction(Intent.ACTION_POWER_CONNECTED)
      addAction(Intent.ACTION_POWER_DISCONNECTED)
      addAction(Intent.ACTION_BATTERY_LOW)
      addAction(Intent.ACTION_BATTERY_OKAY)
      addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
      addAction(MediaBridgeService.ACTION_MEDIA_STATE_CHANGED)
    }
    registerReceiver(liveReceiver, filter, RECEIVER_NOT_EXPORTED)
  }
}
