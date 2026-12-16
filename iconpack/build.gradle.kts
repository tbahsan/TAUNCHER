plugins {
    alias(libs.plugins.android.application)
    // Built-in Kotlin (AGP 9) — no kotlin plugin needed.
}

android {
    namespace = "io.github.tbahsan.tauncher.iconpack"
    compileSdk = 37
    // Compose 1.13 artifacts require API 37.1+; 37.2 is the installed platform.
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "io.github.tbahsan.tauncher.iconpack"
        minSdk = 34
        targetSdk = 36
        versionCode = 12
        versionName = "0.6.0"
    }

    signingConfigs {
        create("release") {
            val ksPath = System.getenv("TAUNCHER_KEYSTORE_PATH")
            if (!ksPath.isNullOrBlank()) {
                storeFile = file(ksPath)
                storePassword = System.getenv("TAUNCHER_KEYSTORE_PASSWORD")
                keyAlias = System.getenv("TAUNCHER_KEY_ALIAS")
                keyPassword = System.getenv("TAUNCHER_KEY_PASSWORD")
            }
        }
    }

    buildTypes {
        release {
            isMinifyEnabled = true
            isShrinkResources = true
            proguardFiles(
                getDefaultProguardFile("proguard-android-optimize.txt"),
                "proguard-rules.pro",
            )
            if (!System.getenv("TAUNCHER_KEYSTORE_PATH").isNullOrBlank()) {
                signingConfig = signingConfigs.getByName("release")
            } else if (System.getenv("CI_SIGN_WITH_DEBUG") == "true") {
                signingConfig = signingConfigs.getByName("debug")
            }
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    // No Compose here — the pack is pure vector resources. That's what keeps
    // the installed APK tiny (a few hundred KB for hundreds of icons).
}
