@file:OptIn(ExperimentalLayoutApi::class)

package io.github.raghavsatyadev.releasedeck.ui.detail

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.AppKitIcons
import io.github.raghavsatyadev.appkit.components.ConfirmDialog
import io.github.raghavsatyadev.appkit.energy.EnergyBadge
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.releasedeck.engine.AppStatus
import io.github.raghavsatyadev.releasedeck.engine.UpdateJob
import io.github.raghavsatyadev.releasedeck.engine.shownLatest
import io.github.raghavsatyadev.releasedeck.engine.shownVersion
import io.github.raghavsatyadev.releasedeck.engine.status
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.ui.DeckActions
import io.github.raghavsatyadev.releasedeck.ui.components.CardTitle
import io.github.raghavsatyadev.releasedeck.ui.components.DeckCard
import io.github.raghavsatyadev.releasedeck.ui.components.DeckTopBar
import io.github.raghavsatyadev.releasedeck.ui.components.GroupRow
import io.github.raghavsatyadev.releasedeck.ui.components.MainButton
import io.github.raghavsatyadev.releasedeck.ui.components.PreviewApps
import io.github.raghavsatyadev.releasedeck.ui.components.RowIcon
import io.github.raghavsatyadev.releasedeck.ui.components.TonalButton
import io.github.raghavsatyadev.releasedeck.ui.components.TrackedAppIcon
import io.github.raghavsatyadev.releasedeck.ui.components.canCancel
import io.github.raghavsatyadev.releasedeck.ui.components.dateText
import io.github.raghavsatyadev.releasedeck.ui.components.label
import io.github.raghavsatyadev.releasedeck.ui.components.sizeText
import io.github.raghavsatyadev.releasedeck.ui.components.summary
import io.github.raghavsatyadev.releasedeck.ui.components.tabular
import io.github.raghavsatyadev.releasedeck.ui.home.JobProgress
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** One app on its own screen, for narrow windows. */
@Composable
fun DetailScreen(app: TrackedApp, job: UpdateJob?, actions: DeckActions, onEdit: () -> Unit, onBack: () -> Unit) {
  val status = app.status()
  EnergyScaffold(
    Modifier.sharedContainer("app-${app.id}", fullScreen = true, backdrop = MaterialTheme.colorScheme.background),
    topBar = { DeckTopBar(app.name, onBack) },
  ) { padding ->
    StageLight(hue = { status.hue }, gain = { 0.30f })
    DetailContent(
      app, job, actions, onEdit, onRemoved = onBack,
      Modifier.padding(padding)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
    )
  }
}

/** The app's versions, its newest release, and everything that can be done with it. */
@Composable
fun DetailContent(
  app: TrackedApp,
  job: UpdateJob?,
  actions: DeckActions,
  onEdit: () -> Unit,
  onRemoved: () -> Unit,
  modifier: Modifier = Modifier,
) = key(app.id) {
  Column(
    modifier.fillMaxSize().verticalScroll(rememberScrollState()).navigationBarsPadding().padding(16.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
  ) {
    Column(Modifier.widthIn(max = 712.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      VersionCard(app, job, actions)
      if (app.latestTag != null) {
        DeckCard {
          CardTitle(app.latestName?.takeIf { it.isNotBlank() } ?: app.latestTag, dateText(app.latestPublishedAt)?.let { "Released $it" })
          ReleaseNotes(app.latestNotes, onOpenUrl = actions.onOpenUrl)
        }
      }
      ManageGroup(app, actions, onEdit, onRemoved)
    }
  }
}

@Composable
private fun VersionCard(app: TrackedApp, job: UpdateJob?, actions: DeckActions) {
  val status = app.status()
  DeckCard(hue = status.hue, glow = { 0.45f }) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
      TrackedAppIcon(app, hasUpdate = status == AppStatus.UPDATE, size = 56.dp)
      Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Text(app.name, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
        EnergyBadge(hue = status.hue) { Text(status.title) }
      }
    }
    if (app.latestTag != null) {
      Row(horizontalArrangement = Arrangement.spacedBy(32.dp)) {
        Version("Installed", app.shownVersion ?: if (status == AppStatus.NOT_INSTALLED) "None" else "Unknown")
        Version("Newest", app.shownLatest.orEmpty())
      }
    }
    when (status) {
      AppStatus.ERROR -> Hint(app.summary(), error = true)
      AppStatus.UNCLEAR -> Hint("ReleaseDeck cannot tell which of these versions is newer. If you already have ${app.latestTag}, mark it as installed.")
      AppStatus.NO_FILE -> Hint("No recent release has the file you chose. Edit the app to pick another one.")
      AppStatus.NOT_INSTALLED ->
        Hint(
          if (app.assetUrl != null) "This app is not on this device. Install it to start getting its updates."
          else "This app is not on this device, and no recent release has a file for it."
        )
      AppStatus.NO_RELEASE, AppStatus.UNCHECKED -> Hint(app.summary())
      AppStatus.UPDATE, AppStatus.UP_TO_DATE, AppStatus.SKIPPED -> Unit
    }
    if (app.assetName != null && app.installable(status)) {
      Hint(
        "${app.assetName}, ${sizeText(app.assetSize)}. " +
          if (app.assetSha256 != null) "The download is checked against GitHub's checksum." else "GitHub gives no checksum for this file."
      )
    }
    if (job != null) Hint(job.label, error = job is UpdateJob.Failed)
    if (job?.running == true) JobProgress(job, Modifier.fillMaxWidth())
    VersionButtons(app, status, job, actions)
  }
}

