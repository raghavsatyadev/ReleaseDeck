package io.github.raghavsatyadev.releasedeck.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextLinkStyles
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.withLink
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.releasedeck.ui.components.PreviewApps
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

private enum class Kind { HEADING, BULLET, CODE, TEXT }

private data class NoteLine(val kind: Kind, val text: AnnotatedString)

private const val MAX_LINES = 80
private val comment = Regex("<!--.*?-->", RegexOption.DOT_MATCHES_ALL)
private val image = Regex("!\\[[^]]*]\\([^)]*\\)")
private val autolink = Regex("<(https?://[^>\\s]+)>")
private val tag = Regex("</?[a-zA-Z](?!ttps?://)[^>]*>")
private val bullet = Regex("^([-*+]|\\d+[.)])\\s+")
private val inlineToken = Regex("\\[([^]]+)]\\(([^)]*)\\)|https?://[^\\s<>()]+")
private val githubCompare = Regex("^https://github\\.com/[^/]+/[^/]+/compare/([^?#]+)", RegexOption.IGNORE_CASE)
private val githubPrOrIssue = Regex("^https://github\\.com/[^/]+/[^/]+/(?:pull|issues)/(\\d+)(?:[?#].*)?$", RegexOption.IGNORE_CASE)
private val githubCommit = Regex("^https://github\\.com/[^/]+/[^/]+/commit/([0-9a-f]{7,40})(?:[?#].*)?$", RegexOption.IGNORE_CASE)

/** GitHub's Markdown reduced to headings, bullets, bold, code, clickable links and plain text. */
private fun parseNotes(notes: String, linkStyles: TextLinkStyles, onOpenUrl: (String) -> Unit): List<NoteLine> {
  var inCode = false
  return notes
    .replace(comment, "")
    .replace(image, "")
    .replace(autolink, "$1")
    .replace(tag, "")
    .lineSequence()
    .mapNotNull { raw ->
      val line = raw.trim()
      when {
        line.startsWith("```") -> null.also { inCode = !inCode }
        inCode -> raw.trimEnd().takeIf { it.isNotEmpty() }?.let { NoteLine(Kind.CODE, AnnotatedString(it)) }
        line.none(Char::isLetterOrDigit) -> null
        line.startsWith("#") -> NoteLine(Kind.HEADING, inline(line.trimStart('#').replace("**", "").trim(), linkStyles, onOpenUrl))
        bullet.containsMatchIn(line) -> NoteLine(Kind.BULLET, inline(line.replace(bullet, ""), linkStyles, onOpenUrl))
        else -> NoteLine(Kind.TEXT, inline(line.removePrefix("> "), linkStyles, onOpenUrl))
      }
    }
    .take(MAX_LINES)
    .toList()
}

private fun shortUrlLabel(url: String): String {
  githubCompare.find(url)?.let { return it.groupValues[1] }
  githubPrOrIssue.find(url)?.let { return "#${it.groupValues[1]}" }
  githubCommit.find(url)?.let { return it.groupValues[1].take(7) }
  return url
}

private fun inline(text: String, linkStyles: TextLinkStyles, onOpenUrl: (String) -> Unit): AnnotatedString = buildAnnotatedString {
  var cursor = 0
  inlineToken.findAll(text).forEach { match ->
    appendBold(text.substring(cursor, match.range.first))
    val mdLabel = match.groups[1]?.value
    val mdUrl = match.groups[2]?.value?.trim()
    if (mdLabel != null && mdUrl != null) {
      val cleanLabel = if (mdLabel == mdUrl) shortUrlLabel(mdUrl) else mdLabel
      if (mdUrl.startsWith("https://", ignoreCase = true) || mdUrl.startsWith("http://", ignoreCase = true)) {
        withLink(LinkAnnotation.Url(mdUrl, linkStyles) { onOpenUrl(mdUrl) }) { appendBold(cleanLabel) }
      } else {
        appendBold(cleanLabel)
      }
      cursor = match.range.last + 1
    } else {
      val raw = match.value
      val trimmed = raw.trimEnd('.', ',', ';', ':', '!', '?', ')', '\'', '"')
      val trailing = raw.substring(trimmed.length)
      withLink(LinkAnnotation.Url(trimmed, linkStyles) { onOpenUrl(trimmed) }) { append(shortUrlLabel(trimmed)) }
      if (trailing.isNotEmpty()) appendBold(trailing)
      cursor = match.range.last + 1
    }
  }
  if (cursor < text.length) appendBold(text.substring(cursor))
}

private fun AnnotatedString.Builder.appendBold(text: String) {
  text.replace("`", "").split("**").forEachIndexed { i, part ->
    if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(part) } else append(part)
  }
}

@Composable
fun ReleaseNotes(notes: String, modifier: Modifier = Modifier, onOpenUrl: (String) -> Unit = {}) {
  val linkColor = MaterialTheme.colorScheme.secondary
  val linkStyles = remember(linkColor) {
    TextLinkStyles(style = SpanStyle(color = linkColor, textDecoration = TextDecoration.Underline))
  }
  val lines = remember(notes, linkStyles, onOpenUrl) { parseNotes(notes, linkStyles, onOpenUrl) }
  SelectionContainer(modifier) {
    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
      if (lines.isEmpty()) Body(AnnotatedString("This release has no notes."))
      lines.forEachIndexed { i, line ->
        when (line.kind) {
          Kind.HEADING ->
            Text(
              line.text,
              Modifier.padding(top = if (i == 0) 0.dp else 8.dp),
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.SemiBold,
            )
          Kind.BULLET -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Body(AnnotatedString("•")); Body(line.text, Modifier.weight(1f)) }
          Kind.CODE ->
            Text(line.text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Kind.TEXT -> Body(line.text)
        }
      }
    }
  }
}

@Composable
private fun Body(text: AnnotatedString, modifier: Modifier = Modifier) =
  Text(text, modifier, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Preview
@Composable
private fun NotesPreview() = DeckPreview {
  ReleaseNotes(
    "${PreviewApps.update.latestNotes}\n- See [docs](https://github.com/RikkaApps/Shizuku) and https://github.com/RikkaApps/Shizuku/pull/376\n**Full Changelog**: https://github.com/RikkaApps/Shizuku/compare/v13.5.4...v13.6.0",
    Modifier.padding(16.dp),
  )
}

@Preview
@Composable
private fun NotesDarkPreview() = DeckPreview(dark = true) {
  ReleaseNotes(
    "${PreviewApps.update.latestNotes}\n**Full Changelog**: https://github.com/RikkaApps/Shizuku/compare/v13.5.4...v13.6.0",
    Modifier.padding(16.dp),
  )
}
