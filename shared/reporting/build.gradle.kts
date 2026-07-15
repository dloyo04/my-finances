plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
}

kotlin {
    android {
        namespace = "com.myfinances.reporting"
        compileSdk = 37
        minSdk = 26

        // Host tests are opt-in under the KMP library plugin; without this the
        // androidHostTest source set is never compiled or run.
        withHostTestBuilder {}.configure {}

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    jvmToolchain(21)

    sourceSets {
        commonMain.dependencies {
            api(project(":shared:money"))
            api(project(":shared:ledger"))
            api(project(":shared:categorization"))
            api(project(":shared:sources"))
            // net worth needs currency consolidation; quotes/source/date are supplied as pure
            // inputs to NetWorthService, which never reaches into exchange's persistence layer
            api(project(":shared:exchange"))
            api(libs.kotlinx.datetime)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.junit)
        }
    }
}
