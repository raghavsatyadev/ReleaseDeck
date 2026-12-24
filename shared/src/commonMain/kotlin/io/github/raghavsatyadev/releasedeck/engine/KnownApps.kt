package io.github.raghavsatyadev.releasedeck.engine

import io.github.raghavsatyadev.releasedeck.github.parseRepo
import io.github.raghavsatyadev.releasedeck.model.InstalledApp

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

  private fun String.key() =
    lowercase().replace(Regex("\\((?:x64|x86|64-bit|32-bit|user|preview)[^)]*\\)"), "").replace(Regex("\\s*(?:x64|64-bit)$"), "").trim()

  private const val OWN = "io.github.raghavsatyadev"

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
      "phonebackup" to "raghavsatyadev/PhoneBackup",
      "jobfinder" to "raghavsatyadev/JobFinder",
      "androidworld" to "raghavsatyadev/AndroidWorld",
      "deskdeck" to "raghavsatyadev/DeskDeck",
      "releasedeck" to "raghavsatyadev/ReleaseDeck",
    )
}
