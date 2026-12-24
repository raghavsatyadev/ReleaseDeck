package io.github.raghavsatyadev.releasedeck

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.setValue
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import io.github.raghavsatyadev.releasedeck.ui.DeckApp
import io.github.raghavsatyadev.releasedeck.ui.LocalAppUpdates

class MainActivity : ComponentActivity() {
  private var resumes by mutableIntStateOf(0)

  override fun onCreate(savedInstanceState: Bundle?) {
    installSplashScreen()
    enableEdgeToEdge()
    super.onCreate(savedInstanceState)
    val app = application as ReleaseDeckApp
    setContent {
      CompositionLocalProvider(LocalAppUpdates provides app.updates) { DeckApp(app.services, resumes) }
    }
  }

  /** Apps may have been installed or removed meanwhile; this only reads the phone, never GitHub. */
  override fun onResume() {
    super.onResume()
    resumes++
  }
}
