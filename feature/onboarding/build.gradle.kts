plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
    alias(libs.plugins.roborazzi)
}

kotlin {
    android {
        namespace = "com.myfinances.feature.onboarding"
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

    // Declared from the first line, like every core module: the commonMain
    // compiler is the only real guard against Android-only APIs leaking into a
    // feature that is supposed to be shareable.
    iosArm64()
    iosSimulatorArm64()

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
            // its specific `:shared:*`, not on the `:shared` aggregator —
            // that is what stops it from quietly reaching into another
            // capability's domain. (The root AGENTS.md aggregator-only rule is
            // written for `androidApp`, the composition root, which still
            // imports `:shared` and nothing else.)
            // `api`, not `implementation`: BOTH appear in this module's public
            // surface — `OnboardingUiState.failedStep` is a `SetupResult.Step`,
            // `OnboardingForm.baseCurrency` is a `CurrencyCode`, and `RunSetup` is a
            // typealias over `SetupInput`/`SetupResult`. Declaring them
            // `implementation` promised consumers they would not need these modules
            // while the signatures demanded them; it compiled only because the one
            // consumer also pulls the `:shared` aggregator, which re-exports
            // everything. That is the same boundary defect `FirstAccountType` was
            // introduced to fix, one floor up.
            api(project(":shared:onboarding"))
            api(project(":shared:money"))

            implementation(libs.lifecycle.viewmodel.compose)
            implementation(libs.lifecycle.runtime.compose)
            implementation(libs.kotlinx.datetime)

            // The feature declares its own Koin module, like every `:shared:*`
            // capability does. `koin-compose-viewmodel` rather than
            // `koin-android`: this module also builds for iOS, and the Android
            // artifact does not.
            implementation(libs.koin.compose.viewmodel)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        // The screen needs a Compose runtime to assert against, which commonTest
        // cannot host — same split every core module already uses.
        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.junit)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(libs.compose.ui.test.junit4)
            implementation(libs.androidx.activity.compose)
            // The route drives a real ViewModel, whose `viewModelScope` needs a
            // Main dispatcher a test controls.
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
