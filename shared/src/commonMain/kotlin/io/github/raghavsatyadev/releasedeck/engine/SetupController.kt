package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.data.DeckRepository
import io.github.raghavsatyadev.releasedeck.github.AssetDto
import io.github.raghavsatyadev.releasedeck.github.GitHubApi
import io.github.raghavsatyadev.releasedeck.github.GitHubException
import io.github.raghavsatyadev.releasedeck.github.parseRepo
import io.github.raghavsatyadev.releasedeck.model.InstallMode
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.VersionSource
import io.github.raghavsatyadev.releasedeck.platform.DeckPlatform
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** The form that links an app to a repository and picks the file to follow. */
class SetupController(
  private val repository: DeckRepository,
  private val github: GitHubApi,
  private val picker: AssetPicker,
  private val versions: InstalledVersions,
  private val platform: DeckPlatform,
  private val scope: CoroutineScope,
  private val now: () -> Long,
) {
  private val _state = MutableStateFlow(SetupState())
  val state: StateFlow<SetupState> = _state.asStateFlow()
  private var request: Job? = null

  /** [found] is null for something that is not in Windows' program list. */
  fun begin(found: FoundApp?) {
    request?.cancel()
    val app = found?.app
    _state.value =
      SetupState(
        installed = app,
        name = app?.name?.let { if (platform.isDesktop) VersionText.withoutVersion(it) else it }.orEmpty(),
        repoText = found?.repo ?: found?.guess.orEmpty(),
        source =
          when {
            app == null -> VersionSource.RELEASE
            platform.isDesktop -> VersionSource.REGISTRY
            else -> VersionSource.ANDROID
          },
        targetDir = app?.folder,
      )
  }

  /** A catalog app, which need not be installed yet. Its releases are read right away. */
  fun beginSuite(app: SuiteApp) {
    request?.cancel()
    _state.value =
      SetupState(
        suite = app,
        name = app.name,
        repoText = app.repo,
        source = if (platform.isDesktop) VersionSource.RELEASE else VersionSource.ANDROID,
      )
    findReleases()
  }

  fun edit(app: TrackedApp) {
    request?.cancel()
    _state.value =
      SetupState(
        editing = app,
        name = app.name,
        repoText = app.repo,
        includePrereleases = app.includePrereleases,
        pattern = app.assetPattern,
        source = app.source,
        installMode = app.installMode,
        targetDir = app.targetDir,
        installArgs = app.installArgs,
      )
  }

  fun setName(name: String) = _state.update { it.copy(name = name) }

  fun setRepoText(text: String) = _state.update { it.copy(repoText = text, error = null) }

  fun setSource(source: VersionSource) = _state.update { it.copy(source = source) }

  fun setInstallMode(mode: InstallMode) = _state.update { it.copy(installMode = mode) }

  fun setInstallArgs(args: String) = _state.update { it.copy(installArgs = args) }

  fun choose(repo: String) {
    _state.update { it.copy(repoText = repo, results = null) }
    findReleases()
  }

  fun pickFolder() {
    scope.launch { platform.pickFolder()?.let { folder -> _state.update { it.copy(targetDir = folder) } } }
  }

  fun findReleases() {
    val repo = parseRepo(_state.value.repoText)
    if (repo == null) {
      _state.update { it.copy(error = "Enter a GitHub link or owner/name") }
      return
    }
    ask(started = { it.copy(loading = true, error = null, results = null) }, ended = { it.copy(loading = false) }) {
      val releases = github.releases(repo, repository.token())
      _state.update { old ->
        val name = old.name.ifBlank { repo.substringAfter('/') }
        val keep = old.pattern?.takeIf { p -> releases.any { r -> r.assets.any { VersionText.matches(p, it.name) } } }
        val next = old.copy(name = name, repoText = repo, loadedRepo = repo, releases = releases, pattern = keep)
        fit(if (old.editing == null) next.copy(source = sourceFor(next)) else next, newFile = keep == null)
      }
    }
  }

  fun search() {
    val current = _state.value
    val query = current.name.ifBlank { current.repoText }.trim()
    if (query.isEmpty()) return
    ask(started = { it.copy(searching = true, error = null, results = null) }, ended = { it.copy(searching = false) }) {
      val results = github.searchRepos(query, repository.token())
      _state.update { it.copy(results = results) }
    }
  }

  fun setPrereleases(on: Boolean) = _state.update { fit(it.copy(includePrereleases = on), newFile = false) }

  fun chooseFile(file: AssetDto) {
    _state.update { old ->
      val tag = old.releases.firstOrNull { file in it.assets }?.tag.orEmpty()
      fit(old.copy(pattern = VersionText.pattern(file.name, tag)), newFile = false).withModeFor(file)
    }
  }

  fun save(onDone: (TrackedApp) -> Unit) {
    val form = _state.value
    val repo = form.loadedRepo ?: form.editing?.repo ?: return
    if (form.saving) return
    _state.update { it.copy(saving = true) }
    scope.launch {
      // The catalog's package only fits while the form still points at the catalog's repository.
      val androidPackage = form.suite?.takeIf { it.repo.equals(repo, ignoreCase = true) }?.androidPackage
      val base = form.editing ?: newApp(form.installed, repo, platform.isDesktop, now(), androidPackage)
      val installed = if (form.loadedRepo == repo) versions.releaseTag(base, form.releases) else null
      val change = { app: TrackedApp ->
        val moved = app.source != form.source || app.repo != repo
        val edited =
          app.copy(
            name = form.name.trim(),
            repo = repo,
            source = form.source,
            assetPattern = form.pattern,
            includePrereleases = form.includePrereleases,
            installMode = form.installMode,
            targetDir = form.targetDir.takeIf { form.needsFolder },
            installArgs = form.installArgs.trim(),
            installedTag = installed ?: app.installedTag.takeUnless { moved },
            skippedTag = app.skippedTag.takeUnless { moved },
          )
        // Without freshly loaded releases the saved ones stay.
        // A pre-release choice saved without them needs a new check.
        if (form.loadedRepo == repo) edited.withReleases(form.releases, picker, now())
        else edited.copy(needsCheck = app.needsCheck || app.includePrereleases != form.includePrereleases)
      }
      val saved =
        if (form.editing != null) repository.update(base.id, change)
        else change(base).also { repository.save(it) }
      val versioned = saved?.let { withInstalledVersion(it) }
      _state.update { it.copy(saving = false) }
      if (versioned != null) onDone(versioned)
    }
  }

  private suspend fun withInstalledVersion(app: TrackedApp): TrackedApp? {
    val version = if (app.source == VersionSource.RELEASE) null else platform.installedVersion(app)
    return repository.update(app.id) { it.copy(installedVersion = version) }
  }

  /** Windows' version number is only useful when it is one of the release versions. */
  private fun sourceFor(form: SetupState): VersionSource {
    if (!platform.isDesktop) return VersionSource.ANDROID
    val installed = form.installed?.version ?: return VersionSource.RELEASE
    val known = form.releases.isEmpty() || form.releases.any { VersionText.compare(it.tag, installed) == 0 }
    // An old install may be older than the 15 releases GitHub sent; same shape is good enough then.
    val sameShape = form.releases.firstOrNull()?.let { newest ->
      val tag = VersionText.extract(newest.tag).orEmpty()
      tag.substringBefore('.') == installed.substringBefore('.') ||
        tag.count { it == '.' } == installed.count { it == '.' }
    } == true
    return if (known || sameShape) VersionSource.REGISTRY else VersionSource.RELEASE
  }

  /** Fills in the release and the files for the current choices. */
  private fun fit(form: SetupState, newFile: Boolean): SetupState {
    if (form.loadedRepo == null) return form
    val names = listOf(form.name, form.loadedRepo.substringAfter('/'))
    val pattern = form.pattern ?: picker.suggestPattern(form.releases, form.includePrereleases, names)
    val files = picker.choices(form.releases, form.includePrereleases)
    val next =
      form.copy(
        pattern = pattern,
        files = files,
        release = picker.pick(form.releases, pattern, form.includePrereleases)?.release,
      )
    return next.chosenFile?.takeIf { newFile }?.let { next.withModeFor(it) } ?: next
  }

  private fun SetupState.withModeFor(file: AssetDto): SetupState {
    if (!platform.isDesktop) return this
    val name = file.name.lowercase()
    return copy(
      installMode =
        when {
          name.endsWith(".zip") -> InstallMode.EXTRACT
          name.endsWith(".exe") && "portable" in name -> InstallMode.COPY
          else -> InstallMode.RUN
        }
    )
  }

  private fun ask(started: (SetupState) -> SetupState, ended: (SetupState) -> SetupState, block: suspend () -> Unit) {
    request?.cancel()
    _state.update { started(it.copy(loading = false, searching = false)) }
    request =
      scope.launch {
        try {
          block()
          _state.update(ended)
        } catch (e: CancellationException) {
          throw e
        } catch (e: Exception) {
          val reason = (e as? GitHubException)?.message ?: "GitHub's answer could not be read"
          _state.update { ended(it).copy(error = reason) }
        }
      }
  }
}
