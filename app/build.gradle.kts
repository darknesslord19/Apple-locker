plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.example.cachecleaner"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.example.cachecleaner"
        minSdk = 26
        targetSdk = 34
        versionCode = 3
        versionName = "1.2"
    }

    // SABİT bir debug imzası: repoya gömülü debug.keystore kullanılıyor.
    // Bunu yapmazsak, her CI derlemesi KENDİ geçici debug sertifikasını
    // üretir ve telefonda önceki sürüm kuruluyken yeni APK'yı kurmaya
    // çalıştığında Android, imza eşleşmediği için kurulumu SESSİZCE
    // reddedebilir (sen hâlâ eski/bozuk sürümü kullanmaya devam edersin).
    // Sabit imza sayesinde her build birbirinin üzerine düzgün kurulur.
    signingConfigs {
        getByName("debug") {
            storeFile = file("debug.keystore")
            storePassword = "android"
            keyAlias = "androiddebugkey"
            keyPassword = "android"
        }
    }

    buildTypes {
        debug {
            signingConfig = signingConfigs.getByName("debug")
        }
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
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
        viewBinding = true
        buildConfig = true
    }
}

dependencies {
    implementation("androidx.core:core-ktx:1.13.1")
    implementation("androidx.appcompat:appcompat:1.7.0")
    implementation("com.google.android.material:material:1.12.0")
    implementation("androidx.constraintlayout:constraintlayout:2.1.4")
    implementation("androidx.recyclerview:recyclerview:1.3.2")
    implementation("androidx.cardview:cardview:1.0.0")
}
