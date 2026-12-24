package io.github.raghavsatyadev.releasedeck.background

import android.content.Context
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import io.github.raghavsatyadev.releasedeck.ReleaseDeckApp
import java.util.concurrent.TimeUnit

/**
 * Asks the engine for the daily check while the app is closed. It wakes up more often than once a
 * day because the engine decides whether a check is due: a daily job that comes a minute too early
 * would skip a whole day.
 */
class UpdateCheckWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
  override suspend fun doWork(): Result {
    val app = applicationContext as ReleaseDeckApp
    // An open app does its own check and shows the result itself.
    if (!app.services.background.on.value || app.foreground.resumed.value != null) return Result.success()
    val updates = app.services.engine.checkInBackground()
    if (updates.isNotEmpty()) UpdateNotification.show(app, updates)
    return Result.success()
  }

  companion object {
    private const val NAME = "update-check"
    private const val EVERY_HOURS = 6L

    fun schedule(context: Context) {
      val request =
        PeriodicWorkRequestBuilder<UpdateCheckWorker>(EVERY_HOURS, TimeUnit.HOURS)
          .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
          .build()
      WorkManager.getInstance(context).enqueueUniquePeriodicWork(NAME, ExistingPeriodicWorkPolicy.UPDATE, request)
    }

    fun cancel(context: Context) {
      WorkManager.getInstance(context).cancelUniqueWork(NAME)
    }
  }
}
