package io.github.raghavsatyadev.releasedeck.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.EnergyIconButton
import io.github.raghavsatyadev.appkit.energy.rememberContinuousEnergyTime
import io.github.raghavsatyadev.appkit.motion.animationsEnabled
import io.github.raghavsatyadev.releasedeck.engine.AppStatus
import kotlin.math.sin
import io.github.raghavsatyadev.releasedeck.engine.UpdateJob
import io.github.raghavsatyadev.releasedeck.engine.status
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import io.github.raghavsatyadev.releasedeck.ui.components.GroupRow
import io.github.raghavsatyadev.releasedeck.ui.components.MainButton
import io.github.raghavsatyadev.releasedeck.ui.components.PreviewApps
import io.github.raghavsatyadev.releasedeck.ui.components.TonalButton
import io.github.raghavsatyadev.releasedeck.ui.components.TrackedAppIcon
import io.github.raghavsatyadev.releasedeck.ui.components.canCancel
import io.github.raghavsatyadev.releasedeck.ui.components.label
import io.github.raghavsatyadev.releasedeck.ui.components.summary
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** One followed app: its icon with the update mark, its versions, and the update button. */
@Composable
fun AppRow(
  app: TrackedApp,
  job: UpdateJob?,
  index: Int,
  count: Int,
  selected: Boolean,
  onOpen: () -> Unit,
  onUpdate: () -> Unit,
  onCancel: () -> Unit,
  onDismissJob: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val scheme = MaterialTheme.colorScheme
  val status = app.status()
  val hasUpdate = status == AppStatus.UPDATE
  GroupRow(
    title = app.name,
    subtitle = job?.label ?: app.summary(),
    index = index,
    count = count,
    modifier = modifier,
    selected = selected,
    subtitleColor =
      when {
        job is UpdateJob.Failed || (job == null && status == AppStatus.ERROR) -> scheme.error
        job == null && hasUpdate -> scheme.tertiary
        else -> scheme.onSurfaceVariant
      },
    subtitleLines = 3,
    onClick = onOpen,
    leading = { TrackedAppIcon(app, hasUpdate = hasUpdate) },
    trailing = {
      when {
        job?.canCancel == true ->
          EnergyIconButton(onClick = onCancel) { Icon(DeckIcons.Close, contentDescription = "Cancel update of ${app.name}") }
        job?.running == true -> Unit
        job is UpdateJob.Note ->
          EnergyIconButton(onClick = onDismissJob) { Icon(DeckIcons.Close, contentDescription = "Dismiss message for ${app.name}") }
        hasUpdate -> {
          val text = if (job is UpdateJob.Failed) "Retry" else "Update"
          if (selected) MainButton(text, onUpdate) else TonalButton(text, onUpdate)
        }
      }
    },
    below = if (job?.running == true) ({ JobProgress(job, Modifier.fillMaxWidth().padding(top = 10.dp)) }) else null,
  )
}

@Composable
fun JobProgress(job: UpdateJob, modifier: Modifier = Modifier) {
  val progress = (job as? UpdateJob.Downloading)?.progress
  when {
    progress != null -> EnergyBar(progress = { progress }, hue = EnergyHue.Cobalt, modifier = modifier)
    job == UpdateJob.Queued -> EnergyBar(progress = { 0.08f }, hue = EnergyHue.Gold, modifier = modifier)
    job == UpdateJob.WaitingToInstall -> EnergyBar(progress = { 1f }, hue = EnergyHue.Emerald, modifier = modifier)
    else -> {
      val motion = animationsEnabled()
      val t = rememberContinuousEnergyTime(active = motion, periodSeconds = 1.8f, maxFps = 60)
      EnergyBar(
        progress = { if (!motion) 0.45f else 0.25f + 0.50f * ((sin(t.floatValue * 3.49f) + 1f) * 0.5f) },
        hue = EnergyHue.Cobalt,
        modifier = modifier,
      )
    }
  }
}

@Composable
private fun AppRowSample() {
  Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
    val jobs = listOf(null, UpdateJob.Downloading(0.4f), UpdateJob.Failed("The download failed. Check your connection and the free space"))
    jobs.forEachIndexed { i, job -> AppRow(PreviewApps.update, job, i, jobs.size, selected = false, {}, {}, {}, {}) }
  }
}

@Preview
@Composable
private fun AppRowPreview() = DeckPreview { AppRowSample() }

@Preview
@Composable
private fun AppRowDarkPreview() = DeckPreview(dark = true) { AppRowSample() }
