package io.github.raghavsatyadev.releasedeck.platform

import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.toComposeImageBitmap
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.releasedeck.engine.VersionText
import io.github.raghavsatyadev.releasedeck.github.parseRepo
import io.github.raghavsatyadev.releasedeck.model.InstallMode
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.model.VersionSource
import io.github.vinceglb.filekit.FileKit
import io.github.vinceglb.filekit.dialogs.openDirectoryPicker
import java.awt.Desktop
import java.awt.image.BufferedImage
import java.io.File
import java.net.URI
import javax.swing.filechooser.FileSystemView
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.NonCancellable
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext

/** Windows. */
class DesktopPlatform(dataDir: File) : DeckPlatform {
  private val downloads = DownloadFolder(File(dataDir, "downloads"))
  private val programs = WindowsPrograms()
  private val installer = WindowsInstaller()
  private val folders = FolderInstaller()

  override val isDesktop = true
  override val abis: List<String> = if ("aarch64" == System.getProperty("os.arch")) listOf("arm64", "x64") else listOf("x64", "x86")
  override val selfId: String? = null

  override suspend fun installedApps(): List<InstalledApp> =
    withContext(Dispatchers.IO) {
      programs
        .all(fresh = true)
        .distinctBy { it.stableName.lowercase() }
        .map { program ->
          InstalledApp(
            id = program.key,
            name = program.name,
            version = program.version,
            repoHint = program.links.firstOrNull { "github.com/" in it && parseRepo(it) != null },
            folder = program.folder,
          )
        }
    }

  override suspend fun installedVersion(app: TrackedApp): String? =
    withContext(Dispatchers.IO) { app.registryName?.let { programs.find(it) }?.let { it.version ?: UNKNOWN } }

  /** Windows keeps no copy of the installer to compare. */
  override suspend fun installedSha256(app: TrackedApp): String? = null

  override suspend fun icon(app: TrackedApp): ImageBitmap? =
    withContext(Dispatchers.IO) { app.registryName?.let { programs.find(it) }?.let(::iconOf) }

  override suspend fun installedIcon(app: InstalledApp): ImageBitmap? =
    withContext(Dispatchers.IO) { programs.all().firstOrNull { it.key == app.id }?.let(::iconOf) }

  private fun iconOf(program: WindowsProgram): ImageBitmap? {
    val file =
      program.icon?.let(::File)?.takeIf { it.isFile }
        ?: program.folder?.let(::File)?.listFiles()?.firstOrNull { it.extension.equals("exe", true) }
        ?: return null
    return runCatching {
        val icon = FileSystemView.getFileSystemView().getSystemIcon(file, ICON_PX, ICON_PX) ?: return null
        val image = BufferedImage(icon.iconWidth, icon.iconHeight, BufferedImage.TYPE_INT_ARGB)
        val graphics = image.createGraphics()
        icon.paintIcon(null, graphics, 0, 0)
        graphics.dispose()
        image.toComposeImageBitmap()
      }
      .getOrNull()
  }

  override fun downloadPath(app: TrackedApp, fileName: String): String = downloads.path(fileName)

  override fun deleteDownload(path: String) = downloads.delete(path)

  fun cleanDownloads() = downloads.clean()

  /** Not cancellable: an installer that has started cannot be taken back. */
  override suspend fun install(app: TrackedApp, path: String, onPhase: (InstallPhase) -> Unit): InstallResult =
    withContext(Dispatchers.IO + NonCancellable) {
      onPhase(InstallPhase.INSTALLING)
      val file = File(path)
      val target = app.targetDir?.let(::File)
      when (app.installMode) {
        InstallMode.RUN ->
          when (file.extension.lowercase()) {
            "msi",
            "exe" -> installer.run(file, app.installArgs) ?: confirmed(app)
            else -> InstallResult.Failed("Edit this app and choose the folder to unpack into")
          }
        InstallMode.EXTRACT,
        InstallMode.COPY ->
          when {
            target == null -> InstallResult.Failed("Edit this app and choose a folder")
            app.installMode == InstallMode.EXTRACT -> folders.extract(file, target)
            else -> folders.copy(file, target, app.assetPattern)
          }
      }
    }

  /** Some installers start a second process and end at once, so the list gets a moment to change. */
  private suspend fun confirmed(app: TrackedApp): InstallResult {
    val name = app.registryName
    if (app.source != VersionSource.REGISTRY || name == null) return InstallResult.Installed
    repeat(VERIFY_TRIES) {
      val version = programs.find(name, fresh = true)?.version
      val current = (VersionText.compare(version, app.latestTag) ?: -1) >= 0
      if (version != null && (version != app.installedVersion || current)) return InstallResult.Installed
      delay(VERIFY_STEP_MS)
    }
    return InstallResult.Unverified
  }

  override fun openUrl(url: String) {
    runCatching { Desktop.getDesktop().browse(URI(url)) }
      .onFailure { DiagnosticsManager.recordNonFatal("Platform", "Could not open the browser", it) }
  }

  override fun canInstall(): Boolean = true

  override fun requestInstallPermission() = Unit

  override suspend fun pickFolder(): String? = FileKit.openDirectoryPicker()?.file?.absolutePath

  private companion object {
    const val ICON_PX = 64
    const val UNKNOWN = "unknown"
    const val VERIFY_TRIES = 12
    const val VERIFY_STEP_MS = 1_000L
  }
}
