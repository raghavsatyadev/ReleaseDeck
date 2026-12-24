package io.github.raghavsatyadev.releasedeck.data

import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.russhwolf.settings.PreferencesSettings
import com.russhwolf.settings.Settings
import io.github.raghavsatyadev.appkit.database.EncryptedDatabaseDriver
import io.github.raghavsatyadev.appkit.database.encryptedDatabaseAvailable
import java.io.File
import java.util.prefs.Preferences
import kotlinx.coroutines.Dispatchers

/** Encrypted Room database; Windows protects its key with DPAPI. */
fun openDeckDatabase(dataDir: File, dev: Boolean): DeckDatabase {
  dataDir.mkdirs()
  if (!encryptedDatabaseAvailable) {
    throw StorageUnavailableException("This computer has no secure key store for the encrypted app list")
  }
  return Room.databaseBuilder<DeckDatabase>(name = File(dataDir, DeckDatabase.FILE_NAME).absolutePath)
    .setDriver(
      EncryptedDatabaseDriver(
        appId = "io.github.raghavsatyadev.releasedeck" + if (dev) ".debug" else "",
        plainFile = null,
        keyDir = dataDir,
      )
    )
    .setQueryCoroutineContext(Dispatchers.IO)
    .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
    .build()
}

fun deckSettings(dev: Boolean): Settings =
  PreferencesSettings(Preferences.userRoot().node(if (dev) "releasedeck-dev" else "releasedeck"))
