package io.github.raghavsatyadev.releasedeck.ui.components

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** AppKit's `ConfirmDialog` is for deletions (red button); allowing installs is a normal action. */
@Composable
fun InstallPermissionDialog(onOpenSettings: () -> Unit, onDismiss: () -> Unit) {
  AlertDialog(
    modifier = Modifier.padding(horizontal = 16.dp).widthIn(max = 520.dp).fillMaxWidth(),
    properties = DialogProperties(usePlatformDefaultWidth = false),
    onDismissRequest = onDismiss,
    icon = { Icon(DeckIcons.Download, contentDescription = null) },
    title = { Text("Allow app installs") },
    text = {
      Text("Android needs your permission before ReleaseDeck can install updates. Turn it on in the next screen, then come back.")
    },
    confirmButton = {
      Button(onClick = onOpenSettings, shapes = ButtonDefaults.shapes()) { Text("Open settings") }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text("Not now") }
    },
  )
}

@Preview
@Composable
private fun InstallPermissionDialogPreview() {
  DeckPreview(dark = false) { InstallPermissionDialog({}, {}) }
}
