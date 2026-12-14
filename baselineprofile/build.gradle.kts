plugins {
  alias(libs.plugins.android.test)
  alias(libs.plugins.baselineprofile)
}

kotlin { jvmToolchain(21) }

android {
  namespace = "io.github.raghavsatyadev.bys.baselineprofile"
  compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 } }
  buildToolsVersion = libs.versions.buildTools.get()

  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_21
    targetCompatibility = JavaVersion.VERSION_21
  }

  defaultConfig {
    // Macrobenchmark needs API 28+; the app itself still supports minSdk 24.
    minSdk = 28
    targetSdk = libs.versions.targetSdk.get().toInt()
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }

  targetProjectPath = ":app"

  // Mirror the app's flavors so variant matching works; only Prod has a release variant to profile.
  flavorDimensions += "isPlayStoreVersion"
  productFlavors {
    create("Prod") { dimension = "isPlayStoreVersion" }
    create("Git") { dimension = "isPlayStoreVersion" }
    create("Dev") { dimension = "isPlayStoreVersion" }
  }

  // Gradle Managed Device: a rootable AOSP image, which profile generation needs. CI uses this one.
  testOptions {
    managedDevices {
      localDevices {
        create("pixel6Api34") {
          device = "Pixel 6"
          apiLevel = 34
          systemImageSource = "aosp"
        }
      }
    }
  }
}

baselineProfile {
  managedDevices += "pixel6Api34"
  useConnectedDevices = false
}

androidComponents {
  // `.debug` (Dev) is not registered with Firebase, and has no release variant to profile. Git is
  // the same app as Prod, so Prod's profile covers it.
  beforeVariants { variant -> if (variant.flavorName != "Prod") variant.enable = false }

  onVariants { v ->
    val artifactsLoader = v.artifacts.getBuiltArtifactsLoader()
    val targetAppIdProvider =
      v.testedApks.map { testedApk -> artifactsLoader.load(testedApk)?.applicationId ?: "" }
    v.instrumentationRunnerArguments.put("targetAppId", targetAppIdProvider)
  }
}

dependencies {
  implementation(appkit.appkit.benchmark.support)
  implementation(libs.androidx.junit)
  implementation(libs.androidx.test.core)
  implementation(libs.androidx.uiautomator)
  implementation(libs.androidx.benchmark.macro.junit4)
}
