package com.archak.tessera

import android.app.Application
import android.content.Intent
import android.content.IntentFilter
import com.archak.tessera.feature.widgets.WeatherSyncWorker
import com.archak.tessera.feature.widgets.WidgetActionReceiver

class TesseraApplication : Application() {

  private val screenReceiver = WidgetActionReceiver()

  override fun onCreate() {
    super.onCreate()
    WeatherSyncWorker.schedulePeriodic(this)

    val filter = IntentFilter().apply {
      addAction(Intent.ACTION_USER_PRESENT)
      addAction(Intent.ACTION_SCREEN_ON)
    }
    registerReceiver(screenReceiver, filter, RECEIVER_NOT_EXPORTED)
  }
}
