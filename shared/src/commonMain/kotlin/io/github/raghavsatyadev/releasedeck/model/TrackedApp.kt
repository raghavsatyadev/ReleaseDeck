package io.github.raghavsatyadev.releasedeck.model

import androidx.room3.Entity
import androidx.room3.PrimaryKey

/** Where the installed version is read from. */
enum class VersionSource {
  /** Android's package manager. */
  ANDROID,
  /** Windows' installed-programs list. */
  REGISTRY,
  /** The release ReleaseDeck installed last, or the one the user marked as installed. */
  RELEASE,
}

/** What happens to a downloaded desktop file. Android always hands the APK to the system. */
enum class InstallMode {
  /** Run the installer (`.msi`, `.exe`). */
  RUN,
  /** Unpack the `.zip` over the target folder. */
  EXTRACT,
  /** Copy the file into the target folder (portable `.exe`). */
  COPY,
}

/** One app the user follows, with the newest release found by the last check. */
@Entity(tableName = "tracked_app")
data class TrackedApp(
  /** The Android package name, or a random id on desktop. */
  @PrimaryKey val id: String,
  val name: String,
  /** `owner/name` on GitHub. */
  val repo: String,
  val source: VersionSource,
  /** Display name in Windows' program list, without its version number. */
  val registryName: String? = null,
  /** The chosen file's name with every version in it replaced by `*`. */
  val assetPattern: String? = null,
  val installMode: InstallMode = InstallMode.RUN,
  val targetDir: String? = null,
  val installArgs: String = "",
  val includePrereleases: Boolean = false,
  /** Null when the app is not installed any more. */
  val installedVersion: String? = null,
  /** The release tag known to be installed. */
  val installedTag: String? = null,
  val latestTag: String? = null,
  val latestName: String? = null,
  val latestNotes: String = "",
  val latestPublishedAt: String? = null,
  val latestUrl: String? = null,
  val assetName: String? = null,
  val assetUrl: String? = null,
  val assetSize: Long = 0,
  val assetSha256: String? = null,
  val checkedAt: Long = 0,
  /** Why the last check failed; null after a good one. */
  val error: String? = null,
  /** Still waiting for an answer from the current check. */
  val needsCheck: Boolean = false,
  val skippedTag: String? = null,
  val addedAt: Long = 0,
)

// Extensions, because Room reads properties in the class body as columns.
val TrackedApp.owner: String
  get() = repo.substringBefore('/')

val TrackedApp.repoName: String
  get() = repo.substringAfter('/')

/** An app found on this device. */
data class InstalledApp(
  val id: String,
  val name: String,
  val version: String?,
  /** "Google Play" or similar, when another store installed it. */
  val installedBy: String? = null,
  /** A repository link the system knows about, such as a Windows publisher URL. */
  val repoHint: String? = null,
  val folder: String? = null,
)
