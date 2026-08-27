package com.myfinances.ui.form

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.Car
import com.adamglin.phosphoricons.regular.ForkKnife
import com.adamglin.phosphoricons.regular.GasPump
import com.adamglin.phosphoricons.regular.Gift
import com.adamglin.phosphoricons.regular.House
import com.adamglin.phosphoricons.regular.Laptop
import com.adamglin.phosphoricons.regular.PawPrint
import com.adamglin.phosphoricons.regular.Receipt
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.entitySwatches
import com.myfinances.designsystem.icon.EntityIcon
import com.myfinances.ui.ScreenshotFrame
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * The preview and both pickers TOGETHER, because that is the loop the edit
 * screens put the user in: pick an icon, pick a colour, watch the preview
 * change. A golden per component would show three static fragments and none of
 * the thing that actually has to work — that the selected cell, the selected
 * circle and the preview all agree on the same choice.
 */
/**
 * Display names for the two pickers, spelled out rather than derived from the
 * keys beside them. A key is a persistence identifier: reading "paw-print" or
 * "teal" out loud hands the user an internal string, and a component whose
 * whole contract is that the CALLER names the options should be exercised the
 * way a real caller has to name them.
 */
private val iconNames = mapOf(
    "fork-knife" to "Comida",
    "car" to "Auto",
    "house" to "Casa",
    "receipt" to "Recibo",
    "gas-pump" to "Combustible",
    "laptop" to "Computadora",
    "paw-print" to "Mascotas",
    "gift" to "Regalo",
    "bank" to "Banco",
)

private val swatchNames = mapOf(
    "green" to "Verde",
    "red" to "Rojo",
    "amber" to "Ámbar",
    "blue" to "Azul",
    "purple" to "Violeta",
    "teal" to "Turquesa",
    "pink" to "Rosa",
    "orange" to "Naranja",
)

@Composable
private fun PickerSection(selectedSwatchKey: String) {
    val swatch = entitySwatches.first { it.key == selectedSwatchKey }
    val icons = listOf(
        EntityIcon("fork-knife", PhosphorIcons.Regular.ForkKnife),
        EntityIcon("car", PhosphorIcons.Regular.Car),
        EntityIcon("house", PhosphorIcons.Regular.House),
        EntityIcon("receipt", PhosphorIcons.Regular.Receipt),
        EntityIcon("gas-pump", PhosphorIcons.Regular.GasPump),
        EntityIcon("laptop", PhosphorIcons.Regular.Laptop),
        EntityIcon("paw-print", PhosphorIcons.Regular.PawPrint),
        EntityIcon("gift", PhosphorIcons.Regular.Gift),
        EntityIcon("bank", PhosphorIcons.Regular.Bank),
    )
    Column(
        modifier = Modifier.padding(BiyuyoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.lg),
    ) {
        EntityPreviewRow(
            icon = icons[6].icon,
            swatch = swatch,
            name = "Mascotas",
            caption = "Así se va a ver en tus listas",
            placeholder = "Nombre de la categoría",
        )
        FormSectionLabel(text = "Ícono")
        IconPickerGrid(
            icons = icons,
            selectedKey = "paw-print",
            onSelect = {},
            selectedTint = swatch,
            nameFor = { iconNames.getValue(it.key) },
        )
        FormSectionLabel(text = "Color")
        SwatchPickerRow(
            swatches = entitySwatches,
            selectedKey = selectedSwatchKey,
            onSelect = {},
            nameFor = { swatchNames.getValue(it.key) },
        )
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class EntityPickersScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `the preview and both pickers agree on the selection in light theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = false) { PickerSection(selectedSwatchKey = "teal") }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the preview and both pickers agree on the selection in dark theme`() {
        composeTestRule.setContent {
            ScreenshotFrame(darkTheme = true) { PickerSection(selectedSwatchKey = "purple") }
        }

        composeTestRule.onRoot().captureRoboImage()
    }

}
