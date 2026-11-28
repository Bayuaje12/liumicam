pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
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

rootProject.name = "LUMICAM"
include(":app")
include(":core-ui")
include(":core-camera")
include(":core-data")
include(":feature-camera")
include(":feature-gallery")
include(":feature-editor")
include(":feature-video")
include(":feature-color")
include(":feature-signature")
include(":feature-ai")
include(":feature-settings")
include(":feature-vault")
