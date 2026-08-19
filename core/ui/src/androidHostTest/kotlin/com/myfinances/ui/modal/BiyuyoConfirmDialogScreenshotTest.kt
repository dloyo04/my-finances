package com.myfinances.ui.modal

import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** One golden proving the destructive variant paints distinctly from the neutral one. */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BiyuyoConfirmDialogScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a neutral confirm dialog renders its title and actions in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                BiyuyoConfirmDialog(
                    visible = true,
                    title = "Guardar cambios",
                    message = "Se actualizará el presupuesto de este mes.",
                    confirmLabel = "Guardar",
                    cancelLabel = "Cancelar",
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    // Dark gets its own capture for the same reason every other component in
    // this module does: the tier's fills and the page background move together,
    // and only a dark frame can show the two collapsing into each other.
    @Test
    fun `a neutral confirm dialog renders its title and actions in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) {
                BiyuyoConfirmDialog(
                    visible = true,
                    title = "Guardar cambios",
                    message = "Se actualizará el presupuesto de este mes.",
                    confirmLabel = "Guardar",
                    cancelLabel = "Cancelar",
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a destructive confirm dialog renders its warning glyph in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                BiyuyoConfirmDialog(
                    visible = true,
                    title = "Eliminar presupuesto",
                    message = "Esta acción no se puede deshacer.",
                    confirmLabel = "Eliminar",
                    cancelLabel = "Cancelar",
                    onConfirm = {},
                    onDismiss = {},
                    destructive = true,
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
