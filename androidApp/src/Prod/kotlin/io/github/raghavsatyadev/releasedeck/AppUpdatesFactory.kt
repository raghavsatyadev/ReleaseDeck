package io.github.raghavsatyadev.releasedeck

import android.content.Context
import io.github.raghavsatyadev.appkit.updater.AppUpdates
import io.github.raghavsatyadev.appkit.updater.NoOpAppUpdates

/** Store build: the store updates ReleaseDeck itself. */
@Suppress("UNUSED_PARAMETER")
fun createAppUpdates(context: Context): AppUpdates = NoOpAppUpdates(BuildConfig.VERSION_NAME)
