plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

kotlin {
    android {
        namespace = "com.myfinances.feature.settings"
        compileSdk = 37
        minSdk = 26

        withHostTestBuilder {}.configure {
            isIncludeAndroidResources = true
        }

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    // iOS targets DO land here, unlike `:feature:ledger`. This feature's one
    // capability dependency is `:shared:money`, which is the foundation kernel
    // and declares them itself — so there is nothing to resolve against that
    // would fail. `:core:designsystem` and `:core:ui` declare them too.
    iosArm64()
    iosSimulatorArm64()

    jvmToolchain(21)

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.ui)
            implementation(compose.foundation)
            implementation(compose.components.uiToolingPreview)

            implementation(project(":core:designsystem"))
            implementation(project(":core:ui"))

            // The ONE capability this feature sees. `api` rather than
            // `implementation` because `CurrencyCode` and `CurrencyDefinition`
            // appear in this module's own public state.
            api(project(":shared:money"))

            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.koin.compose.viewmodel)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(libs.compose.ui.test.junit4)
            implementation(libs.androidx.activity.compose)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.roborazzi.core)
            implementation(libs.roborazzi.compose)
        }
    }
}

roborazzi {
    outputDir.set(file("src/androidHostTest/screenshots"))

    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    separateOutputDirs.set(true)
}
