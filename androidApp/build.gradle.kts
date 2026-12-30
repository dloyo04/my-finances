plugins {
    // AGP 9 provides built-in Kotlin support; org.jetbrains.kotlin.android is gone.
    alias(libs.plugins.android.application)
    alias(libs.plugins.kotlin.compose)
    // Consuming the Compose Multiplatform core/* modules needs the JetBrains
    // Compose DSL (the `compose.*` accessors) and version alignment — the same
    // plugin pair every core/* UI module already uses. This replaces the
    // androidx compose-bom + Material3 the PR-0 placeholder shipped on.
    alias(libs.plugins.compose.multiplatform)
    // Type-safe navigation routes are `@Serializable` objects and data classes;
    // the library reads them through kotlinx.serialization, so the plugin is a
    // requirement of the routes themselves, not an optional convenience.
    alias(libs.plugins.kotlin.serialization)
}

/**
 * Packages `:core:designsystem`'s Compose resources (the vendored Hanken
 * Grotesk and JetBrains Mono weights) into this app's assets.
 *
 * WHY THIS EXISTS: `:core:designsystem` is built with
 * `com.android.kotlin.multiplatform.library` (AGP 9.3.0), and the Compose
 * resources plugin (1.11.1) does not register an Android assets-packaging task
 * for that plugin variant. Verified by task list — the module gets
 * `assembleIosArm64MainResources` and `assembleIosSimulatorArm64MainResources`
 * but there is NO `assembleAndroidMainResources`, only the
 * `androidMainResourceCollectors` code generator.
 *
 * The consequence was silent and total: `Res.font.*` accessors ARE generated for
 * Android, so `nomoneyFontFamilies()` compiled and ran without error, but the
 * font bytes never reached the APK (confirmed: zero `.ttf` entries, the only
 * asset present coming from OkHttp). `Font(FontResource)` resolves
 * asynchronously and keeps the platform fallback when a resource is missing —
 * no crash, no logcat entry — so the entire vendored typography silently
 * rendered as the default system sans on the one platform the app ships on.
 *
 * Copying rather than committing the files a second time keeps
 * `:core:designsystem` the single source of truth. The destination path is not
 * arbitrary: it is exactly where the Compose resource reader looks, i.e.
 * `assets/composeResources/<packageOfResClass>/`.
 *
 * Declared BEFORE `android { }` on purpose — the source-set wiring below reads
 * this provider, and a `tasks.register` further down the script is not yet
 * visible at that point.
 *
 * Remove this once the Compose plugin packages Android assets for AGP's KMP
 * library plugin on its own; the `assets.srcDir` line below is the only other
 * piece involved.
 */
val designSystemAssetsDir = layout.buildDirectory.dir("generated/designSystemComposeResources")
val designSystemLocalFontsDir = project(":core:designsystem").layout.projectDirectory.dir("local-fonts")

val packageDesignSystemComposeResources = tasks.register<Copy>("packageDesignSystemComposeResources") {
    // Allow gitignored personal font overrides under `local-fonts/font/` to replace
    // the tracked SIL OFL fallback files without modifying tracked sources.
    duplicatesStrategy = DuplicatesStrategy.INCLUDE
    from(project(":core:designsystem").layout.projectDirectory.dir("src/commonMain/composeResources"))
    from(designSystemLocalFontsDir)
    into(
        designSystemAssetsDir.map {
            it.dir("composeResources/com.nomoney.designsystem.generated.resources")
        },
    )
}

// The asset root is registered below as a PLAIN PATH, because AGP rejects a
// Provider in the SourceSet API ("You cannot add Provider instances..."), and
// its suggested Variant-API replacement needs a task exposing a
// `DirectoryProperty` — a custom task type, for one file copy. A static path
// carries no task dependency, so the copy is wired straight onto the asset
// merge instead. Matching by name rather than by type keeps this free of an
// AGP-internal import, and covers every variant.
tasks.matching { it.name.startsWith("merge") && it.name.endsWith("Assets") }.configureEach {
    dependsOn(packageDesignSystemComposeResources)
}

