import com.android.build.api.variant.BuildConfigField
import groovy.json.JsonOutput
import groovy.json.JsonSlurper
import java.util.Properties

plugins {
  alias(appkit.plugins.android.library)

  alias(appkit.plugins.ksp)
  alias(appkit.plugins.kotlin.serialization)
  alias(appkit.plugins.kotlin.parcelize)

  alias(appkit.plugins.room3)
}

fun readProperties(propertiesFile: File) =
  Properties().apply {
    if (propertiesFile.exists()) propertiesFile.inputStream().use { fis -> load(fis) }
  }

val props = readProperties(file("../secret.properties"))

kotlin { jvmToolchain(21) }

room3 { schemaDirectory("$projectDir/schemas") }

android {
  namespace = libs.versions.supportId.get()
  compileSdk { version = release(libs.versions.compileSdk.get().toInt()) { minorApiLevel = 2 } }
  // compileSdkPreview = libs.versions.compileSdkPreview.get()
  buildToolsVersion = libs.versions.buildTools.get()

  defaultConfig {
    minSdk = libs.versions.minSdk.get().toInt()

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    consumerProguardFiles.add(file("consumer-rules.pro"))

    ndk { abiFilters.addAll(listOf("armeabi-v7a", "arm64-v8a")) }
  }
  sourceSets { getByName("androidTest").assets.directories.add("$projectDir/schemas") }
  signingConfigs {
    create("release") {
      storeFile = file("../keystore_123456.jks")
      storePassword = props.getProperty("storePassword", "")
      keyAlias = "misfit_challenge"
      keyPassword = props.getProperty("keyPassword", "")
    }
  }
  buildTypes {
    create("beta") {
      isMinifyEnabled = true
      proguardFiles.addAll(
        listOf(getDefaultProguardFile("proguard-android-optimize.txt"), file("proguard-rules.pro"))
      )
      resValue("string", "app_name", libs.versions.betaAppName.get())
      signingConfig = signingConfigs.getByName("release")
    }
    getByName("release") {
      isMinifyEnabled = true
      proguardFiles.addAll(
        listOf(getDefaultProguardFile("proguard-android-optimize.txt"), file("proguard-rules.pro"))
      )
      resValue("string", "app_name", libs.versions.releaseAppName.get())
      signingConfig = signingConfigs.getByName("release")
    }
    getByName("debug") {
      isMinifyEnabled = false
      resValue("string", "app_name", libs.versions.debugAppName.get())
    }
  }
  compileOptions { isCoreLibraryDesugaringEnabled = true }
  buildFeatures {
    buildConfig = true
    resValues = true
  }
  flavorDimensions.add("isPlayStoreVersion")
  productFlavors {
    create("Prod") {}
    create("Git") {}
    create("Dev") {}
  }
  packaging {
    jniLibs {
      pickFirsts.addAll(
        listOf(
          "lib/*/libc++_shared.so",
          "lib/*/libgnustl_shared.so",
          "lib/*/libyuv.so",
          "lib/*/libopenh264.so",
        )
      )
    }
  }
}

androidComponents {
  beforeVariants { variant ->
    val names = variant.flavorName

    if (
      (names == "Dev" && variant.buildType != "debug") ||
        ((names == "Prod" || names == "Git") && variant.buildType != "release")
    ) {
      variant.enable = false
    }
  }

  onVariants { variant ->
    val file = file("../keys.json")
    var jsonValue = "[]"
    // Only Dev builds bundle the local keys.json; Prod (Play) and Git (GitHub) users add their own
    // keys in the app.
    if (variant.flavorName == "Dev" && file.exists()) {
      // Ship only name + key; keys.json also holds OAuth refresh tokens that must stay off the APK.
      @Suppress("UNCHECKED_CAST")
      val entries = JsonSlurper().parseText(file.readText()) as List<Map<String, Any?>>
      jsonValue = JsonOutput.toJson(entries.map { mapOf("name" to it["name"], "key" to it["key"]) })
    }
    variant.buildConfigFields?.put(
      "youtube_api_keys",
      BuildConfigField("String", JsonOutput.toJson(jsonValue), null),
    )
  }
}

dependencies {
  implementation(appkit.appkit.diagnostics.core)
  api(appkit.appkit.core.utils)
  implementation(appkit.appkit.settings.transfer)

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
  implementation(appkit.lifecycle.runtime)
  implementation(appkit.lifecycle.viewmodel)

  // Firebase
  implementation(libs.bundles.firebase)

  // Google
  implementation(libs.bundles.google)
  implementation(appkit.play.services.auth)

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
  implementation(appkit.appkit.encrypted.database)
  implementation(appkit.room3.runtime.mp)
  ksp(appkit.room3.compiler.mp)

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
  androidTestImplementation(appkit.room.sqlite.bundled.mp)
  androidTestImplementation(appkit.androidx.rules)
  androidTestImplementation(appkit.androidx.runner)
  androidTestImplementation(appkit.androidx.test.core)

  // Others
  implementation(libs.bundles.other)
  implementation(appkit.androidx.media3.exoplayer)
  coreLibraryDesugaring(appkit.desugar.jdk.libs)
}
