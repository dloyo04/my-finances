plugins {
    alias(libs.plugins.kotlin.multiplatform)
    alias(libs.plugins.android.kmp.library)
    alias(libs.plugins.compose.multiplatform)
    alias(libs.plugins.kotlin.compose)
}

kotlin {
    android {
        namespace = "com.myfinances.designsystem"
        compileSdk = 37
        minSdk = 26

        // Host tests are opt-in under the KMP library plugin; without this the
        // androidHostTest source set is never compiled or run.
        withHostTestBuilder {}.configure {}

        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
        }
    }

    // iOS is declared from the first line of code, not retrofitted later: the
    // commonMain compiler is the only real guardian against Android-only APIs
    // leaking into shared design-system code.
    iosArm64()
    iosSimulatorArm64()

    jvmToolchain(21)

    sourceSets {
        commonMain.dependencies {
            implementation(compose.runtime)
            implementation(compose.ui)
            implementation(compose.foundation)
            implementation(compose.components.resources)
            // `api`, not `implementation`: the semantic icon tokens expose
            // `ImageVector`s from this artifact in their public signatures, and
            // callers naming their own icons (a category picker, a nav bar) need
            // the same types. Same reasoning as re-exporting a token type.
            api(libs.phosphor.icon)
            // `implementation`, not `api`: `BiyuyoShapes` types every member as
            // Compose's own `Shape`, so no consumer ever names a
            // `com.kyant.shapes` type and none needs it on their classpath.
            implementation(libs.kyant.shapes)
        }

        commonTest.dependencies {
            implementation(libs.kotlin.test)
        }

        getByName("androidHostTest").dependencies {
            implementation(libs.kotlin.test.junit)
            implementation(libs.junit)
        }
    }
}

compose.resources {
    packageOfResClass = "com.myfinances.designsystem.generated.resources"
}
