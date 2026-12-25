package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.data.DeckPrefs
import io.github.raghavsatyadev.releasedeck.data.DeckRepository
import io.github.raghavsatyadev.releasedeck.github.GitHubApi
import io.github.raghavsatyadev.releasedeck.github.GitHubException
import io.github.raghavsatyadev.releasedeck.github.ReleaseDto
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.repoName
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit

/** Asks GitHub for the newest release of each waiting app and saves the answers. */
class CheckRunner(
  private val prefs: DeckPrefs,
  private val repository: DeckRepository,
  private val github: GitHubApi,
  private val picker: AssetPicker,
  private val versions: InstalledVersions,
  private val now: () -> Long,
) {
  /** Done and total while a check runs. */
  val progress = MutableStateFlow<Pair<Int, Int>?>(null)

  @Volatile private var stopped = false

  /**
   * Checks [apps]. With [daily], the first answer uses up the daily check; a check that reaches
   * nobody does not. Apps without an answer stay marked for a retry.
   */
  suspend fun run(apps: List<TrackedApp>, daily: Boolean) {
    stopped = false
    val token = repository.token()
    progress.value = 0 to apps.size
    try {
      coroutineScope {
        val slots = Semaphore(PARALLEL)
        apps.forEach { app ->
          launch {
            slots.withPermit {
              if (!stopped) check(app, token, daily)
              progress.value = progress.value?.let { it.first + 1 to it.second }
            }
          }
        }
      }
    } finally {
      progress.value = null
    }
  }

  private suspend fun check(app: TrackedApp, token: String?, daily: Boolean) {
    try {
      val releases = github.releases(app.repo, token)
      answered(daily)
      val installed = versions.releaseTag(app, releases)
      repository.update(app.id) {
        if (it.repo != app.repo) return@update it
        val checked = it.withReleases(releases, picker, now())
        if (installed != null && it.installedVersion == app.installedVersion) checked.copy(installedTag = installed) else checked
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: GitHubException.RateLimited) {
      stopped = true
      prefs.setRateLimitedUntil(maxOf(e.resetAt, prefs.rateLimitedUntil.value))
    } catch (e: GitHubException.BadToken) {
      stopped = true
      fail(app, e.message, retry = true)
    } catch (e: GitHubException.NotFound) {
      answered(daily)
      fail(app, e.message, retry = false)
    } catch (e: GitHubException) {
      fail(app, e.message, retry = true)
    } catch (e: Exception) {
      fail(app, "GitHub's answer could not be read", retry = true)
    }
  }

  private fun answered(daily: Boolean) {
    if (daily) prefs.setLastCheckAt(now())
  }

  private suspend fun fail(app: TrackedApp, message: String?, retry: Boolean) {
    repository.update(app.id) { it.copy(error = message ?: "The check failed", needsCheck = retry) }
  }

  private companion object {
    const val PARALLEL = 4
  }
}

/** This app with the newest fitting release of [releases] filled in. */
fun TrackedApp.withReleases(releases: List<ReleaseDto>, picker: AssetPicker, now: Long): TrackedApp {
  val pattern = assetPattern ?: picker.suggestPattern(releases, includePrereleases, listOf(name, repoName))
  val pick = picker.pick(releases, pattern, includePrereleases)
  val release = pick?.release
  val asset = pick?.asset
  return copy(
    assetPattern = pattern,
    latestTag = release?.tag,
    latestName = release?.name?.takeIf { it.isNotBlank() },
    latestNotes = release?.body.orEmpty(),
    latestPublishedAt = release?.publishedAt,
    latestUrl = release?.url,
    assetName = asset?.name,
    assetUrl = asset?.url,
    assetSize = asset?.size ?: 0,
    assetSha256 = asset?.sha256,
    checkedAt = now,
    error = null,
    needsCheck = false,
  )
}
