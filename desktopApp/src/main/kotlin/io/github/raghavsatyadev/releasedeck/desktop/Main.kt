package io.github.raghavsatyadev.releasedeck.desktop

import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.toComposeImageBitmap
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Window
import androidx.compose.ui.window.application
import androidx.compose.ui.window.rememberWindowState
import com.sun.jna.Native
import com.sun.jna.Platform
import com.sun.jna.ptr.IntByReference
import com.sun.jna.win32.StdCallLibrary
import com.sun.jna.win32.W32APIOptions
import io.github.raghavsatyadev.appkit.desktop.tray.enableWindowsDarkAppMode
import io.github.raghavsatyadev.appkit.desktop.window.AppWindowFrame
import io.github.raghavsatyadev.appkit.desktop.window.SingleInstance
import io.github.raghavsatyadev.appkit.diagnostics.DesktopDiagnosticsPlatform
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsConfig
import io.github.raghavsatyadev.appkit.diagnostics.DiagnosticsManager
import io.github.raghavsatyadev.appkit.motion.LocalReduceMotion
import io.github.raghavsatyadev.releasedeck.DeckServices
import io.github.raghavsatyadev.releasedeck.data.deckSettings
import io.github.raghavsatyadev.releasedeck.data.openDeckDatabase
import io.github.raghavsatyadev.releasedeck.github.HttpGitHubApi
import io.github.raghavsatyadev.releasedeck.platform.DesktopPlatform
import io.github.raghavsatyadev.releasedeck.ui.DeckApp
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckTheme
import java.awt.Dimension
import java.io.File
import javax.imageio.ImageIO
import kotlin.concurrent.thread
import kotlin.system.exitProcess
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withTimeoutOrNull

/**
 * Closing the window quits, unless "Start with Windows" is on: then the app stays in the tray and
 * the daily check keeps running. `-Dreleasedeck.variant=dev` runs
 * beside the installed app with its own name, data and settings.
 */
fun main(args: Array<String>) {
  enableWindowsDarkAppMode()
  val dev = System.getProperty("releasedeck.variant") != "prod"
  val name = if (dev) "ReleaseDeck [D]" else "ReleaseDeck"
  val dataDir = File(System.getProperty("user.home"), if (dev) ".releasedeck-dev" else ".releasedeck")
  val shows = MutableStateFlow(0)
  if (!SingleInstance(File(dataDir, "instance")).acquire(onShow = { shows.value++ })) exitProcess(0)
  val version = System.getProperty("jpackage.app-version") ?: "1.0.0-dev"
  DiagnosticsManager.initialize(
    DiagnosticsConfig("ReleaseDeck", version, "raghavsatyadev/ReleaseDeck"),
    DesktopDiagnosticsPlatform(name),
  )
  val startup = StartWithWindows(name)
  val services = startServices(dataDir, dev, "ReleaseDeck/$version", startup)
  val inTray = StartWithWindows.TRAY_ARG in args && startup.on.value

  application(exitProcessOnExit = false) {
    val theme by services.prefs.theme.collectAsState()
    val show by shows.collectAsState()
    val windowIcon = remember { appIcon() }
    val keepRunning by startup.on.collectAsState()
    var open by remember { mutableStateOf(!inTray) }
    LaunchedEffect(show) { if (show > 0) open = true }
    if (keepRunning) {
      DeckTray(name, dev, theme, services, windowOpen = open, onOpen = { shows.value++ }, onQuit = ::exitApplication)
    }
    if (!open) return@application
    Window(
      onCloseRequest = { if (keepRunning) open = false else exitApplication() },
      title = name,
      icon = windowIcon,
      state = rememberWindowState(width = 1280.dp, height = 840.dp),
    ) {
      LaunchedEffect(Unit) { window.minimumSize = Dimension(900, 620) }
      LaunchedEffect(show) {
        window.isMinimized = false
        window.toFront()
        window.requestFocus()
      }
      // Coming back to the window re-reads installed versions from Windows, never GitHub.
      var resumes by remember { mutableIntStateOf(0) }
      val focused = LocalWindowInfo.current.isWindowFocused
      LaunchedEffect(focused) { if (focused) resumes++ }
      val reduceMotion = remember(resumes) { windowsReduceMotion() }
      CompositionLocalProvider(LocalReduceMotion provides reduceMotion) {
        DeckTheme(mode = theme) {
          AppWindowFrame(title = name, icon = windowIcon, dark = theme.isDark) {
            DeckApp(services, resumes, wrapTheme = false)
          }
        }
      }
    }
  }
  runBlocking { withTimeoutOrNull(EXIT_WAIT_MS) { services.shutdown() } }
  exitProcess(0)
}

private fun startServices(dataDir: File, dev: Boolean, userAgent: String, startup: StartWithWindows): DeckServices {
  val platform = DesktopPlatform(dataDir)
  val services =
    DeckServices(
      settings = deckSettings(dev),
      openDatabase = { openDeckDatabase(dataDir, dev) },
      platform = platform,
      github = HttpGitHubApi(userAgent),
      userAgent = userAgent,
      now = System::currentTimeMillis,
      background = { startup },
    )
  thread(name = "clean-downloads") { platform.cleanDownloads() }
  services.engine.start()
  return services
}

private fun appIcon(): Painter? =
  Thread.currentThread().contextClassLoader.getResourceAsStream("app_icon.png")?.use { stream ->
    ImageIO.read(stream)?.toComposeImageBitmap()?.let(::BitmapPainter)
  }

private fun windowsReduceMotion(): Boolean {
  if (!Platform.isWindows()) return false
  return runCatching {
    val on = IntByReference(1)
    WinMotionApi.INSTANCE.SystemParametersInfo(SPI_GETCLIENTAREAANIMATION, 0, on, 0) && on.value == 0
  }.getOrDefault(false)
}

@Suppress("FunctionName")
private interface WinMotionApi : StdCallLibrary {
  fun SystemParametersInfo(action: Int, param: Int, value: IntByReference, flags: Int): Boolean

  companion object {
    val INSTANCE: WinMotionApi = Native.load("user32", WinMotionApi::class.java, W32APIOptions.DEFAULT_OPTIONS)
  }
}

private const val SPI_GETCLIENTAREAANIMATION = 0x1042
private const val EXIT_WAIT_MS = 10_000L