@Composable
private fun VersionButtons(app: TrackedApp, status: AppStatus, job: UpdateJob?, actions: DeckActions) {
  if (job?.running == true && !job.canCancel) return
  val asksUser = status == AppStatus.UNCLEAR || (job is UpdateJob.Note && status == AppStatus.UPDATE)
  if (!app.installable(status) && !asksUser && job == null && status != AppStatus.SKIPPED) return
  FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
    if (job?.canCancel == true) {
      TonalButton("Cancel", { actions.onCancel(app.id) }, icon = DeckIcons.Close)
      return@FlowRow
    }
    if (app.installable(status)) {
      val text = if (job is UpdateJob.Failed) "Retry" else if (status == AppStatus.UPDATE) "Update" else "Install ${app.shownLatest}"
      MainButton(text, { actions.onUpdate(app.id) }, icon = DeckIcons.Download)
    }
    if (asksUser) TonalButton("Mark as installed", { actions.onMarkInstalled(app.id) }, icon = DeckIcons.CheckCircle)
    if (status == AppStatus.UPDATE && job == null) TonalButton("Skip this version", { actions.onSkip(app.id) }, icon = DeckIcons.Skip)
    if (status == AppStatus.SKIPPED) TonalButton("Stop skipping ${app.shownLatest}", { actions.onUnskip(app.id) }, icon = DeckIcons.Refresh)
    if (job != null) EnergyGhostButton(onClick = { actions.onDismissJob(app.id) }) { Text("Dismiss") }
  }
}

@Composable
private fun Version(label: String, version: String) {
  Column {
    Text(label, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
    Text(version, style = MaterialTheme.typography.titleLarge.tabular, fontWeight = FontWeight.SemiBold)
  }
}

@Composable
private fun Hint(text: String, error: Boolean = false) =
  Text(
    text,
    style = MaterialTheme.typography.bodyMedium.tabular,
    color = if (error) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
  )

@Composable
private fun ManageGroup(app: TrackedApp, actions: DeckActions, onEdit: () -> Unit, onRemoved: () -> Unit) {
  var confirm by remember { mutableStateOf(false) }
  Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
    GroupRow(
      "Open on GitHub", app.repo, 0, 3,
      onClick = { actions.onOpenUrl(app.latestUrl ?: "https://github.com/${app.repo}") },
      leading = { RowIcon(AppKitIcons.OpenInNew) },
    )
    GroupRow("Edit", "Repository, file and pre-releases", 1, 3, onClick = onEdit, leading = { RowIcon(DeckIcons.Edit) })
    GroupRow(
      "Stop following", "The app itself stays installed", 2, 3,
      onClick = { confirm = true },
      leading = { RowIcon(DeckIcons.Delete, tint = MaterialTheme.colorScheme.error) },
    )
  }
  if (confirm) {
    ConfirmDialog(
      icon = DeckIcons.Delete,
      title = "Stop following ${app.name}?",
      text = "ReleaseDeck forgets this app's settings. The app itself stays installed.",
      confirmLabel = "Stop following",
      onConfirm = {
        confirm = false
        actions.onRemove(app.id)
        onRemoved()
      },
      onDismiss = { confirm = false },
    )
  }
}

/** An update, or a first install of an app that is followed but not on this device. */
private fun TrackedApp.installable(status: AppStatus) =
  status == AppStatus.UPDATE || status == AppStatus.UNCLEAR || (status == AppStatus.NOT_INSTALLED && assetUrl != null)

private val AppStatus.title: String
  get() =
    when (this) {
      AppStatus.UPDATE -> "Update available"
      AppStatus.UP_TO_DATE -> "Up to date"
      AppStatus.SKIPPED -> "Version skipped"
      AppStatus.UNCLEAR -> "Check the version"
      AppStatus.NO_FILE -> "No matching file"
      AppStatus.NO_RELEASE -> "No releases"
      AppStatus.ERROR -> "Check failed"
      AppStatus.NOT_INSTALLED -> "Not installed"
      AppStatus.UNCHECKED -> "Not checked yet"
    }

private val AppStatus.hue: EnergyHue
  get() =
    when (this) {
      AppStatus.UPDATE -> EnergyHue.Gold
      AppStatus.UP_TO_DATE -> EnergyHue.Emerald
      AppStatus.ERROR -> EnergyHue.Coral
      else -> EnergyHue.Cobalt
    }

@Preview(name = "Detail", widthDp = 412, heightDp = 880)
@Composable
private fun DetailPreview() = DeckPreview { DetailScreen(PreviewApps.update, null, DeckActions(), {}, {}) }

@Preview(name = "Detail dark, downloading", widthDp = 412, heightDp = 880)
@Composable
private fun DetailDarkPreview() = DeckPreview(dark = true) {
  DetailScreen(PreviewApps.update, UpdateJob.Downloading(0.4f), DeckActions(), {}, {})
}
