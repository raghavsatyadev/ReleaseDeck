package io.github.raghavsatyadev.releasedeck.ui.components

import io.github.raghavsatyadev.releasedeck.engine.CheckState
import io.github.raghavsatyadev.releasedeck.engine.DeckState
import io.github.raghavsatyadev.releasedeck.engine.UpdateJob
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.VersionSource

/** Sample apps for previews. */
internal object PreviewApps {
  private const val NOW = 1_766_000_000_000L
  private const val HOUR = 3_600_000L

  val update =
    TrackedApp(
      id = "org.videolan.vlc",
      name = "VLC",
      repo = "videolan/vlc-android",
      source = VersionSource.ANDROID,
      installedVersion = "3.6.2",
      latestTag = "3.6.5",
      latestName = "VLC 3.6.5",
      latestNotes = "## What's new\n- Faster start on old phones\n- **Fixed** a crash with network folders\n\nThanks to everyone who reported it.",
      latestPublishedAt = "2025-12-14T10:00:00Z",
      latestUrl = "https://github.com/videolan/vlc-android/releases",
      assetName = "VLC-Android-3.6.5-arm64-v8a.apk",
      assetUrl = "https://example.com/vlc.apk",
      assetSize = 41_300_000,
      checkedAt = NOW,
    )
  private val updating = update.copy(id = "newpipe", name = "NewPipe", repo = "TeamNewPipe/NewPipe", installedVersion = "0.27.2", latestTag = "v0.28.0")
  private val current = update.copy(id = "openplayer", name = "OpenPlayer", repo = "raghavsatyadev/OpenPlayer", installedVersion = "2.4.0", latestTag = "v2.4.0")
  private val failed = update.copy(id = "termux", name = "Termux", repo = "termux/termux-app", latestTag = null, installedVersion = "0.118", error = "Could not reach GitHub")

  val state =
    DeckState(
      loaded = true,
      apps = listOf(update, updating, current, failed),
      jobs = mapOf("newpipe" to UpdateJob.Downloading(0.42f)),
      check = CheckState.NextAt(NOW + 5 * HOUR),
      lastCheckAt = NOW - 19 * HOUR,
      now = NOW,
    )
}
