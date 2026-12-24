package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.VersionSource

enum class AppStatus {
  UPDATE,
  UP_TO_DATE,
  /** The user skipped this release. */
  SKIPPED,
  /** The two versions cannot be compared; the user decides. */
  UNCLEAR,
  /** The repository answered, but no recent release has the chosen file. */
  NO_FILE,
  NO_RELEASE,
  ERROR,
  NOT_INSTALLED,
  UNCHECKED,
}

/** Works only from saved data, so badges stay after a restart and without a network. */
fun TrackedApp.status(): AppStatus {
  if (installedVersion == null && source != VersionSource.RELEASE) return AppStatus.NOT_INSTALLED
  val latest = latestTag
  if (latest == null) {
    return when {
      error != null -> AppStatus.ERROR
      checkedAt > 0 -> AppStatus.NO_RELEASE
      else -> AppStatus.UNCHECKED
    }
  }
  if (latest == installedTag) return if (error != null) AppStatus.ERROR else AppStatus.UP_TO_DATE
  val order = VersionText.compare(latest, if (source == VersionSource.RELEASE) installedTag else installedVersion)
  return when {
    order != null && order <= 0 -> if (error != null) AppStatus.ERROR else AppStatus.UP_TO_DATE
    latest == skippedTag -> AppStatus.SKIPPED
    assetUrl == null -> AppStatus.NO_FILE
    order == null -> AppStatus.UNCLEAR
    else -> AppStatus.UPDATE
  }
}

/** The installed version as shown to the user. */
val TrackedApp.shownVersion: String?
  get() = installedVersion ?: installedTag?.let { VersionText.extract(it) ?: it }

val TrackedApp.shownLatest: String?
  get() = latestTag?.let { VersionText.extract(it) ?: it }
