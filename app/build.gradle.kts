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
        versionCode = 9
        versionName = "0.7.0-asama7"
    }

    signingConfigs {
        // Sabit debug anahtarı: her CI derlemesi aynı imzayı taşır,
        // böylece yeni APK eskisini kaldırmadan güncelleyebilir.
        // Anahtar depoda değil: CI'da SIGNING_KEYSTORE_B64 gizli ayarından çıkarılır.
        // Dosya yoksa (ör. başkası derliyorsa) Android'in kendi debug anahtarı kullanılır.
        val ks = rootProject.file("keystore/debug.keystore")
        if (ks.exists()) getByName("debug") {
            storeFile = ks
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
