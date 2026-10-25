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

rootProject.name = "MAT"

include(":app")
include(":core:common")
include(":core:model")
include(":core:ui")
include(":feature:chat")
include(":feature:terminal")
include(":feature:models")

// Vendored third-party modules (Apache-2.0), see lib/NOTICE.md.
include(":lib:terminal-emulator")
include(":lib:terminal-view")
