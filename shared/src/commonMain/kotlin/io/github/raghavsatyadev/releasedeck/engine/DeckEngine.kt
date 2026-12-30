package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.data.DeckPrefs
import io.github.raghavsatyadev.releasedeck.data.DeckRepository
import io.github.raghavsatyadev.releasedeck.data.StorageUnavailableException
import io.github.raghavsatyadev.releasedeck.github.GitHubApi
import io.github.raghavsatyadev.releasedeck.github.GitHubException
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.platform.DeckPlatform
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.receiveAsFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex

/**
 * Lives as long as the process. Only a tap, [checkIfDue] and [checkInBackground] reach the
 * network; [start] and [refreshInstalled] only read this device.
 */
class DeckEngine(
  private val prefs: DeckPrefs,
  private val repository: DeckRepository,
  private val platform: DeckPlatform,
  private val github: GitHubApi,
  private val runner: CheckRunner,
  private val queue: UpdateQueue,
  private val versions: InstalledVersions,
  private val scope: CoroutineScope,
  private val now: () -> Long,
) {
  private data class Stored(
    val apps: List<TrackedApp>? = null,
    val hasToken: Boolean = false,
    val savingToken: Boolean = false,
    val tokenError: String? = null,
    val error: String? = null,
  )

  private data class Gate(val developer: Boolean, val lastCheckAt: Long, val limitedUntil: Long, val progress: Pair<Int, Int>?)

  private val stored = MutableStateFlow(Stored())
  private val checking = Mutex()
  private var reading: Job? = null
  private var lastAutoTry = 0L

  private val _messages = Channel<String>(Channel.BUFFERED)
  /** One-line news for the snackbar. */
  val messages: Flow<String> = _messages.receiveAsFlow()

  private val gate =
    combine(prefs.developer, prefs.lastCheckAt, prefs.rateLimitedUntil, runner.progress, ::Gate)

  private val clock = flow {
    while (true) {
      emit(now())
      delay(TICK_MS)
    }
  }

  val state: StateFlow<DeckState> =
    combine(stored, queue.jobs, queue.needsPermission, gate, clock) { stored, jobs, ask, gate, time ->
        val apps = stored.apps.orEmpty()
        val at = maxOf(time, now())
        DeckState(
          loaded = stored.apps != null,
          storageError = stored.error,
          apps = apps,
          jobs = jobs,
          check =
            gate.progress?.let { CheckState.Running(it.first, it.second) }
              ?: CheckGate.state(at, gate.lastCheckAt, gate.limitedUntil, apps.count { it.needsCheck }, gate.developer),
          lastCheckAt = gate.lastCheckAt,
          now = at,
          developer = gate.developer,
          hasToken = stored.hasToken,
          savingToken = stored.savingToken,
          tokenError = stored.tokenError,
          askInstallPermission = ask,
        )
      }
      .stateIn(scope, SharingStarted.WhileSubscribed(5_000), DeckState())

  fun start() {
    queue.start { updated ->
      stored.update { current ->
        current.apps?.let { list ->
          current.copy(apps = list.map { if (it.id == updated.id) updated else it })
        } ?: current
      }
    }
    open()
  }

  /** Reads the saved list; also the retry after a storage error. */
  fun open() {
    if (reading?.isActive == true) return
    // A clock that was set back must not lock the button for longer than a day.
    if (prefs.lastCheckAt.value > now()) prefs.setLastCheckAt(now())
    if (prefs.rateLimitedUntil.value > now() + MAX_LIMIT_MS) prefs.setRateLimitedUntil(0)
    reading =
      scope.launch {
        try {
          val hasToken = repository.token() != null
          stored.value = Stored(hasToken = hasToken)
          launch { readInstalled() }
          repository.apps().collect { apps -> stored.value = stored.value.copy(apps = apps, error = null) }
        } catch (e: StorageUnavailableException) {
          stored.value = Stored(error = e.message)
        }
      }
  }

  /** Called whenever the window or activity is in front again. */
  fun refreshInstalled() {
    queue.resume()
    if (stored.value.apps != null) scope.launch { readInstalled() }
  }

  private suspend fun readInstalled() = queue.clearFinished(versions.refreshAll())

  /** The "Check updates" button. */
  fun check() {
    scope.launch {
      if (!checking.tryLock()) return@launch
      try {
        val saved = repository.all()
        if (saved.isEmpty()) return@launch
        val gate =
          CheckGate.state(
            now(), prefs.lastCheckAt.value, prefs.rateLimitedUntil.value, saved.count { it.needsCheck }, prefs.developer.value,
          )
        when (gate) {
          CheckState.Ready -> {
            repository.markAllForCheck()
            runner.run(repository.all(), daily = true)
          }
          is CheckState.RetryFailed -> runner.run(saved.filter { it.needsCheck }, daily = false)
          else -> return@launch
        }
        report()
      } finally {
        checking.unlock()
      }
    }
  }

  /** The automatic check while the app is open. Stays quiet unless it finds updates; the check card shows a failure. */
  suspend fun checkIfDue() {
    val ran = autoCheck() ?: return
    if (ran.updates.isNotEmpty()) report()
  }

  /** The same check while the app is closed: returns only the updates it did not know before. */
  suspend fun checkInBackground(): List<TrackedApp> = autoCheck()?.fresh.orEmpty()

  private class AutoCheck(val updates: List<TrackedApp>, val fresh: List<TrackedApp>)

  /** Null when no check was due. */
  private suspend fun autoCheck(): AutoCheck? {
    if (!prefs.autoCheck.value || !checking.tryLock()) return null
    try {
      val at = now()
      if (!CheckGate.autoDue(at, prefs.lastCheckAt.value, prefs.rateLimitedUntil.value, repository.all().map { it.checkedAt })) return null
      // Without a connection the daily check stays unused, so space out the attempts.
      if (at - lastAutoTry in 0 until AUTO_RETRY_MS) return null
      lastAutoTry = at
      readInstalled()
      val known = updates().associate { it.id to it.latestTag }
      repository.markAllForCheck()
      runner.run(repository.all(), daily = true)
      val updates = updates()
      return AutoCheck(updates, updates.filter { known[it.id] != it.latestTag })
    } catch (_: StorageUnavailableException) {
      // Home already shows the storage error.
      return null
    } finally {
      checking.unlock()
    }
  }

  private suspend fun updates() = repository.all().filter { it.status() == AppStatus.UPDATE }

  private suspend fun report() {
    val apps = repository.all()
    val updates = apps.count { it.status() == AppStatus.UPDATE }
    val failed = apps.count { it.needsCheck }
    say(
      when {
        failed == apps.size -> apps.firstNotNullOfOrNull { it.error } ?: "GitHub did not answer"
        failed > 0 -> "$failed of ${apps.size} apps could not be checked"
        updates == 0 -> "Everything is up to date"
        updates == 1 -> "1 update found"
        else -> "$updates updates found"
      }
    )
  }

  /** The one check a newly added app gets; it does not use the daily check. */
  suspend fun checkNew(ids: Set<String>) {
    checking.lock()
    try {
      runner.run(repository.all().filter { it.id in ids }, daily = false)
    } finally {
      checking.unlock()
    }
  }

  fun update(id: String) = queue.add(listOf(id))

  fun updateAll() = queue.add(state.value.updatable.map { it.id })

  fun cancel(id: String) = queue.cancel(id)

  fun dismissJob(id: String) = queue.clear(id)

  fun allowInstalls() = platform.requestInstallPermission()

  fun dropWaiting() = queue.dropWaiting()

  fun skip(id: String) = change(id) { it.copy(skippedTag = it.latestTag) }

  fun unskip(id: String) = change(id) { it.copy(skippedTag = null) }

  fun markInstalled(id: String) {
    queue.clear(id)
    change(id) { it.copy(installedTag = it.latestTag, skippedTag = null) }
  }

  fun remove(id: String) {
    queue.cancel(id)
    scope.launch { repository.delete(id) }
  }

  fun setToken(token: String?) {
    scope.launch {
      val trimmed = token?.trim()?.takeIf { it.isNotEmpty() }
      if (trimmed == null) {
        try {
          repository.setToken(null)
        } catch (e: StorageUnavailableException) {
          say(e.message ?: "The token could not be removed")
          return@launch
        }
        prefs.setRateLimitedUntil(0)
        stored.update { it.copy(hasToken = false, savingToken = false, tokenError = null) }
        say("Token removed")
        return@launch
      }
      if (stored.value.savingToken) return@launch
      stored.update { it.copy(savingToken = true, tokenError = null) }
      try {
        github.verifyToken(trimmed)
      } catch (e: GitHubException) {
        val msg =
          when (e) {
            is GitHubException.BadToken -> "GitHub rejected this token. Check that it was copied completely and hasn't expired"
            is GitHubException.Offline -> "Could not reach GitHub to verify the token"
            else -> e.message ?: "Could not verify the token with GitHub"
          }
        stored.update { it.copy(savingToken = false, tokenError = msg) }
        return@launch
      }
      try {
        repository.setToken(trimmed)
      } catch (e: StorageUnavailableException) {
        stored.update { it.copy(savingToken = false, tokenError = e.message ?: "The token could not be saved") }
        return@launch
      }
      // The new account has its own hourly limit.
      prefs.setRateLimitedUntil(0)
      stored.update { it.copy(hasToken = repository.token() != null, savingToken = false, tokenError = null) }
      say("Token verified and saved")
    }
  }

  fun openUrl(url: String) = platform.openUrl(url)

  fun say(message: String) {
    _messages.trySend(message)
  }

  private fun change(id: String, block: (TrackedApp) -> TrackedApp) {
    scope.launch { repository.update(id, block) }
  }

  private companion object {
    const val TICK_MS = 20_000L
    const val AUTO_RETRY_MS = 60 * 60 * 1000L
    const val MAX_LIMIT_MS = 2 * 60 * 60 * 1000L
  }
}
