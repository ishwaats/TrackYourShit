plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.devtools.ksp")
}

// Release signing comes from environment variables (set by the GitHub release workflow from
// repository secrets). Without them the release falls back to the local debug key, which is fine
// for building and installing on your own phone.
val releaseKeystore = System.getenv("TYS_KEYSTORE_FILE")?.let(::file)?.takeIf { it.exists() }

// Version comes from the release tag (v1.2.3 -> name "1.2.3", code 10203); local builds stay 1 / "1.0".
val tagVersion = (project.findProperty("versionName") as String?)?.removePrefix("v")
val tagCode = tagVersion?.split(".")?.mapNotNull { it.toIntOrNull() }?.let { parts ->
    val (major, minor, patch) = (parts + listOf(0, 0, 0)).take(3)
    major * 10_000 + minor * 100 + patch
}

android {
    namespace = "com.trackyourshit.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.trackyourshit.app"
        minSdk = 26
        targetSdk = 35
        versionCode = tagCode ?: 1
        versionName = tagVersion ?: "1.0"
    }

    signingConfigs {
        if (releaseKeystore != null) {
            create("release") {
                storeFile = releaseKeystore
                storePassword = System.getenv("TYS_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TYS_KEY_ALIAS")
                keyPassword = System.getenv("TYS_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
            // Sideloaded app (no Play Store): the release key if configured, else the debug key.
            signingConfig = signingConfigs.findByName("release") ?: signingConfigs.getByName("debug")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-core")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")

    implementation("androidx.room:room-runtime:2.6.1")
    implementation("androidx.room:room-ktx:2.6.1")
    ksp("androidx.room:room-compiler:2.6.1")

    implementation("com.google.android.gms:play-services-code-scanner:16.1.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-play-services:1.8.1")

    testImplementation("junit:junit:4.13.2")
    // Real org.json for unit tests (Android's copy is a stub off-device).
    testImplementation("org.json:json:20240303")
}
