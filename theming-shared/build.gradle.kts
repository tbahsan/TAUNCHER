plugins {
    alias(libs.plugins.android.library)
    // The Compose compiler plugin (built-in Kotlin support in AGP 9).
    alias(libs.plugins.compose.compiler)
}

android {
    // Library namespaces stay separate from the app's — consumers import
    // `io.github.tbahsan.tauncher.theming.*` explicitly.
    namespace = "io.github.tbahsan.tauncher.theming"

    compileSdk = 37
    // Compose 1.13 artifacts require API 37.1+; 37.2 is the installed platform.
    compileSdkMinor = 2
    defaultConfig {
        // Same floor as the launcher: no version juggling inside the ecosystem.
        minSdk = 34
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }

    testOptions {
        // Golden tests (PROJECT.md §12 G6) must be runnable on demand.
        unitTests.isReturnDefaultValues = true
    }
}

dependencies {
    // The design system is Compose code, so it exposes Compose to consumers.
    api(platform(libs.androidx.compose.bom))
    api(libs.androidx.compose.ui)
    // GirihLayer draws with Canvas, which lives in foundation. Declaring it
    // explicitly (rather than relying on material3 re-exporting it) keeps the
    // dependency graph honest — BOM-managed, so no version here.
    api("androidx.compose.foundation:foundation")
    api(libs.androidx.compose.ui.graphics)
    api(libs.androidx.compose.material3)

    // Golden tests (PROJECT.md §12 G6): JVM unit tests, no device needed.
    testImplementation("junit:junit:4.13.2")
}