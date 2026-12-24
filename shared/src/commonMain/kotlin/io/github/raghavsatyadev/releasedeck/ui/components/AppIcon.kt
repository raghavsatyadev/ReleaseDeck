package io.github.raghavsatyadev.releasedeck.ui.components

import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.platform.DeckPlatform
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** Real app icons, read once per installed version. */
class AppIcons(private val platform: DeckPlatform) {
  private val loaded = mutableStateMapOf<String, ImageBitmap?>()

  fun peek(key: String): ImageBitmap? = loaded[key]

  suspend fun tracked(key: String, app: TrackedApp): ImageBitmap? = load(key) { platform.icon(app) }

  suspend fun installed(key: String, app: InstalledApp): ImageBitmap? = load(key) { platform.installedIcon(app) }

  private suspend fun load(key: String, read: suspend () -> ImageBitmap?): ImageBitmap? {
    if (key !in loaded) loaded[key] = read()
    return loaded[key]
  }
}

/** Null in previews, where every app shows its first letter. */
val LocalAppIcons = staticCompositionLocalOf<AppIcons?> { null }

/** The followed app's own icon, with an amber mark while an update waits. */
@Composable
fun TrackedAppIcon(app: TrackedApp, hasUpdate: Boolean, modifier: Modifier = Modifier, size: Dp = 40.dp) {
  val icons = LocalAppIcons.current
  val key = "${app.id}:${app.installedVersion}"
  val bitmap by produceState(icons?.peek(key), icons, key) { value = icons?.tracked(key, app) }
  Box(modifier.clearAndSetSemantics {}) {
    IconImage(bitmap, app.name, size)
    if (hasUpdate) {
      Box(
        Modifier.align(Alignment.BottomEnd)
          .offset(x = 4.dp, y = 4.dp)
          .background(MaterialTheme.colorScheme.surfaceContainerLow, CircleShape)
          .padding(2.dp)
          .background(MaterialTheme.colorScheme.tertiary, CircleShape)
          .padding(2.dp)
      ) {
        Icon(DeckIcons.Download, null, Modifier.size(12.dp), tint = MaterialTheme.colorScheme.onTertiary)
      }
    }
  }
}

@Composable
fun InstalledAppIcon(app: InstalledApp, modifier: Modifier = Modifier, size: Dp = 40.dp) {
  val icons = LocalAppIcons.current
  val key = "installed:${app.id}"
  val bitmap by produceState(icons?.peek(key), icons, key) { value = icons?.installed(key, app) }
  Box(modifier.clearAndSetSemantics {}) { IconImage(bitmap, app.name, size) }
}

@Composable
private fun IconImage(bitmap: ImageBitmap?, name: String, size: Dp) {
  if (bitmap != null) {
    Image(bitmap, contentDescription = null, modifier = Modifier.size(size).clip(RoundedCornerShape(size * 0.28f)))
    return
  }
  val scheme = MaterialTheme.colorScheme
  Box(
    Modifier.size(size).background(scheme.secondaryContainer, RoundedCornerShape(size * 0.28f)),
    contentAlignment = Alignment.Center,
  ) {
    Text(
      name.firstOrNull { it.isLetterOrDigit() }?.uppercase() ?: "?",
      style = if (size > 48.dp) MaterialTheme.typography.headlineSmall else MaterialTheme.typography.titleMedium,
      fontWeight = FontWeight.Bold,
      color = scheme.onSecondaryContainer,
    )
  }
}

@Preview
@Composable
private fun AppIconPreview() = DeckPreview {
  Box(Modifier.padding(16.dp)) { TrackedAppIcon(PreviewApps.update, hasUpdate = true) }
}

@Preview
@Composable
private fun AppIconDarkPreview() = DeckPreview(dark = true) {
  Box(Modifier.padding(16.dp)) { TrackedAppIcon(PreviewApps.update, hasUpdate = true) }
}
