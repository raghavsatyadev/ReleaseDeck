package io.github.raghavsatyadev.releasedeck

import com.russhwolf.settings.Settings
import io.github.raghavsatyadev.releasedeck.data.DeckDatabase
import io.github.raghavsatyadev.releasedeck.data.DeckPrefs
import io.github.raghavsatyadev.releasedeck.data.DeckRepository
import io.github.raghavsatyadev.releasedeck.engine.AddController
import io.github.raghavsatyadev.releasedeck.engine.AssetPicker
import io.github.raghavsatyadev.releasedeck.engine.CheckRunner
import io.github.raghavsatyadev.releasedeck.engine.DeckEngine
import io.github.raghavsatyadev.releasedeck.engine.Downloader
import io.github.raghavsatyadev.releasedeck.engine.InstalledVersions
import io.github.raghavsatyadev.releasedeck.engine.SetupController
import io.github.raghavsatyadev.releasedeck.engine.UpdateQueue
import io.github.raghavsatyadev.releasedeck.github.GitHubApi
import io.github.raghavsatyadev.releasedeck.platform.BackgroundCheck
import io.github.raghavsatyadev.releasedeck.platform.DeckPlatform
import io.github.raghavsatyadev.releasedeck.platform.NoBackgroundCheck
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.job

/** Everything that lives as long as the process, wired by hand. */
class DeckServices(
  settings: Settings,
  openDatabase: () -> DeckDatabase,
  val platform: DeckPlatform,
  github: GitHubApi,
  userAgent: String,
  now: () -> Long,
  background: (DeckPrefs) -> BackgroundCheck = { NoBackgroundCheck },
) {
  private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
  private val repository = DeckRepository(openDatabase)
  private val picker = AssetPicker(platform.isDesktop, platform.abis)
  private val versions = InstalledVersions(repository, platform)

  val prefs = DeckPrefs(settings)

  val background = background(prefs)

  val engine =
    DeckEngine(
      prefs = prefs,
      repository = repository,
      platform = platform,
      github = github,
      runner = CheckRunner(prefs, repository, github, picker, versions, now),
      queue = UpdateQueue(repository, versions, platform, Downloader(userAgent), scope),
      versions = versions,
      scope = scope,
      now = now,
    )

  val add = AddController(repository, platform, engine, scope, now)

  val setup = SetupController(repository, github, picker, versions, platform, scope, now)

  suspend fun shutdown() {
    scope.coroutineContext.job.cancelAndJoin()
    repository.close()
  }
}
