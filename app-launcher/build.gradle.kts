plugins {
    alias(libs.plugins.android.application)
    // AGP 9 has built-in Kotlin — no kotlin-android plugin needed (or allowed!).
    alias(libs.plugins.compose.compiler)
}

android {
    namespace = "io.github.tbahsan.tauncher"
    compileSdk = 37
    // Compose 1.13 artifacts require API 37.1+; 37.2 is the installed platform.
    compileSdkMinor = 2

    defaultConfig {
        applicationId = "io.github.tbahsan.tauncher"
        minSdk = 34 // Android 14+ — the project's hard requirement
        targetSdk = 36 // conservative until the launcher is stable; bump later
        versionCode = 11
        versionName = "0.5.0"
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
            // R8: code shrinking + obfuscation, resource shrinking → small APK.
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
        // Built-in Kotlin derives jvmTarget from this — no extra kotlin {} block needed.
    }

    buildFeatures {
        compose = true
    }
}

dependencies {
    implementation(project(":theming-shared"))

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.activity.compose)
    implementation(libs.androidx.lifecycle.runtime.ktx)
    implementation(libs.androidx.lifecycle.runtime.compose)
    implementation(libs.androidx.lifecycle.viewmodel.compose)

    // The Compose BOM keeps every androidx.compose.* artifact version-aligned.
    implementation(platform(libs.androidx.compose.bom))
    implementation(libs.androidx.compose.ui)
    implementation(libs.androidx.compose.ui.graphics)
    implementation(libs.androidx.compose.material3)
    // Pager, shapes, combinedClickable, Canvas-adjacent layout — all foundation.
    // Declared explicitly rather than leaning on material3's re-export.
    implementation("androidx.compose.foundation:foundation")
    implementation(libs.androidx.compose.ui.tooling.preview)
    debugImplementation(libs.androidx.compose.ui.tooling)

    // Lightweight key-value persistence for user settings.
    implementation(libs.androidx.datastore.preferences)

    // JVM golden tests for the pure status logic (PROJECT.md §12 G6),
    // same discipline as the calendar tests in theming-shared.
    testImplementation("junit:junit:4.13.2")
}
