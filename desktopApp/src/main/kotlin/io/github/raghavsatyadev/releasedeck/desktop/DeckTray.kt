package io.github.raghavsatyadev.releasedeck.desktop

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import io.github.raghavsatyadev.appkit.desktop.tray.TrayFlyoutIcons
import io.github.raghavsatyadev.appkit.desktop.tray.TrayFlyoutWindow
import io.github.raghavsatyadev.appkit.desktop.tray.TrayIcon
import io.github.raghavsatyadev.appkit.desktop.tray.TrayMenuItem
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.releasedeck.DeckServices
import io.github.raghavsatyadev.releasedeck.engine.updateNews
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckTheme
import kotlinx.coroutines.delay

/** The tray icon while "Start with Windows" is on, and the daily check while the window is closed. */
@Composable
fun DeckTray(
  name: String,
  dev: Boolean,
  theme: AppThemeMode,
  services: DeckServices,
  windowOpen: Boolean,
  onOpen: () -> Unit,
  onQuit: () -> Unit,
) {
  val open by rememberUpdatedState(onOpen)
  val quit by rememberUpdatedState(onQuit)
  val tray = remember {
    TrayIcon.create(
      tooltip = name,
      menu =
        listOf(
          TrayMenuItem("Open $name", TrayFlyoutIcons.OpenWindow) { open() },
          TrayMenuItem("Quit", TrayFlyoutIcons.Quit, dividerBefore = true) { quit() },
        ),
      windowClass = if (dev) "releasedeck.dev.tray" else "releasedeck.tray",
      onOpen = { open() },
    )
  }
  DisposableEffect(tray) { onDispose { tray.close() } }
  LaunchedEffect(windowOpen) {
    if (windowOpen) return@LaunchedEffect
    while (true) {
      val updates = services.engine.checkInBackground()
      if (updates.isNotEmpty()) {
        val (title, text) = updateNews(updates)
        tray.notify(title, text, sound = false)
      }
      delay(CHECK_POLL_MS)
    }
  }
  val menuRequest by tray.menuRequests.collectAsState()
  menuRequest?.let { request ->
    TrayFlyoutWindow(
      request = request,
      items = tray.menuItems,
      onDismiss = tray::dismissMenu,
      title = name,
      theme = { content -> DeckTheme(theme, content) },
    )
  }
}

private const val CHECK_POLL_MS = 5 * 60 * 1000L
