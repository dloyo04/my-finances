plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.ksp)
    alias(libs.plugins.room)
}

kotlin {
    android {
        namespace = "com.myfinances.sources"
        compileSdk = 37
        minSdk = 26

        // Host tests are opt-in under the KMP library plugin; without this the
        // androidHostTest source set is never compiled or run. Robolectric needs the
        // merged Android resources on the test classpath.
        withHostTestBuilder {}.configure {
            isIncludeAndroidResources = true
        }

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
            freeCompilerArgs.addAll("-Xexpect-actual-classes")
        }
    }

    // See `:shared:money` for the reasoning: the UI layer's feature modules are
    // declared multiplatform per the PRD's D1, and they cannot be if the
    // capability they consume is Android-only.
    iosArm64()
    iosSimulatorArm64()

    jvmToolchain(21)

    sourceSets {
        commonMain.dependencies {
            api(libs.kotlinx.datetime)
            implementation(libs.room.runtime)
            implementation(libs.sqlite.bundled)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.koin.core)

            // `implementation`, never `api`: HasIncomeSourceMovementsUseCase takes a ledger
            // port in its constructor, but only this module's own Koin wiring ever builds it,
            // and what it hands out is a plain Boolean — so no `:shared:ledger` type crosses
            // into `:feature:sources`.
            implementation(project(":shared:ledger"))
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
            implementation(libs.kotlinx.coroutines.test)
        }

        androidMain.dependencies {
            implementation(libs.kotlinx.coroutines.android)
            implementation(libs.koin.android)
        }

        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.junit)
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.robolectric)
            implementation(libs.androidx.test.core)
            implementation(libs.sqlite.framework)
        }
    }
}

room {
    schemaDirectory("$projectDir/schemas")
}

dependencies {
    // KSP for Room code generation
    add("kspAndroid", libs.room.compiler)
    add("kspCommonMainMetadata", libs.room.compiler)
}
