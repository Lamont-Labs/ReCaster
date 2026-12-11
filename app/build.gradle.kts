plugins { id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose") }
val signingInputs = listOf("RECASTER_KEYSTORE", "RECASTER_STORE_PASSWORD", "RECASTER_KEY_ALIAS", "RECASTER_KEY_PASSWORD").associateWith { System.getenv(it) }
val permanentSigning = signingInputs.values.all { !it.isNullOrBlank() }
val releaseRequested = gradle.startParameter.taskNames.any { it.contains("release", ignoreCase = true) }
if (releaseRequested && !permanentSigning) error("Permanent ReCaster signing credentials required for release tasks")
android {
 signingConfigs {
  if (permanentSigning) create("permanent") {
   storeFile = file(signingInputs.getValue("RECASTER_KEYSTORE")!!)
   storePassword = signingInputs.getValue("RECASTER_STORE_PASSWORD")
   keyAlias = signingInputs.getValue("RECASTER_KEY_ALIAS")
   keyPassword = signingInputs.getValue("RECASTER_KEY_PASSWORD")
  }
 }
 buildTypes {
  getByName("release") {
   if (permanentSigning) signingConfig = signingConfigs.getByName("permanent")
  }
 }
 namespace = "com.lamontlabs.recaster"
 compileSdk = 35
 defaultConfig { applicationId = "com.lamontlabs.recaster"; minSdk = 26; targetSdk = 35; versionCode = 43; versionName = "0.5.11" }
 buildFeatures { compose = true }
 compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
 kotlinOptions { jvmTarget = "17" }
}
dependencies {
 implementation(platform("androidx.compose:compose-bom:2024.12.01"))
 implementation("androidx.activity:activity-compose:1.10.0")
 implementation("androidx.compose.material3:material3")
 implementation("androidx.compose.animation:animation")
 testImplementation("junit:junit:4.13.2")
 testImplementation("org.json:json:20231013")
}
