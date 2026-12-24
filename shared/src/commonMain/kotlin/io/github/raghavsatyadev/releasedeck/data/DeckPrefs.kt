package io.github.raghavsatyadev.releasedeck.data

import com.russhwolf.settings.Settings
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/** Small app settings. Followed apps and the GitHub token live in the encrypted database. */
class DeckPrefs(private val settings: Settings) {
  private val _theme =
    MutableStateFlow(AppThemeMode.fromStorage(settings.getStringOrNull(THEME), AppThemeMode.LIGHT))
  val theme: StateFlow<AppThemeMode> = _theme.asStateFlow()

  fun setTheme(mode: AppThemeMode) {
    settings.putString(THEME, mode.toStorage())
    _theme.value = mode
  }

  private val _onboardingComplete = MutableStateFlow(settings.getBoolean(ONBOARDING, false))
  val onboardingComplete: StateFlow<Boolean> = _onboardingComplete.asStateFlow()

  fun setOnboardingComplete(complete: Boolean) {
    settings.putBoolean(ONBOARDING, complete)
    _onboardingComplete.value = complete
  }

  private val _developer = MutableStateFlow(settings.getBoolean(DEVELOPER, false))
  /** Lets "Check updates" run on every tap. */
  val developer: StateFlow<Boolean> = _developer.asStateFlow()

  fun setDeveloper(on: Boolean) {
    settings.putBoolean(DEVELOPER, on)
    _developer.value = on
  }

  private val _autoCheck = MutableStateFlow(settings.getBoolean(AUTO_CHECK, true))
  /** Checks by itself when the app is open and the daily check is due. */
  val autoCheck: StateFlow<Boolean> = _autoCheck.asStateFlow()

  fun setAutoCheck(on: Boolean) {
    settings.putBoolean(AUTO_CHECK, on)
    _autoCheck.value = on
  }

  private val _backgroundCheck = MutableStateFlow(settings.getBoolean(BACKGROUND, false))
  /** Android only; Windows keeps its own list of programs that start at sign-in. */
  val backgroundCheck: StateFlow<Boolean> = _backgroundCheck.asStateFlow()

  fun setBackgroundCheck(on: Boolean) {
    settings.putBoolean(BACKGROUND, on)
    _backgroundCheck.value = on
  }

  /** Android shows its notification question only until it is answered. */
  var notificationsAsked: Boolean
    get() = settings.getBoolean(ASKED, false)
    set(value) = settings.putBoolean(ASKED, value)

  private val _lastCheckAt = MutableStateFlow(settings.getLong(LAST_CHECK, 0L))
  /** When the daily check was last used, in epoch milliseconds; 0 = never. */
  val lastCheckAt: StateFlow<Long> = _lastCheckAt.asStateFlow()

  fun setLastCheckAt(at: Long) {
    settings.putLong(LAST_CHECK, at)
    _lastCheckAt.value = at
  }

  private val _rateLimitedUntil = MutableStateFlow(settings.getLong(RATE_LIMIT, 0L))
  val rateLimitedUntil: StateFlow<Long> = _rateLimitedUntil.asStateFlow()

  fun setRateLimitedUntil(at: Long) {
    settings.putLong(RATE_LIMIT, at)
    _rateLimitedUntil.value = at
  }

  private companion object {
    const val THEME = "theme"
    const val ONBOARDING = "onboarding_complete"
    const val DEVELOPER = "developer_checks"
    const val AUTO_CHECK = "auto_check"
    const val BACKGROUND = "background_check"
    const val ASKED = "notifications_asked"
    const val LAST_CHECK = "last_check_at"
    const val RATE_LIMIT = "rate_limited_until"
  }
}
