// Top-level build file — plugin versions are declared once, in gradle/libs.versions.toml.
//
// NOTE: There is deliberately NO `org.jetbrains.kotlin.android` plugin here.
// AGP 9 has *built-in Kotlin* support and applying the old plugin FAILS the build.
// (See https://developer.android.com/build/migrate-to-built-in-kotlin)
plugins {
    alias(libs.plugins.android.application) apply false
    alias(libs.plugins.android.library) apply false

    // The Compose compiler plugin. Under AGP 9 this is still the supported way to
    // enable Compose, and its version pins the Kotlin version used by built-in Kotlin.
    alias(libs.plugins.compose.compiler) apply false
}
