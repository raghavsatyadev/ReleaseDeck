package io.github.raghavsatyadev.releasedeck.platform

import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** Checks while the app is closed: a scheduled job on Android, the tray after sign-in on Windows. Off until asked for. */
interface BackgroundCheck {
  /** False where the system offers no way to do it. */
  val supported: Boolean

  /** Switched on and allowed by the system. */
  val on: StateFlow<Boolean>

  fun set(on: Boolean)

  /** Reads the system's side again; the user may have changed it in its settings. */
  fun refresh() = Unit
}

object NoBackgroundCheck : BackgroundCheck {
  override val supported = false
  override val on: StateFlow<Boolean> = MutableStateFlow(false)

  override fun set(on: Boolean) = Unit
}
