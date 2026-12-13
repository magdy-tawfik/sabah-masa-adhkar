plugins {
  id("com.android.application"); id("org.jetbrains.kotlin.android"); id("org.jetbrains.kotlin.plugin.compose"); id("com.google.devtools.ksp"); id("com.google.dagger.hilt.android")
}
android {
  namespace = "com.magdytawfik.sabahmasa"
  compileSdk = 36
  defaultConfig {
    applicationId = "com.magdytawfik.sabahmasa"
    resourceConfigurations += listOf("ar", "en")
    minSdk = 26
    targetSdk = 36
    versionCode = 2
    versionName = "1.1.0-dev"
    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
  }
  buildFeatures { compose = true; buildConfig = true }
  compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
  kotlin { jvmToolchain(17) }
  val signFile = providers.environmentVariable("SABAH_KEYSTORE").orNull
  if (signFile != null) {
    signingConfigs.create("production") {
      storeFile = file(signFile)
      storePassword = providers.environmentVariable("SABAH_KEYSTORE_PASSWORD").get()
      keyAlias = "sabah"
      keyPassword = storePassword
    }
    buildTypes.getByName("release").signingConfig = signingConfigs.getByName("production")
  }
  androidResources { noCompress += "ttf" }
}
dependencies {
  implementation(platform("androidx.compose:compose-bom:2025.09.01"))
  implementation("androidx.activity:activity-compose:1.11.0")
  implementation("androidx.compose.material3:material3")
  implementation("androidx.compose.ui:ui")
  implementation("androidx.lifecycle:lifecycle-runtime-compose:2.9.4")
  implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.9.4")
  implementation("androidx.navigation:navigation-compose:2.9.5")
  implementation("androidx.room:room-runtime:2.8.1")
  implementation("androidx.room:room-ktx:2.8.1")
  ksp("androidx.room:room-compiler:2.8.1")
  implementation("com.google.dagger:hilt-android:2.57.2")
  ksp("com.google.dagger:hilt-android-compiler:2.57.2")
  implementation("androidx.datastore:datastore-preferences:1.1.7")
  implementation("androidx.work:work-runtime-ktx:2.10.5")
  implementation("com.batoulapps.adhan:adhan:1.2.1")
  testImplementation("junit:junit:4.13.2")
  androidTestImplementation(platform("androidx.compose:compose-bom:2025.09.01"))
  androidTestImplementation("androidx.compose.ui:ui-test-junit4")
  androidTestImplementation("androidx.test.ext:junit:1.3.0")
  androidTestImplementation("androidx.test:runner:1.7.0")
  androidTestImplementation("androidx.test.uiautomator:uiautomator:2.3.0")
  debugImplementation("androidx.compose.ui:ui-test-manifest")
}
ksp { arg("room.schemaLocation", "$projectDir/schemas") }
