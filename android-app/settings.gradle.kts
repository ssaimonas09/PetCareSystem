pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral {
            providers.environmentVariable("PETCARE_MAVEN_CENTRAL_URL").orNull?.let { url = uri(it) }
        }
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral {
            providers.environmentVariable("PETCARE_MAVEN_CENTRAL_URL").orNull?.let { url = uri(it) }
        }
    }
}

rootProject.name = "PetCareAndroid"
include(":app")
