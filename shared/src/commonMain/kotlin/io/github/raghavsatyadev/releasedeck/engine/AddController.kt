package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.data.DeckRepository
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.VersionSource
import io.github.raghavsatyadev.releasedeck.platform.DeckPlatform
import kotlin.uuid.ExperimentalUuidApi
import kotlin.uuid.Uuid
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The list of installed apps that are not followed yet. */
class AddController(
  private val repository: DeckRepository,
  private val platform: DeckPlatform,
  private val engine: DeckEngine,
  private val scope: CoroutineScope,
  private val now: () -> Long,
) {
  private val _state = MutableStateFlow(AddState())
  val state: StateFlow<AddState> = _state.asStateFlow()

  fun load() {
    _state.value = AddState()
    scope.launch {
      val followed = repository.all()
      val ids = followed.mapTo(mutableSetOf()) { it.id }
      val names = followed.mapNotNullTo(mutableSetOf()) { it.registryName?.lowercase() }
      // Followed without an installed program, as from the catalog; do not offer it a second time.
      val unlinked = followed.filter { it.registryName == null }.mapTo(mutableSetOf()) { it.repo.lowercase() }
      val found =
        platform
          .installedApps()
          .filter { it.id !in ids && VersionText.withoutVersion(it.name).lowercase() !in names }
          .map { app ->
            val repo = KnownApps.repo(app, platform.isDesktop)
            FoundApp(app, repo, if (repo == null && !platform.isDesktop) KnownApps.guess(app) else null)
          }
          .filterNot { platform.isDesktop && it.repo?.lowercase() in unlinked }
          .sortedBy { it.app.name.lowercase() }
      val taken = (followed.map { it.repo } + found.mapNotNull { it.repo }).mapTo(mutableSetOf()) { it.lowercase() }
      // On Android the package name is the id, so a followed package must not be added again.
      val catalog =
        KnownApps.suiteCatalog(platform.isDesktop).filter {
          it.repo.lowercase() !in taken && (platform.isDesktop || it.androidPackage !in ids)
        }
      _state.update { it.copy(loading = false, found = found, suite = catalog) }
    }
  }

  fun search(text: String) = _state.update { it.copy(query = text) }

  /** Follows every app with a certain repository, then checks just those once. */
  fun addMatched(onDone: () -> Unit) {
    val found = _state.value.matched
    if (found.isEmpty() || _state.value.adding) return
    _state.update { it.copy(adding = true) }
    scope.launch {
      val added = found.map { newApp(it.app, it.repo.orEmpty(), platform.isDesktop, now()) }
      added.forEach { repository.save(it) }
      onDone()
      engine.checkNew(added.mapTo(mutableSetOf()) { it.id })
    }
  }
}

/** A followed app before its first check. */
@OptIn(ExperimentalUuidApi::class)
internal fun newApp(
  app: InstalledApp?,
  repo: String,
  isDesktop: Boolean,
  now: Long,
  /** The Android package of an app that is not installed yet. */
  androidPackage: String? = null,
): TrackedApp =
  TrackedApp(
    id = (if (isDesktop) null else app?.id ?: androidPackage) ?: Uuid.random().toString(),
    name = app?.name?.let { if (isDesktop) VersionText.withoutVersion(it) else it } ?: repo.substringAfter('/'),
    repo = repo,
    source =
      when {
        app == null -> VersionSource.RELEASE
        isDesktop -> VersionSource.REGISTRY
        else -> VersionSource.ANDROID
      },
    registryName = if (isDesktop) app?.name?.let(VersionText::withoutVersion) else null,
    installedVersion = app?.version,
    needsCheck = true,
    addedAt = now,
  )
