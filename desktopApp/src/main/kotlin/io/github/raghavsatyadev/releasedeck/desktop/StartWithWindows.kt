package io.github.raghavsatyadev.releasedeck.desktop

import io.github.raghavsatyadev.appkit.desktop.window.StartAtSignIn
import io.github.raghavsatyadev.releasedeck.platform.BackgroundCheck
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Windows' own list of programs that start at sign-in is the only place this choice is stored. */
class StartWithWindows(appName: String) : BackgroundCheck {
  private val entry = StartAtSignIn(appName)
  private val _on = MutableStateFlow(entry.isEnabled())

  /** Only the installed app has a launcher to start; a Gradle run would register `java.exe`. */
  override val supported = entry.isSupported && System.getProperty("jpackage.app-version") != null
  override val on: StateFlow<Boolean> = _on.asStateFlow()

  override fun set(on: Boolean) {
    if (on) entry.currentLauncherCommand()?.let { entry.enable("$it $TRAY_ARG") } else entry.disable()
    refresh()
  }

  override fun refresh() {
    _on.value = entry.isEnabled()
  }

  companion object {
    const val TRAY_ARG = "--tray"
  }
}
