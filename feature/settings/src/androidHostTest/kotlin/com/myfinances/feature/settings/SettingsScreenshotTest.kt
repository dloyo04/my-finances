package com.myfinances.feature.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.money.CurrencyDefinition
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** Same calibration every other feature's screenshot frame uses: the smallest phone targeted. */
private val phoneViewport = DpSize(width = 360.dp, height = 640.dp)

/**
 * A duplicate of the frames in `core/ui` and `feature/ledger` rather than a
 * reuse: test source sets are not published, so a module cannot import
 * another's test code. `BiyuyoTheme` paints no background of its own, so the
 * explicit fill is what keeps a dark capture from rendering light-on-light.
 */
@Composable
private fun SettingsFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    BiyuyoTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .size(phoneViewport)
                .background(BiyuyoTheme.colors.background),
        ) {
            content()
        }
    }
}

private val state = SettingsUiState(
    baseCurrency = CurrencyDefinition.forCode("USD"),
    appVersion = "1.0",
)

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class SettingsScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the settings screen renders in light theme`() {
        composeTestRule.setContent {
            SettingsFrame(darkTheme = false) { SettingsScreen(state = state) }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the settings screen renders in dark theme`() {
        composeTestRule.setContent {
            SettingsFrame(darkTheme = true) { SettingsScreen(state = state) }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
