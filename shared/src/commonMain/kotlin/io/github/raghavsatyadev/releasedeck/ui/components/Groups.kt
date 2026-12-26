@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.releasedeck.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.theme.ui.TextContrast
import io.github.raghavsatyadev.appkit.theme.ui.atLeast
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** The bar of every screen behind Home. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DeckTopBar(title: String, onBack: () -> Unit, actions: @Composable RowScope.() -> Unit = {}) {
  TopAppBar(
    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
    navigationIcon = { IconButton(onClick = onBack) { Icon(DeckIcons.Back, contentDescription = "Back") } },
    title = {
      Text(title, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, maxLines = 1, overflow = TextOverflow.Ellipsis)
    },
    actions = actions,
  )
}

@Composable
fun DeckCard(
  modifier: Modifier = Modifier,
  color: Color = MaterialTheme.colorScheme.surfaceContainerLow,
  content: @Composable ColumnScope.() -> Unit,
) {
  Surface(modifier, shape = RoundedCornerShape(24.dp), color = color) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp), content = content)
  }
}

@Composable
fun CardTitle(title: String, hint: String? = null, modifier: Modifier = Modifier) {
  Column(modifier, verticalArrangement = Arrangement.spacedBy(2.dp)) {
    Text(title, Modifier.semantics { heading() }, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
    if (hint != null) Text(hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
fun SectionHeader(title: String, modifier: Modifier = Modifier, action: (@Composable () -> Unit)? = null) {
  Row(
    modifier.fillMaxWidth().heightIn(min = if (action == null) 24.dp else 48.dp).padding(horizontal = 4.dp),
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Text(
      title,
      Modifier.weight(1f).semantics { heading() },
      style = MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.SemiBold,
    )
    action?.invoke()
  }
}

/** One row of a grouped list. */
@Composable
fun GroupRow(
  title: String,
  subtitle: String?,
  index: Int,
  count: Int,
  modifier: Modifier = Modifier,
  selected: Boolean = false,
  subtitleColor: Color = MaterialTheme.colorScheme.onSurfaceVariant,
  subtitleLines: Int = 2,
  onClick: (() -> Unit)? = null,
  leading: (@Composable () -> Unit)? = null,
  trailing: (@Composable () -> Unit)? = null,
  below: (@Composable () -> Unit)? = null,
) {
  val scheme = MaterialTheme.colorScheme
  val container by
    animateColorAsState(
      if (selected) scheme.secondaryContainer else scheme.surfaceContainerLow,
      MaterialTheme.motionScheme.defaultEffectsSpec(),
    )
  val radiusSpec = AppMotion.effectsOrSnap<Dp>(animationsEnabled())
  val topRadius by animateDpAsState(if (count <= 1 || index == 0) 24.dp else 4.dp, radiusSpec, label = "topRadius")
  val bottomRadius by animateDpAsState(if (count <= 1 || index == count - 1) 24.dp else 4.dp, radiusSpec, label = "bottomRadius")
  val shape = RoundedCornerShape(topStart = topRadius, topEnd = topRadius, bottomStart = bottomRadius, bottomEnd = bottomRadius)
  Surface(modifier.fillMaxWidth(), shape = shape, color = container) {
    Column((if (onClick == null) Modifier else Modifier.clickable(onClick = onClick)).padding(horizontal = 14.dp, vertical = 12.dp)) {
      Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
        leading?.invoke()
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
          Text(
            title,
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = if (selected) scheme.onSecondaryContainer else scheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          if (!subtitle.isNullOrBlank()) {
            Text(
              subtitle,
              style = MaterialTheme.typography.bodySmall.tabular,
              color =
                when {
                  !selected -> subtitleColor
                  subtitleColor == scheme.onSurfaceVariant -> scheme.onSecondaryContainer
                  else -> subtitleColor.atLeast(TextContrast, listOf(scheme.secondaryContainer))
                },
              maxLines = subtitleLines,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        trailing?.invoke()
      }
      below?.invoke()
    }
  }
}

/** A small icon in a tinted square, for rows without an app icon. */
@Composable
fun RowIcon(icon: ImageVector, tint: Color = MaterialTheme.colorScheme.onSurfaceVariant) {
  Surface(shape = RoundedCornerShape(12.dp), color = MaterialTheme.colorScheme.surfaceContainerHigh) {
    Box(Modifier.size(38.dp), contentAlignment = Alignment.Center) { Icon(icon, null, Modifier.size(20.dp), tint = tint) }
  }
}

@Composable
fun TonalButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
  FilledTonalButton(onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled, shapes = ButtonDefaults.shapes()) { ButtonLabel(text, icon) }
}

@Composable
fun MainButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier, icon: ImageVector? = null, enabled: Boolean = true) {
  Button(onClick, modifier = modifier.heightIn(min = 48.dp), enabled = enabled, shapes = ButtonDefaults.shapes()) { ButtonLabel(text, icon) }
}

@Composable
private fun RowScope.ButtonLabel(text: String, icon: ImageVector?) {
  if (icon != null) {
    Icon(icon, contentDescription = null, modifier = Modifier.size(ButtonDefaults.IconSize))
    Spacer(Modifier.width(ButtonDefaults.IconSpacing))
  }
  Text(text, maxLines = 1, softWrap = false, style = MaterialTheme.typography.labelLarge.tabular)
}

@Composable
private fun GroupsSample() {
  Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    SectionHeader("Updates") { MainButton("Update all", {}, icon = DeckIcons.Download) }
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      GroupRow("VLC", "3.6.2 → 3.6.5", 0, 2, leading = { RowIcon(DeckIcons.Folder) }, trailing = { TonalButton("Update", {}) })
      GroupRow("NewPipe", "Selected", 1, 2, selected = true, leading = { RowIcon(DeckIcons.Key) })
    }
    DeckCard { CardTitle("Setup guide", "Shows the first steps again") }
  }
}

@Preview
@Composable
private fun GroupsPreview() = DeckPreview { GroupsSample() }

@Preview
@Composable
private fun GroupsDarkPreview() = DeckPreview(dark = true) { GroupsSample() }
