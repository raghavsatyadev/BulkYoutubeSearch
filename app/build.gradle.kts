import com.android.build.api.artifact.SingleArtifact
import com.google.firebase.crashlytics.buildtools.gradle.CrashlyticsExtension
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Properties

plugins {
  alias(appkit.plugins.android.application)

  alias(libs.plugins.google.gms)

  alias(appkit.plugins.ksp)
  alias(appkit.plugins.kotlin.serialization)
  alias(appkit.plugins.kotlin.parcelize)
  alias(appkit.plugins.compose.compiler)
  alias(appkit.plugins.baselineprofile)

  id("com.google.firebase.crashlytics")
}

// Compose HotSwan hot reload is opt-in (-Photswan=true): it rewrites debug methods and its
// interpreter crashes on API 37 and in layoutlib screenshot rendering, so normal builds leave it
// out.
if (providers.gradleProperty("hotswan").orNull == "true") {
  apply(plugin = "com.github.skydoves.compose.hotswan.compiler")
}

sonar {
  setAndroidVariant("DevDebug")
  properties {
    property(
      "sonar.androidLint.reportPaths",
      "${layout.buildDirectory.asFile}/reports/lint-results-DevDebug.xml",
    )
  }
}

val props =
  Properties().apply {
    val propertiesFile = file("../secret.properties")
    if (propertiesFile.exists()) propertiesFile.inputStream().use { fis -> load(fis) }
  }

kotlin { jvmToolchain(21) }

val generatingBaselineProfile =
  gradle.startParameter.taskNames.any { it.endsWith("BaselineProfile") }

// One release APK per ARM ABI. Off for bundles, and for debug and profiling builds, which need
// x86_64 on emulators; -PenableAbiSplits overrides.
val enableAbiSplits =
  providers
    .gradleProperty("enableAbiSplits")
    .map { it.toBoolean() }
    .orElse(
      gradle.startParameter.taskNames.none { task ->
        listOf("bundle", "debug", "benchmark", "nonMinified", "BaselineProfile").any {
          task.contains(it, ignoreCase = true)
        }
      }
    )
    .get()

android {
  namespace = libs.versions.nameSpace.get()
  compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 } }
  // compileSdkPreview = libs.versions.compileSdkPreview.get()
  buildToolsVersion = libs.versions.buildTools.get()

  defaultConfig {
    applicationId = libs.versions.appIdDev.get()
    minSdk = libs.versions.minSdk.get().toInt()
    targetSdk = libs.versions.targetSdk.get().toInt()
    // targetSdkPreview = libs.versions.targetSdkPreview.get()
    versionCode = libs.versions.versionCode.get().toInt()
    versionName = libs.versions.versionName.get()

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }
  signingConfigs {
    create("release") {
      storeFile = file("../keystore_123456.jks")
      storePassword = props.getProperty("storePassword", "")
      keyAlias = "bys"
      keyPassword = props.getProperty("keyPassword", "")
    }
  }
  buildTypes {
    create("beta") {
      isMinifyEnabled = true
      isShrinkResources = true
      proguardFiles.addAll(
        listOf(getDefaultProguardFile("proguard-android-optimize.txt"), file("proguard-rules.pro"))
      )
      signingConfig = signingConfigs.getByName("release")
      //            applicationIdSuffix = ".beta"
    }
    getByName("release") {
      isMinifyEnabled = true
      isShrinkResources = true
      vcsInfo { include = false }
      proguardFiles.addAll(
        listOf(getDefaultProguardFile("proguard-android-optimize.txt"), file("proguard-rules.pro"))
      )
      signingConfig = signingConfigs.getByName("release")

      // AGP rejects abiFilters together with ABI splits.
      if (!enableAbiSplits) {
        ndk {
          abiFilters.clear()
          abiFilters.addAll(listOf("armeabi-v7a", "arm64-v8a"))
          // The managed device that generates the profile is x86_64.
          if (generatingBaselineProfile) abiFilters.add("x86_64")
        }
      }
    }
    getByName("debug") {
      isMinifyEnabled = false
      isShrinkResources = false
      //            applicationIdSuffix = ".debug"
      configure<CrashlyticsExtension> { mappingFileUploadEnabled = false }
    }
  }
  androidResources { localeFilters += listOf("en") }
  dependenciesInfo {
    includeInApk = false
    includeInBundle = false
  }
  packaging {
    resources {
      excludes +=
        listOf(
          "/META-INF/{AL2.0,LGPL2.1}",
          "DebugProbesKt.bin",
          "kotlin-tooling-metadata.json",
          "META-INF/native-image/**",
          "META-INF/third_party_licenses/**",
        )
    }
  }
  splits {
    abi {
      isEnable = enableAbiSplits
      reset()
      if (enableAbiSplits) {
        include("arm64-v8a", "armeabi-v7a")
        isUniversalApk = false
      }
    }
  }
  compileOptions { isCoreLibraryDesugaringEnabled = true }
  buildFeatures {
    compose = true
    buildConfig = true
    resValues = true
  }

  flavorDimensions.add("isPlayStoreVersion")
  productFlavors {
    create("Prod") {
      dimension = "isPlayStoreVersion"
      applicationId = libs.versions.appIdProd.get()
      // Google Play updates the app; it must not download or install APKs itself.
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "false")
    }
    // The GitHub Releases download: the Prod app plus a self-updater.
    create("Git") {
      dimension = "isPlayStoreVersion"
      applicationId = libs.versions.appIdProd.get()
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
    create("Dev") {
      dimension = "isPlayStoreVersion"
      applicationId = libs.versions.appIdDev.get()
      buildConfigField("boolean", "SELF_UPDATE_ENABLED", "true")
    }
  }
}

