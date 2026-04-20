// JARVIS Frame — root settings
//
// Declares every Gradle module in the app. Keep this list alphabetized within each
// tier (core, feature) so it's easy to spot duplicates and typos.

pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "JarvisFrame"

include(":app")

// Core modules — platform / cross-cutting concerns
include(":core-ui")
include(":core-data")
include(":core-ble")
include(":core-brain")
include(":core-camera")
include(":core-speech")
include(":core-security")

// Feature modules — each owns one user-visible surface
include(":feature-memory")
include(":feature-timeline")
include(":feature-settings")
include(":feature-session")
include(":feature-jarvis")
