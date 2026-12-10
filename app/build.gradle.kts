plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.duvarkagidi.canli"
    compileSdk = 35

    defaultConfig {
        applicationId = "com.duvarkagidi.canli"
        minSdk = 26
        targetSdk = 35
        versionCode = 7
        versionName = "0.6.1-asama6-sehirler"
    }

    signingConfigs {
        // Sabit debug anahtarı: her CI derlemesi aynı imzayı taşır,
        // böylece yeni APK eskisini kaldırmadan güncelleyebilir.
        getByName("debug") {
            storeFile = rootProject.file("keystore/debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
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
