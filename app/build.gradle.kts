plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "ru.garageextractor"
    compileSdk = 35

    defaultConfig {
        applicationId = "ru.garageextractor"
        minSdk = 26
        targetSdk = 28
        versionCode = 2
        versionName = "1.1"
    }
}

dependencies {
    implementation("androidx.documentfile:documentfile:1.0.1")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")
}
