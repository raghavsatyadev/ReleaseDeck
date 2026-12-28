package io.github.raghavsatyadev.releasedeck.ui

import androidx.compose.material3.SnackbarHostState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import io.github.raghavsatyadev.appkit.diagnostics.ui.DiagnosticsHost
import io.github.raghavsatyadev.appkit.updater.ui.UpdateDialog
import io.github.raghavsatyadev.releasedeck.DeckServices
import io.github.raghavsatyadev.releasedeck.ui.components.AppIcons
import io.github.raghavsatyadev.releasedeck.ui.components.LocalAppIcons
import io.github.raghavsatyadev.releasedeck.ui.setup.SetupActions
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch

private const val AUTO_CHECK_POLL_MS = 5 * 60 * 1000L

/** The whole app. [resumes] changes whenever the window is in front again. */
@Composable
fun DeckApp(services: DeckServices, resumes: Int, wrapTheme: Boolean = true) {
  val theme by services.prefs.theme.collectAsState()
  val content: @Composable () -> Unit = {
    DeckRoot(services, resumes)
    DiagnosticsHost()
    UpdateDialog(LocalAppUpdates.current)
  }
  if (wrapTheme) DeckTheme(theme, content) else content()
}

@Composable
private fun DeckRoot(services: DeckServices, resumes: Int) {
  val deck by services.engine.state.collectAsState()
  // Immediate, so typed text comes back in the same frame and the cursor stays in place.
  val add by services.add.state.collectAsState(Dispatchers.Main.immediate)
  val setup by services.setup.state.collectAsState(Dispatchers.Main.immediate)
  val theme by services.prefs.theme.collectAsState()
  val onboarded by services.prefs.onboardingComplete.collectAsState()
  val autoCheck by services.prefs.autoCheck.collectAsState()
  val background by services.background.on.collectAsState()
  val canInstall = remember(resumes) { services.platform.canInstall() }
  val snackbar = remember { SnackbarHostState() }
  val scope = rememberCoroutineScope()

  LaunchedEffect(resumes) {
    services.engine.refreshInstalled()
    services.background.refresh()
  }
  // Only while the app is on screen; BackgroundCheck covers the rest when the user asked for it.
  val lifecycle = LocalLifecycleOwner.current.lifecycle
  LaunchedEffect(lifecycle, onboarded, autoCheck) {
    if (!onboarded || !autoCheck) return@LaunchedEffect
    lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
      while (true) {
        services.engine.checkIfDue()
        delay(AUTO_CHECK_POLL_MS)
      }
    }
  }
  LaunchedEffect(Unit) { services.engine.messages.collectLatest { snackbar.showSnackbar(it) } }

  val actions = remember(services) {
    val engine = services.engine
    DeckActions(
      onTheme = services.prefs::setTheme,
      onRetryStorage = engine::open,
      onCheck = engine::check,
      onUpdate = engine::update,
      onUpdateAll = engine::updateAll,
      onCancel = engine::cancel,
      onDismissJob = engine::dismissJob,
      onSkip = engine::skip,
      onUnskip = engine::unskip,
      onMarkInstalled = engine::markInstalled,
      onRemove = engine::remove,
      onOpenUrl = engine::openUrl,
      onDeveloper = services.prefs::setDeveloper,
      onAutoCheck = { on ->
        services.prefs.setAutoCheck(on)
        if (!on) services.background.set(false)
      },
      onBackgroundCheck = { on ->
        if (on) services.prefs.setAutoCheck(true)
        services.background.set(on)
      },
      onToken = engine::setToken,
      onRerunSetup = { services.prefs.setOnboardingComplete(false) },
    )
  }
  val shell = remember(services) {
    // Controllers finish on a background thread; navigation belongs to the main one.
    fun onMain(block: () -> Unit) {
      scope.launch { block() }
    }
    ShellActions(
      onOnboardingDone = { services.prefs.setOnboardingComplete(true) },
      onAllowInstalls = services.engine::allowInstalls,
      onDropWaiting = services.engine::dropWaiting,
      onLoadInstalled = services.add::load,
      onSearchInstalled = services.add::search,
      onAddMatched = { done -> services.add.addMatched { onMain(done) } },
      onBeginSetup = services.setup::begin,
      onBeginSuite = services.setup::beginSuite,
      onEditSetup = services.setup::edit,
      onSaveSetup = { done -> services.setup.save { onMain(done) } },
    )
  }
  val form = remember(services) {
    val controller = services.setup
    SetupActions(
      onName = controller::setName,
      onRepo = controller::setRepoText,
      onFind = controller::findReleases,
      onSearch = controller::search,
      onChooseRepo = controller::choose,
      onPrereleases = controller::setPrereleases,
      onFile = controller::chooseFile,
      onSource = controller::setSource,
      onInstallMode = controller::setInstallMode,
      onInstallArgs = controller::setInstallArgs,
      onPickFolder = controller::pickFolder,
    )
  }
  CompositionLocalProvider(LocalAppIcons provides remember(services) { AppIcons(services.platform) }) {
    val state =
      ShellState(
        deck, add, setup, theme, onboarded, services.platform.isDesktop, canInstall, autoCheck,
        background = background.takeIf { services.background.supported },
      )
    DeckShell(state, actions, shell, form, snackbar)
  }
}
