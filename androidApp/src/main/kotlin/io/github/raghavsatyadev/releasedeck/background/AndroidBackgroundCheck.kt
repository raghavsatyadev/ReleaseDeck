package io.github.raghavsatyadev.releasedeck.background

import android.Manifest
import android.app.Activity
import android.app.Application
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.core.app.NotificationManagerCompat
import io.github.raghavsatyadev.releasedeck.data.DeckPrefs
import io.github.raghavsatyadev.releasedeck.platform.BackgroundCheck
import io.github.raghavsatyadev.releasedeck.platform.ForegroundActivity
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Without notifications a background check would tell nobody, so it only counts as on with them. */
class AndroidBackgroundCheck(
  private val app: Application,
  private val prefs: DeckPrefs,
  private val foreground: ForegroundActivity,
) : BackgroundCheck {
  private val notifications = NotificationManagerCompat.from(app)
  private val _on = MutableStateFlow(isOn())

  override val supported = true
  override val on: StateFlow<Boolean> = _on.asStateFlow()

  override fun set(on: Boolean) {
    prefs.setBackgroundCheck(on)
    if (on) {
      UpdateCheckWorker.schedule(app)
      if (!notifications.areNotificationsEnabled()) foreground.resumed.value?.let(::askForNotifications)
    } else {
      UpdateCheckWorker.cancel(app)
    }
    refresh()
  }

  override fun refresh() {
    _on.value = isOn()
  }

  private fun isOn() = prefs.backgroundCheck.value && notifications.areNotificationsEnabled()

  /** The answer arrives with the activity's next resume. */
  private fun askForNotifications(activity: Activity) {
    val canAsk =
      Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
        (!prefs.notificationsAsked || activity.shouldShowRequestPermissionRationale(Manifest.permission.POST_NOTIFICATIONS))
    if (canAsk) {
      prefs.notificationsAsked = true
      activity.requestPermissions(arrayOf(Manifest.permission.POST_NOTIFICATIONS), 0)
    } else {
      activity.startActivity(
        Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, app.packageName)
      )
    }
  }
}
