package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.model.TrackedApp

/** Title and text for a notification about [updates]. */
fun updateNews(updates: List<TrackedApp>): Pair<String, String> {
  val one = updates.singleOrNull()
  return if (one != null) "Update for ${one.name}" to "Version ${one.latestTag.orEmpty().removePrefix("v")} is on GitHub"
  else "${updates.size} updates found" to updates.joinToString { it.name }
}