// Lint reads the same asset root, and it is a SEPARATE consumer from the asset
// merge above — wiring only the merge left `./gradlew check` failing outright
// on "Property has implicit dependency", which meant the one command AGENTS.md
// documents as the full test run did not run at all.
//
// Worth knowing how this hides: running a lint task ALONE passes, because the
// copy never enters the task graph and Gradle has nothing to validate against.
// It only fails when both are in the same build, which is exactly what `check`
// does and what a spot-check of the lint task does not.
tasks.matching { it.name.lowercase().contains("lint") }.configureEach {
    dependsOn(packageDesignSystemComposeResources)
}

android {
    namespace = "com.nomoney.android"
    compileSdk = 37

    // Same reason core/* modules set it: without Android resources on the unit
    // test classpath, the Robolectric-hosted ComponentActivity that
    // createComposeRule() launches throws ActivityNotFoundException.
    testOptions {
        unitTests.isIncludeAndroidResources = true
    }

    defaultConfig {
        applicationId = "com.nomoney.android"
        minSdk = 26
        targetSdk = 36
        versionCode = 2
        versionName = "0.2.5"

        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }

    buildTypes {
        release {
            isMinifyEnabled = false
        }
    }

    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_21
        targetCompatibility = JavaVersion.VERSION_21
    }

    kotlin {
        jvmToolchain(21)
    }

    buildFeatures {
        compose = true

        // Turned on so the settings screen can show the installed version
        // WITHOUT a second copy of the number. `:feature:settings` builds for
        // iOS too, where BuildConfig does not exist, so the composition root
        // reads it here and passes it in.
        buildConfig = true
    }

    sourceSets.getByName("main").assets.directories.add(
        designSystemAssetsDir.get().asFile.absolutePath,
    )
}


dependencies {
    implementation(project(":shared"))
    implementation(project(":core:designsystem"))
    implementation(project(":core:ui"))
    // The composition root is the one place allowed to know every feature — that
    // is what a composition root IS. Features never see each other.
    implementation(project(":feature:onboarding"))
    implementation(project(":feature:ledger"))
    implementation(project(":feature:settings"))
    implementation(project(":feature:categories"))
    implementation(project(":feature:sources"))
    implementation(project(":feature:rates"))
    implementation(project(":feature:accounts"))
    implementation(project(":feature:quickentry"))
    implementation(project(":feature:backup"))
    implementation(project(":feature:budgets"))
    implementation(project(":feature:reports"))
    implementation(project(":feature:recurring"))
    implementation(project(":feature:goals"))

    implementation(compose.runtime)
    implementation(compose.foundation)
    implementation(compose.animation)
    implementation(compose.ui)

    implementation(libs.androidx.core.ktx)
    implementation(libs.androidx.lifecycle.runtime)
    implementation(libs.lifecycle.runtime.compose)
    implementation(libs.androidx.activity.compose)
    implementation(libs.kotlinx.coroutines.android)
    implementation(libs.koin.android)
    // `koinViewModel()` for the Compose Multiplatform side. `koin-android` only
    // covers the androidx Compose artifacts this app no longer uses.
    implementation(libs.koin.compose.viewmodel)
    implementation(libs.navigation.compose)
    implementation(libs.kotlinx.serialization.json)
    implementation(libs.ktor.client.core)
    implementation(libs.ktor.client.okhttp)
    implementation(libs.litert.lm.android)
    implementation(libs.glance.appwidget)
    implementation(libs.androidx.biometric)
    implementation(libs.mlkit.text.recognition)
    implementation(files("libs/glyph-matrix-sdk-2.0.aar"))

    // The shell owns navigation, which is behavior, so it is unit-testable and
    // must be tested. Robolectric + compose-ui-test is the same pair every
    // core/* module already runs its behavior tests on.
    testImplementation(libs.junit)
    testImplementation(libs.kotlin.test.junit)
    testImplementation(libs.robolectric)
    testImplementation(libs.androidx.test.core)
    testImplementation(libs.compose.ui.test.junit4)
    testImplementation(libs.navigation.compose)
    // The startup gate is a suspending decision, so its test needs a controllable
    // Main dispatcher — otherwise "still loading" is not a state any assertion can
    // observe.
    testImplementation(libs.kotlinx.coroutines.test)
    // The Koin graph test opens the real database, and the production
    // `BundledSQLiteDriver` has no native binary on the JVM host. Same
    // substitution `:shared:ledger` and `:shared:onboarding` already make.
    testImplementation(libs.sqlite.framework)
    androidTestImplementation(libs.androidx.junit)
    androidTestImplementation(libs.espresso.core)
}
