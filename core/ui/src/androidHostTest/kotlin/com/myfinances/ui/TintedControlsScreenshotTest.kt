package com.myfinances.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Check
import com.adamglin.phosphoricons.regular.Plus
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.dimension.smallestPhoneViewport
import com.myfinances.designsystem.surface.SolidSurfaceStyle
import com.myfinances.ui.button.FilledButton
import com.myfinances.ui.button.TextButton
import com.myfinances.ui.form.FormTopBar
import com.myfinances.ui.toggle.BiyuyoSwitch
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The controls the entry form tints by type, each drawn twice in one frame: the
 * default on top and the tinted one beneath it. They differ in the colour alone
 * (and the glyph, where one was asked for), so a tint that never reached the
 * pixels shows up as two identical rows.
 *
 * Drawn on the opaque tier. The default tier washes a tint to about a third of
 * its strength, which reads nothing like the near-opaque fill the app paints,
 * so a label's contrast could not be judged against it.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class TintedControlsScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `each tinted control differs from its default in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame { OnSolidTier(darkTheme = false) { DefaultAndTinted() } }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `each tinted control differs from its default in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { OnSolidTier(darkTheme = true) { DefaultAndTinted() } }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Composable
    private fun OnSolidTier(darkTheme: Boolean, content: @Composable () -> Unit) {
        BiyuyoTheme(darkTheme = darkTheme, surfaceStyle = SolidSurfaceStyle, content = content)
    }

    @Composable
    private fun DefaultAndTinted() {
        val tint = BiyuyoTheme.semanticColors.expense.fg
        Column(
            modifier = Modifier.width(smallestPhoneViewport.width - BiyuyoTheme.spacing.md * 2),
            verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.md),
        ) {
            FormTopBar(
                title = "Salió biyuyo",
                onClose = {},
                closeContentDescription = "Cerrar",
                onSave = {},
                saveEnabled = true,
                saveContentDescription = "Guardar",
            )
            FormTopBar(
                title = "Salió biyuyo",
                onClose = {},
                closeContentDescription = "Cerrar",
                onSave = {},
                saveEnabled = true,
                saveContentDescription = "Guardar",
                saveTint = tint,
            )
            FilledButton(label = "Guardar", onClick = {}, modifier = Modifier.fillMaxWidth())
            FilledButton(
                label = "Guardar",
                onClick = {},
                tint = tint,
                leadingIcon = PhosphorIcons.Regular.Check,
                modifier = Modifier.fillMaxWidth(),
            )
            TextButton(label = "Guardar y anotar otra", onClick = {}, modifier = Modifier.fillMaxWidth())
            TextButton(
                label = "Guardar y anotar otra",
                onClick = {},
                tint = tint,
                leadingIcon = PhosphorIcons.Regular.Plus,
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                horizontalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.lg),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BiyuyoSwitch(checked = true, onCheckedChange = {})
                BiyuyoSwitch(checked = true, onCheckedChange = {}, checkedTint = tint)
                BiyuyoSwitch(checked = false, onCheckedChange = {}, checkedTint = tint)
            }
        }
    }
}
