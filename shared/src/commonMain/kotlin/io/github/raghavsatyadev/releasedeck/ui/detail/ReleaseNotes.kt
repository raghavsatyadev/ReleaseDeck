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
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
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
private val link = Regex("\\[([^]]+)]\\([^)]*\\)")
private val tag = Regex("</?[a-zA-Z][^>]*>")
private val bullet = Regex("^([-*+]|\\d+[.)])\\s+")

/** GitHub's Markdown reduced to headings, bullets, bold, code and plain text. */
private fun parseNotes(notes: String): List<NoteLine> {
  var inCode = false
  return notes
    .replace(comment, "")
    .replace(image, "")
    .replace(link, "$1")
    .replace(tag, "")
    .lineSequence()
    .mapNotNull { raw ->
      val line = raw.trim()
      when {
        line.startsWith("```") -> null.also { inCode = !inCode }
        inCode -> raw.trimEnd().takeIf { it.isNotEmpty() }?.let { NoteLine(Kind.CODE, AnnotatedString(it)) }
        line.none(Char::isLetterOrDigit) -> null
        line.startsWith("#") -> NoteLine(Kind.HEADING, AnnotatedString(line.trimStart('#').replace("**", "").trim()))
        bullet.containsMatchIn(line) -> NoteLine(Kind.BULLET, bold(line.replace(bullet, "")))
        else -> NoteLine(Kind.TEXT, bold(line.removePrefix("> ")))
      }
    }
    .take(MAX_LINES)
    .toList()
}

private fun bold(text: String): AnnotatedString = buildAnnotatedString {
  text.replace("`", "").split("**").forEachIndexed { i, part ->
    if (i % 2 == 1) withStyle(SpanStyle(fontWeight = FontWeight.SemiBold)) { append(part) } else append(part)
  }
}

@Composable
fun ReleaseNotes(notes: String, modifier: Modifier = Modifier) {
  val lines = remember(notes) { parseNotes(notes) }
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
          Kind.BULLET -> Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) { Body(AnnotatedString("•")); Body(line.text) }
          Kind.CODE ->
            Text(line.text, style = MaterialTheme.typography.bodySmall, fontFamily = FontFamily.Monospace, color = MaterialTheme.colorScheme.onSurfaceVariant)
          Kind.TEXT -> Body(line.text)
        }
      }
    }
  }
}

@Composable
private fun Body(text: AnnotatedString) =
  Text(text, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)

@Preview
@Composable
private fun NotesPreview() = DeckPreview { ReleaseNotes(PreviewApps.update.latestNotes, Modifier.padding(16.dp)) }

@Preview
@Composable
private fun NotesDarkPreview() = DeckPreview(dark = true) { ReleaseNotes(PreviewApps.update.latestNotes, Modifier.padding(16.dp)) }
