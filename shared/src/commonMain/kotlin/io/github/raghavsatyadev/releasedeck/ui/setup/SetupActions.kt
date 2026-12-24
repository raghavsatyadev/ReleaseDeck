package io.github.raghavsatyadev.releasedeck.ui.setup

import io.github.raghavsatyadev.releasedeck.github.AssetDto
import io.github.raghavsatyadev.releasedeck.model.InstallMode
import io.github.raghavsatyadev.releasedeck.model.VersionSource

data class SetupActions(
  val onName: (String) -> Unit = {},
  val onRepo: (String) -> Unit = {},
  val onFind: () -> Unit = {},
  val onSearch: () -> Unit = {},
  val onChooseRepo: (String) -> Unit = {},
  val onPrereleases: (Boolean) -> Unit = {},
  val onFile: (AssetDto) -> Unit = {},
  val onSource: (VersionSource) -> Unit = {},
  val onInstallMode: (InstallMode) -> Unit = {},
  val onInstallArgs: (String) -> Unit = {},
  val onPickFolder: () -> Unit = {},
  val onSave: () -> Unit = {},
  val onBack: () -> Unit = {},
)
