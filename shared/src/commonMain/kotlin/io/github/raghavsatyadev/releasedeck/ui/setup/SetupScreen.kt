@file:OptIn(ExperimentalLayoutApi::class)

package io.github.raghavsatyadev.releasedeck.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyDivider
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.energy.rememberContinuousEnergyTime
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.releasedeck.engine.SetupState
import kotlin.math.sin
import io.github.raghavsatyadev.releasedeck.github.AssetDto
import io.github.raghavsatyadev.releasedeck.github.ReleaseDto
import io.github.raghavsatyadev.releasedeck.github.RepoDto
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.ui.components.CardTitle
import io.github.raghavsatyadev.releasedeck.ui.components.DeckCard
import io.github.raghavsatyadev.releasedeck.ui.components.DeckTopBar
import io.github.raghavsatyadev.releasedeck.ui.components.GroupRow
import io.github.raghavsatyadev.releasedeck.ui.components.InstalledAppIcon
import io.github.raghavsatyadev.releasedeck.ui.components.MainButton
import io.github.raghavsatyadev.releasedeck.ui.components.RowIcon
import io.github.raghavsatyadev.releasedeck.ui.components.SectionHeader
import io.github.raghavsatyadev.releasedeck.ui.components.TonalButton
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** Links one app to a repository, then to the file its updates come from. */
@Composable
fun SetupScreen(state: SetupState, isDesktop: Boolean, actions: SetupActions) {
  val title =
    if (state.editing != null) "Edit ${state.editing.name}"
    else state.installed?.let { "Link ${it.name}" } ?: state.suite?.let { "Add ${it.name}" } ?: "Add something else"
  val scrollState = rememberScrollState()
  val showSave = showSave(state)
  EnergyScaffold(
    topBar = { DeckTopBar(title, actions.onBack) },
    bottomBar = {
      if (showSave) {
        GlassPanel(shape = RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp), modifier = Modifier.fillMaxWidth()) {
          Column(Modifier.fillMaxWidth().navigationBarsPadding().imePadding()) {
            if (scrollState.canScrollForward) {
              EnergyDivider()
            }
            Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp), contentAlignment = Alignment.Center) {
              MainButton(
                if (state.editing != null) "Save changes" else "Follow this app",
                actions.onSave,
                Modifier.widthIn(max = 712.dp).fillMaxWidth(),
                icon = DeckIcons.CheckCircle,
                enabled = state.canSave,
              )
            }
          }
        }
      }
    },
  ) { padding ->
    StageLight(hue = { EnergyHue.Cobalt }, gain = { 0.30f })
    Column(
      Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding).imePadding().verticalScroll(scrollState).padding(16.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(Modifier.widthIn(max = 712.dp).fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(16.dp)) {
        state.installed?.let { InstalledHeader(it) }
        RepoCard(state, actions)
        state.results?.let { Results(it, actions.onChooseRepo) }
        if (state.loadedRepo != null || state.editing != null) FileSection(state, actions)
        if (isDesktop && (state.loadedRepo != null || state.editing != null)) DesktopSection(state, actions)
      }
    }
  }
}

private fun showSave(state: SetupState) = state.loadedRepo != null || state.editing != null

@Composable
private fun InstalledHeader(app: InstalledApp) {
  GroupRow(app.name, listOfNotNull(app.version, app.installedBy?.let { "Installed by $it" }).joinToString(", "), 0, 1, leading = { InstalledAppIcon(app) })
}

