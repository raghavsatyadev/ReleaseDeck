@file:OptIn(ExperimentalSharedTransitionApi::class)

package io.github.raghavsatyadev.releasedeck.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedContentTransitionScope
import androidx.compose.animation.ContentTransform
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.navigation3.runtime.NavBackStack
import androidx.navigation3.runtime.NavKey
import androidx.navigation3.runtime.entryProvider
import androidx.navigation3.runtime.rememberDecoratedNavEntries
import androidx.navigation3.runtime.rememberNavBackStack
import androidx.navigation3.runtime.rememberSaveableStateHolderNavEntryDecorator
import androidx.navigation3.scene.NavigationBackHandler
import androidx.navigation3.scene.Scene
import androidx.navigation3.scene.SinglePaneSceneStrategy
import androidx.navigation3.scene.rememberNavigationEventState
import androidx.navigation3.scene.rememberSceneState
import androidx.navigation3.ui.NavDisplay
import androidx.savedstate.serialization.SavedStateConfiguration
import io.github.raghavsatyadev.appkit.energy.EnergySnackbarHost
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.nav3.LocalSharedTransitionScope
import io.github.raghavsatyadev.appkit.nav3.NavTransitions
import io.github.raghavsatyadev.appkit.nav3.growsFromCard
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.releasedeck.engine.AddState
import io.github.raghavsatyadev.releasedeck.engine.DeckState
import io.github.raghavsatyadev.releasedeck.engine.FoundApp
import io.github.raghavsatyadev.releasedeck.engine.SetupState
import io.github.raghavsatyadev.releasedeck.engine.SuiteApp
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.ui.add.AddScreen
import io.github.raghavsatyadev.releasedeck.ui.components.InstallPermissionDialog
import io.github.raghavsatyadev.releasedeck.ui.components.PreviewApps
import io.github.raghavsatyadev.releasedeck.ui.detail.DetailScreen
import io.github.raghavsatyadev.releasedeck.ui.home.HomeScreen
import io.github.raghavsatyadev.releasedeck.ui.onboarding.DeckOnboarding
import io.github.raghavsatyadev.releasedeck.ui.settings.SettingsScreen
import io.github.raghavsatyadev.releasedeck.ui.setup.SetupActions
import io.github.raghavsatyadev.releasedeck.ui.setup.SetupScreen
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview
import kotlinx.serialization.Serializable
import kotlinx.serialization.modules.SerializersModule
import kotlinx.serialization.modules.polymorphic
import kotlinx.serialization.modules.subclass

@Serializable internal data object HomeRoute : NavKey

@Serializable internal data class DetailRoute(val id: String) : NavKey

@Serializable internal data object AddRoute : NavKey

@Serializable internal data object SetupRoute : NavKey

@Serializable internal data object SettingsRoute : NavKey

private val navConfig = SavedStateConfiguration {
  serializersModule = SerializersModule {
    polymorphic(NavKey::class) {
      subclass(HomeRoute::class)
      subclass(DetailRoute::class)
      subclass(AddRoute::class)
      subclass(SetupRoute::class)
      subclass(SettingsRoute::class)
    }
  }
}

/** Everything the screens show. */
data class ShellState(
  val deck: DeckState = DeckState(),
  val add: AddState = AddState(),
  val setup: SetupState = SetupState(),
  val theme: AppThemeMode = AppThemeMode.LIGHT,
  val onboardingComplete: Boolean = true,
  val isDesktop: Boolean = false,
  val canInstall: Boolean = true,
  val autoCheck: Boolean = true,
  /** Null where checks cannot run while the app is closed. */
  val background: Boolean? = false,
)

/** What only the shell needs: opening forms and finishing them. */
data class ShellActions(
  val onOnboardingDone: () -> Unit = {},
  val onAllowInstalls: () -> Unit = {},
  val onDropWaiting: () -> Unit = {},
  val onLoadInstalled: () -> Unit = {},
  val onSearchInstalled: (String) -> Unit = {},
  val onAddMatched: (onDone: () -> Unit) -> Unit = {},
  val onBeginSetup: (FoundApp?) -> Unit = {},
  val onBeginSuite: (SuiteApp) -> Unit = {},
  val onEditSetup: (TrackedApp) -> Unit = {},
  val onSaveSetup: (onDone: () -> Unit) -> Unit = {},
)

