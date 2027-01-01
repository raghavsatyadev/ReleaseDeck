@file:OptIn(ExperimentalLayoutApi::class)

package io.github.raghavsatyadev.releasedeck.ui.setup

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyChip
import io.github.raghavsatyadev.appkit.energy.EnergyGhostButton
import io.github.raghavsatyadev.appkit.energy.EnergyRadio
import io.github.raghavsatyadev.appkit.energy.EnergySwitch
import io.github.raghavsatyadev.appkit.energy.EnergyTextField
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.releasedeck.engine.SetupState
import io.github.raghavsatyadev.releasedeck.github.AssetDto
import io.github.raghavsatyadev.releasedeck.github.ReleaseDto
import io.github.raghavsatyadev.releasedeck.model.InstallMode
import io.github.raghavsatyadev.releasedeck.model.VersionSource
import io.github.raghavsatyadev.releasedeck.ui.components.CardTitle
import io.github.raghavsatyadev.releasedeck.ui.components.DeckCard
import io.github.raghavsatyadev.releasedeck.ui.components.GroupRow
import io.github.raghavsatyadev.releasedeck.ui.components.TonalButton
import io.github.raghavsatyadev.releasedeck.ui.components.sizeText
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview
import io.github.raghavsatyadev.releasedeck.ui.theme.segmentedItemShape

private const val DEFAULT_VISIBLE_FILES = 4

/** A repository can stop publishing a file, so every row names the release it is from. */
@Composable
fun FileList(files: List<AssetDto>, releases: List<ReleaseDto>, chosen: AssetDto?, onChoose: (AssetDto) -> Unit) {
  var expanded by remember(files) { mutableStateOf(false) }
  val canCollapse = files.size > DEFAULT_VISIBLE_FILES
  val visible =
    if (!canCollapse || expanded) {
      files
    } else {
      val top = files.take(DEFAULT_VISIBLE_FILES)
      if (chosen == null || chosen in top || chosen !in files) top
      else files.take(DEFAULT_VISIBLE_FILES - 1) + chosen
    }
  Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      visible.forEachIndexed { i, file ->
        val tag = releases.firstOrNull { file in it.assets }?.tag
        Choice(file.name, listOfNotNull(tag, sizeText(file.size)).joinToString(" · "), file == chosen, i, visible.size) { onChoose(file) }
      }
    }
    if (canCollapse) {
      val hidden = files.size - visible.size
      EnergyGhostButton(onClick = { expanded = !expanded }) {
        Text(if (expanded) "Show fewer files" else "Show $hidden more ${if (hidden == 1) "file" else "files"}")
      }
    }
  }
}

@Composable
private fun Choice(title: String, hint: String, selected: Boolean, index: Int, count: Int, onSelect: () -> Unit) {
  GroupRow(
    title = title,
    subtitle = hint,
    index = index,
    count = count,
    modifier = Modifier.clip(segmentedItemShape(index, count)).selectable(selected, role = Role.RadioButton, onClick = onSelect),
    selected = selected,
    leading = { EnergyRadio(selected = selected, onClick = null) },
  )
}

/** The whole card is the switch. */
@Composable
fun SwitchCard(title: String, hint: String, on: Boolean, onChange: (Boolean) -> Unit) {
  val shape = RoundedCornerShape(24.dp)
  GlassPanel(
    modifier = Modifier.fillMaxWidth().clip(shape).toggleable(on, role = Role.Switch, onValueChange = onChange),
    shape = shape,
  ) {
    Row(Modifier.padding(20.dp), horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
      CardTitle(title, hint, Modifier.weight(1f))
      EnergySwitch(checked = on, onCheckedChange = null)
    }
  }
}

/** Windows only: the shown name, where the version comes from, and how the file is installed. */
@Composable
fun DesktopSection(state: SetupState, actions: SetupActions) {
  DeckCard {
    CardTitle("Name")
    EnergyTextField(
      value = state.name,
      onValueChange = actions.onName,
      modifier = Modifier.fillMaxWidth(),
      label = "App name",
      supportingText = if (state.name.isBlank()) "Enter a name" else "Shown in your list",
      singleLine = true,
      isError = state.name.isBlank(),
    )
  }
  if (state.installed != null || state.editing?.registryName != null) {
    Column(Modifier.selectableGroup(), verticalArrangement = Arrangement.spacedBy(6.dp)) {
      CardTitle("Installed version", modifier = Modifier.padding(start = 4.dp, bottom = 8.dp))
      Choice("Read it from Windows", "For apps that show the same version number as the release", state.source == VersionSource.REGISTRY, 0, 2) {
        actions.onSource(VersionSource.REGISTRY)
      }
      Choice("Remember what ReleaseDeck installed", "For apps whose Windows version does not match the release", state.source == VersionSource.RELEASE, 1, 2) {
        actions.onSource(VersionSource.RELEASE)
      }
    }
  }
  DeckCard {
    CardTitle("How to install")
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      InstallMode.entries.forEach { mode ->
        val selected = state.installMode == mode
        EnergyChip(selected = selected, onClick = { actions.onInstallMode(mode) }) { Text(mode.title) }
      }
    }
    Text(state.installMode.hint, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    if (state.needsFolder) {
      Text(state.targetDir ?: "No folder chosen yet", style = MaterialTheme.typography.bodyMedium)
      TonalButton(if (state.targetDir == null) "Choose folder" else "Change folder", actions.onPickFolder, icon = DeckIcons.Folder)
    } else {
      EnergyTextField(
        value = state.installArgs,
        onValueChange = actions.onInstallArgs,
        modifier = Modifier.fillMaxWidth(),
        label = "Extra installer options (optional)",
        supportingText = "For example /S or /quiet for a silent install",
        singleLine = true,
      )
    }
  }
}

private val InstallMode.title: String
  get() =
    when (this) {
      InstallMode.RUN -> "Run installer"
      InstallMode.EXTRACT -> "Unpack zip"
      InstallMode.COPY -> "Copy file"
    }

private val InstallMode.hint: String
  get() =
    when (this) {
      InstallMode.RUN -> "Opens the downloaded .msi or .exe installer"
      InstallMode.EXTRACT -> "Replaces the files in the chosen folder. Your other files there stay"
      InstallMode.COPY -> "Puts the downloaded .exe in the chosen folder"
    }

@Composable
private fun OptionsSample() {
  Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
    SwitchCard("Include pre-releases", "Beta and test versions count as updates too", true) {}
    DesktopSection(SetupState(name = "Tool", installMode = InstallMode.EXTRACT, targetDir = "D:\\Tools\\Tool"), SetupActions())
  }
}

@Preview(widthDp = 700)
@Composable
private fun OptionsPreview() = DeckPreview { OptionsSample() }

@Preview(widthDp = 700)
@Composable
private fun OptionsDarkPreview() = DeckPreview(dark = true) { OptionsSample() }
