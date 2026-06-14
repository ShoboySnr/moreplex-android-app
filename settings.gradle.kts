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
        // Local AARs (e.g. the OPay Cashier SDK) — needed so AGP merges their
        // manifest + resources, not just the classes (which `files(...)` alone does).
        flatDir { dirs("app/libs") }
    }
}

rootProject.name = "Moreplex Plus"
include(":app")
