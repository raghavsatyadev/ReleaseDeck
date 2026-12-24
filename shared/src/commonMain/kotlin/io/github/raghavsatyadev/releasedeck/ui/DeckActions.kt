package io.github.raghavsatyadev.releasedeck.ui

import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.NoOpAppUpdates

/** Everything the screens can ask for; the defaults do nothing, for previews. */
@Immutable
data class DeckActions(
  val onTheme: (AppThemeMode) -> Unit = {},
  val onRetryStorage: () -> Unit = {},
  val onCheck: () -> Unit = {},
  val onUpdate: (String) -> Unit = {},
  val onUpdateAll: () -> Unit = {},
  val onCancel: (String) -> Unit = {},
  val onDismissJob: (String) -> Unit = {},
  val onSkip: (String) -> Unit = {},
  val onUnskip: (String) -> Unit = {},
  val onMarkInstalled: (String) -> Unit = {},
  val onRemove: (String) -> Unit = {},
  val onOpenUrl: (String) -> Unit = {},
  val onDeveloper: (Boolean) -> Unit = {},
  val onAutoCheck: (Boolean) -> Unit = {},
  val onBackgroundCheck: (Boolean) -> Unit = {},
  val onToken: (String?) -> Unit = {},
  val onRerunSetup: () -> Unit = {},
)

/** ReleaseDeck's own updater; does nothing in Prod builds and on desktop. */
val LocalAppUpdates = staticCompositionLocalOf<AppUpdates> { NoOpAppUpdates(currentVersion = "") }
