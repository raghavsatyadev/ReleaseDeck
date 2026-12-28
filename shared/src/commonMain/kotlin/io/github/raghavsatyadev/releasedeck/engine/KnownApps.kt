package io.github.raghavsatyadev.releasedeck.engine

import androidx.compose.runtime.Immutable
import io.github.raghavsatyadev.releasedeck.github.parseRepo
import io.github.raghavsatyadev.releasedeck.model.InstalledApp

/** One of the developer's own apps, offered before it is installed. */
@Immutable
data class SuiteApp(
  val name: String,
  val repo: String,
  val subtitle: String,
  val androidPackage: String? = null,
  val onAndroid: Boolean,
  val onWindows: Boolean,
)

/** Repositories of well-known apps, so most of a list can be added without a search. */
object KnownApps {
  /** The repository of [app] when it is certain, else null. */
  fun repo(app: InstalledApp, isDesktop: Boolean): String? =
    app.repoHint?.let(::parseRepo)
      ?: if (isDesktop) windows[VersionText.withoutVersion(app.name).key()] else android[app.id]

  /** A repository read out of a package name like `io.github.owner.app`; the user must confirm it. */
  fun guess(app: InstalledApp): String? {
    val parts = app.id.split('.')
    if (parts.size < 4 || parts[1] != "github" || parts[0] !in setOf("io", "com")) return null
    return parseRepo("${parts[2].replace('_', '-')}/${parts[3]}")
  }

  /** The starter catalog for this platform; ReleaseDeck itself is left out. */
  fun suiteCatalog(isDesktop: Boolean): List<SuiteApp> = suite.filter { if (isDesktop) it.onWindows else it.onAndroid }

  private fun own(name: String, subtitle: String, id: String?, onWindows: Boolean = false, repo: String = name) =
    SuiteApp(name, "raghavsatyadev/$repo", subtitle, id?.let { "$OWN.$it" }, onAndroid = id != null, onWindows = onWindows)

  private fun String.key() =
    lowercase().replace(Regex("\\((?:x64|x86|64-bit|32-bit|user|preview)[^)]*\\)"), "").replace(Regex("\\s*(?:x64|64-bit)$"), "").trim()

  private const val OWN = "io.github.raghavsatyadev"

  private val suite
    get() =
      listOf(
        own("OpenPlayer", "Music player for local files and your own server", "openplayer"),
        own("OpenEQ", "Parametric equalizer for headphones and DACs", "openeq", onWindows = true),
        own("PhoneBackup", "Back up phone folders to your PC over Wi-Fi", "phonebackup", onWindows = true),
        own("JobFinder", "Private job tracker", "jobfinder", onWindows = true),
        own("DashLink", "Use a spare phone as a dashcam", "dashlink", onWindows = true),
        own("TVFreedom", "Clean up an Android TV from your phone", "tvfreedom"),
        own("WardenPlus", "Turns off developer options for picky apps", "wardenplus"),
        own("GrammarFix", "Writing help that stays on your phone", "grammarfix"),
        own("CashbackPicker", "Find the card with the most cashback", "cashbackpicker"),
        own("BulkYoutubeSearch", "Turn a song list into a YouTube library", "bys"),
        own("SCUS", "Cricket umpire and match scorer", "scus", repo = "SimpleCricketUmpireScorer"),
        own("CameraButton", "Wear OS watch shutter for your phone camera", "camerabutton"),
        own("AndroidWorld", "Manage Android devices from your PC", null, onWindows = true),
        own("DeskDeck", "Control your PC from your phone", null, onWindows = true),
      )

  /** Release ids only: a debug build is signed with another key and cannot be updated this way. */
  private val android =
    mapOf(
      "$OWN.bys" to "raghavsatyadev/BulkYoutubeSearch",
      "$OWN.cashbackpicker" to "raghavsatyadev/CashbackPicker",
      "$OWN.dashlink" to "raghavsatyadev/DashLink",
      "$OWN.grammarfix" to "raghavsatyadev/GrammarFix",
      "$OWN.jobfinder" to "raghavsatyadev/JobFinder",
      "$OWN.openeq" to "raghavsatyadev/OpenEQ",
      "$OWN.scus" to "raghavsatyadev/SimpleCricketUmpireScorer",
      "$OWN.wardenplus" to "raghavsatyadev/WardenPlus",
      "$OWN.phonebackup" to "raghavsatyadev/PhoneBackup",
      "$OWN.camerabutton" to "raghavsatyadev/CameraButton",
      "$OWN.tvfreedom" to "raghavsatyadev/TVFreedom",
      "$OWN.openplayer" to "raghavsatyadev/OpenPlayer",
      "$OWN.releasedeck" to "raghavsatyadev/ReleaseDeck",
      "com.termux" to "termux/termux-app",
      "org.schabi.newpipe" to "TeamNewPipe/NewPipe",
      "dev.imranr.obtainium" to "ImranR98/Obtainium",
      "app.revanced.manager" to "ReVanced/revanced-manager",
      "app.revanced.manager.flutter" to "ReVanced/revanced-manager",
      "de.westnordost.streetcomplete" to "streetcomplete/StreetComplete",
      "com.x8bit.bitwarden" to "bitwarden/android",
      "org.thoughtcrime.securesms" to "signalapp/Signal-Android",
      "app.organicmaps" to "organicmaps/organicmaps",
      "app.organicmaps.web" to "organicmaps/organicmaps",
      "com.kunzisoft.keepass.libre" to "Kunzisoft/KeePassDX",
      "com.kunzisoft.keepass.free" to "Kunzisoft/KeePassDX",
      "net.thunderbird.android" to "thunderbird/thunderbird-android",
      "com.fsck.k9" to "thunderbird/thunderbird-android",
      "app.mihon" to "mihonapp/mihon",
      "moe.shizuku.privileged.api" to "RikkaApps/Shizuku",
      "org.localsend.localsend_app" to "localsend/localsend",
      "com.github.catfriend1.syncthingandroid" to "Catfriend1/syncthing-android",
      "com.tailscale.ipn" to "tailscale/tailscale-android",
      "zed.rainxch.githubstore" to "OpenHub-Store/GitHub-Store",
    )

  /** Names from Windows' program list, lower case and without a version. */
  private val windows =
    mapOf(
      "7-zip" to "ip7z/7zip",
      "notepad++" to "notepad-plus-plus/notepad-plus-plus",
      "obs studio" to "obsproject/obs-studio",
      "sharex" to "ShareX/ShareX",
      "git" to "git-for-windows/git",
      "powertoys" to "microsoft/PowerToys",
      "keepassxc" to "keepassxreboot/keepassxc",
      "handbrake" to "HandBrake/HandBrake",
      "audacity" to "audacity/audacity",
      "winmerge" to "WinMerge/winmerge",
      "powershell 7" to "PowerShell/PowerShell",
      "powershell" to "PowerShell/PowerShell",
      "zen browser" to "zen-browser/desktop",
      "komi store" to "OpenHub-Store/GitHub-Store",
      "localsend" to "localsend/localsend",
      "openeq" to "raghavsatyadev/OpenEQ",
      "dashlink" to "raghavsatyadev/DashLink",
      "phonebackup" to "raghavsatyadev/PhoneBackup",
      "jobfinder" to "raghavsatyadev/JobFinder",
      "androidworld" to "raghavsatyadev/AndroidWorld",
      "deskdeck" to "raghavsatyadev/DeskDeck",
      "releasedeck" to "raghavsatyadev/ReleaseDeck",
    )
}
