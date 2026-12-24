package io.github.raghavsatyadev.releasedeck

import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.GitHubReleasesClient
import io.github.raghavsatyadev.appkit.updater.android.AndroidGitHubUpdater

/** Updates ReleaseDeck itself from its own GitHub Releases, when the user taps the row in Settings. */
fun createAppUpdates(context: Context): AppUpdates =
  AndroidGitHubUpdater(
    context = context,
    client =
      GitHubReleasesClient(
        owner = "raghavsatyadev",
        repo = "ReleaseDeck",
        userAgent = "ReleaseDeck/${BuildConfig.VERSION_NAME}",
      ),
    currentVersion = BuildConfig.VERSION_NAME,
  )
