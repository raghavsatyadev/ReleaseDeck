@file:OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalLayoutApi::class)

package io.github.raghavsatyadev.releasedeck.ui.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.AppKitIcons
import io.github.raghavsatyadev.appkit.components.ConfirmDialog
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsSettingsSection
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeSwitchRow
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.ui.UpdateSettingsRow
import io.github.raghavsatyadev.releasedeck.ui.DeckActions
import io.github.raghavsatyadev.releasedeck.ui.LocalAppUpdates
import io.github.raghavsatyadev.releasedeck.ui.components.CardTitle
import io.github.raghavsatyadev.releasedeck.ui.components.DeckCard
import io.github.raghavsatyadev.releasedeck.ui.components.DeckTopBar
import io.github.raghavsatyadev.releasedeck.ui.components.MainButton
import io.github.raghavsatyadev.releasedeck.ui.components.TonalButton
import io.github.raghavsatyadev.releasedeck.ui.setup.SwitchCard
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

private const val NEW_TOKEN_URL = "https://github.com/settings/personal-access-tokens/new"

/** Same order as the sibling apps: appearance, this app's own options, setup guide, diagnostics, updates. */
@Composable
fun SettingsScreen(
  theme: AppThemeMode,
  isDesktop: Boolean,
  autoCheck: Boolean,
  background: Boolean?,
  developer: Boolean,
  hasToken: Boolean,
  actions: DeckActions,
  onBack: () -> Unit,
  savingToken: Boolean = false,
  tokenError: String? = null,
  showDiagnostics: Boolean = true,
  updates: AppUpdates = LocalAppUpdates.current,
) {
  Scaffold(topBar = { DeckTopBar("Settings", onBack) }) { padding ->
    Column(
      Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(rememberScrollState()).padding(vertical = 16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(Modifier.widthIn(max = 712.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        // This row brings its own 16dp side padding.
        ExpressiveThemeSwitchRow(mode = theme, onModeChange = actions.onTheme, title = "Appearance")
        Column(Modifier.padding(horizontal = 16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
          SwitchCard(
            "Automatic check",
            "Looks for updates once every 24 hours while ReleaseDeck is open. Nothing is downloaded or installed by itself",
            autoCheck,
            actions.onAutoCheck,
          )
          if (background != null) {
            SwitchCard(
              if (isDesktop) "Start with Windows" else "Check in the background",
              if (isDesktop) "Starts in the tray after you sign in, and stays there when you close the window, so the daily check still runs"
              else "Runs the same daily check while ReleaseDeck is closed and shows a notification when it finds a new version",
              background,
              actions.onBackgroundCheck,
            )
          }
          SwitchCard(
            "Developer checks",
            "Check for updates on every tap instead of once every 24 hours. GitHub's own hourly limit still applies",
            developer,
            actions.onDeveloper,
          )
          TokenCard(hasToken, savingToken, tokenError, actions)
          DeckCard {
            Row(horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
              CardTitle("Setup Guide", "Shows the first steps again", Modifier.weight(1f))
              TonalButton("Re-run", actions.onRerunSetup, icon = DeckIcons.PlayCircle)
            }
          }
          if (showDiagnostics) DiagnosticsSettingsSection()
          if (updates.isEnabled) {
            Surface(shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceContainerLow) { UpdateSettingsRow(updates) }
          }
        }
      }
    }
  }
}

@Composable
private fun TokenCard(hasToken: Boolean, savingToken: Boolean, tokenError: String?, actions: DeckActions) {
  var draft by remember { mutableStateOf("") }
  var confirmRemove by remember { mutableStateOf(false) }
  LaunchedEffect(hasToken) { if (hasToken) draft = "" }
  if (confirmRemove) {
    ConfirmDialog(
      icon = DeckIcons.Delete,
      title = "Remove the GitHub token?",
      text = "ReleaseDeck deletes it from this device. GitHub then allows 60 requests an hour until you add one again.",
      confirmLabel = "Remove token",
      onConfirm = {
        confirmRemove = false
        actions.onToken(null)
      },
      onDismiss = { confirmRemove = false },
    )
  }
  DeckCard {
    CardTitle(
      "GitHub token",
      if (hasToken) "Saved and encrypted on this device. GitHub allows 5,000 requests an hour"
      else "Optional. GitHub allows 60 requests an hour without one and 5,000 with one. It needs no permissions and is stored encrypted",
    )
    if (hasToken) {
      TonalButton("Remove token", { confirmRemove = true }, icon = DeckIcons.Delete)
      return@DeckCard
    }
    OutlinedTextField(
      value = draft,
      onValueChange = { draft = it },
      modifier = Modifier.fillMaxWidth(),
      label = { Text("Token") },
      singleLine = true,
      enabled = !savingToken,
      isError = tokenError != null,
      supportingText = tokenError?.let { msg -> { Text(msg) } },
      visualTransformation = PasswordVisualTransformation(),
      keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Password),
    )
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      MainButton(
        if (savingToken) "Verifying…" else "Save token",
        { actions.onToken(draft) },
        icon = DeckIcons.Key,
        enabled = draft.isNotBlank() && !savingToken,
      )
      TonalButton("Create one on GitHub", { actions.onOpenUrl(NEW_TOKEN_URL) }, icon = AppKitIcons.OpenInNew)
    }
  }
}

@Preview(name = "Settings", widthDp = 412, heightDp = 880)
@Composable
private fun SettingsPreview() = DeckPreview {
  SettingsScreen(AppThemeMode.LIGHT, isDesktop = false, autoCheck = true, background = true, developer = false, hasToken = false, DeckActions(), {}, showDiagnostics = false)
}

@Preview(name = "Settings dark", widthDp = 412, heightDp = 880)
@Composable
private fun SettingsDarkPreview() = DeckPreview(dark = true) {
  SettingsScreen(AppThemeMode.DARK, isDesktop = true, autoCheck = false, background = false, developer = true, hasToken = true, DeckActions(), {}, showDiagnostics = false)
}
