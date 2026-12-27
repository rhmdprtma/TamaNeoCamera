plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "id.tamaid.tamaneocamera"
    compileSdk = 35

    defaultConfig {
        applicationId = "id.tamaid.tamaneocamera"

        minSdk = 26
        targetSdk = 35

        versionCode = System.getenv("VERSION_CODE")
            ?.toIntOrNull() ?: 1

        versionName = "5.0.0"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }

        debug {
            isDebuggable = true
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    kotlinOptions {
        jvmTarget = "17"
    }
}

dependencies {
    val cameraX = "1.4.2"

    // Android Core
    implementation("androidx.core:core-ktx:1.15.0")

    // Activity
    implementation("androidx.activity:activity-ktx:1.10.0")

    // Lifecycle & Coroutines
    implementation("androidx.lifecycle:lifecycle-runtime-ktx:2.8.7")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.8.1")

    // CameraX Core
    implementation("androidx.camera:camera-core:$cameraX")

    // CameraX Camera2
    implementation("androidx.camera:camera-camera2:$cameraX")

    // CameraX Lifecycle
    implementation("androidx.camera:camera-lifecycle:$cameraX")

    // CameraX Preview
    implementation("androidx.camera:camera-view:$cameraX")

    // CameraX Video Recording
    implementation("androidx.camera:camera-video:$cameraX")
}
