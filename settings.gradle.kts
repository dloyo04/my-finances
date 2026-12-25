pluginManagement {
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google {
            mavenContent {
                includeGroupAndSubgroups("androidx")
                includeGroupAndSubgroups("com.android")
                includeGroupAndSubgroups("com.google")
            }
        }
        mavenCentral()
    }
}

rootProject.name = "NoMoney"

include(":androidApp")
include(":core:designsystem")
include(":core:ui")
include(":shared")
include(":shared:money")
include(":shared:exchange")
include(":shared:ledger")
include(":shared:categorization")
include(":shared:sources")
include(":shared:recurring")
include(":shared:reporting")
include(":shared:onboarding")
include(":shared:security")
include(":shared:budgets")
include(":shared:goals")
include(":shared:backup")
include(":feature:onboarding")
include(":feature:ledger")
include(":feature:settings")
include(":feature:categories")
include(":feature:sources")
include(":feature:rates")
include(":feature:accounts")
include(":feature:quickentry")
include(":feature:backup")
include(":feature:budgets")
include(":feature:reports")
include(":feature:recurring")
include(":feature:goals")
include(":shared:ingestion")