// Prod and Git ship `release`; the baseline profile plugin adds two release clones that must stay
// enabled.
val releaseLikeBuildTypes = setOf("release", "nonMinifiedRelease", "benchmarkRelease")

androidComponents {
  beforeVariants { variant ->
    val names = variant.flavorName
    val releaseLike = variant.buildType in releaseLikeBuildTypes

    if (
      (names == "Dev" && variant.buildType != "debug") ||
        (names == "Prod" && !releaseLike) ||
        (names == "Git" && variant.buildType != "release")
    ) {
      variant.enable = false
    }
    // generateBaselineProfile collects every non-debuggable variant, and :baselineprofile has no
    // Git variant to serve GitRelease. The profile generated from Prod is merged into main.
    if (generatingBaselineProfile && names == "Git") {
      variant.enable = false
    }
  }

  // Copies release APK, mapping file and AAB to build/outputs/apk with a timestamped name.
  onVariants(selector().withBuildType("release")) { variant ->
    val variantNameCapitalized = variant.name.replaceFirstChar { it.uppercase() }
    val outputFullName = getBuildName(variant.name)
    val buildOutputDirectory = layout.buildDirectory.dir("outputs/release/${variant.name}")

    val copyApkTask =
      tasks.register<Copy>("copy${variantNameCapitalized}Apk") {
        from(variant.artifacts.get(SingleArtifact.APK)) {
          include("*.apk")
          // Keeps the ABI in the name so per-ABI APKs don't overwrite each other.
          rename { fileName ->
            val abi = Regex("arm64-v8a|armeabi-v7a|x86_64|x86").find(fileName)?.value
            if (abi == null) "$outputFullName.apk" else "$outputFullName-$abi.apk"
          }
        }
        from(variant.artifacts.get(SingleArtifact.OBFUSCATION_MAPPING_FILE)) {
          rename { "$outputFullName.txt" }
        }
        into(buildOutputDirectory)
        // AGP writes its listing files under outputs/apk too, so copy after every redirect task.
        mustRunAfter(tasks.matching { it.name.endsWith("ApkListingFileRedirect") })
      }
    val copyBundleTask =
      tasks.register<Copy>("copy${variantNameCapitalized}Bundle") {
        from(variant.artifacts.get(SingleArtifact.BUNDLE)) { rename { "$outputFullName.aab" } }
        into(buildOutputDirectory)
        mustRunAfter(tasks.matching { it.name.endsWith("BundleListingFileRedirect") })
      }

    tasks.configureEach {
      when (name) {
        "assemble$variantNameCapitalized" -> finalizedBy(copyApkTask)
        "bundle$variantNameCapitalized" -> finalizedBy(copyBundleTask)
      }
    }
  }
}

