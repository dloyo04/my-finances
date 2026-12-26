package com.nomoney.ui.chip

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.nomoney.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class PixelSelectionScreenshotTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `selected income and currency use red dots without a gray fill`() {
        compose.setContent {
            ScreenshotFrame(darkTheme = true) {
                Column {
                    Row {
                        PixelCurrencyChoice("USD", true, {}, androidx.compose.ui.Modifier.weight(1f))
                        PixelCurrencyChoice("VES", false, {}, androidx.compose.ui.Modifier.weight(1f))
                        PixelCurrencyChoice("USDT", false, {}, androidx.compose.ui.Modifier.weight(1f))
                        PixelCurrencyChoice("EUR", false, {}, androidx.compose.ui.Modifier.weight(1f))
                    }
                    PixelSelectionList {
                        PixelSelectionRow("Salario", true, {}, trailingMeta = "USD")
                        PixelSelectionRow("Ventas", false, {}, trailingMeta = "VES")
                    }
                }
            }
        }
        compose.onRoot().captureRoboImage()
    }
}
