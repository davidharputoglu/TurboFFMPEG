plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "fr.turboffmpeg.android"
    compileSdk = 35

    defaultConfig {
        applicationId = "fr.turboffmpeg.android"
        minSdk = 26
        targetSdk = 35
        versionCode = 203
        versionName = "0.2.3"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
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
    }

    packaging {
        resources {
            excludes += "/META-INF/{AL2.0,LGPL2.1}"
        }
    }
}

dependencies {
    implementation(platform("androidx.compose:compose-bom:2024.12.01"))
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-graphics")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")

    // ffmpeg + ffprobe pour Android (fork maintenu de ffmpeg-kit, API com.arthenica.ffmpegkit).
    // Licence GPL-3.0, compatible avec l'AGPL-3.0 de TurboFFMPEG.
    implementation("dev.ffmpegkit-maintained:ffmpeg-kit-full-gpl:8.1.9")

    testImplementation("junit:junit:4.13.2")
}
