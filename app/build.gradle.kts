import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

// Read Snap Camera Kit credentials from local.properties, defaulting to empty
// strings when the file or keys are absent so the project builds without creds.
val localProps = Properties().apply {
    val f = rootProject.file("local.properties")
    if (f.exists()) f.inputStream().use { load(it) }
}
fun localProp(key: String): String = localProps.getProperty(key) ?: ""

android {
    namespace = "com.myfeed.app"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.myfeed.app"
        minSdk = 31
        // targetSdk intentionally trails compileSdk (35): the PRD (#1) pins targetSdk 34.
        // Compiling against 35 only avoids Camera Kit AAR manifest-merge friction.
        targetSdk = 34
        versionCode = 1
        versionName = "0.1"

        buildConfigField("String", "SNAP_API_TOKEN", "\"${localProp("SNAP_API_TOKEN")}\"")
        buildConfigField("String", "SNAP_LENS_ID", "\"${localProp("SNAP_LENS_ID")}\"")
        buildConfigField("String", "SNAP_LENS_GROUP_ID", "\"${localProp("SNAP_LENS_GROUP_ID")}\"")

        // Camera Kit reads its API token from a manifest meta-data placeholder.
        manifestPlaceholders["cameraKitApiToken"] = localProp("SNAP_API_TOKEN")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions {
        jvmTarget = "17"
    }
    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    // Compose
    implementation(platform("androidx.compose:compose-bom:2024.10.01"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.ui:ui-tooling-preview")
    debugImplementation("androidx.compose.ui:ui-tooling")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.6")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.6")
    implementation("androidx.lifecycle:lifecycle-service:2.8.6")

    // CameraX — groundwork for the front-camera preview (Slice 3); unused in Slice 1.
    implementation("androidx.camera:camera-core:1.4.0")
    implementation("androidx.camera:camera-camera2:1.4.0")
    implementation("androidx.camera:camera-lifecycle:1.4.0")
    implementation("androidx.camera:camera-view:1.4.0")

    // Snap Camera Kit — avatar rendering with a hardcoded Lens (Slice 4).
    implementation("com.snap.camerakit:camerakit:1.46.0")
    implementation("com.snap.camerakit:support-camerax:1.46.0")

    testImplementation("junit:junit:4.13.2")
}