// DevDebug uses io.github.raghavsatyadev.bys.debug without Firebase registration.
tasks.configureEach {
  if (name == "processDevDebugGoogleServices") {
    enabled = false
  }
}

baselineProfile {
  // Generated on demand (see .github/workflows/baseline-profile.yml), then committed.
  automaticGenerationDuringBuild = false
  saveInSrc = true
  mergeIntoMain = true
  dexLayoutOptimization = true
}

dependencies {
  implementation(project(path = ":support"))
  implementation(appkit.appkit.diagnostics.core)
  implementation(appkit.appkit.diagnostics.ui)
  implementation(appkit.appkit.theme.reveal)
  implementation(appkit.appkit.theme.ui)
  implementation(appkit.appkit.ui.motion)
  implementation(appkit.appkit.ui.components)
  implementation(appkit.appkit.ui.nav)
  implementation(appkit.bundles.appkit.energy)
  implementation(appkit.appkit.onboarding)
  implementation(appkit.appkit.updater.core)
  implementation(appkit.appkit.updater.ui)
  implementation(appkit.appkit.settings.transfer)
  // The GitHub APK installer ships only in Dev (debug-only) and Git (release-only) flavors,
  // never Prod. Flavor-level configurations also cover the baseline-profile release clones.
  "DevImplementation"(appkit.appkit.updater.android.installer)
  "GitImplementation"(appkit.appkit.updater.android.installer)
  implementation(appkit.androidx.profileinstaller)
  "baselineProfile"(project(":baselineprofile"))

  // Kotlin
  implementation(libs.kotlin.stdlib.jdk8)
  implementation(appkit.kotlinx.coroutines.android)
  implementation(appkit.kotlinx.coroutines.core)
  implementation(appkit.kotlinx.serialization.json)

  // Android
  implementation(libs.bundles.androidx)
  implementation(appkit.androidx.core.ktx)
  implementation(appkit.androidx.datastore.preferences)
  implementation(appkit.androidx.splashscreen)
  implementation(appkit.material)

  // LifeCycle
  implementation(libs.lifecycle.common.java8)
  implementation(appkit.bundles.lifecycle)

  // Firebase
  implementation(libs.bundles.firebase)

  // Google
  implementation(libs.bundles.google)
  implementation(appkit.play.services.auth)

  // Compose
  implementation(platform(appkit.androidx.compose.bom))
  // Includes androidx Compose ui and foundation on the same version.
  implementation(appkit.bundles.compose)
  implementation(appkit.lifecycle.runtime.compose)
  implementation(appkit.androidx.navigation.compose)
  implementation(appkit.navigationevent.compose)
  implementation(appkit.compose.constraint)
  debugImplementation(appkit.androidx.compose.ui.tooling)

  // Coil
  implementation(appkit.coil)
  implementation(appkit.bundles.coil.mp)

  // Ktor
  implementation(libs.bundles.ktor)
  implementation(appkit.bundles.ktor.client)
  implementation(appkit.ktor.client.okhttp)

  // Admob
  implementation(appkit.play.services.ads)

  // Room

  // WorkManager
  implementation(appkit.androidx.work.runtime)

  // Test
  testImplementation(appkit.androidx.junit)
  testImplementation(appkit.room3.testing)
  testImplementation(appkit.androidx.rules)
  testImplementation(appkit.androidx.runner)
  testImplementation(appkit.androidx.test.core)
  testImplementation(appkit.junit)
  testImplementation(appkit.junit.jupiter)
  androidTestImplementation(appkit.androidx.junit)
  androidTestImplementation(appkit.room3.testing)
  androidTestImplementation(appkit.androidx.rules)
  androidTestImplementation(appkit.androidx.runner)
  androidTestImplementation(appkit.androidx.test.core)

  // Others
  implementation(libs.bundles.other)
  implementation(appkit.androidx.media3.exoplayer)
  coreLibraryDesugaring(appkit.desugar.jdk.libs)
}

fun getBuildName(variantName: String): String {
  val timestamp = SimpleDateFormat("dd-MM-yy_HH-mm").format(Date())

  return "${libs.versions.apkName.get()}-${variantName}-${timestamp}"
}
