package com.nomoney.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Toolchain smoke test, not a component test. It proves three things before
 * any real `core/ui` component is built on top of this scaffold:
 * (a) the module compiles as a Compose Multiplatform Android-host module
 * under `com.android.kotlin.multiplatform.library`, (b) [NoMoneyTheme] from
 * `core/designsystem` composes correctly when consumed from `core/ui`, and
 * (c) Roborazzi records and verifies a golden screenshot under this exact
 * toolchain (AGP 9.3.0, `withHostTestBuilder`, Kotlin 2.3.10).
 *
 * It deliberately renders no real component from the slice-1 kit — those
 * land in the PRs that follow, each with its own screenshot test.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class CoreUiSmokeScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `NoMoneyTheme renders a themed surface from core-ui`() {
        composeTestRule.setContent {
            NoMoneyTheme {
                Box(
                    modifier = Modifier
                        .background(NoMoneyTheme.colors.background)
                        .padding(NoMoneyTheme.spacing.md),
                ) {
                    BasicText(text = "core/ui smoke test")
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
