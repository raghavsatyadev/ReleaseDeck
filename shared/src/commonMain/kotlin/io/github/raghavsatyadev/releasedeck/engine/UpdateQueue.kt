package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.data.DeckRepository
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.platform.DeckPlatform
import io.github.raghavsatyadev.releasedeck.platform.InstallPhase
import io.github.raghavsatyadev.releasedeck.platform.InstallResult
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import kotlin.concurrent.Volatile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.getAndUpdate
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

/**
 * Downloads apps one by one and installs downloaded apps one by one in parallel;
 * ReleaseDeck itself goes last.
 */
class UpdateQueue(
  private val repository: DeckRepository,
  private val versions: InstalledVersions,
  private val platform: DeckPlatform,
  private val downloader: Downloader,
  private val scope: CoroutineScope,
) {
  private class PendingInstall(val app: TrackedApp, val path: String)

  val jobs = MutableStateFlow<Map<String, UpdateJob>>(emptyMap())
  /** Updates wait until the user allows ReleaseDeck to install apps. */
  val needsPermission = MutableStateFlow(false)

  private val downloadWake = Channel<Unit>(Channel.CONFLATED)
  private val installWake = Channel<Unit>(Channel.CONFLATED)
  private val ready = MutableStateFlow<Map<String, PendingInstall>>(emptyMap())
  @Volatile private var activeDownload: Pair<String, Job>? = null
  @Volatile private var activeInstall: Pair<String, Job>? = null
  @Volatile private var onInstalled: (TrackedApp) -> Unit = {}

  fun start(onInstalled: (TrackedApp) -> Unit = {}) {
    this.onInstalled = onInstalled
    scope.launch {
      for (signal in downloadWake) {
        while (true) {
          val id = nextDownload() ?: break
          if (!platform.canInstall()) {
            needsPermission.value = true
            break
          }
          val job = scope.launch(start = CoroutineStart.LAZY) { downloadOne(id) }
          activeDownload = id to job
          job.join()
          activeDownload = null
          // Covers a cancel that came before the job had started.
          val state = jobs.value[id]
          if (state == UpdateJob.Queued || state is UpdateJob.Downloading) clear(id)
          // Unblocks self-update if this was the last non-self app.
          installWake.trySend(Unit)
        }
      }
    }
    scope.launch {
      for (signal in installWake) {
        while (true) {
          val id = nextInstallId() ?: break
          if (!platform.canInstall()) {
            needsPermission.value = true
            break
          }
          val pending = ready.getAndUpdate { it - id }[id] ?: continue
          val job = scope.launch(start = CoroutineStart.LAZY) { installOne(pending) }
          activeInstall = id to job
          job.join()
          activeInstall = null
          if (jobs.value[id]?.running == true) clear(id)
        }
      }
    }
  }

  fun add(ids: List<String>) {
    jobs.update { all -> all + ids.filter { all[it]?.running != true }.associateWith { UpdateJob.Queued } }
    downloadWake.trySend(Unit)
  }

  fun cancel(id: String) {
    val dl = activeDownload
    if (dl?.first == id) dl.second.cancel()
    val inst = activeInstall
    if (inst?.first == id) inst.second.cancel()
    ready.getAndUpdate { it - id }[id]?.let { platform.deleteDownload(it.path) }
    if (dl?.first != id && inst?.first != id) clear(id)
    installWake.trySend(Unit)
  }

  /** Called when the app is in front again. */
  fun resume() {
    if (needsPermission.value && platform.canInstall()) {
      needsPermission.value = false
      downloadWake.trySend(Unit)
      installWake.trySend(Unit)
    }
  }

  fun dropWaiting() {
    needsPermission.value = false
    val dropped = ready.getAndUpdate { emptyMap() }
    dropped.values.forEach { platform.deleteDownload(it.path) }
    jobs.update { all -> all.filterValues { it != UpdateJob.Queued && it != UpdateJob.WaitingToInstall } }
  }

  fun clearFinished(ids: Set<String>) {
    jobs.update { all -> all.filterNot { (id, job) -> id in ids && !job.running } }
  }

  fun clear(id: String) {
    jobs.update { it - id }
  }

  private fun nextDownload(): String? {
    val waiting = jobs.value.filterValues { it == UpdateJob.Queued }.keys
    return waiting.firstOrNull { it != platform.selfId } ?: waiting.firstOrNull()
  }

  private fun nextInstallId(): String? {
    val waiting = ready.value.keys
    if (waiting.isEmpty()) return null
    val other = waiting.firstOrNull { it != platform.selfId }
    if (other != null) return other
    // Self-update waits until every other queued or downloading app is done.
    val otherPending =
      jobs.value.any { (id, job) ->
        id != platform.selfId && (job == UpdateJob.Queued || job is UpdateJob.Downloading)
      }
    return if (otherPending) null else waiting.firstOrNull()
  }

  private fun claim(id: String, expected: UpdateJob, next: UpdateJob): Boolean {
    var claimed = false
    jobs.update { all ->
      if (all[id] == expected) {
        claimed = true
        all + (id to next)
      } else {
        claimed = false
        all
      }
    }
    return claimed
  }

  private fun show(id: String, job: UpdateJob) = jobs.update { it + (id to job) }

  private suspend fun downloadOne(id: String) {
    if (!claim(id, UpdateJob.Queued, UpdateJob.Downloading(null))) return
    var path: String? = null
    var handedOff = false
    try {
      val app = repository.app(id) ?: return clear(id)
      val file = app.assetName ?: return show(id, UpdateJob.Failed("This release has no file to install"))
      path = platform.downloadPath(app, file)
      if (!download(app, path)) return
      currentCoroutineContext().ensureActive()
      val pending = PendingInstall(app, path)
      show(id, UpdateJob.WaitingToInstall)
      ready.update { it + (id to pending) }
      handedOff = true
      if (!currentCoroutineContext().isActive) {
        ready.getAndUpdate { it - id }[id]?.let { platform.deleteDownload(it.path) }
        clear(id)
        return
      }
      installWake.trySend(Unit)
    } catch (e: CancellationException) {
      clear(id)
      throw e
    } catch (e: Exception) {
      DiagnosticsManager.recordNonFatal("Update", "Download of $id failed", e)
      show(id, UpdateJob.Failed("The update stopped with an error. Try again"))
    } finally {
      if (!handedOff) path?.let(platform::deleteDownload)
    }
  }

  private suspend fun installOne(pending: PendingInstall) {
    val id = pending.app.id
    try {
      if (jobs.value[id] != UpdateJob.WaitingToInstall) return
      val result =
        platform.install(pending.app, pending.path) { phase ->
          show(
            id,
            when (phase) {
              InstallPhase.VERIFYING -> UpdateJob.Verifying
              InstallPhase.WAITING_FOR_USER -> UpdateJob.WaitingForUser
              InstallPhase.INSTALLING -> UpdateJob.Installing
            },
          )
        }
      finish(pending.app, result)
    } catch (e: CancellationException) {
      clear(id)
      throw e
    } catch (e: Exception) {
      DiagnosticsManager.recordNonFatal("Update", "Install of $id failed", e)
      show(id, UpdateJob.Failed("The update stopped with an error. Try again"))
    } finally {
      platform.deleteDownload(pending.path)
    }
  }

  private suspend fun download(app: TrackedApp, path: String): Boolean {
    val context = currentCoroutineContext()
    var shown = -1
    try {
      downloader.download(app, path) { progress ->
        context.ensureActive()
        val percent = progress?.let { (it * 100).toInt() } ?: -1
        if (percent != shown) {
          shown = percent
          show(app.id, UpdateJob.Downloading(progress))
        }
      }
      return true
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      context.ensureActive()
      DiagnosticsManager.recordNonFatal("Download", "Download for ${app.id} failed", e)
      val reason =
        if (e.message?.contains("checksum") == true) "The file does not match GitHub's checksum, so nothing was installed"
        else "The download failed. Check your connection and the free space"
      show(app.id, UpdateJob.Failed(reason))
      return false
    }
  }

  private suspend fun finish(app: TrackedApp, result: InstallResult) {
    when (result) {
      InstallResult.Installed,
      InstallResult.SameVersion -> {
        versions.installed(app)?.let(onInstalled)
        clear(app.id)
      }
      InstallResult.Cancelled -> clear(app.id)
      InstallResult.RestartNeeded -> {
        versions.installed(app)?.let(onInstalled)
        show(app.id, UpdateJob.Note("Restart Windows to finish this update"))
      }
      InstallResult.Unverified ->
        show(app.id, UpdateJob.Note("The installer ran, but the installed version has not changed"))
      is InstallResult.Failed -> show(app.id, UpdateJob.Failed(result.reason))
    }
  }
}
