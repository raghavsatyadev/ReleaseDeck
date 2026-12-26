@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package io.github.raghavsatyadev.releasedeck.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.components.EmptyState
import io.github.raghavsatyadev.appkit.components.ErrorState
import io.github.raghavsatyadev.appkit.components.LoadingState
import io.github.raghavsatyadev.appkit.motion.AppMotion
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.appkit.nav3.sharedContainer
import io.github.raghavsatyadev.appkit.theme.AppThemeMode
import io.github.raghavsatyadev.appkit.theme.ui.ExpressiveThemeToggleButton
import io.github.raghavsatyadev.releasedeck.engine.AppStatus
import io.github.raghavsatyadev.releasedeck.engine.DeckState
import io.github.raghavsatyadev.releasedeck.engine.status
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.ui.DeckActions
import io.github.raghavsatyadev.releasedeck.ui.components.MainButton
import io.github.raghavsatyadev.releasedeck.ui.components.PreviewApps
import io.github.raghavsatyadev.releasedeck.ui.components.SectionHeader
import io.github.raghavsatyadev.releasedeck.ui.detail.DetailContent
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** All followed apps. From 840dp the chosen app opens beside the list instead of on its own screen. */
@Composable
fun HomeScreen(
  state: DeckState,
  theme: AppThemeMode,
  actions: DeckActions,
  onOpenApp: (String) -> Unit,
  onEdit: (TrackedApp) -> Unit,
  onAdd: () -> Unit,
  onSettings: () -> Unit,
) {
  Scaffold(
    contentWindowInsets = WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal),
    topBar = {
      TopAppBar(
        colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.surface),
        title = { Text("ReleaseDeck", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold) },
        actions = {
          Row(Modifier.padding(end = 8.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ExpressiveThemeToggleButton(mode = theme, onModeChange = actions.onTheme)
            IconButton(onClick = onSettings) { Icon(DeckIcons.Settings, contentDescription = "Settings") }
          }
        },
      )
    },
  ) { padding ->
    BoxWithConstraints(Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding)) {
      val wide = maxWidth >= 840.dp
      when {
        state.storageError != null -> ErrorState(state.storageError, onRetry = actions.onRetryStorage)
        !state.loaded -> LoadingState()
        state.apps.isEmpty() -> NoApps(onAdd)
        wide -> TwoPanes(state, actions, onEdit, onAdd)
        else ->
          AppList(state, null, actions, onOpenApp, onAdd, Modifier.widthIn(max = 712.dp).align(Alignment.TopCenter), morph = true)
      }
    }
  }
}

@Composable
private fun NoApps(onAdd: () -> Unit) {
  EmptyState(
    icon = DeckIcons.Apps,
    title = "Follow your first app",
    hint = "ReleaseDeck looks at what is installed here and links it to its GitHub releases.",
    action = { MainButton("Add apps", onAdd, icon = DeckIcons.Add) },
  )
}

@Composable
private fun TwoPanes(state: DeckState, actions: DeckActions, onEdit: (TrackedApp) -> Unit, onAdd: () -> Unit) {
  var chosen by rememberSaveable { mutableStateOf<String?>(null) }
  val app = chosen?.let(state::app) ?: state.apps.firstOrNull { it.status() == AppStatus.UPDATE } ?: state.apps.first()
  LaunchedEffect(app.id) { chosen = app.id }
  Row(Modifier.fillMaxSize()) {
    AppList(state, app.id, actions, { chosen = it }, onAdd, Modifier.width(440.dp).fillMaxHeight(), morph = false)
    Surface(
      Modifier.weight(1f).fillMaxHeight().padding(end = 16.dp, top = 8.dp),
      shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
      color = MaterialTheme.colorScheme.surfaceContainerLowest,
    ) {
      DetailContent(app, state.jobs[app.id], actions, onEdit = { onEdit(app) }, onRemoved = { chosen = null })
    }
  }
}

private data class Section(val title: String, val apps: List<TrackedApp>)

private fun sections(apps: List<TrackedApp>): List<Section> {
  val byStatus = apps.sortedBy { it.name.lowercase() }.groupBy { it.status() }
  fun pick(test: (AppStatus) -> Boolean) = byStatus.filterKeys(test).values.flatten().sortedBy { it.name.lowercase() }
  return listOf(
      Section(UPDATES, pick { it == AppStatus.UPDATE }),
      Section("Needs attention", pick { it.needsAttention }),
      Section("Not checked yet", pick { it == AppStatus.UNCHECKED }),
      Section("Up to date", pick { it == AppStatus.UP_TO_DATE || it == AppStatus.SKIPPED }),
    )
    .filter { it.apps.isNotEmpty() }
}

