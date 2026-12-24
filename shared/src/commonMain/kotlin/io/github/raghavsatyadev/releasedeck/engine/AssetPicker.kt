package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.github.AssetDto
import io.github.raghavsatyadev.releasedeck.github.ReleaseDto

/** Chooses the release and the file that fit this device. */
class AssetPicker(private val isDesktop: Boolean, private val abis: List<String>) {
  data class Pick(val release: ReleaseDto, val asset: AssetDto?)

  /** Files this device can install, best first. */
  fun candidates(release: ReleaseDto): List<AssetDto> {
    val extensions = if (isDesktop) desktopTypes else listOf("apk")
    return release.assets
      .filter { asset -> asset.extension() in extensions && fits(asset.name) }
      .sortedWith(
        compareBy<AssetDto> { extensions.indexOf(it.extension()) }
          .thenBy { asset -> if (sideBuilds.any { asset.name.contains(it, ignoreCase = true) }) 1 else 0 }
          .thenBy { abiRank(it.name) }
          .thenBy { it.name.length }
      )
  }

  /**
   * The file to follow when the user has not chosen one. A file called like the app wins, because one
   * repository can publish several apps.
   */
  fun suggestPattern(releases: List<ReleaseDto>, includePrereleases: Boolean, names: List<String>): String? {
    val own = names.map(::plain).filter { it.isNotEmpty() }
    val named =
      open(releases, includePrereleases).firstNotNullOfOrNull { release ->
        candidates(release).firstOrNull { plain(it.name.substringBeforeLast('.')) in own }?.let { release to it }
      }
    val (release, asset) =
      named ?: pick(releases, null, includePrereleases)?.let { pick -> pick.asset?.let { pick.release to it } } ?: return null
    return VersionText.pattern(asset.name, release.tag)
  }

  /** One file of every kind the recent releases hold, for the user to choose from. */
  fun choices(releases: List<ReleaseDto>, includePrereleases: Boolean): List<AssetDto> =
    open(releases, includePrereleases)
      .flatMap { release -> candidates(release).map { VersionText.pattern(it.name, release.tag) to it } }
      .distinctBy { it.first }
      .map { it.second }

  private fun open(releases: List<ReleaseDto>, includePrereleases: Boolean) =
    releases.filter { !it.draft && (includePrereleases || !it.prerelease) }

  /** "OpenEQ-1.2.0-arm64-v8a-release" becomes "openeq". */
  private fun plain(name: String): String {
    val noArch = architectures.values.fold(VersionText.withoutVersion(name)) { text, arch -> text.replace(arch, " ") }
    return noArch.lowercase().replace(fillers, " ").filter { it.isLetterOrDigit() }
  }

  /**
   * The newest release that has the file the user chose. A repository can publish several apps, so a
   * release without that file is passed over rather than reported as an update.
   */
  fun pick(releases: List<ReleaseDto>, pattern: String?, includePrereleases: Boolean): Pick? {
    val open = open(releases, includePrereleases)
    val withFile =
      open.mapNotNull { release ->
        val asset =
          if (pattern == null) candidates(release).firstOrNull()
          else release.assets.firstOrNull { VersionText.matches(pattern, it.name) }
        asset?.let { Pick(release, it) }
      }
    return withFile.reduceOrNull { best, next -> if (isNewer(next.release, best.release)) next else best }
      ?: open.firstOrNull()?.let { Pick(it, null) }
  }

  private fun isNewer(a: ReleaseDto, b: ReleaseDto): Boolean {
    val versions = VersionText.compare(a.tag, b.tag)
    if (versions != null && versions != 0) return versions > 0
    return a.publishedAt.orEmpty() > b.publishedAt.orEmpty()
  }

  private fun fits(name: String): Boolean {
    val found = architectures.filterValues { it.containsMatchIn(name) }.keys
    if (found.isEmpty()) return true
    val own = abis.map(::normalize)
    return found.any { it in own }
  }

  private fun abiRank(name: String): Int {
    val own = abis.map(::normalize)
    val found = architectures.filterValues { it.containsMatchIn(name) }.keys
    return found.minOfOrNull { own.indexOf(it).takeIf { index -> index >= 0 } ?: 90 } ?: 50
  }

  private fun normalize(abi: String): String =
    when (abi.lowercase()) {
      "arm64-v8a", "aarch64", "arm64" -> ARM64
      "armeabi-v7a", "armeabi" -> ARM32
      "x86_64", "amd64", "x64" -> X64
      else -> X86
    }

  private fun AssetDto.extension() = name.substringAfterLast('.', "").lowercase()

  private companion object {
    const val ARM64 = "arm64"
    const val ARM32 = "arm32"
    const val X64 = "x64"
    const val X86 = "x86"
    val desktopTypes = listOf("msi", "exe", "zip")
    val sideBuilds = listOf("debug", "wear", "watch", "-tv", "fdroid", "google-play", "unsigned", "portable", "source", "symbols")

    val fillers =
      Regex("(?<![a-z0-9])(?:release|universal|android|windows|win|setup|installer|app|prod|git|signed|v?\\d+)(?![a-z0-9])")

    private fun word(options: String) =
      Regex("(?<![A-Za-z0-9])(?:$options)(?![A-Za-z0-9])", RegexOption.IGNORE_CASE)

    val architectures =
      mapOf(
        ARM64 to word("arm64-v8a|arm64v8a?|arm-?64|aarch64|armv8a?|v8a"),
        ARM32 to word("armeabi-v7a|arm32v7a?|armeabi|armv7a?|arm32|v7a|arm"),
        X64 to word("x86_64|x86-64|x64|amd64|win64|64-?bit"),
        X86 to word("x86(?![_-]64)|i[36]86|win32|32-?bit"),
        // Files for another system, never installable here.
        "other" to word("linux|macos|darwin|osx|mac|android(?=.*\\.zip)|deb|rpm"),
      )
  }
}
