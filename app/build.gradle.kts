plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
}

android {
    namespace = "com.multidroid"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.multidroid"
        minSdk = 26
        targetSdk = 35
        versionCode = 330
        versionName = "3.3.0"
        buildConfigField("String", "AUTHOR_TAG", "\"nhantuthanh\"")
        manifestPlaceholders["appLabel"] = "MultiDroid"
        buildConfigField("String", "AUTHOR_URL", "\"https://github.com/adv247/MultiDroid_Android_TV_Suite\"")
    }

    flavorDimensions += "edition"
    productFlavors {
        create("mobile") {
            dimension = "edition"
            applicationIdSuffix = ".mobile"
            versionNameSuffix = "-mobile"
            buildConfigField("String", "EDITION_NAME", "\"MultiDroid Mobile\"")
            manifestPlaceholders["appLabel"] = "MultiDroid Mobile"
            buildConfigField("boolean", "ENABLE_TV_LEANBACK", "false")
            buildConfigField("boolean", "ENABLE_PRO_MULTI_DEVICE", "false")
            buildConfigField("boolean", "ENABLE_PRO_FEATURES", "false")
        }
        create("tv") {
            dimension = "edition"
            applicationIdSuffix = ".tv"
            versionNameSuffix = "-tv"
            buildConfigField("String", "EDITION_NAME", "\"MultiDroid TV\"")
            manifestPlaceholders["appLabel"] = "MultiDroid TV"
            buildConfigField("boolean", "ENABLE_TV_LEANBACK", "true")
            buildConfigField("boolean", "ENABLE_PRO_MULTI_DEVICE", "false")
            buildConfigField("boolean", "ENABLE_PRO_FEATURES", "false")
        }
        create("pro") {
            dimension = "edition"
            applicationIdSuffix = ".pro"
            versionNameSuffix = "-pro"
            buildConfigField("String", "EDITION_NAME", "\"MultiDroid Pro Unified\"")
            manifestPlaceholders["appLabel"] = "MultiDroid Pro"
            buildConfigField("boolean", "ENABLE_TV_LEANBACK", "true")
            buildConfigField("boolean", "ENABLE_PRO_MULTI_DEVICE", "true")
            buildConfigField("boolean", "ENABLE_PRO_FEATURES", "true")
        }
    }

    buildFeatures {
        compose = true
        buildConfig = true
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
    val composeBom = platform("androidx.compose:compose-bom:2024.10.01")
    implementation(composeBom)
    implementation("androidx.core:core-ktx:1.15.0")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")

    // Android TV Leanback + Compose TV (10-foot D-Pad UI)
    implementation("androidx.tv:tv-foundation:1.0.0-alpha11")
    implementation("androidx.tv:tv-material:1.0.0")

    // Wireless ADB TLS 1.3 (SPAKE2) + Conscrypt + Shizuku Open-Source Stack
    implementation("com.github.MuntashirAkon:libadb-android:3.1.1")
    implementation("org.conscrypt:conscrypt-android:2.5.3")
    implementation("dev.rikka.shizuku:api:13.1.5")
    implementation("dev.rikka.shizuku:provider:13.1.5")

    // Coroutines & JSON Serialization
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.9.0")
    implementation("org.json:json:20240303")

    // QR code cho chia se APK qua Wi-Fi
    implementation("com.google.zxing:core:3.5.3")
}
