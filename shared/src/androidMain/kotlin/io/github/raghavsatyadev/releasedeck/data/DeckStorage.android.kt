package io.github.raghavsatyadev.releasedeck.data

import android.content.Context
import androidx.room3.Room
import androidx.room3.RoomDatabase
import com.russhwolf.settings.Settings
import com.russhwolf.settings.SharedPreferencesSettings
import io.github.raghavsatyadev.appkit.database.EncryptedDatabaseDriver
import kotlinx.coroutines.Dispatchers

/** Encrypted Room database; its key lives in the Android Keystore. */
fun openDeckDatabase(context: Context): DeckDatabase =
  Room.databaseBuilder<DeckDatabase>(
      context = context.applicationContext,
      name = context.getDatabasePath(DeckDatabase.FILE_NAME).absolutePath,
    )
    .setDriver(EncryptedDatabaseDriver(context.applicationContext, plainFile = null))
    .setQueryCoroutineContext(Dispatchers.IO)
    .setJournalMode(RoomDatabase.JournalMode.WRITE_AHEAD_LOGGING)
    .build()

fun deckSettings(context: Context): Settings =
  SharedPreferencesSettings(context.getSharedPreferences("releasedeck_prefs", Context.MODE_PRIVATE))
