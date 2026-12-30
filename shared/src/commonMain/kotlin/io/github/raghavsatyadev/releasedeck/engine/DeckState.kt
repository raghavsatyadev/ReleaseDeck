package io.github.raghavsatyadev.releasedeck.engine

import androidx.compose.runtime.Immutable
import io.github.raghavsatyadev.releasedeck.github.AssetDto
import io.github.raghavsatyadev.releasedeck.github.ReleaseDto
import io.github.raghavsatyadev.releasedeck.github.RepoDto
import io.github.raghavsatyadev.releasedeck.github.parseRepo
import io.github.raghavsatyadev.releasedeck.model.InstallMode
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.VersionSource

/** One app's update in progress, or how it ended. */
@Immutable
sealed interface UpdateJob {
  data object Queued : UpdateJob

  /** [progress] is 0..1, or null while the size is unknown. */
  data class Downloading(val progress: Float?) : UpdateJob

  data object WaitingToInstall : UpdateJob

  data object Verifying : UpdateJob

  data object WaitingForUser : UpdateJob

  data object Installing : UpdateJob

  data class Failed(val reason: String) : UpdateJob

  /** Finished, but the user should know something. */
  data class Note(val text: String) : UpdateJob

  val running: Boolean
    get() = this !is Failed && this !is Note
}

@Immutable
data class DeckState(
  val loaded: Boolean = false,
  val storageError: String? = null,
  val apps: List<TrackedApp> = emptyList(),
  val jobs: Map<String, UpdateJob> = emptyMap(),
  val check: CheckState = CheckState.Ready,
  val lastCheckAt: Long = 0,
  val now: Long = 0,
  val developer: Boolean = false,
  val hasToken: Boolean = false,
  val savingToken: Boolean = false,
  val tokenError: String? = null,
  /** Android has not allowed ReleaseDeck to install apps yet, and an update is waiting for it. */
  val askInstallPermission: Boolean = false,
) {
  fun app(id: String): TrackedApp? = apps.firstOrNull { it.id == id }

  /** What "Update all" would install. */
  val updatable: List<TrackedApp>
    get() = apps.filter { it.status() == AppStatus.UPDATE && jobs[it.id]?.running != true }
}

/** An installed app with its [repo] when that is certain, or a [guess] the user must confirm. */
@Immutable data class FoundApp(val app: InstalledApp, val repo: String?, val guess: String? = null)

@Immutable
data class AddState(
  val loading: Boolean = true,
  val query: String = "",
  val found: List<FoundApp> = emptyList(),
  /** Catalog apps that are neither followed nor found on this device. */
  val suite: List<SuiteApp> = emptyList(),
  val adding: Boolean = false,
) {
  private val visible: List<FoundApp>
    get() = found.filter { query.isBlank() || it.app.name.contains(query.trim(), true) || it.app.id.contains(query.trim(), true) }

  val matched: List<FoundApp>
    get() = visible.filter { it.repo != null }

  val others: List<FoundApp>
    get() = visible.filter { it.repo == null }

  val catalog: List<SuiteApp>
    get() {
      val text = query.trim()
      return suite.filter { it.name.contains(text, true) || it.repo.contains(text, true) || it.subtitle.contains(text, true) }
    }
}

/** The form that links one app to a repository. */
@Immutable
data class SetupState(
  /** Set while editing an app that is followed already. */
  val editing: TrackedApp? = null,
  val installed: InstalledApp? = null,
  /** Set when the form was opened from the catalog. */
  val suite: SuiteApp? = null,
  val name: String = "",
  val repoText: String = "",
  val loading: Boolean = false,
  val error: String? = null,
  /** The repository [releases] came from. */
  val loadedRepo: String? = null,
  val releases: List<ReleaseDto> = emptyList(),
  val searching: Boolean = false,
  val results: List<RepoDto>? = null,
  val includePrereleases: Boolean = false,
  val pattern: String? = null,
  /** The newest release with the chosen file. */
  val release: ReleaseDto? = null,
  /** One of each kind of file that can be installed here. */
  val files: List<AssetDto> = emptyList(),
  val source: VersionSource = VersionSource.RELEASE,
  val installMode: InstallMode = InstallMode.RUN,
  val targetDir: String? = null,
  val installArgs: String = "",
  val saving: Boolean = false,
) {
  val chosenFile: AssetDto?
    get() = pattern?.let { p -> files.firstOrNull { VersionText.matches(p, it.name) } }

  val needsFolder: Boolean
    get() = installMode != InstallMode.RUN

  val canSave: Boolean
    get() =
      !saving && !loading && repoReady && name.isNotBlank() &&
        (chosenFile != null || files.isEmpty()) && (!needsFolder || targetDir != null)

  /** The typed repository is the one the releases (or the followed app) came from. */
  val repoReady: Boolean
    get() = parseRepo(repoText)?.equals(loadedRepo ?: editing?.repo, ignoreCase = true) == true
}
