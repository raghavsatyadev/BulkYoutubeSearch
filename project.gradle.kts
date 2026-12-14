buildscript {
  dependencies {
    classpath(libs.com.google.firebase)
  }
}

plugins {
  alias(appkit.plugins.android.application) apply false
  alias(appkit.plugins.android.library) apply false
  alias(appkit.plugins.android.test) apply false
  alias(appkit.plugins.baselineprofile) apply false

  alias(libs.plugins.google.gms) apply false

  alias(appkit.plugins.ksp) apply false
  alias(appkit.plugins.kotlin.serialization) apply false
  alias(appkit.plugins.kotlin.parcelize) apply false
  alias(appkit.plugins.compose.compiler) apply false
  alias(appkit.plugins.hotswan.compiler) apply false

  alias(appkit.plugins.room3) apply false

  alias(libs.plugins.org.sonarqube)
}
