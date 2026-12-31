package io.github.raghavsatyadev.releasedeck.ui.onboarding

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import io.github.raghavsatyadev.appkit.energy.EnergyThemeToggleButton
import io.github.raghavsatyadev.appkit.onboarding.ChecklistSparkGraphic
import io.github.raghavsatyadev.appkit.onboarding.OnboardingFlowScaffold
import io.github.raghavsatyadev.appkit.onboarding.OnboardingJourneyGraph
import io.github.raghavsatyadev.appkit.onboarding.OnboardingMedia
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupItem
import io.github.raghavsatyadev.appkit.onboarding.OnboardingSetupStatus
import io.github.raghavsatyadev.appkit.onboarding.OnboardingStep
import io.github.raghavsatyadev.appkit.onboarding.PulsingRadarGraphic
import io.github.raghavsatyadev.appkit.onboarding.ShieldPulseGraphic
import io.github.raghavsatyadev.appkit.onboarding.rememberOnboardingFlowState
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** The first-run guide; Android also asks for the permission to install apps here. */
@Composable
fun DeckOnboarding(
  theme: AppThemeMode,
  isDesktop: Boolean,
  canInstall: Boolean,
  /** Null where checks cannot run while the app is closed. */
  background: Boolean?,
  onThemeChange: (AppThemeMode) -> Unit,
  onAllowInstalls: () -> Unit,
  onBackgroundCheck: () -> Unit,
  onComplete: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val complete by rememberUpdatedState(onComplete)
  val allow by rememberUpdatedState(onAllowInstalls)
  val allowed by rememberUpdatedState(canInstall)
  val inBackground by rememberUpdatedState(background)
  val turnOn by rememberUpdatedState(onBackgroundCheck)
  val flow =
    rememberOnboardingFlowState(
      graph = OnboardingJourneyGraph { steps(isDesktop, allowed, inBackground, { allow() }, { turnOn() }) },
      onComplete = { complete() },
    )
  OnboardingFlowScaffold(
    state = flow,
    modifier = modifier,
    onSkip = { complete() },
    topBarTrailing = {
      EnergyThemeToggleButton(
        mode = theme,
        onModeChange = onThemeChange,
        toLightLabel = "Switch to light theme",
        toDarkLabel = "Switch to dark theme",
      )
    },
  )
}

private fun steps(
  isDesktop: Boolean,
  canInstall: Boolean,
  background: Boolean?,
  onAllow: () -> Unit,
  onBackgroundCheck: () -> Unit,
): List<OnboardingStep> = buildList {
  add(
    OnboardingStep.WalkthroughStep(
      id = "welcome",
      eyebrow = "RELEASEDECK",
      title = "One place for apps from GitHub",
      subtitle = "ReleaseDeck looks at the apps you already have and links them to their GitHub releases.",
      highlights =
        if (isDesktop) {
          listOf("Reads your installed programs from Windows", "Portable apps and tools can be added by hand", "You choose which file each update uses")
        } else {
          listOf("Finds known apps on this phone by itself", "Link any other app to its repository", "Your full app list stays on the phone")
        },
      media = OnboardingMedia.Graphic { m -> PulsingRadarGraphic(modifier = m) },
    )
  )
  add(
    OnboardingStep.WalkthroughStep(
      id = "check",
      eyebrow = "ONCE A DAY",
      title = "One check every 24 hours",
      subtitle = "ReleaseDeck looks for updates when you open it, once a day at most. Apps with a new version get a mark, and you can update them one by one or all together.",
      highlights = listOf("The button and the automatic check share one daily check", "Nothing installs until you tap Update", "Turn the automatic check off in Settings"),
      media = OnboardingMedia.Graphic { m -> ChecklistSparkGraphic(modifier = m) },
    )
  )
  if (background != null) add(backgroundStep(isDesktop, background, onBackgroundCheck))
  if (isDesktop) {
    add(
      OnboardingStep.WalkthroughStep(
        id = "safety",
        eyebrow = "BEFORE INSTALLING",
        title = "Downloads are checked first",
        subtitle = "Every file is compared with GitHub's checksum when GitHub has one. Windows may still ask you to confirm the installer.",
        media = OnboardingMedia.Graphic { m -> ShieldPulseGraphic(modifier = m) },
        primaryActionLabel = "Get started",
      )
    )
  } else {
    add(
      OnboardingStep.SetupStep(
        id = "permission",
        title = "Allow app installs",
        subtitle = "Android asks for this once. ReleaseDeck only installs an update that is signed by the same developer as the app you have.",
        items =
          listOf(
            OnboardingSetupItem(
              id = "install",
              title = "Install updates",
              subtitle = "Opens Android's settings for ReleaseDeck",
              actionLabel = "Allow",
              status = if (canInstall) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
              required = false,
              icon = DeckIcons.Download,
              onAction = onAllow,
            )
          ),
        media = OnboardingMedia.Graphic { m -> ShieldPulseGraphic(modifier = m) },
        primaryActionLabel = "Get started",
      )
    )
  }
}

private fun backgroundStep(isDesktop: Boolean, on: Boolean, onTurnOn: () -> Unit) =
  OnboardingStep.SetupStep(
    id = "background",
    title = if (isDesktop) "Start with Windows?" else "Check while the app is closed?",
    subtitle =
      if (isDesktop) "Your choice: without it, ReleaseDeck checks only while its window is open. You can change this later in Settings."
      else "Your choice: without it, ReleaseDeck checks only while it is open. You can change this later in Settings.",
    items =
      listOf(
        OnboardingSetupItem(
          id = "background",
          title = if (isDesktop) "Start in the tray" else "Background check",
          subtitle =
            if (isDesktop) "Opens in the tray after you sign in and tells you about new versions"
            else "Once a day, with a notification when there is a new version",
          actionLabel = "Turn on",
          status = if (on) OnboardingSetupStatus.Completed else OnboardingSetupStatus.Pending,
          required = false,
          icon = DeckIcons.History,
          onAction = onTurnOn,
        )
      ),
    media = OnboardingMedia.Graphic { m -> PulsingRadarGraphic(modifier = m) },
  )

@Preview(name = "Onboarding", widthDp = 412, heightDp = 840)
@Composable
private fun OnboardingPreview() = DeckPreview { DeckOnboarding(AppThemeMode.LIGHT, isDesktop = false, canInstall = false, background = false, {}, {}, {}, {}) }

@Preview(name = "Onboarding desktop dark", widthDp = 1100, heightDp = 760)
@Composable
private fun OnboardingDarkPreview() = DeckPreview(dark = true) { DeckOnboarding(AppThemeMode.DARK, isDesktop = true, canInstall = true, background = false, {}, {}, {}, {}) }
