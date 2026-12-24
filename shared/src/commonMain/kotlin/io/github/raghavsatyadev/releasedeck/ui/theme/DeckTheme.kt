package io.github.raghavsatyadev.releasedeck.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.BrandPalette
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveAppTheme

/** Spruce green for actions, slate blue for links to GitHub, amber only for waiting updates. */
val DeckPalette =
  BrandPalette(
    primaryLight = Color(0xFF1F6B4F),
    primaryDark = Color(0xFF8AD6B1),
    secondaryLight = Color(0xFF3F6287),
    secondaryDark = Color(0xFFA8C9EE),
    tertiaryLight = Color(0xFF8A5A00),
    tertiaryDark = Color(0xFFF5BD5C),
    errorLight = Color(0xFFBA1A1A),
    errorDark = Color(0xFFFFB4AB),
    surfaceLight = Color(0xFFF6FAF6),
    surfaceDark = Color(0xFF111613),
    inkLight = Color(0xFF17201B),
    inkDark = Color(0xFFE2EAE4),
  )

/** Corners of one row in a grouped list: 24dp outside, 4dp inside. */
fun segmentedItemShape(index: Int, count: Int): RoundedCornerShape {
  if (count <= 1) return RoundedCornerShape(24.dp)
  return when (index) {
    0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    count - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(4.dp)
  }
}

@Composable
fun DeckTheme(mode: AppThemeMode, content: @Composable () -> Unit) {
  ExpressiveAppTheme(mode = mode, palette = DeckPalette, content = content)
}

@Composable
fun DeckPreview(dark: Boolean = false, content: @Composable () -> Unit) {
  DeckTheme(mode = AppThemeMode.of(dark)) {
    Surface(color = MaterialTheme.colorScheme.surface, content = content)
  }
}
