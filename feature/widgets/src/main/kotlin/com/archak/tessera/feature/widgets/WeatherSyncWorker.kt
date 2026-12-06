package com.archak.tessera.feature.widgets

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import java.util.concurrent.TimeUnit

class WeatherSyncWorker(
  appContext: Context,
  params: WorkerParameters,
) : CoroutineWorker(appContext, params) {

  override suspend fun doWork(): Result {
    val repo = WidgetServiceLocator.repository(applicationContext)
    val client = WidgetServiceLocator.weatherClient()
    val (city, lat, lon) = repo.getCityCoordinates()
    val result = client.fetchWeather(city, lat, lon)
    return result.fold(
      onSuccess = { snapshot ->
        repo.saveWeatherSnapshot(snapshot)
        WidgetUpdateDispatcher.refreshAll(applicationContext)
        Result.success()
      },
      onFailure = {
        if (runAttemptCount < 3) Result.retry() else Result.failure()
      },
    )
  }

  companion object {
    private const val PERIODIC_WORK_NAME = "tessera_periodic_weather_sync"
    private const val ONE_TIME_WORK_NAME = "tessera_onetime_weather_sync"

    fun schedulePeriodic(context: Context) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .setRequiresBatteryNotLow(true)
        .build()

      val req = PeriodicWorkRequestBuilder<WeatherSyncWorker>(45, TimeUnit.MINUTES)
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
        PERIODIC_WORK_NAME,
        ExistingPeriodicWorkPolicy.KEEP,
        req,
      )
    }

    fun enqueueImmediate(context: Context) {
      val constraints = Constraints.Builder()
        .setRequiredNetworkType(NetworkType.CONNECTED)
        .build()

      val req = OneTimeWorkRequestBuilder<WeatherSyncWorker>()
        .setConstraints(constraints)
        .build()

      WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
        ONE_TIME_WORK_NAME,
        ExistingWorkPolicy.REPLACE,
        req,
      )
    }
  }
}
