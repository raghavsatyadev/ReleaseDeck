package io.github.raghavsatyadev.releasedeck.engine

/** Reads version numbers out of release tags, file names and Windows program names. */
object VersionText {
  private const val SUFFIX = "(?:[-.]?(?:alpha|beta|rc|dev|pre|preview|canary|nightly|m)[-.]?\\d*(?:\\.\\d+)*(?![A-Za-z]))?"
  private val date = Regex("(?<!\\d)(\\d{4})-(\\d{2})-(\\d{2})(?!\\d)")
  private val dotted = Regex("(?<![\\dxX])\\d+(?:[._]\\d+)+$SUFFIX", RegexOption.IGNORE_CASE)
  private val single = Regex("(?<![A-Za-z0-9])v?(\\d+$SUFFIX)(?![A-Za-z0-9])", RegexOption.IGNORE_CASE)
  private val anyNumber = Regex("\\d+")
  private const val REVISION_SHA = "[._-]r\\d+\\.[0-9a-f]{6,40}"
  private val starredRevision = Regex("\\*$REVISION_SHA(?![A-Za-z0-9])", RegexOption.IGNORE_CASE)
  private const val ANY_VERSION = "\\d+(?:[._-]\\d+)*$SUFFIX(?:$REVISION_SHA)?(?:\\+[A-Za-z0-9.]+)?"

  /** The version in [text] ("app-v1.2.0-beta1" gives "1.2.0-beta1"), or null when it has none. */
  fun extract(text: String?): String? {
    if (text.isNullOrBlank()) return null
    val dates = text.replace(date, "$1.$2.$3")
    dotted.find(dates)?.let { return it.value.replace('_', '.') }
    single.find(dates)?.let { return it.groupValues[1] }
    return anyNumber.findAll(dates).lastOrNull()?.value
  }

  /** Negative, zero or positive; null when either side has no version. */
  fun compare(a: String?, b: String?): Int? {
    val x = extract(a) ?: return null
    val y = extract(b) ?: return null
    val (numbersX, preX) = split(x)
    val (numbersY, preY) = split(y)
    for (i in 0 until maxOf(numbersX.size, numbersY.size)) {
      val diff = numbersX.getOrElse(i) { 0L }.compareTo(numbersY.getOrElse(i) { 0L })
      if (diff != 0) return diff
    }
    if (preX == null && preY == null) return 0
    if (preX == null) return 1
    if (preY == null) return -1
    val word = rank(preX.first).compareTo(rank(preY.first))
    return if (word != 0) word else preX.second.compareTo(preY.second)
  }

  /** "Tool-1.4.2-x64.msi" becomes "Tool-*-x64.msi", so the same file is found in the next release. */
  fun pattern(fileName: String, tag: String): String {
    val tagVersion = extract(tag)
    var out = fileName.replace(date, "*")
    if (tagVersion != null && '.' in tagVersion) {
      out = out.replace(tagVersion, "*")
      // 7-Zip 26.06 ships "7z2606-x64.msi".
      val joined = tagVersion.replace(".", "")
      if (joined.length >= 4) out = out.replace(Regex("(?<!\\d)$joined(?!\\d)"), "*")
    }
    val extension = out.substringAfterLast('.', "")
    val stem = out.removeSuffix(".$extension").replace(starredRevision, "*")
    val starred = stem.replace(dotted, "*").let { if (tagVersion != null) replaceWord(it, tagVersion) else it }
    return if (extension.isEmpty()) starred else "$starred.$extension"
  }

  fun matches(pattern: String, fileName: String): Boolean {
    val regex = pattern.split('*').joinToString(ANY_VERSION) { Regex.escape(it) }
    return Regex(regex, RegexOption.IGNORE_CASE).matches(fileName)
  }

  /** "7-Zip 24.08 (x64)" becomes "7-Zip (x64)": the name that survives an update. */
  fun withoutVersion(name: String): String =
    name
      .replace(Regex("\\b(?:version\\s+)?v?\\d+(?:[._]\\d+)+\\S*", RegexOption.IGNORE_CASE), "")
      .replace(Regex("\\s{2,}"), " ")
      .trim(' ', '-', ',')
      .ifEmpty { name }

  private fun replaceWord(text: String, word: String): String =
    text.replace(Regex("(?<![A-Za-z0-9])(v?)${Regex.escape(word)}(?![A-Za-z0-9])")) {
      "${it.groupValues[1]}*"
    }

  private fun split(version: String): Pair<List<Long>, Pair<String, Long>?> {
    val start = version.indexOfFirst { it.isLetter() }
    val numberPart = if (start < 0) version else version.take(start)
    val numbers = numberPart.split('.', '-').mapNotNull { it.toLongOrNull() }
    if (start < 0) return numbers to null
    val rest = version.drop(start).lowercase()
    val word = rest.takeWhile { it.isLetter() }
    return numbers to (word to (anyNumber.find(rest)?.value?.toLongOrNull() ?: 0L))
  }

  private fun rank(word: String): Int =
    when (word) {
      "dev", "nightly", "canary" -> 0
      "alpha" -> 1
      "beta" -> 2
      "m", "pre", "preview" -> 3
      else -> 4
    }
}
