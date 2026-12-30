plugins { id("com.android.application"); id("org.jetbrains.kotlin.android") }
val ks: String? = System.getenv("KEYSTORE_FILE")
android {
    namespace = "com.samioutic.angaar"
    compileSdk = 34
    defaultConfig { applicationId = "com.samioutic.angaar"; minSdk = 24; targetSdk = 34; versionCode = 1; versionName = "0.1.0" }
    signingConfigs { if (ks != null) create("release") {
        storeFile = file(ks); storePassword = System.getenv("KEYSTORE_PASSWORD")
        keyAlias = System.getenv("KEY_ALIAS"); keyPassword = System.getenv("KEY_PASSWORD") } }
    buildTypes { release {
        isMinifyEnabled = true
        proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        if (ks != null) signingConfig = signingConfigs.getByName("release") } }
    buildFeatures { compose = true }
    composeOptions { kotlinCompilerExtensionVersion = "1.5.14" }
    compileOptions { sourceCompatibility = JavaVersion.VERSION_17; targetCompatibility = JavaVersion.VERSION_17 }
    kotlinOptions { jvmTarget = "17" }
    lint { checkReleaseBuilds = false }
}
dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.06.00"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.activity:activity-compose:1.9.0")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
}
