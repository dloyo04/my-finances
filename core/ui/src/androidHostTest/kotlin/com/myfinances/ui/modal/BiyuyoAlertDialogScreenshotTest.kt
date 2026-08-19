package com.myfinances.ui.modal

import androidx.compose.runtime.Composable
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.icon.BiyuyoSemanticIcons
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@Composable
private fun CautionConfirm() {
    BiyuyoAlertDialog(
        visible = true,
        icon = BiyuyoSemanticIcons.destructive,
        title = "¿Archivar Mercantil?",
        message = "Se moverá a Archivadas. Vas a conservar su historial, pero no vas a poder anotarle nuevas entradas.",
        confirmLabel = "Archivar",
        cancelLabel = "Cancelar",
        tone = AlertTone.Caution,
        onConfirm = {},
        onDismiss = {},
    )
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class BiyuyoAlertDialogScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a caution confirmation renders its badge title and two actions in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) { CautionConfirm() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    // Dark gets its own capture for the reason every component in this module
    // does: the modal fill and the page behind it move together, and only a
    // dark frame can show the two collapsing into each other.
    @Test
    fun `a caution confirmation renders its badge title and two actions in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { CautionConfirm() }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `a destructive confirmation paints its confirming action in the destructive fill`() {
        // Captured alongside the caution variant above on purpose: the two
        // differ ONLY in the badge tint and the confirm button's fill, so a
        // tone that stopped resolving would produce two identical goldens.
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                BiyuyoAlertDialog(
                    visible = true,
                    icon = BiyuyoSemanticIcons.destructive,
                    title = "¿Quitar presupuesto de \"Alimentación\"?",
                    message = "Vas a dejar de llevar el control de gasto para esta categoría este mes.",
                    confirmLabel = "Quitar",
                    cancelLabel = "Cancelar",
                    tone = AlertTone.Destructive,
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `an acknowledgement renders a single full-width action`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) {
                BiyuyoAlertDialog(
                    visible = true,
                    icon = BiyuyoSemanticIcons.destructive,
                    title = "Esa es tu única cuenta activa",
                    message = "Biyuyo necesita al menos una cuenta activa. Crea o reactiva otra antes de archivar Efectivo.",
                    confirmLabel = "Entendido",
                    cancelLabel = null,
                    tone = AlertTone.Neutral,
                    onConfirm = {},
                    onDismiss = {},
                )
            }
        }

        composeTestRule.onRoot().captureRoboImage()
    }
}
