buildscript {
  dependencies {
    classpath(libs.com.google.firebase)
  }
}

plugins {
  alias(libs.plugins.android.application) apply false
  alias(libs.plugins.android.library) apply false
  alias(libs.plugins.android.test) apply false
  alias(libs.plugins.baselineprofile) apply false

  alias(libs.plugins.google.gms) apply false

  alias(libs.plugins.ksp) apply false
  alias(libs.plugins.kotlin.serialization) apply false
  alias(libs.plugins.kotlin.parcelize) apply false
  alias(libs.plugins.kotlin.compose) apply false
  alias(libs.plugins.hotswan.compiler) apply false

  alias(libs.plugins.room3) apply false

  alias(libs.plugins.org.sonarqube)
}
