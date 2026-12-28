package io.github.raghavsatyadev.releasedeck.platform

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import android.os.Build
import java.io.File
import java.io.IOException
import java.security.MessageDigest

/** Checks a downloaded APK before Android is asked to install it, against the installed app if there is one. */
class ApkInspector(private val context: Context) {
  /** Null when [path] may be installed as [packageName]; otherwise how the update ends. */
  fun problem(packageName: String, path: String, mayBeNew: Boolean): InstallResult? {
    val installed = info(packageName)
    if (installed == null && !mayBeNew) return InstallResult.Failed("The app is not installed any more")
    val apk =
      context.packageManager.getPackageArchiveInfo(path, PackageManager.GET_SIGNING_CERTIFICATES)
        ?: return InstallResult.Failed("The downloaded file is not a valid APK")
    if (apk.packageName != packageName) {
      return InstallResult.Failed("This file is a different app (${apk.packageName}). Choose another file for this app")
    }
    if (installed != null) against(installed, apk, path)?.let { return it }
    val minSdk = apk.applicationInfo?.minSdkVersion ?: 0
    if (minSdk > Build.VERSION.SDK_INT) return InstallResult.Failed("This release needs a newer Android version")
    return null
  }

  /** What stops [apk] from replacing [installed]. */
  private fun against(installed: PackageInfo, apk: PackageInfo, path: String): InstallResult? {
    val signer = apk.signingInfo ?: return InstallResult.Failed("The signature of the downloaded file could not be read")
    val current = installed.signingInfo ?: return InstallResult.Failed("The signature of the installed app could not be read")
    if (!sameSigner(current, signer)) {
      return InstallResult.Failed(
        "Signed with a different key than the installed app, so Android refuses it"
      )
    }
    // Some apps never raise their version code, so only the same file counts as installed already.
    if (apk.longVersionCode == installed.longVersionCode && sameFile(installed, File(path))) return InstallResult.SameVersion
    if (apk.longVersionCode < installed.longVersionCode) {
      return InstallResult.Failed("The file is older than the installed app (${apk.versionName})")
    }
    return null
  }

  private fun sameFile(installed: PackageInfo, apk: File): Boolean {
    val current = installed.applicationInfo?.sourceDir?.let(::File) ?: return false
    return try {
      current.length() == apk.length() && current.sha256() == apk.sha256()
    } catch (_: IOException) {
      false
    }
  }

  private fun info(packageName: String): PackageInfo? =
    try {
      context.packageManager.getPackageInfo(packageName, PackageManager.GET_SIGNING_CERTIFICATES)
    } catch (_: PackageManager.NameNotFoundException) {
      null
    }

  private fun sameSigner(installed: SigningInfo, apk: SigningInfo): Boolean {
    if (installed.hasMultipleSigners() || apk.hasMultipleSigners()) {
      return installed.apkContentsSigners.toSet() == apk.apkContentsSigners.toSet()
    }
    val current = installed.apkContentsSigners.firstOrNull() ?: return false
    // A rotated key carries the old one in its history.
    val history = apk.signingCertificateHistory ?: apk.apkContentsSigners
    return history.any { it == current }
  }
}

/** Lower-case hex. */
internal fun File.sha256(): String {
  val digest = MessageDigest.getInstance("SHA-256")
  inputStream().use { input ->
    val buffer = ByteArray(256 * 1024)
    while (true) {
      val count = input.read(buffer)
      if (count < 0) break
      digest.update(buffer, 0, count)
    }
  }
  return digest.digest().joinToString("") { "%02x".format(it) }
}
