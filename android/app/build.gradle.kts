plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
}

android {
    namespace = "com.mna.pvreport"
    compileSdk = 34

    defaultConfig {
        applicationId = "com.mna.pvreport"
        minSdk = 29
        targetSdk = 34
        versionCode = (System.getenv("APK_VERSION_CODE") ?: "1").toInt()
        versionName = System.getenv("APK_VERSION_NAME") ?: "1.0"
    }

    // Fixed signing key so every build can be installed over the previous one (updates keep data).
    signingConfigs {
        create("pv") {
            storeFile = file("../keystore/pv.jks")
            storePassword = "pvreport2026"
            keyAlias = "pv"
            keyPassword = "pvreport2026"
        }
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            signingConfig = signingConfigs.getByName("pv")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
}

dependencies {
    implementation("androidx.core:core:1.13.1")
}
