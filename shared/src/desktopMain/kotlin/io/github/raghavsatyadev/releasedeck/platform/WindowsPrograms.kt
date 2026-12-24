package io.github.raghavsatyadev.releasedeck.platform

import com.sun.jna.platform.win32.Advapi32Util
import com.sun.jna.platform.win32.WinReg
import io.github.raghavsatyadev.releasedeck.engine.VersionText
import java.io.File

/** One entry of Windows' installed-programs list. */
data class WindowsProgram(
  val key: String,
  val name: String,
  val version: String?,
  val links: List<String>,
  val folder: String?,
  val icon: String?,
) {
  /** The name without its version, which stays the same across updates. */
  val stableName: String = VersionText.withoutVersion(name)
}

/** Reads the three uninstall lists of the registry. */
class WindowsPrograms {
  @Volatile private var cached: Pair<Long, List<WindowsProgram>> = 0L to emptyList()

  fun all(fresh: Boolean = false): List<WindowsProgram> {
    val (at, list) = cached
    val now = System.nanoTime() / 1_000_000
    if (!fresh && list.isNotEmpty() && now - at < CACHE_MS) return list
    return read().also { cached = now to it }
  }

  /** The newest entry called [stableName]; an update can leave the old one behind. */
  fun find(stableName: String, fresh: Boolean = false): WindowsProgram? =
    all(fresh)
      .filter { it.stableName.equals(stableName, ignoreCase = true) }
      .reduceOrNull { best, next -> if ((VersionText.compare(next.version, best.version) ?: 0) > 0) next else best }

  private fun read(): List<WindowsProgram> =
    listOf(
        WinReg.HKEY_CURRENT_USER to UNINSTALL,
        WinReg.HKEY_LOCAL_MACHINE to UNINSTALL,
        WinReg.HKEY_LOCAL_MACHINE to UNINSTALL_32,
      )
      .flatMap { (root, path) -> keys(root, path).mapNotNull { program(root, path, it) } }

  private fun keys(root: WinReg.HKEY, path: String): List<String> =
    runCatching { Advapi32Util.registryGetKeys(root, path).toList() }.getOrDefault(emptyList())

  private fun program(root: WinReg.HKEY, path: String, key: String): WindowsProgram? {
    val values = runCatching { Advapi32Util.registryGetValues(root, "$path\\$key") }.getOrNull() ?: return null
    fun text(name: String) = (values[name] as? String)?.trim()?.takeIf { it.isNotEmpty() }
    val name = text("DisplayName") ?: return null
    if (values["SystemComponent"] == 1 || text("ParentKeyName") != null) return null
    // A web app installed by a browser: it updates itself and has no release file.
    if (text("UninstallString")?.contains("--uninstall-app-id=") == true) return null
    return WindowsProgram(
      key = "$path\\$key",
      name = name,
      version = text("DisplayVersion"),
      links = listOfNotNull(text("URLUpdateInfo"), text("URLInfoAbout"), text("HelpLink")),
      folder = text("InstallLocation")?.trim('"')?.takeIf { File(it).isDirectory },
      icon = text("DisplayIcon")?.trim('"')?.replace(Regex(",\\s*-?\\d+$"), "")?.trim('"'),
    )
  }

  private companion object {
    const val UNINSTALL = "SOFTWARE\\Microsoft\\Windows\\CurrentVersion\\Uninstall"
    const val UNINSTALL_32 = "SOFTWARE\\WOW6432Node\\Microsoft\\Windows\\CurrentVersion\\Uninstall"
    const val CACHE_MS = 3_000L
  }
}
