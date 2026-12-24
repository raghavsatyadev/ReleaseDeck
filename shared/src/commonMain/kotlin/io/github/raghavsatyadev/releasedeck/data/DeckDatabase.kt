package io.github.raghavsatyadev.releasedeck.data

import androidx.room3.ConstructedBy
import androidx.room3.Dao
import androidx.room3.Database
import androidx.room3.Entity
import androidx.room3.PrimaryKey
import androidx.room3.Query
import androidx.room3.RoomDatabase
import androidx.room3.RoomDatabaseConstructor
import androidx.room3.Upsert
import io.github.raghavsatyadev.releasedeck.model.TrackedApp
import kotlinx.coroutines.flow.Flow

/** The optional GitHub token (one row). It never goes to plain preferences or a log. */
@Entity(tableName = "github_account")
data class GitHubAccount(@PrimaryKey val id: Int = 1, val token: String) {
  override fun toString(): String = "GitHubAccount(token=<redacted>)"
}

@Dao
interface DeckDao {
  @Query("SELECT * FROM tracked_app ORDER BY name COLLATE NOCASE") fun apps(): Flow<List<TrackedApp>>

  @Query("SELECT * FROM tracked_app") suspend fun allApps(): List<TrackedApp>

  @Query("SELECT * FROM tracked_app WHERE id = :id") suspend fun app(id: String): TrackedApp?

  @Upsert suspend fun save(app: TrackedApp)

  @Query("DELETE FROM tracked_app WHERE id = :id") suspend fun delete(id: String)

  @Query("UPDATE tracked_app SET needsCheck = 1") suspend fun markAllForCheck()

  @Query("SELECT token FROM github_account WHERE id = 1") suspend fun token(): String?

  @Upsert suspend fun saveAccount(account: GitHubAccount)

  @Query("DELETE FROM github_account") suspend fun deleteAccount()
}

/** Always opened through AppKit's EncryptedDatabaseDriver; there is no plain variant. */
@Database(entities = [TrackedApp::class, GitHubAccount::class], version = 1)
@ConstructedBy(DeckDatabaseConstructor::class)
abstract class DeckDatabase : RoomDatabase() {
  abstract fun deck(): DeckDao

  companion object {
    /** Never rename once released. */
    const val FILE_NAME = "releasedeck-encrypted.db"
  }
}

@Suppress("NO_ACTUAL_FOR_EXPECT")
expect object DeckDatabaseConstructor : RoomDatabaseConstructor<DeckDatabase> {
  override fun initialize(): DeckDatabase
}
