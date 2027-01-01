package io.github.raghavsatyadev.releasedeck.ui.home

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import io.github.raghavsatyadev.appkit.energy.AuroraShape
import io.github.raghavsatyadev.appkit.energy.EnergyBar
import io.github.raghavsatyadev.appkit.energy.EnergyCometPill
import io.github.raghavsatyadev.appkit.energy.EnergyHue
import io.github.raghavsatyadev.appkit.energy.GlassPanel
import io.github.raghavsatyadev.appkit.energy.aurora
import io.github.raghavsatyadev.appkit.energy.rememberEnergyTime
import io.github.raghavsatyadev.releasedeck.engine.AppStatus
import io.github.raghavsatyadev.releasedeck.engine.CheckState
import io.github.raghavsatyadev.releasedeck.engine.DeckState
import io.github.raghavsatyadev.releasedeck.engine.status
import io.github.raghavsatyadev.releasedeck.ui.components.MainButton
import io.github.raghavsatyadev.releasedeck.ui.components.PreviewApps
import io.github.raghavsatyadev.releasedeck.ui.components.agoText
import io.github.raghavsatyadev.releasedeck.ui.components.tabular
import io.github.raghavsatyadev.releasedeck.ui.components.waitText
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckIcons
import io.github.raghavsatyadev.releasedeck.ui.theme.DeckPreview

/** What the last check found, and the one button that asks GitHub. */
@Composable
fun CheckCard(state: DeckState, onCheck: () -> Unit, modifier: Modifier = Modifier) {
  val check = state.check
  val updates = state.apps.count { it.status() == AppStatus.UPDATE }
  val cardHue =
    when {
      check is CheckState.Running -> EnergyHue.Cobalt
      updates > 0 -> EnergyHue.Gold
      state.apps.isNotEmpty() && state.apps.all { it.status() == AppStatus.UP_TO_DATE } -> EnergyHue.Emerald
      else -> EnergyHue.Cobalt
    }
  val cardTime = rememberEnergyTime(cardHue, check)
  GlassPanel(
    modifier = modifier.fillMaxWidth(),
    shape = androidx.compose.foundation.shape.RoundedCornerShape(26.dp),
    hue = cardHue,
    glow = { 0.40f },
  ) {
    Column(
      Modifier
        .fillMaxWidth()
        .aurora(hue = { cardHue }, shape = AuroraShape.HORIZON, time = cardTime, lift = 0.42f, gain = { 0.26f })
        .padding(20.dp),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        verticalAlignment = Alignment.Top,
      ) {
        Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
          Text(
            headline(state),
            Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.headlineSmall.tabular,
            fontWeight = FontWeight.Bold,
          )
          Text(detail(state), style = MaterialTheme.typography.bodyMedium.tabular, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (check is CheckState.Running) {
          EnergyCometPill(
            text = "${check.done}/${check.total}",
            active = true,
            hue = EnergyHue.Cobalt,
          )
        }
      }
      if (check is CheckState.Running) {
        EnergyBar(
          progress = { if (check.total == 0) 0f else check.done.toFloat() / check.total },
          hue = EnergyHue.Cobalt,
          modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
        )
      }
      MainButton(
        text =
          when (check) {
            CheckState.Ready -> "Check updates"
            is CheckState.Running -> "Checking"
            is CheckState.NextAt -> "Next check in ${waitText(check.at - state.now)}"
            is CheckState.RetryFailed -> if (check.count == 1) "Retry 1 app" else "Retry ${check.count} apps"
            is CheckState.RateLimited -> "Try again in ${waitText(check.at - state.now)}"
          },
        onClick = onCheck,
        modifier = Modifier.fillMaxWidth(),
        icon = if (check is CheckState.NextAt || check is CheckState.RateLimited) DeckIcons.History else DeckIcons.Refresh,
        enabled = check == CheckState.Ready || check is CheckState.RetryFailed,
      )
    }
  }
}

private fun headline(state: DeckState): String {
  val check = state.check
  if (check is CheckState.Running) return "Checked ${check.done} of ${check.total}"
  val updates = state.apps.count { it.status() == AppStatus.UPDATE }
  return when {
    updates == 1 -> "1 update"
    updates > 1 -> "$updates updates"
    state.lastCheckAt == 0L && state.apps.any { it.status() == AppStatus.UNCHECKED } -> "Ready to check"
    state.apps.any { it.status().needsAttention } -> "No updates found"
    else -> "Everything is up to date"
  }
}

private fun detail(state: DeckState): String =
  when (state.check) {
    is CheckState.Running -> "Asking GitHub for new releases"
    is CheckState.RateLimited ->
      if (state.hasToken) "GitHub's hourly limit is used up"
      else "GitHub's hourly limit is used up. A free token in Settings raises it"
    is CheckState.RetryFailed -> "The last check got no answer for some apps. Retrying them does not use today's check"
    CheckState.Ready if state.apps.any { it.needsCheck && it.error != null } -> "The last try did not reach every app"
    else -> if (state.lastCheckAt == 0L) "No full check yet" else "Last checked ${agoText(state.now - state.lastCheckAt)}"
  }

internal val AppStatus.needsAttention: Boolean
  get() =
    when (this) {
      AppStatus.UNCLEAR, AppStatus.NO_FILE, AppStatus.NO_RELEASE, AppStatus.ERROR, AppStatus.NOT_INSTALLED -> true
      AppStatus.UPDATE, AppStatus.UP_TO_DATE, AppStatus.SKIPPED, AppStatus.UNCHECKED -> false
    }

@Composable
private fun CheckCardSample() {
  Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
    CheckCard(PreviewApps.state, {})
    CheckCard(PreviewApps.state.copy(check = CheckState.Running(3, 12)), {})
    CheckCard(PreviewApps.state.copy(check = CheckState.RetryFailed(2)), {})
  }
}

@Preview
@Composable
private fun CheckCardPreview() = DeckPreview { CheckCardSample() }

@Preview
@Composable
private fun CheckCardDarkPreview() = DeckPreview(dark = true) { CheckCardSample() }
