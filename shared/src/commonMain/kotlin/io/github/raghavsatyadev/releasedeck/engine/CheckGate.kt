package io.github.raghavsatyadev.releasedeck.engine

/** What the "Check updates" button may do right now. */
sealed interface CheckState {
  data object Ready : CheckState

  data class Running(val done: Int, val total: Int) : CheckState

  /** The daily check is used; [at] is when the next one opens. */
  data class NextAt(val at: Long) : CheckState

  /** Some apps got no answer; asking again does not use the daily check. */
  data class RetryFailed(val count: Int) : CheckState

  /** GitHub refuses more requests until [at]. */
  data class RateLimited(val at: Long) : CheckState
}

/** One check per 24 hours, automatic or by hand; the developer switch lifts that, but never GitHub's own limit. */
object CheckGate {
  const val DAY_MS = 24 * 60 * 60 * 1000L

  fun state(now: Long, lastCheckAt: Long, rateLimitedUntil: Long, pending: Int, developer: Boolean): CheckState =
    when {
      rateLimitedUntil > now -> CheckState.RateLimited(rateLimitedUntil)
      developer || lastCheckAt == 0L || now - lastCheckAt >= DAY_MS -> CheckState.Ready
      pending > 0 -> CheckState.RetryFailed(pending)
      else -> CheckState.NextAt(lastCheckAt + DAY_MS)
    }

  /**
   * Whether the automatic check may run. The developer switch does not make it more frequent, and
   * apps that were all checked within a day (just added, for example) are not asked about again.
   */
  fun autoDue(now: Long, lastCheckAt: Long, rateLimitedUntil: Long, checkedAt: List<Long>): Boolean =
    state(now, lastCheckAt, rateLimitedUntil, pending = 0, developer = false) == CheckState.Ready &&
      checkedAt.any { it > now || now - it >= DAY_MS }
}
