plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

kotlin {
    android {
        namespace = "com.myfinances.uiglass"
        compileSdk = 37
        minSdk = 26

        // Host tests are opt-in under the KMP library plugin; without this the
        // androidHostTest source set is never compiled or run.
        // isIncludeAndroidResources is on Roborazzi's own recommendation for
        // Compose host tests: without it, launching the Robolectric-hosted
        // ComponentActivity used by createComposeRule() can throw
        // ActivityNotFoundException.
        withHostTestBuilder {}.configure {
            isIncludeAndroidResources = true
        }

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    // iOS is declared from the first line of code, not retrofitted later: the
    // commonMain compiler is the only real guardian against Android-only APIs
    // leaking into shared UI-kit code.
    iosArm64()
    iosSimulatorArm64()

    jvmToolchain(21)

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.ui)
            implementation(compose.foundation)
            implementation(compose.components.resources)
            implementation(compose.components.uiToolingPreview)
            // The only two things core/ui-glass is allowed to depend on: the
            // SurfaceStyle contract + BiyuyoTheme locals, and the backdrop
            // library that renders the real blur/vibrancy effects. Never
            // material3, never :shared:*, never core/ui (the dependency arrow
            // always points core/ui -> style, never the other way).
            implementation(project(":core:designsystem"))
            implementation(libs.backdrop)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(libs.compose.ui.test.junit4)
            implementation(libs.androidx.activity.compose)
            implementation(libs.roborazzi.core)
            implementation(libs.roborazzi.compose)
        }
    }
}

roborazzi {
    // Goldens live under source control, not build/ (which is gitignored and
    // wiped by clean builds) — Roborazzi's own documented convention for
    // committed reference images.
    outputDir.set(file("src/androidHostTest/screenshots"))

    // Slice-1 spike finding: sharing one output directory across multiple
    // Roborazzi-enabled modules races under Gradle 9 (upstream issue #830,
    // fixed by this opt-in in 1.65.0). Every Compose module with Roborazzi
    // wired opts in, core/ui-glass included.
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    separateOutputDirs.set(true)
}
