package io.github.raghavsatyadev.releasedeck.ui.components

import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.text.TextStyle
import io.github.raghavsatyadev.releasedeck.engine.AppStatus
import io.github.raghavsatyadev.releasedeck.engine.UpdateJob
import io.github.raghavsatyadev.releasedeck.engine.shownLatest
import io.github.raghavsatyadev.releasedeck.engine.shownVersion
import io.github.raghavsatyadev.releasedeck.engine.status
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import kotlin.math.roundToInt

private const val MINUTE = 60_000L
private const val HOUR = 60 * MINUTE
private const val DAY = 24 * HOUR

/** "40 min" or "5 h", rounded up so the wait is never understated. */
fun waitText(ms: Long): String {
  val minutes = ((ms + MINUTE - 1) / MINUTE).coerceAtLeast(1)
  return if (minutes < 60) "$minutes min" else "${(minutes + 59) / 60} h"
}

fun agoText(ms: Long): String =
  when {
    ms < MINUTE -> "just now"
    ms < HOUR -> "${ms / MINUTE} min ago"
    ms < DAY -> "${ms / HOUR} h ago"
    ms < 2 * DAY -> "yesterday"
    else -> "${ms / DAY} days ago"
  }

fun sizeText(bytes: Long): String =
  when {
    bytes < 1_000_000 -> "${(bytes / 1000).coerceAtLeast(1)} KB"
    bytes < 10_000_000 -> "${bytes / 1_000_000}.${bytes / 100_000 % 10} MB"
    bytes < 1_000_000_000 -> "${bytes / 1_000_000} MB"
    else -> "${bytes / 1_000_000_000}.${bytes / 100_000_000 % 10} GB"
  }

private val months = listOf("Jan", "Feb", "Mar", "Apr", "May", "Jun", "Jul", "Aug", "Sep", "Oct", "Nov", "Dec")

/** `2025-12-14T10:00:00Z` as "14 Dec 2025". */
fun dateText(iso: String?): String? {
  val parts = iso?.substringBefore('T')?.split('-')?.mapNotNull { it.toIntOrNull() } ?: return null
  if (parts.size != 3) return null
  return "${parts[2]} ${months.getOrNull(parts[1] - 1) ?: return null} ${parts[0]}"
}

val UpdateJob.label: String
  get() =
    when (this) {
      UpdateJob.Queued -> "Waiting for its turn"
      is UpdateJob.Downloading -> progress?.let { "Downloading ${(it * 100).roundToInt()}%" } ?: "Downloading"
      UpdateJob.WaitingToInstall -> "Waiting to install"
      UpdateJob.Verifying -> "Checking the file"
      UpdateJob.WaitingForUser -> "Confirm the install to continue"
      UpdateJob.Installing -> "Installing"
      is UpdateJob.Failed -> reason
      is UpdateJob.Note -> text
    }

/** Once an installer runs it cannot be stopped safely. */
val UpdateJob.canCancel: Boolean
  get() =
    this is UpdateJob.Queued ||
      this is UpdateJob.Downloading ||
      this is UpdateJob.WaitingToInstall ||
      this is UpdateJob.WaitingForUser

/** The line under an app's name. */
fun TrackedApp.summary(): String {
  val installed = shownVersion
  return when (status()) {
    AppStatus.UPDATE -> if (installed == null) shownLatest.orEmpty() else "$installed → $shownLatest"
    AppStatus.UP_TO_DATE -> installed ?: shownLatest.orEmpty()
    AppStatus.SKIPPED -> "${installed.orEmpty()}, $shownLatest skipped"
    AppStatus.UNCLEAR ->
      if (installed == null) "Newest is $shownLatest. Is it installed?" else "$installed here, $latestTag on GitHub"
    AppStatus.NO_FILE -> "$shownLatest has no file for this device"
    AppStatus.NO_RELEASE -> "No releases on GitHub yet"
    AppStatus.ERROR -> error.orEmpty()
    AppStatus.NOT_INSTALLED -> if (assetUrl != null) "Not installed. $shownLatest is ready to install" else "Not installed"
    AppStatus.UNCHECKED -> if (installed == null) "Not checked yet" else "$installed, not checked yet"
  }
}

/** Digits of equal width, so numbers do not jump while they change. */
val TextStyle.tabular: TextStyle
  @Composable get() = copy(fontFeatureSettings = "tnum")
