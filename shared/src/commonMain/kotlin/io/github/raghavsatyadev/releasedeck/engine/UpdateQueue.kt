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
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

/** Downloads and installs one app after another; ReleaseDeck itself goes last. */
class UpdateQueue(
  private val repository: DeckRepository,
  private val versions: InstalledVersions,
  private val platform: DeckPlatform,
  private val downloader: Downloader,
  private val scope: CoroutineScope,
) {
  val jobs = MutableStateFlow<Map<String, UpdateJob>>(emptyMap())
  /** Updates wait until the user allows ReleaseDeck to install apps. */
  val needsPermission = MutableStateFlow(false)

  private val wake = Channel<Unit>(Channel.CONFLATED)
  @Volatile private var current: Pair<String, Job>? = null
  @Volatile private var onInstalled: (TrackedApp) -> Unit = {}

  fun start(onInstalled: (TrackedApp) -> Unit = {}) {
    this.onInstalled = onInstalled
    scope.launch {
      for (signal in wake) {
        while (true) {
          val id = next() ?: break
          if (!platform.canInstall()) {
            needsPermission.value = true
            break
          }
          val job = scope.launch { process(id) }
          current = id to job
          job.join()
          current = null
          // Covers a cancel that came before the job had started.
          if (jobs.value[id]?.running == true) clear(id)
        }
      }
    }
  }

  fun add(ids: List<String>) {
    jobs.update { all -> all + ids.filter { all[it]?.running != true }.associateWith { UpdateJob.Queued } }
    wake.trySend(Unit)
  }

  fun cancel(id: String) {
    val running = current
    if (running?.first == id) running.second.cancel() else clear(id)
  }

  /** Called when the app is in front again. */
  fun resume() {
    if (needsPermission.value && platform.canInstall()) {
      needsPermission.value = false
      wake.trySend(Unit)
    }
  }

  fun dropWaiting() {
    needsPermission.value = false
    jobs.update { all -> all.filterValues { it != UpdateJob.Queued } }
  }

  fun clearFinished(ids: Set<String>) {
    jobs.update { all -> all.filterNot { (id, job) -> id in ids && !job.running } }
  }

  fun clear(id: String) {
    jobs.update { it - id }
  }

  private fun next(): String? {
    val waiting = jobs.value.filterValues { it == UpdateJob.Queued }.keys
    return waiting.firstOrNull { it != platform.selfId } ?: waiting.firstOrNull()
  }

  private fun show(id: String, job: UpdateJob) = jobs.update { it + (id to job) }

  private suspend fun process(id: String) {
    show(id, UpdateJob.Downloading(null))
    var path: String? = null
    try {
      val app = repository.app(id) ?: return clear(id)
      val file = app.assetName ?: return show(id, UpdateJob.Failed("This release has no file to install"))
      path = platform.downloadPath(app, file)
      if (!download(app, path)) return
      val result =
        platform.install(app, path) { phase ->
          show(
            id,
            when (phase) {
              InstallPhase.VERIFYING -> UpdateJob.Verifying
              InstallPhase.WAITING_FOR_USER -> UpdateJob.WaitingForUser
              InstallPhase.INSTALLING -> UpdateJob.Installing
            },
          )
        }
      finish(app, result)
    } catch (e: CancellationException) {
      clear(id)
      throw e
    } catch (e: Exception) {
      DiagnosticsManager.recordNonFatal("Update", "Update of $id failed", e)
      show(id, UpdateJob.Failed("The update stopped with an error. Try again"))
    } finally {
      path?.let(platform::deleteDownload)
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
