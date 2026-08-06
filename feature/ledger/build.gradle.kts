plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

kotlin {
    android {
        namespace = "com.myfinances.feature.ledger"
        compileSdk = 37
        minSdk = 26

        // Host tests are opt-in under the KMP library plugin; without this the
        // androidHostTest source set is never compiled or run.
        withHostTestBuilder {}.configure {
            isIncludeAndroidResources = true
        }

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    // Deliberately NO `iosArm64()`/`iosSimulatorArm64()` here, unlike
    // `feature/onboarding`. This feature's one capability dependency,
    // `:shared:reporting`, does not declare iOS targets itself — it depends on
    // `:shared:exchange`, which has none — so declaring them here would fail
    // KMP dependency resolution for `iosMain`/`appleMain`
    // (`Couldn't resolve dependency 'project :shared:reporting' ... Unresolved
    // platforms: [iosArm64, iosSimulatorArm64]`), not merely warn. Extending
    // `:shared:exchange`/`:shared:reporting` to iOS is a `:shared:*` capability
    // change, out of scope for the Dashboard feature slice; this module can
    // pick up both targets in one line each the day that lands.
    jvmToolchain(21)

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.ui)
            implementation(compose.foundation)
            implementation(compose.components.uiToolingPreview)

            // The UI kit and its tokens. A feature composes the kit; it never
            // reaches past it into core/ui-glass, which only the app selects.
            implementation(project(":core:designsystem"))
            implementation(project(":core:ui"))

            // The ONE capability this feature is allowed to see, per the
            // frontend PRD's module map: its own. A feature module depends on
            // its specific `:shared:*`, not on the `:shared` aggregator — same
            // boundary `:feature:onboarding` already draws.
            // `api`, not `implementation`: `DashboardViewModel.LoadDashboardHome`
            // is a typealias over `DashboardHome`/`LocalDate`, so both the
            // reporting result type and the currency types it carries are part
            // of this module's own public surface.
            api(project(":shared:reporting"))
            api(project(":shared:money"))

            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.kotlinx.datetime)

            // The feature declares its own Koin module, like every `:shared:*`
            // capability and `:feature:onboarding` already do.
            implementation(libs.koin.compose.viewmodel)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        // The screen needs a Compose runtime to assert against, which commonTest
        // cannot host — same split every core/feature module already uses.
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
    // Goldens live under source control, not build/ (which is gitignored and
    // wiped by clean builds) — Roborazzi's own documented convention for
    // committed reference images.
    outputDir.set(file("src/androidHostTest/screenshots"))

    // Slice-1 spike finding: sharing one output directory across multiple
    // Roborazzi-enabled modules races under Gradle 9 (upstream issue #830,
    // fixed by this opt-in in 1.65.0). Every Compose module with Roborazzi
    // wired opts in, this feature included.
    @OptIn(com.github.takahirom.roborazzi.ExperimentalRoborazziApi::class)
    separateOutputDirs.set(true)
}
