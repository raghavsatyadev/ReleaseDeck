package io.github.raghavsatyadev.releasedeck.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.LocalAppEnergyHue
import io.github.raghavsatyadev.appkit.energy.energyDarkColorScheme
import io.github.raghavsatyadev.appkit.energy.energyLightColorScheme
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveAppTheme

/** Corners of one row in a grouped list: 24dp outside, 4dp inside. */
fun segmentedItemShape(index: Int, count: Int): RoundedCornerShape {
  if (count <= 1) return RoundedCornerShape(24.dp)
  return when (index) {
    0 -> RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    count - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 24.dp, bottomEnd = 24.dp)
    else -> RoundedCornerShape(4.dp)
  }
}

/** Borealis Cobalt + Emerald + Gold theme for ReleaseDeck (Android + Desktop). */
@Composable
fun DeckTheme(mode: AppThemeMode, content: @Composable () -> Unit) {
  val dark = mode == AppThemeMode.DARK
  val scheme =
    if (dark) {
      energyDarkColorScheme(
        hue = EnergyHue.Cobalt,
        secondary = EnergyHue.Emerald,
        tertiary = EnergyHue.Gold,
      )
    } else {
      energyLightColorScheme(
        hue = EnergyHue.Cobalt,
        secondary = EnergyHue.Emerald,
        tertiary = EnergyHue.Gold,
      )
    }
  CompositionLocalProvider(LocalAppEnergyHue provides EnergyHue.Cobalt) {
    ExpressiveAppTheme(mode = mode, colorScheme = scheme, content = content)
  }
}

@Composable
fun DeckPreview(dark: Boolean = false, content: @Composable () -> Unit) {
  DeckTheme(mode = AppThemeMode.of(dark)) {
    Surface(color = MaterialTheme.colorScheme.background, content = content)
  }
}
