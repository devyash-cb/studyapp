plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }

val vigilKeystorePath = System.getenv("VIGIL_KEYSTORE_PATH")
val vigilStorePassword = System.getenv("VIGIL_KEYSTORE_PASSWORD")
val vigilKeyAlias = System.getenv("VIGIL_KEY_ALIAS")
val vigilKeyPassword = System.getenv("VIGIL_KEY_PASSWORD")
val hasVigilSigning = !vigilKeystorePath.isNullOrBlank() &&
    !vigilStorePassword.isNullOrBlank() &&
    !vigilKeyAlias.isNullOrBlank() &&
    !vigilKeyPassword.isNullOrBlank()

android {
 namespace="com.devyash.studyapp"
 compileSdk=35
 defaultConfig { applicationId="com.devyash.studyapp"; minSdk=26; targetSdk=35; versionCode=1; versionName="1.0" }
 signingConfigs {
  if (hasVigilSigning) {
   create("vigil") {
    storeFile = rootProject.file(vigilKeystorePath!!)
    storePassword = vigilStorePassword
    keyAlias = vigilKeyAlias
    keyPassword = vigilKeyPassword
   }
  }
 }
 buildTypes {
  getByName("debug") {
   if (hasVigilSigning) signingConfig = signingConfigs.getByName("vigil")
  }
  getByName("release") {
   isMinifyEnabled = false
   if (hasVigilSigning) {
    signingConfig = signingConfigs.getByName("vigil")
   }
  }
 }
 compileOptions { sourceCompatibility=JavaVersion.VERSION_17; targetCompatibility=JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget="17" }
}
dependencies { implementation("androidx.core:core-ktx:1.15.0"); implementation("androidx.appcompat:appcompat:1.7.0"); implementation("com.google.android.material:material:1.12.0") }
