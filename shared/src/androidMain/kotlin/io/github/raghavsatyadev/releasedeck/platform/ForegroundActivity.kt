package io.github.raghavsatyadev.releasedeck.platform

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** The activity in front right now. Android only lets a visible app open the install prompt. */
class ForegroundActivity(app: Application) : Application.ActivityLifecycleCallbacks {
  private val _resumed = MutableStateFlow<Activity?>(null)
  val resumed: StateFlow<Activity?> = _resumed.asStateFlow()

  init {
    app.registerActivityLifecycleCallbacks(this)
  }

  override fun onActivityResumed(activity: Activity) {
    _resumed.value = activity
  }

  override fun onActivityPaused(activity: Activity) {
    if (_resumed.value === activity) _resumed.value = null
  }

  override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

  override fun onActivityStarted(activity: Activity) = Unit

  override fun onActivityStopped(activity: Activity) = Unit

  override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

  override fun onActivityDestroyed(activity: Activity) = Unit
}
