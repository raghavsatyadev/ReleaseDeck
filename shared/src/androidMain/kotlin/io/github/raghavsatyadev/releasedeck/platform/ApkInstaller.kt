package io.github.raghavsatyadev.releasedeck.platform

import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageInstaller
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.IntentCompat
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.onTimeout
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.withContext

/** Installs an APK over another app through Android's own installer session. */
class ApkInstaller(private val context: Context, private val foreground: ForegroundActivity) {
  private val installer
    get() = context.packageManager.packageInstaller

  /** [currentVersion] reads the version code of the app now, to notice an install without an answer. */
  suspend fun install(
    packageName: String,
    apk: File,
    currentVersion: () -> Long?,
    onPhase: (InstallPhase) -> Unit,
  ): InstallResult {
    val before = currentVersion()
    val action = "${context.packageName}.INSTALL_RESULT.${UUID.randomUUID()}"
    val answers = Channel<Intent>(Channel.UNLIMITED)
    val receiver =
      object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
          answers.trySend(intent)
        }
      }
    ContextCompat.registerReceiver(context, receiver, IntentFilter(action), ContextCompat.RECEIVER_NOT_EXPORTED)
    var sessionId = -1
    var ended = false
    try {
      sessionId = withContext(Dispatchers.IO) { write(packageName, apk) }
      onPhase(InstallPhase.INSTALLING)
      commit(sessionId, action)
      var result: InstallResult? = null
      while (result == null) {
        val answer = nextAnswer(answers) { currentVersion() != before } ?: return InstallResult.Cancelled
        if (answer === INSTALLED) {
          ended = true
          return InstallResult.Installed
        }
        val status = answer.getIntExtra(PackageInstaller.EXTRA_STATUS, PackageInstaller.STATUS_FAILURE)
        if (status == PackageInstaller.STATUS_PENDING_USER_ACTION) {
          onPhase(InstallPhase.WAITING_FOR_USER)
          val confirm = IntentCompat.getParcelableExtra(answer, Intent.EXTRA_INTENT, Intent::class.java)
          val activity = foreground.resumed.first { it != null }
          if (confirm == null || activity == null) return InstallResult.Failed("Android did not show its install prompt")
          withContext(Dispatchers.Main) { activity.startActivity(confirm) }
          asked = true
        } else {
          ended = true
          result = outcome(status, answer.getStringExtra(PackageInstaller.EXTRA_STATUS_MESSAGE))
        }
      }
      return result
    } catch (e: IOException) {
      DiagnosticsManager.recordNonFatal("Install", "Session for $packageName failed", e)
      return InstallResult.Failed("There is not enough free space, or the file could not be read")
    } finally {
      asked = false
      context.unregisterReceiver(receiver)
      if (!ended && sessionId >= 0) runCatching { installer.abandonSession(sessionId) }
    }
  }

  /** The prompt is open or was left. */
  private var asked = false

  /**
   * Waits for Android. Once the user is back from the prompt an answer must follow; when none does,
   * the prompt was left unanswered. Null then.
   */
  private suspend fun nextAnswer(answers: Channel<Intent>, installed: () -> Boolean): Intent? {
    var idleInFront = 0L
    while (true) {
      val answer = select {
        answers.onReceive { it }
        onTimeout(POLL_MS) { null }
      }
      if (answer != null) return answer
      if (!asked) continue
      if (foreground.resumed.value == null) {
        idleInFront = 0
        continue
      }
      idleInFront += POLL_MS
      if (idleInFront >= LEFT_PROMPT_MS) {
        if (installed()) return INSTALLED
        // A slow install shows progress in the session; wait for that one.
        delay(POLL_MS)
        answers.tryReceive().getOrNull()?.let { return it }
        return null
      }
    }
  }

  private fun write(packageName: String, apk: File): Int {
    val params =
      PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL).apply {
        setAppPackageName(packageName)
        setSize(apk.length())
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
          // Android skips its prompt only for apps ReleaseDeck installed before.
          setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        }
      }
    val id = installer.createSession(params)
    try {
      installer.openSession(id).use { session ->
        session.openWrite("base.apk", 0, apk.length()).use { out ->
          apk.inputStream().use { it.copyTo(out, 256 * 1024) }
          session.fsync(out)
        }
      }
    } catch (e: Exception) {
      runCatching { installer.abandonSession(id) }
      throw e
    }
    return id
  }

  private fun commit(sessionId: Int, action: String) {
    val flags =
      PendingIntent.FLAG_UPDATE_CURRENT or
        // The system adds the result to this intent.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) PendingIntent.FLAG_MUTABLE else 0
    val result = PendingIntent.getBroadcast(context, sessionId, Intent(action).setPackage(context.packageName), flags)
    installer.openSession(sessionId).use { it.commit(result.intentSender) }
  }

  private fun outcome(status: Int, message: String?): InstallResult {
    if (status != PackageInstaller.STATUS_SUCCESS) {
      DiagnosticsManager.recordNonFatal("Install", "Android refused an install: status $status, $message")
    }
    return when (status) {
      PackageInstaller.STATUS_SUCCESS -> InstallResult.Installed
      PackageInstaller.STATUS_FAILURE_ABORTED -> InstallResult.Cancelled
      PackageInstaller.STATUS_FAILURE_BLOCKED -> InstallResult.Failed("Android blocked this install, for example through Play Protect")
      PackageInstaller.STATUS_FAILURE_CONFLICT -> InstallResult.Failed("The file conflicts with the installed app")
      PackageInstaller.STATUS_FAILURE_INCOMPATIBLE -> InstallResult.Failed("This file does not fit this device. Choose another file")
      PackageInstaller.STATUS_FAILURE_INVALID -> InstallResult.Failed("Android rejected the file as invalid")
      PackageInstaller.STATUS_FAILURE_STORAGE -> InstallResult.Failed("There is not enough free space")
      else -> InstallResult.Failed(message?.takeIf { it.isNotBlank() } ?: "Android could not install the update")
    }
  }

  private companion object {
    const val POLL_MS = 1_000L
    const val LEFT_PROMPT_MS = 60_000L
    /** Stands for "no answer came, but the new version is there". */
    val INSTALLED = Intent()
  }
}