private const val UPDATES = "Updates"

@Composable
private fun AppList(
  state: DeckState,
  selected: String?,
  actions: DeckActions,
  onOpen: (String) -> Unit,
  onAdd: () -> Unit,
  modifier: Modifier,
  morph: Boolean,
) {
  val sections = remember(state.apps) { sections(state.apps) }
  val listState = rememberLazyListState()
  val sectionOf = remember(sections) { buildMap { sections.forEach { s -> s.apps.forEach { put(it.id, s.title) } } } }
  val prevSections = remember { arrayOf(sectionOf) }
  SideEffect {
    if (prevSections[0] !== sectionOf) {
      val firstKey = listState.layoutInfo.visibleItemsInfo.firstOrNull { it.index == listState.firstVisibleItemIndex }?.key
      val prev = prevSections[0][firstKey]
      if (prev != null && sectionOf[firstKey] != prev) {
        listState.requestScrollToItem(listState.firstVisibleItemIndex, listState.firstVisibleItemScrollOffset)
      }
      prevSections[0] = sectionOf
    }
  }
  val motion = animationsEnabled()
  val bottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
  Box(modifier.fillMaxSize()) {
    LazyColumn(
      state = listState,
      modifier = Modifier.fillMaxSize(),
      contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 8.dp, bottom = bottom + 96.dp),
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      item(key = "check") { CheckCard(state, actions.onCheck, Modifier.fillMaxWidth()) }
      sections.forEach { section(it, state, selected, actions, onOpen, morph, motion) }
    }
    ExtendedFloatingActionButton(
      onClick = onAdd,
      modifier = Modifier.align(Alignment.BottomEnd).padding(end = 16.dp, bottom = bottom + 16.dp),
      // Material hides the text from screen readers here, so the icon carries the name.
      icon = { Icon(DeckIcons.Add, contentDescription = "Add app") },
      text = { Text("Add app") },
    )
  }
}

private fun LazyListScope.section(
  section: Section,
  state: DeckState,
  selected: String?,
  actions: DeckActions,
  onOpen: (String) -> Unit,
  morph: Boolean,
  motion: Boolean,
) {
  // An app that finishes updating changes section on the next real status refresh; this spring
  // carries the card over to "Up to date". Snapped when motion is reduced. Taps are never held.
  val placement = AppMotion.spatialOrSnap<IntOffset>(motion)
  item(key = section.title) {
    SectionHeader(
      "${section.title} (${section.apps.size})",
      Modifier.animateItem(placementSpec = placement).padding(top = 14.dp, bottom = 6.dp),
      action =
        if (section.title == UPDATES && state.updatable.size > 1) ({ MainButton("Update all", actions.onUpdateAll, icon = DeckIcons.Download) })
        else null,
    )
  }
  itemsIndexed(section.apps, key = { _, app -> app.id }) { index, app ->
    AppRow(
      app = app,
      job = state.jobs[app.id],
      index = index,
      count = section.apps.size,
      selected = app.id == selected,
      onOpen = { onOpen(app.id) },
      onUpdate = { actions.onUpdate(app.id) },
      onCancel = { actions.onCancel(app.id) },
      onDismissJob = { actions.onDismissJob(app.id) },
      modifier = Modifier.animateItem(placementSpec = placement).then(if (morph) Modifier.sharedContainer("app-${app.id}") else Modifier),
    )
  }
}

@Composable
private fun HomeSample(state: DeckState = PreviewApps.state, theme: AppThemeMode = AppThemeMode.LIGHT) =
  HomeScreen(state, theme, DeckActions(), {}, {}, {}, {})

@Preview(name = "Home", widthDp = 412, heightDp = 880)
@Composable
private fun HomePreview() = DeckPreview { HomeSample() }

@Preview(name = "Home dark", widthDp = 412, heightDp = 880)
@Composable
private fun HomeDarkPreview() = DeckPreview(dark = true) { HomeSample(theme = AppThemeMode.DARK) }

@Preview(name = "Home empty", widthDp = 412, heightDp = 880)
@Composable
private fun HomeEmptyPreview() = DeckPreview { HomeSample(DeckState(loaded = true)) }

@Preview(name = "Home desktop", widthDp = 1280, heightDp = 800)
@Composable
private fun HomeWidePreview() = DeckPreview(dark = true) { HomeSample(theme = AppThemeMode.DARK) }