@Composable
fun DeckShell(
  state: ShellState,
  actions: DeckActions,
  shell: ShellActions,
  setup: SetupActions,
  snackbar: SnackbarHostState,
  showDiagnostics: Boolean = true,
) {
  val backStack = rememberNavBackStack(navConfig, HomeRoute)
  val current by rememberUpdatedState(state)

  // The form lives in memory only: after a process restart there is nothing left to edit.
  LaunchedEffect(Unit) { if (current.setup == SetupState()) backStack.remove(SetupRoute) }

  val provider = remember(actions, shell, setup, showDiagnostics) { deckEntries({ current }, backStack, actions, shell, setup, showDiagnostics) }

  val motion = animationsEnabled()
  Surface(Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.surface) {
    Box {
      AnimatedContent(
        state.onboardingComplete,
        transitionSpec = { if (motion) NavTransitions.fadeThrough() else EnterTransition.None togetherWith ExitTransition.None },
        label = "root",
      ) { ready ->
        if (ready) {
          DeckNavHost(backStack, provider)
        } else {
          DeckOnboarding(
            theme = state.theme,
            isDesktop = state.isDesktop,
            canInstall = state.canInstall,
            background = state.background,
            onThemeChange = actions.onTheme,
            onAllowInstalls = shell.onAllowInstalls,
            onBackgroundCheck = { actions.onBackgroundCheck(true) },
            onComplete = shell.onOnboardingDone,
          )
        }
      }
      // On Home the message sits cleanly above the "Add app" orb; on Setup, above the Save bar.
      val route = backStack.lastOrNull()
      val setupHasSave = state.setup.loadedRepo != null || state.setup.editing != null
      val lift =
        when {
          route == HomeRoute -> 92.dp
          route == SetupRoute && setupHasSave -> 88.dp
          else -> 16.dp
        }
      EnergySnackbarHost(snackbar, Modifier.align(Alignment.BottomCenter).navigationBarsPadding().imePadding().padding(bottom = lift))
    }
  }

  if (state.deck.askInstallPermission) {
    InstallPermissionDialog(onOpenSettings = shell.onAllowInstalls, onDismiss = shell.onDropWaiting)
  }
}

