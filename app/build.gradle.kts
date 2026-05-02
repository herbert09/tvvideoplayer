import java.util.Properties

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("com.google.dagger.hilt.android")
    kotlin("kapt")
}

// 版本号自动递增
val versionPropsFile = file("version.properties")
val versionProps = Properties()

val currentVersionCode: Int = if (versionPropsFile.canRead()) {
    versionPropsFile.inputStream().use { versionProps.load(it) }
    versionProps.getProperty("VERSION_CODE", "1").toInt()
} else {
    1
}

// 构建完成后自动递增版本号
tasks.register("incrementVersionCode") {
    doLast {
        val newVersionCode = currentVersionCode + 1
        versionProps.setProperty("VERSION_CODE", newVersionCode.toString())
        versionPropsFile.outputStream().use { versionProps.store(it, "Auto-increment version code") }
        println("Version code incremented to $newVersionCode")
    }
}

afterEvaluate {
    tasks.named("assembleDebug") {
        dependsOn("incrementVersionCode")
    }
    tasks.named("assembleRelease") {
        dependsOn("incrementVersionCode")
    }
}

android {
    namespace = "com.tvvideoplayer"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.tvvideoplayer"
        minSdk = 21
        targetSdk = 35
        versionCode = currentVersionCode
        versionName = "1.0.$currentVersionCode"
    }

    buildFeatures {
        compose = true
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
    // Compose BOM
    val composeBom = platform("androidx.compose:compose-bom:2024.01.00")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.foundation:foundation")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.runtime:runtime")

    // Android TV Compose
    implementation("androidx.tv:tv-foundation:1.0.0-alpha10")
    implementation("androidx.tv:tv-material:1.0.0-alpha10")

    // Activity Compose
    implementation("androidx.activity:activity-compose:1.9.3")

    // Navigation Compose
    implementation("androidx.navigation:navigation-compose:2.8.5")

    // Media3 ExoPlayer
    implementation("androidx.media3:media3-exoplayer:1.5.1")
    implementation("androidx.media3:media3-ui:1.5.1")
    implementation("androidx.media3:media3-common:1.5.1")

    // Hilt
    implementation("com.google.dagger:hilt-android:2.51.1")
    kapt("com.google.dagger:hilt-android-compiler:2.51.1")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")

    // Lifecycle
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")

    // Core
    implementation("androidx.core:core-ktx:1.15.0")

    // DocumentFile (SAF)
    implementation("androidx.documentfile:documentfile:1.0.1")
}

kapt {
    correctErrorTypes = true
}
