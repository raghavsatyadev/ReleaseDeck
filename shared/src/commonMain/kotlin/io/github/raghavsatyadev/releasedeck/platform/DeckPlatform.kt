package io.github.raghavsatyadev.releasedeck.platform

import androidx.compose.ui.graphics.ImageBitmap
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.model.TrackedApp

/** How an install ended. */
sealed interface InstallResult {
  data object Installed : InstallResult

  /** The release holds exactly what is installed already, whatever its tag says. */
  data object SameVersion : InstallResult

  data object Cancelled : InstallResult

  data object RestartNeeded : InstallResult

  /** The installer finished, but the installed version has not changed (yet). */
  data object Unverified : InstallResult

  /** [reason] is written for the user. */
  data class Failed(val reason: String) : InstallResult
}

enum class InstallPhase {
  VERIFYING,
  WAITING_FOR_USER,
  INSTALLING,
}

/** Everything that differs between Android and the desktop. */
interface DeckPlatform {
  val isDesktop: Boolean
  /** Supported CPU types, best first. */
  val abis: List<String>
  /** This app's own id in the installed list; it updates last. */
  val selfId: String?

  suspend fun installedApps(): List<InstalledApp>

  /** The version installed now, or null when the app is gone. Not used for RELEASE sources. */
  suspend fun installedVersion(app: TrackedApp): String?

  /** SHA-256 of the installed file in lower-case hex; null when it is not one downloadable file. */
  suspend fun installedSha256(app: TrackedApp): String?

  suspend fun icon(app: TrackedApp): ImageBitmap?

  suspend fun installedIcon(app: InstalledApp): ImageBitmap?

  /** A fresh private folder's path for one download. */
  fun downloadPath(app: TrackedApp, fileName: String): String

  fun deleteDownload(path: String)

  /** Checks the file and installs it over the existing app. */
  suspend fun install(app: TrackedApp, path: String, onPhase: (InstallPhase) -> Unit): InstallResult

  fun openUrl(url: String)

  /** Android's "install unknown apps" permission; always true on desktop. */
  fun canInstall(): Boolean

  fun requestInstallPermission()

  /** Null when cancelled or not supported. */
  suspend fun pickFolder(): String?
}
