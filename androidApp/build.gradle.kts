import java.util.Properties

plugins {
  alias(appkit.plugins.android.application)
  alias(appkit.plugins.compose.multiplatform)
  alias(appkit.plugins.compose.compiler)
}

// Compose HotSwan hot reload is opt-in (-Photswan=true), so release builds never
// carry its bytecode instrumentation.
if (providers.gradleProperty("hotswan").orNull == "true") {
  apply(plugin = "com.github.skydoves.compose.hotswan.compiler")
}

kotlin { jvmToolchain(21) }

// One APK per ABI. Off for app bundles (Play splits those itself); -PenableAbiSplits overrides.
val enableAbiSplits =
  providers
    .gradleProperty("enableAbiSplits")
    .map { it.toBoolean() }
    .orElse(gradle.startParameter.taskNames.none { it.contains("bundle", ignoreCase = true) })
    .get()

android {
  namespace = libs.versions.nameSpace.get()
  compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 } }
  buildToolsVersion = libs.versions.buildTools.get()

  defaultConfig {
    minSdk = libs.versions.minSdk.get().toInt()
    targetSdk = libs.versions.targetSdk.get().toInt()
    versionCode = libs.versions.versionCode.get().toInt()
    versionName = libs.versions.versionName.get()
  }
  flavorDimensions += "isPlayStoreVersion"
  productFlavors {
    // ReleaseDeck ships on GitHub Releases only; Prod is the clean build without the self-updater.
    create("Prod") {
      dimension = "isPlayStoreVersion"
      applicationId = libs.versions.appId.get()
      resValue("string", "app_name", libs.versions.appName.get())
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "false")
    }
    create("Git") {
      dimension = "isPlayStoreVersion"
      applicationId = libs.versions.appId.get()
      resValue("string", "app_name", libs.versions.appName.get())
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
    create("Dev") {
      dimension = "isPlayStoreVersion"
      applicationId = "${libs.versions.appId.get()}.debug"
      resValue("string", "app_name", "${libs.versions.appName.get()} [D]")
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
  }
  // Release key lives outside the repo: secret.properties (local) or ~/.gradle/gradle.properties (CI).
  // Without either, release APKs build unsigned.
  val secretProps = Properties().apply {
    val secretFile =
      listOf(rootProject.file("secret.properties"), rootProject.file("../secret.properties"))
        .firstOrNull { it.isFile }
    if (secretFile != null) secretFile.inputStream().use(::load)
  }
  val storeFilePath =
    secretProps.getProperty("storeFile")?.takeIf { it.isNotBlank() }
      ?: providers.gradleProperty("RELEASEDECK_STORE_FILE").orNull
  if (storeFilePath != null) {
    signingConfigs {
      create("release") {
        storeFile = file(storeFilePath)
        storePassword =
          secretProps.getProperty("storePassword")
            ?: providers.gradleProperty("RELEASEDECK_STORE_PASSWORD").get()
        keyAlias =
          secretProps.getProperty("keyAlias") ?: providers.gradleProperty("RELEASEDECK_KEY_ALIAS").get()
        keyPassword =
          secretProps.getProperty("keyPassword")
            ?: providers.gradleProperty("RELEASEDECK_KEY_PASSWORD").get()
      }
    }
    buildTypes { getByName("release") { signingConfig = signingConfigs.getByName("release") } }
  }
  buildTypes {
    getByName("release") {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
    }
  }
  buildFeatures {
    buildConfig = true
    resValues = true
  }
  packaging { resources { excludes += "/META-INF/{AL2.0,LGPL2.1,INDEX.LIST}" } }
  splits {
    abi {
      isEnable = enableAbiSplits
      reset()
      if (enableAbiSplits) {
        include("arm64-v8a", "armeabi-v7a", "x86_64", "x86")
        isUniversalApk = false
      }
    }
  }
}

androidComponents {
  beforeVariants { variant ->
    if (
      (variant.flavorName == "Dev" && variant.buildType != "debug") ||
        (variant.flavorName == "Prod" && variant.buildType == "debug") ||
        (variant.flavorName == "Git" && variant.buildType == "debug")
    ) {
      variant.enable = false
    }
  }
}

dependencies {
  implementation(projects.shared)
  implementation(appkit.androidx.activity.compose)
  implementation(appkit.androidx.core.ktx)
  implementation(appkit.androidx.splashscreen)
  implementation(appkit.androidx.work.runtime)
  implementation(appkit.bundles.compose.mp)
  implementation(appkit.bundles.lifecycle.mp)
  implementation(appkit.bundles.navigation.mp)
  implementation(appkit.navigationevent.compose)
  implementation(appkit.kotlinx.coroutines.android)
  debugImplementation(appkit.androidx.compose.ui.tooling)
  // Every build type, release included, keeps foundation on the same version as ui (ComposeUiFlags).
  implementation(appkit.androidx.compose.foundation)
  // GitHub self-update installer: Dev and Git flavors only, never Prod.
  "DevImplementation"(appkit.appkit.updater.android.installer)
  "GitImplementation"(appkit.appkit.updater.android.installer)
}
