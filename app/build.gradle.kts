// узел: meridian/so2_loader
// deps: androidx.core:core-ktx:1.13.1, androidx.activity:activity-compose:1.9.2, androidx.compose.material3:material3:1.3.0, androidx.compose.material:material-icons-extended:1.7.3
// параметры: TARGET_PACKAGE = "com.axlebolt.standoff2", OVERLAY_CMD (команда запуска демона/инжектора)

plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.meridian.so2loader"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.meridian.so2loader"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "1.0"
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
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.activity:activity-compose:1.9.2")
    implementation(platform("androidx.compose:compose-bom:2024.09.03"))
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
}
