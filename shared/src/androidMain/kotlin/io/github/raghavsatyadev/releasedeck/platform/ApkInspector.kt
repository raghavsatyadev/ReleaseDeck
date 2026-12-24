package io.github.raghavsatyadev.releasedeck.platform

import android.content.Context
import android.content.pm.PackageInfo
import android.content.pm.PackageManager
import android.content.pm.SigningInfo
import android.os.Build

/** Compares a downloaded APK with the installed app before Android is asked to install it. */
class ApkInspector(private val context: Context) {
  /** Null when [path] may be installed over [packageName]; otherwise how the update ends. */
  fun problem(packageName: String, path: String): InstallResult? {
    val installed =
      info(packageName) ?: return InstallResult.Failed("The app is not installed any more")
    val apk =
      context.packageManager.getPackageArchiveInfo(path, PackageManager.GET_SIGNING_CERTIFICATES)
        ?: return InstallResult.Failed("The downloaded file is not a valid APK")
    if (apk.packageName != packageName) {
      return InstallResult.Failed("This file is a different app (${apk.packageName}). Choose another file for this app")
    }
    val signer = apk.signingInfo ?: return InstallResult.Failed("The signature of the downloaded file could not be read")
    val current = installed.signingInfo ?: return InstallResult.Failed("The signature of the installed app could not be read")
    if (!sameSigner(current, signer)) {
      return InstallResult.Failed(
        "Signed with a different key than the installed app, so Android refuses it"
      )
    }
    if (apk.longVersionCode == installed.longVersionCode) return InstallResult.SameVersion
    if (apk.longVersionCode < installed.longVersionCode) {
      return InstallResult.Failed("The file is older than the installed app (${apk.versionName})")
    }
    val minSdk = apk.applicationInfo?.minSdkVersion ?: 0
    if (minSdk > Build.VERSION.SDK_INT) return InstallResult.Failed("This release needs a newer Android version")
    return null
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
