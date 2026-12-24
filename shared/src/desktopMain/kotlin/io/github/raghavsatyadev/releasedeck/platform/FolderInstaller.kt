package io.github.raghavsatyadev.releasedeck.platform

import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.releasedeck.engine.VersionText
import java.io.File
import java.io.IOException
import java.nio.file.AccessDeniedException
import java.nio.file.FileSystemException
import java.nio.file.Files
import java.util.UUID
import java.util.zip.ZipException
import java.util.zip.ZipFile

/**
 * Puts files into the folder the user chose. Replaced files are kept until every new one is in place,
 * so a failure puts the old version back. Files the release does not contain are left alone.
 */
class FolderInstaller {
  fun extract(zip: File, target: File): InstallResult =
    guarded(target) { staging ->
      ZipFile(zip).use { unpack(it, staging) }
      val roots = staging.listFiles().orEmpty()
      val single = roots.singleOrNull()?.takeIf { it.isDirectory }
      // "Tool-1.2/…" in the archive is the target folder itself, unless the target already has it.
      if (single != null && !File(target, single.name).exists()) single else staging
    }

  /** Copies a portable program, over the earlier one when [pattern] finds it. */
  fun copy(file: File, target: File, pattern: String?): InstallResult =
    guarded(target) { staging ->
      val old = pattern?.let { p -> target.listFiles().orEmpty().firstOrNull { it.isFile && VersionText.matches(p, it.name) } }
      // Keeping the old file name keeps shortcuts working.
      file.copyTo(File(staging, old?.name ?: file.name))
      staging
    }

  private fun unpack(zip: ZipFile, folder: File) {
    val root = folder.canonicalFile.toPath()
    for (entry in zip.entries()) {
      val out = File(folder, entry.name).canonicalFile
      if (!out.toPath().startsWith(root)) throw ZipException("Entry outside the folder: ${entry.name}")
      if (entry.isDirectory) {
        out.mkdirs()
      } else {
        out.parentFile.mkdirs()
        zip.getInputStream(entry).use { input -> out.outputStream().use { input.copyTo(it) } }
      }
    }
  }

  private fun guarded(target: File, stage: (File) -> File): InstallResult {
    val id = UUID.randomUUID().toString().take(8)
    val staging = File(target, ".releasedeck-new-$id")
    val backup = File(target, ".releasedeck-old-$id")
    var swapped = false
    val result = try {
      Files.createDirectories(staging.toPath())
      swap(stage(staging), target, backup)
      swapped = true
      InstallResult.Installed
    } catch (e: ZipException) {
      failed(e, "The archive is damaged or unsafe, so nothing was changed")
    } catch (e: AccessDeniedException) {
      failed(e, "Windows does not allow writing to ${target.path}. Close the app, or choose another folder")
    } catch (e: FileSystemException) {
      failed(e, "A file in ${target.path} is in use. Close the app and try again")
    } catch (e: IOException) {
      failed(e, "The files could not be written to ${target.path}")
    } finally {
      staging.deleteRecursively()
    }
    // After a failed update the backup may hold the only copy of a file that could not go back.
    if (!swapped && backup.walk().any { it.isFile }) {
      return InstallResult.Failed("The update failed and some old files could not be put back. They are in ${backup.path}")
    }
    backup.deleteRecursively()
    return result
  }

  private fun failed(e: Exception, reason: String): InstallResult {
    DiagnosticsManager.recordNonFatal("Install", "Folder install failed", e)
    return InstallResult.Failed(reason)
  }

  private fun swap(source: File, target: File, backup: File) {
    val files = source.walkTopDown().filter { it.isFile }.map { it.relativeTo(source).path }.toList()
    if (files.isEmpty()) throw ZipException("The archive is empty")
    val kept = mutableListOf<String>()
    val placed = mutableListOf<String>()
    try {
      for (path in files) {
        val old = File(target, path)
        if (old.exists()) {
          move(old, File(backup, path))
          kept += path
        }
        move(File(source, path), old)
        placed += path
      }
    } catch (e: Exception) {
      placed.forEach { runCatching { Files.deleteIfExists(File(target, it).toPath()) } }
      kept.forEach { path ->
        runCatching { move(File(backup, path), File(target, path)) }
          .onFailure { DiagnosticsManager.recordNonFatal("Install", "Could not put $path back", it) }
      }
      throw e
    }
  }

  private fun move(from: File, to: File) {
    Files.createDirectories(to.parentFile.toPath())
    Files.move(from.toPath(), to.toPath())
  }
}
