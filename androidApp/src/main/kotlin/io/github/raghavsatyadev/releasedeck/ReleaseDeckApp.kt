package io.github.raghavsatyadev.releasedeck

import android.app.Application
import io.github.raghavsatyadev.appkit.diagnostics.AndroidDiagnosticsPlatform
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.releasedeck.background.AndroidBackgroundCheck
import io.github.raghavsatyadev.releasedeck.data.deckSettings
import io.github.raghavsatyadev.releasedeck.data.openDeckDatabase
import io.github.raghavsatyadev.releasedeck.github.HttpGitHubApi
import io.github.raghavsatyadev.releasedeck.platform.AndroidPlatform
import io.github.raghavsatyadev.releasedeck.platform.ForegroundActivity
import kotlin.concurrent.thread

class ReleaseDeckApp : Application() {
  /** One per process, so a rotation keeps a running update. */
  lateinit var services: DeckServices
    private set

  lateinit var foreground: ForegroundActivity
    private set

  lateinit var updates: AppUpdates
    private set

  override fun onCreate() {
    super.onCreate()
    DiagnosticsManager.initialize(
      DiagnosticsConfig("ReleaseDeck", BuildConfig.VERSION_NAME, "raghavsatyadev/ReleaseDeck"),
      AndroidDiagnosticsPlatform(this),
      promptOnFirstRun = true,
    )
    updates = createAppUpdates(this)
    foreground = ForegroundActivity(this)
    val platform = AndroidPlatform(this, foreground)
    val userAgent = "ReleaseDeck/${BuildConfig.VERSION_NAME}"
    services =
      DeckServices(
        settings = deckSettings(this),
        openDatabase = { openDeckDatabase(this) },
        platform = platform,
        github = HttpGitHubApi(userAgent),
        userAgent = userAgent,
        now = System::currentTimeMillis,
        background = { prefs -> AndroidBackgroundCheck(this, prefs, foreground) },
      )
    thread(name = "clean-downloads") { platform.cleanDownloads() }
    services.engine.start()
  }
}
