package io.github.raghavsatyadev.releasedeck.platform

import java.io.File
import java.util.UUID

/** Private folder for downloads in progress. Every download gets its own subfolder. */
class DownloadFolder(private val root: File) {
  /** Removes what a killed process left behind. */
  fun clean() {
    root.deleteRecursively()
  }

  fun path(fileName: String): String {
    val safe = fileName.substringAfterLast('/').substringAfterLast('\\').replace(Regex("[<>:\"|?*\\x00-\\x1f]"), "_")
    val folder = File(root, UUID.randomUUID().toString())
    folder.mkdirs()
    return File(folder, safe.ifBlank { "download" }.trimEnd('.', ' ')).path
  }

  fun delete(path: String) {
    val folder = File(path).parentFile ?: return
    if (folder.parentFile == root) folder.deleteRecursively()
  }
}
