package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.data.DeckRepository
import io.github.raghavsatyadev.releasedeck.github.ReleaseDto
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.VersionSource
import io.github.raghavsatyadev.releasedeck.platform.DeckPlatform
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock

/** Keeps the saved versions in step with what is installed. Local reads only, no network. */
class InstalledVersions(private val repository: DeckRepository, private val platform: DeckPlatform) {
  // A re-read on resume must not overwrite the version an update has just installed.
  private val lock = Mutex()

  /** Returns the ids whose version changed outside ReleaseDeck. */
  suspend fun refreshAll(): Set<String> =
    lock.withLock {
      repository.all().filter { it.source != VersionSource.RELEASE }.mapNotNullTo(mutableSetOf()) { app ->
        val version = platform.installedVersion(app)
        if (version == app.installedVersion) return@mapNotNullTo null
        repository.update(app.id) { it.copy(installedVersion = version, installedTag = null) }
        app.id
      }
    }

  /**
   * The release [app] was installed from, found by its file's checksum. Some apps report a version that
   * has nothing to do with their release tags. Null when the version fits the tags or no file matches.
   */
  suspend fun releaseTag(app: TrackedApp, releases: List<ReleaseDto>): String? {
    val version = app.installedVersion ?: return null
    if (releases.any { VersionText.compare(it.tag, version) == 0 }) return null
    if (releases.none { release -> release.assets.any { it.sha256 != null } }) return null
    val installed = platform.installedSha256(app) ?: return null
    return releases
      .firstOrNull { release -> release.assets.any { it.sha256.equals(installed, ignoreCase = true) } }
      ?.tag
  }

  /** [app]'s newest release is on the device now. */
  suspend fun installed(app: TrackedApp): TrackedApp? =
    lock.withLock {
      val version = if (app.source == VersionSource.RELEASE) null else platform.installedVersion(app)
      repository.update(app.id) {
        it.copy(installedTag = app.latestTag, installedVersion = version, skippedTag = null)
      }
    }
}
