package com.nomoney.ui.modal

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * A stand-in for what a real caller puts in the sheet. It carries a theme text
 * style deliberately: an unstyled [BasicText] defaults to black, which on the
 * dark tier renders the content invisible and leaves a golden that cannot show
 * a regression in the thing its own name claims to capture — the same defect
 * [ScreenshotFrame] was introduced to stop.
 */
@Composable
private fun SheetContent() {
    BasicText(
        text = "Presupuestos",
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = NoMoneyTheme.spacing.lg)
            .height(80.dp),
        style = NoMoneyTheme.typography.title,
    )
}

/** One golden per theme with the sheet open over its scrim. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class NoMoneyBottomSheetScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `an open sheet renders its scrim and content in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                NoMoneyBottomSheet(visible = true, onDismiss = {}) {
                    SheetContent()
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `an open sheet renders its scrim and content in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                NoMoneyBottomSheet(visible = true, onDismiss = {}) {
                    SheetContent()
                }
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
