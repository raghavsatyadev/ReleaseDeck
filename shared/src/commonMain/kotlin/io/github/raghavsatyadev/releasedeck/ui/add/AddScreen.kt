package io.github.raghavsatyadev.releasedeck.ui.add

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.exclude
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.ime
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.AppKitIcons
import io.github.raghavsatyadev.appkit.components.LoadingState
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.EnergyScaffold
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.FourPointSparkIcon
import io.github.raghavsatyadev.appkit.energy.StageLight
import io.github.raghavsatyadev.appkit.energy.filamentPill
import io.github.raghavsatyadev.releasedeck.engine.AddState
import io.github.raghavsatyadev.releasedeck.engine.FoundApp
import io.github.raghavsatyadev.releasedeck.engine.KnownApps
import io.github.raghavsatyadev.releasedeck.engine.SuiteApp
import io.github.raghavsatyadev.releasedeck.model.InstalledApp
import io.github.raghavsatyadev.releasedeck.ui.components.DeckTopBar
import io.github.raghavsatyadev.releasedeck.ui.components.GroupRow
import io.github.raghavsatyadev.releasedeck.ui.components.InstalledAppIcon
import io.github.raghavsatyadev.releasedeck.ui.components.MainButton
import io.github.raghavsatyadev.releasedeck.ui.components.RowIcon
import io.github.raghavsatyadev.releasedeck.ui.components.SectionHeader
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/**
 * Installed apps that are not followed yet, then the starter catalog. Apps with a known repository can
 * be added in one tap.
 */
@Composable
fun AddScreen(
  state: AddState,
  isDesktop: Boolean,
  onSearch: (String) -> Unit,
  onAddMatched: () -> Unit,
  /** Null for something that is not in the installed list. */
  onPick: (FoundApp?) -> Unit,
  onPickSuite: (SuiteApp) -> Unit,
  onBack: () -> Unit,
) {
  EnergyScaffold(topBar = { DeckTopBar("Add apps", onBack) }) { padding ->
    StageLight(hue = { EnergyHue.Cobalt }, gain = { 0.30f })
    val navigation = WindowInsets.navigationBars.exclude(WindowInsets.ime).asPaddingValues()
    Box(
      Modifier.fillMaxSize()
        .padding(padding)
        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
        .imePadding(),
      contentAlignment = Alignment.TopCenter,
    ) {
      if (state.loading) {
        LoadingState()
        return@Box
      }
      LazyColumn(
        Modifier.widthIn(max = 712.dp).fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = navigation.calculateBottomPadding() + 24.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        item(key = "search") { SearchField(state.query, onSearch) }
        if (isDesktop) item(key = "manual") { ManualRow { onPick(null) } }
        apps("Found on GitHub", state.matched, onPick) {
          MainButton("Add ${state.matched.size}", onAddMatched, icon = DeckIcons.Add, enabled = !state.adding)
        }
        apps("Link yourself", state.others, onPick, null)
        suite(state.catalog, onPickSuite)
        if (state.matched.isEmpty() && state.others.isEmpty() && state.catalog.isEmpty()) item(key = "none") { NothingFound(state.query) }
      }
    }
  }
}

@Composable
private fun SearchField(query: String, onSearch: (String) -> Unit) {
  EnergyTextField(
    value = query,
    onValueChange = onSearch,
    modifier = Modifier.fillMaxWidth().filamentPill(continuous = true),
    placeholder = "Search apps",
    leadingIcon = { FourPointSparkIcon(size = 20.dp) },
    trailingIcon =
      if (query.isEmpty()) null else ({ EnergyIconButton(onClick = { onSearch("") }) { Icon(DeckIcons.Close, contentDescription = "Clear search") } }),
    singleLine = true,
  )
}

@Composable
private fun ManualRow(onClick: () -> Unit) {
  GroupRow(
    "Something else",
    "A portable app or tool that is not in this list",
    0,
    1,
    Modifier.padding(top = 14.dp),
    onClick = onClick,
    leading = { RowIcon(DeckIcons.Add) },
    trailing = { Icon(AppKitIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
  )
}

private fun LazyListScope.apps(title: String, apps: List<FoundApp>, onPick: (FoundApp) -> Unit, action: (@Composable () -> Unit)?) {
  if (apps.isEmpty()) return
  item(key = title) { SectionHeader("$title (${apps.size})", Modifier.padding(top = 14.dp, bottom = 6.dp), action) }
  itemsIndexed(apps, key = { _, found -> found.app.id }) { index, found ->
    GroupRow(
      title = found.app.name,
      subtitle = found.hint(),
      index = index,
      count = apps.size,
      onClick = { onPick(found) },
      leading = { InstalledAppIcon(found.app) },
      trailing = { Icon(AppKitIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    )
  }
}

private fun LazyListScope.suite(apps: List<SuiteApp>, onPick: (SuiteApp) -> Unit) {
  if (apps.isEmpty()) return
  item(key = "suite") { SectionHeader("More apps by Raghav", Modifier.padding(top = 14.dp, bottom = 6.dp)) }
  // Prefixed, so a key never equals a package name.
  itemsIndexed(apps, key = { _, app -> "suite:${app.repo}" }) { index, app ->
    GroupRow(
      title = app.name,
      subtitle = app.subtitle,
      index = index,
      count = apps.size,
      onClick = { onPick(app) },
      leading = { RowIcon(DeckIcons.Add) },
      trailing = { Icon(AppKitIcons.ChevronRight, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant) },
    )
  }
}

private fun FoundApp.hint(): String {
  val origin = app.installedBy?.let { "Installed by $it" }
  val source = repo ?: guess?.let { "Maybe $it" }
  return listOfNotNull(source ?: app.version, origin).joinToString("\n")
}

@Composable
private fun NothingFound(query: String) {
  Text(
    if (query.isBlank()) "Every installed app is followed already." else "No app matches \"$query\".",
    Modifier.fillMaxWidth().padding(vertical = 48.dp),
    style = MaterialTheme.typography.bodyLarge,
    color = MaterialTheme.colorScheme.onSurfaceVariant,
    textAlign = TextAlign.Center,
  )
}

private val sample =
  AddState(
    loading = false,
    found =
      listOf(
        FoundApp(InstalledApp("a", "NewPipe", "0.27.2"), "TeamNewPipe/NewPipe"),
        FoundApp(InstalledApp("b", "VLC", "3.6.2", installedBy = "Google Play"), "videolan/vlc-android"),
        FoundApp(InstalledApp("c", "Notes", "1.4"), null, guess = "someone/notes"),
        FoundApp(InstalledApp("d", "Camera", "14"), null),
      ),
    suite = KnownApps.suiteCatalog(isDesktop = false).take(3),
  )

@Preview(name = "Add", widthDp = 412, heightDp = 880)
@Composable
private fun AddPreview() = DeckPreview { AddScreen(sample, isDesktop = false, {}, {}, {}, {}, {}) }

@Preview(name = "Add desktop dark", widthDp = 900, heightDp = 800)
@Composable
private fun AddDarkPreview() = DeckPreview(dark = true) {
  AddScreen(sample.copy(suite = KnownApps.suiteCatalog(isDesktop = true).take(3)), isDesktop = true, {}, {}, {}, {}, {})
}
