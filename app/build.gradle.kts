import java.util.Properties

plugins {
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.kotlin.serialization)
}

android {
    namespace = "io.github.rch40.luckyslake"
    // Compose BOM 2026.12 needs Android 17 QPR1 APIs (37.1) to compile against.
    compileSdk {
        version = release(37) {
            minorApiLevel = 1
        }
    }

    defaultConfig {
        applicationId = "io.github.rch40.luckyslake"
        minSdk = 28
        targetSdk = 36
        versionCode = 1
        versionName = "0.1.0"

        // Strava API keys come from secrets.properties (git-ignored) or CI environment variables.
        // Without them the app still builds; the Strava button explains what's missing.
        val secrets = Properties().apply {
            val file = rootProject.file("secrets.properties")
            if (file.exists()) file.inputStream().use { load(it) }
        }
        fun secret(name: String) = secrets.getProperty(name) ?: System.getenv(name) ?: ""
        buildConfigField("String", "STRAVA_CLIENT_ID", "\"${secret("STRAVA_CLIENT_ID")}\"")
        buildConfigField("String", "STRAVA_CLIENT_SECRET", "\"${secret("STRAVA_CLIENT_SECRET")}\"")
        // Live Lake Cane water temperature feed (see secrets.properties.example).
        buildConfigField("String", "LAKE_SENSOR_URL", "\"${secret("LAKE_SENSOR_URL")}\"")
        buildConfigField("String", "LAKE_SENSOR_USER", "\"${secret("LAKE_SENSOR_USER")}\"")
        buildConfigField("String", "LAKE_SENSOR_PASSWORD", "\"${secret("LAKE_SENSOR_PASSWORD")}\"")
        buildConfigField("String", "LAKE_SENSOR_TOPIC", "\"${secret("LAKE_SENSOR_TOPIC")}\"")
    }

    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    buildFeatures {
        compose = true
        buildConfig = true
    }
}

dependencies {
    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(platform(libs.compose.bom))
    implementation(libs.compose.ui)
    implementation(libs.compose.ui.tooling.preview)
    implementation(libs.compose.material3)
    implementation(libs.compose.material.icons)
    implementation(libs.health.connect)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.paho.mqtt)
    debugImplementation(libs.compose.ui.tooling)

    testImplementation(libs.junit)
}
