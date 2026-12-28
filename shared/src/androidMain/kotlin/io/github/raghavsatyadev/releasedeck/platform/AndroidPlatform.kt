package io.github.raghavsatyadev.releasedeck.platform

import android.content.Context
import android.content.Intent
import android.content.pm.ApplicationInfo
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.graphics.drawable.toBitmap
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

class AndroidPlatform(private val context: Context, private val foreground: ForegroundActivity) : DeckPlatform {
  private val packages: PackageManager = context.packageManager
  private val downloads = DownloadFolder(File(context.cacheDir, "downloads"))
  private val inspector = ApkInspector(context)
  private val installer = ApkInstaller(context, foreground)

  override val isDesktop = false
  override val abis: List<String> = Build.SUPPORTED_ABIS.toList()
  override val selfId: String = context.packageName

  override suspend fun installedApps(): List<InstalledApp> =
    withContext(Dispatchers.IO) {
      packages
        .getInstalledPackages(0)
        .filter { info ->
          val flags = info.applicationInfo?.flags ?: 0
          flags and ApplicationInfo.FLAG_SYSTEM == 0 || flags and ApplicationInfo.FLAG_UPDATED_SYSTEM_APP != 0
        }
        .map { info ->
          InstalledApp(
            id = info.packageName,
            name = info.applicationInfo?.loadLabel(packages)?.toString()?.trim().orEmpty().ifEmpty { info.packageName },
            version = info.versionName,
            installedBy = installedBy(info.packageName),
          )
        }
    }

  private fun installedBy(packageName: String): String? {
    val source =
      runCatching {
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) packages.getInstallSourceInfo(packageName).installingPackageName
          else @Suppress("DEPRECATION") packages.getInstallerPackageName(packageName)
        }
        .getOrNull()
    return stores[source]
  }

  override suspend fun installedVersion(app: TrackedApp): String? =
    withContext(Dispatchers.IO) {
      try {
        packages.getPackageInfo(app.id, 0).let { it.versionName ?: it.longVersionCode.toString() }
      } catch (_: PackageManager.NameNotFoundException) {
        null
      }
    }

  override suspend fun installedSha256(app: TrackedApp): String? =
    withContext(Dispatchers.IO) {
      try {
        val info = packages.getApplicationInfo(app.id, 0)
        // Split installs (app bundles) never equal one release file.
        if (info.splitSourceDirs.isNullOrEmpty()) File(info.sourceDir).sha256() else null
      } catch (_: PackageManager.NameNotFoundException) {
        null
      } catch (e: IOException) {
        DiagnosticsManager.recordNonFatal("Platform", "The APK of ${app.id} could not be read", e)
        null
      }
    }

  override suspend fun icon(app: TrackedApp): ImageBitmap? = icon(app.id)

  override suspend fun installedIcon(app: InstalledApp): ImageBitmap? = icon(app.id)

  private suspend fun icon(packageName: String): ImageBitmap? =
    withContext(Dispatchers.IO) {
      runCatching { packages.getApplicationIcon(packageName).toBitmap(ICON_PX, ICON_PX).asImageBitmap() }.getOrNull()
    }

  override fun downloadPath(app: TrackedApp, fileName: String): String = downloads.path(fileName)

  override fun deleteDownload(path: String) = downloads.delete(path)

  fun cleanDownloads() = downloads.clean()

  override suspend fun install(app: TrackedApp, path: String, onPhase: (InstallPhase) -> Unit): InstallResult {
    onPhase(InstallPhase.VERIFYING)
    withContext(Dispatchers.IO) { inspector.problem(app.id, path, mayBeNew = app.installedVersion == null) }?.let { return it }
    return installer.install(app.id, File(path), { updatedAt(app.id) }, onPhase)
  }

  private fun updatedAt(packageName: String): Long? =
    runCatching { packages.getPackageInfo(packageName, 0).lastUpdateTime }.getOrNull()

  override fun openUrl(url: String) = open(Intent(Intent.ACTION_VIEW, Uri.parse(url)))

  override fun canInstall(): Boolean = packages.canRequestPackageInstalls()

  override fun requestInstallPermission() =
    open(Intent(Settings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:${context.packageName}")))

  override suspend fun pickFolder(): String? = null

  private fun open(intent: Intent) {
    try {
      val activity = foreground.resumed.value
      if (activity != null) activity.startActivity(intent)
      else context.startActivity(intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
    } catch (e: Exception) {
      DiagnosticsManager.recordNonFatal("Platform", "Nothing can open ${intent.action}", e)
    }
  }

  private companion object {
    const val ICON_PX = 144
    val stores =
      mapOf(
        "com.android.vending" to "Google Play",
        "org.fdroid.fdroid" to "F-Droid",
        "com.sec.android.app.samsungapps" to "Galaxy Store",
        "com.xiaomi.mipicks" to "GetApps",
        "com.aurora.store" to "Aurora Store",
        "com.amazon.venezia" to "Amazon Appstore",
      )
  }
}
