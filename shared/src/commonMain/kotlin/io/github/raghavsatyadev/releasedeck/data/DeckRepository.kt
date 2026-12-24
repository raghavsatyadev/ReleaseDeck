package io.github.raghavsatyadev.releasedeck.data

import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/** The encrypted database could not be opened; [message] says why. */
class StorageUnavailableException(message: String, cause: Throwable? = null) : Exception(message, cause)

/** Opens the database on first use, off the main thread, and lets a failed open be tried again. */
class DeckRepository(private val open: () -> DeckDatabase) {
  private val opening = Mutex()
  private val writing = Mutex()
  private var database: DeckDatabase? = null

  private suspend fun dao(): DeckDao =
    opening.withLock {
      database ?: withContext(Dispatchers.IO) { openChecked() }.also { database = it }
    }.deck()

  private suspend fun openChecked(): DeckDatabase =
    try {
      val db = open()
      try {
        db.also { it.deck().allApps() }
      } catch (e: Exception) {
        db.close()
        throw e
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: StorageUnavailableException) {
      throw e
    } catch (e: Exception) {
      throw StorageUnavailableException(e.message ?: "The encrypted app list could not be opened", e)
    }

  suspend fun apps(): Flow<List<TrackedApp>> = dao().apps()

  suspend fun all(): List<TrackedApp> = dao().allApps()

  suspend fun app(id: String): TrackedApp? = dao().app(id)

  suspend fun save(app: TrackedApp) = writing.withLock { dao().save(app) }

  /** Reads, changes and writes one row, so parallel checks and edits cannot undo each other. */
  suspend fun update(id: String, change: (TrackedApp) -> TrackedApp): TrackedApp? =
    writing.withLock {
      val old = dao().app(id) ?: return@withLock null
      val new = change(old)
      if (new != old) dao().save(new)
      new
    }

  suspend fun delete(id: String) = writing.withLock { dao().delete(id) }

  suspend fun markAllForCheck() = writing.withLock { dao().markAllForCheck() }

  suspend fun token(): String? = dao().token()

  suspend fun setToken(token: String?) =
    if (token.isNullOrBlank()) dao().deleteAccount() else dao().saveAccount(GitHubAccount(token = token.trim()))

  fun close() {
    database?.close()
  }
}
