package io.github.raghavsatyadev.releasedeck.ui.components

import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.appkit.energy.EnergyButton
import io.github.raghavsatyadev.appkit.energy.EnergyDialog
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** AppKit's `ConfirmDialog` is for deletions (red button); allowing installs is a normal action. */
@Composable
fun InstallPermissionDialog(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
  EnergyDialog(
    onDismissRequest = onDismiss,
    title = { Text("Allow app installs") },
    text = {
      Text("Android needs your permission before ReleaseDeck can install updates. Turn it on in the next screen, then come back.")
    },
    confirmButton = {
      EnergyButton(onClick = onOpenSettings) { Text("Open settings") }
    },
    dismissButton = {
      EnergyGhostButton(onClick = onDismiss) { Text("Not now") }
    },
  )
}

@Preview
@Composable
private fun InstallPermissionDialogPreview() {
  DeckPreview(dark = false) { InstallPermissionDialog({}, {}) }
}
