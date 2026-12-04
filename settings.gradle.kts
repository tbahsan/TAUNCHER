// Declares which modules belong to this build, and where plugins/deps come from.
pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    // Forces all dependency repositories to be declared here (not per-module).
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "tauncher"

include(":app-launcher") // the launcher app
include(":iconpack") // standalone icon pack app
include(":theming-shared") // design tokens shared by both
