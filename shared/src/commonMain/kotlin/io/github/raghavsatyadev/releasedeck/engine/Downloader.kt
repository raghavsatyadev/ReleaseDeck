package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.appkit.updater.AppUpdate
import io.github.raghavsatyadev.appkit.updater.GitHubReleasesClient
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.owner
import io.github.raghavsatyadev.releasedeck.model.repoName

/** Downloads a release file over HTTPS, resuming a partial one, and checks its SHA-256. */
class Downloader(private val userAgent: String) {
  suspend fun download(app: TrackedApp, path: String, onProgress: (Float?) -> Unit) {
    val url = requireNotNull(app.assetUrl) { "This release has no file to install" }
    require(url.startsWith("https://github.com/", ignoreCase = true)) { "The file is not hosted on GitHub" }
    GitHubReleasesClient(owner = app.owner, repo = app.repoName, userAgent = userAgent)
      .download(
        AppUpdate(
          version = app.shownLatest.orEmpty(),
          tag = app.latestTag.orEmpty(),
          releaseNotes = "",
          downloadUrl = url,
          sizeBytes = app.assetSize,
          assetName = app.assetName,
          sha256 = app.assetSha256,
        ),
        path,
        onProgress,
      )
  }
}
