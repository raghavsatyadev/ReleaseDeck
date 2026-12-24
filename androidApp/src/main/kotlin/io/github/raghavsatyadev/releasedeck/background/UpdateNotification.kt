package io.github.raghavsatyadev.releasedeck.background

import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import androidx.core.app.NotificationChannelCompat
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import io.github.raghavsatyadev.releasedeck.MainActivity
import io.github.raghavsatyadev.releasedeck.R
import io.github.raghavsatyadev.releasedeck.engine.updateNews
import io.github.raghavsatyadev.releasedeck.model.TrackedApp

/** One notification for all new versions; a tap opens the list. */
object UpdateNotification {
  private const val CHANNEL = "updates"
  private const val ID = 1

  // The caller checks that notifications are allowed; Android drops them otherwise.
  @SuppressLint("MissingPermission")
  fun show(context: Context, updates: List<TrackedApp>) {
    val manager = NotificationManagerCompat.from(context)
    manager.createNotificationChannel(
      NotificationChannelCompat.Builder(CHANNEL, NotificationManagerCompat.IMPORTANCE_DEFAULT)
        .setName("App updates")
        .setDescription("New versions found by the background check")
        .build()
    )
    val open =
      PendingIntent.getActivity(
        context,
        0,
        Intent(context, MainActivity::class.java),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
      )
    val (title, text) = updateNews(updates)
    manager.notify(
      ID,
      NotificationCompat.Builder(context, CHANNEL)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(title)
        .setContentText(text)
        .setStyle(NotificationCompat.BigTextStyle().bigText(text))
        .setContentIntent(open)
        .setAutoCancel(true)
        .build(),
    )
  }
}