private fun deckEntries(
  state: () -> ShellState,
  backStack: NavBackStack<NavKey>,
  actions: DeckActions,
  shell: ShellActions,
  setup: SetupActions,
  showDiagnostics: Boolean,
) = entryProvider<NavKey> {
  fun open(route: NavKey) {
    if (backStack.lastOrNull() != route) backStack.add(route)
  }
  fun back() {
    if (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
  }
  fun edit(app: TrackedApp) {
    shell.onEditSetup(app)
    open(SetupRoute)
  }
  fun home() {
    while (backStack.size > 1) backStack.removeAt(backStack.lastIndex)
  }

  entry<HomeRoute> {
    HomeScreen(
      state = state().deck,
      theme = state().theme,
      actions = actions,
      onOpenApp = { open(DetailRoute(it)) },
      onEdit = ::edit,
      onAdd = {
        shell.onLoadInstalled()
        open(AddRoute)
      },
      onSettings = { open(SettingsRoute) },
    )
  }
  entry<DetailRoute>(metadata = growsFromCard) { route ->
    val deck = state().deck
    val live = deck.app(route.id)
    // Keeps the last picture while the screen leaves after "Stop following".
    val shown = remember { arrayOfNulls<TrackedApp>(1) }
    if (live != null) shown[0] = live
    shown[0]?.let { app -> DetailScreen(app, deck.jobs[app.id], actions, onEdit = { edit(app) }, onBack = ::back) }
    LaunchedEffect(live == null, deck.loaded) { if (live == null && deck.loaded && backStack.lastOrNull() == route) back() }
  }
  entry<AddRoute> {
    LaunchedEffect(Unit) { if (state().add.loading) shell.onLoadInstalled() }
    AddScreen(
      state = state().add,
      isDesktop = state().isDesktop,
      onSearch = shell.onSearchInstalled,
      onAddMatched = { shell.onAddMatched(::home) },
      onPick = {
        shell.onBeginSetup(it)
        open(SetupRoute)
      },
      onPickSuite = {
        shell.onBeginSuite(it)
        open(SetupRoute)
      },
      onBack = ::back,
    )
  }
  entry<SetupRoute> {
    SetupScreen(
      state().setup,
      state().isDesktop,
      setup.copy(
        onSave = {
          val editing = state().setup.editing != null
          shell.onSaveSetup {
            if (editing) {
              back()
            } else {
              // Back in the list, so the next app is one tap away.
              shell.onLoadInstalled()
              back()
            }
          }
        },
        onBack = ::back,
      ),
    )
  }
  entry<SettingsRoute> {
    SettingsScreen(
      theme = state().theme,
      isDesktop = state().isDesktop,
      autoCheck = state().autoCheck,
      background = state().background,
      developer = state().deck.developer,
      hasToken = state().deck.hasToken,
      savingToken = state().deck.savingToken,
      tokenError = state().deck.tokenError,
      actions = actions,
      onBack = ::back,
      showDiagnostics = showDiagnostics,
    )
  }
}

@Composable
private fun DeckNavHost(backStack: NavBackStack<NavKey>, provider: (NavKey) -> androidx.navigation3.runtime.NavEntry<NavKey>) {
  val motion = animationsEnabled()
  val snap: AnimatedContentTransitionScope<Scene<NavKey>>.() -> ContentTransform = {
    EnterTransition.None togetherWith ExitTransition.None
  }
  val snapPredictive: AnimatedContentTransitionScope<Scene<NavKey>>.(Int) -> ContentTransform = {
    EnterTransition.None togetherWith ExitTransition.None
  }
  val push = remember(motion) { if (motion) NavTransitions.push<NavKey>() else snap }
  val pop = remember(motion) { if (motion) NavTransitions.pop<NavKey>() else snap }
  val predictivePop = remember(motion) { if (motion) NavTransitions.predictivePop<NavKey>() else snapPredictive }
  SharedTransitionLayout {
    CompositionLocalProvider(LocalSharedTransitionScope provides if (motion) this else null) {
      val onBack: () -> Unit = { if (backStack.size > 1) backStack.removeAt(backStack.lastIndex) }
      val entries =
        rememberDecoratedNavEntries(
          backStack = backStack,
          entryDecorators = listOf(rememberSaveableStateHolderNavEntryDecorator()),
          entryProvider = provider,
        )
      val sceneState =
        rememberSceneState(
          entries = entries,
          sceneStrategies = listOf(SinglePaneSceneStrategy()),
          sharedTransitionScope = this,
          onBack = onBack,
        )
      val backEventState = rememberNavigationEventState(sceneState)
      NavigationBackHandler(sceneState, backEventState, onBackCompleted = onBack)
      NavDisplay(
        sceneState = sceneState,
        navigationEventState = backEventState,
        transitionSpec = push,
        popTransitionSpec = pop,
        predictivePopTransitionSpec = predictivePop,
      )
    }
  }
}

@Preview(name = "Shell", widthDp = 412, heightDp = 880)
@Composable
private fun ShellPreview() = DeckPreview {
  DeckShell(ShellState(PreviewApps.state), DeckActions(), ShellActions(), SetupActions(), remember { SnackbarHostState() }, showDiagnostics = false)
}

@Preview(name = "Shell desktop dark", widthDp = 1280, heightDp = 800)
@Composable
private fun ShellDarkPreview() = DeckPreview(dark = true) {
  DeckShell(
    ShellState(PreviewApps.state, theme = AppThemeMode.DARK, isDesktop = true),
    DeckActions(), ShellActions(), SetupActions(), remember { SnackbarHostState() }, showDiagnostics = false,
  )
}
