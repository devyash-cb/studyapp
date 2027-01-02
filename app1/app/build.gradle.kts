plugins {
 id("com.android.application")
 id("org.jetbrains.kotlin.android")
 id("org.jetbrains.kotlin.plugin.compose")
}

val vigilKeystorePath = System.getenv("VIGIL_KEYSTORE_PATH")
val vigilKeystoreFile = vigilKeystorePath
    ?.takeIf { it.isNotBlank() }
    ?.let { rootProject.file(it) }
val vigilStorePassword = System.getenv("VIGIL_KEYSTORE_PASSWORD")
val vigilKeyAlias = System.getenv("VIGIL_KEY_ALIAS")
val hasVigilSigning = vigilKeystoreFile?.isFile == true &&
    !vigilStorePassword.isNullOrBlank() &&
    !vigilKeyAlias.isNullOrBlank()

android {
 namespace = "com.devyash.studyapp"
 compileSdk = 35
 defaultConfig {
  applicationId = "com.devyash.studyapp"
  minSdk = 26
  targetSdk = 35
  versionCode = 1
  versionName = "1.0"
 }
 buildFeatures { compose = true }
 signingConfigs {
  if (hasVigilSigning) {
   create("vigil") {
    storeFile = vigilKeystoreFile!!
    storeType = "PKCS12"
    storePassword = vigilStorePassword
    keyAlias = vigilKeyAlias
    keyPassword = vigilStorePassword
   }
  }
 }
 buildTypes {
  getByName("debug") {
   if (hasVigilSigning) signingConfig = signingConfigs.getByName("vigil")
  }
  getByName("release") {
   isMinifyEnabled = false
   if (hasVigilSigning) signingConfig = signingConfigs.getByName("vigil")
  }
 }
 compileOptions {
  sourceCompatibility = JavaVersion.VERSION_17
  targetCompatibility = JavaVersion.VERSION_17
 }
 kotlinOptions { jvmTarget = "17" }
}

dependencies {
 implementation("androidx.core:core-ktx:1.15.0")
 implementation("androidx.work:work-runtime:2.10.0")
 implementation("androidx.activity:activity-compose:1.10.0")
 implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
 implementation("androidx.lifecycle:lifecycle-runtime-android:2.8.7")
 implementation("androidx.lifecycle:lifecycle-runtime:2.8.7")
 implementation("androidx.savedstate:savedstate:1.2.1")
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.compose.ui:ui")
 implementation("androidx.compose.ui:ui-graphics")
 implementation("androidx.compose.ui:ui-tooling-preview")
 implementation("androidx.compose.foundation:foundation")
 implementation("androidx.compose.runtime:runtime")
 implementation("androidx.compose.ui:ui-text")
 debugImplementation("androidx.compose.ui:ui-tooling")
}