@Composable
private fun RepoCard(state: SetupState, actions: SetupActions) {
  DeckCard {
    CardTitle("GitHub repository", "Paste a link, type owner/name, or search by the app's name")
    EnergyTextField(
      value = state.repoText,
      onValueChange = actions.onRepo,
      modifier = Modifier.fillMaxWidth(),
      label = "Link or owner/name",
      singleLine = true,
      isError = state.error != null,
      supportingText =
        state.error ?: "Tap Find releases to use this repository".takeIf { showSave(state) && state.repoText.isNotBlank() && !state.repoReady },
      keyboardOptions = KeyboardOptions(autoCorrectEnabled = false, keyboardType = KeyboardType.Uri, imeAction = ImeAction.Go),
      keyboardActions = KeyboardActions(onGo = { actions.onFind() }),
    )
    if (state.loading || state.searching) {
      val motion = animationsEnabled()
      val t = rememberContinuousEnergyTime(active = motion, periodSeconds = 1.8f, maxFps = 60)
      EnergyBar(
        progress = { if (!motion) 0.45f else 0.25f + 0.50f * ((sin(t.floatValue * 3.49f) + 1f) * 0.5f) },
        hue = EnergyHue.Cobalt,
        modifier = Modifier.fillMaxWidth(),
      )
    }
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      MainButton("Find releases", actions.onFind, icon = DeckIcons.Download, enabled = state.repoText.isNotBlank() && !state.loading)
      TonalButton(
        "Search GitHub",
        actions.onSearch,
        icon = DeckIcons.Search,
        enabled = !state.searching && (state.name.isNotBlank() || state.repoText.isNotBlank()),
      )
    }
  }
}

@Composable
private fun Results(results: List<RepoDto>, onChoose: (String) -> Unit) {
  Column {
    SectionHeader(if (results.isEmpty()) "No repository found" else "Is it one of these?", Modifier.padding(bottom = 8.dp))
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      results.forEachIndexed { i, repo ->
        GroupRow(
          title = repo.fullName,
          subtitle = repo.description,
          index = i,
          count = results.size,
          onClick = { onChoose(repo.fullName) },
          trailing = { Stars(repo) },
        )
      }
    }
  }
}

@Composable
private fun Stars(repo: RepoDto) {
  val stars = if (repo.stars < 1000) "${repo.stars}" else "${repo.stars / 1000}k"
  Text(
    if (repo.archived) "Archived" else "★ $stars",
    style = MaterialTheme.typography.labelMedium,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    maxLines = 1,
  )
}

@Composable
private fun FileSection(state: SetupState, actions: SetupActions) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    SectionHeader("File")
    if (state.files.isEmpty()) {
      DeckCard {
        Text(
          if (state.loadedRepo == null) "Tap Find releases to choose a different file."
          else if (state.releases.isEmpty()) "${state.loadedRepo} has no releases yet. You can still follow it."
          else "None of the recent releases has a file that can be installed here. You can still follow it.",
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
    } else {
      FileList(state.files, state.releases, state.chosenFile, actions.onFile)
    }
    SwitchCard("Include pre-releases", "Beta and test versions count as updates too", state.includePrereleases, actions.onPrereleases)
  }
}

private val files =
  listOf(AssetDto(name = "NewPipe_v0.28.0.apk", size = 13_400_000, url = ""), AssetDto(name = "NewPipe_v0.28.0-universal.apk", size = 33_400_000, url = ""))
private val release = ReleaseDto(tag = "v0.28.0", name = "0.28.0", assets = files)
private val sample =
  SetupState(
    installed = InstalledApp("a", "NewPipe", "0.27.2"),
    name = "NewPipe",
    repoText = "TeamNewPipe/NewPipe",
    loadedRepo = "TeamNewPipe/NewPipe",
    releases = listOf(release),
    release = release,
    files = files,
    pattern = "NewPipe_v*.apk",
  )

@Preview(name = "Setup", widthDp = 412, heightDp = 880)
@Composable
private fun SetupPreview() = DeckPreview { SetupScreen(sample, isDesktop = false, SetupActions()) }

@Preview(name = "Setup search dark", widthDp = 412, heightDp = 880)
@Composable
private fun SetupSearchPreview() = DeckPreview(dark = true) {
  SetupScreen(
    SetupState(name = "NewPipe", error = "Could not reach GitHub", results = listOf(RepoDto("TeamNewPipe/NewPipe", "A lightweight player", 34_000))),
    isDesktop = false,
    SetupActions(),
  )
}

@Preview(name = "Setup desktop", widthDp = 900, heightDp = 1000)
@Composable
private fun SetupDesktopPreview() = DeckPreview { SetupScreen(sample, isDesktop = true, SetupActions()) }
