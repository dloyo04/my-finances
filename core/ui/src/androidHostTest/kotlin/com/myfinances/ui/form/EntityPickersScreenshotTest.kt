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
@Composable
private fun PickerSection(selectedSwatchKey: String) {
    val swatch = entitySwatches.first { it.key == selectedSwatchKey }
    val icons = listOf(
        PhosphorIcons.Regular.ForkKnife, PhosphorIcons.Regular.Car, PhosphorIcons.Regular.House,
        PhosphorIcons.Regular.Receipt, PhosphorIcons.Regular.GasPump, PhosphorIcons.Regular.Laptop,
        PhosphorIcons.Regular.PawPrint, PhosphorIcons.Regular.Gift, PhosphorIcons.Regular.Bank,
    )
    Column(
        modifier = Modifier.padding(BiyuyoTheme.spacing.lg),
        verticalArrangement = Arrangement.spacedBy(BiyuyoTheme.spacing.lg),
    ) {
        EntityPreviewRow(
            icon = icons[6],
            swatch = swatch,
            name = "Mascotas",
            caption = "Así se va a ver en tus listas",
            placeholder = "Nombre de la categoría",
        )
        FormSectionLabel(text = "Ícono")
        IconPickerGrid(
            icons = icons,
            selectedIndex = 6,
            onSelect = {},
            selectedTint = swatch,
            nameFor = { "Ícono ${it + 1}" },
        )
        FormSectionLabel(text = "Color")
        SwatchPickerRow(
            swatches = entitySwatches,
            selectedKey = selectedSwatchKey,
            onSelect = {},
            nameFor = { it.key.replaceFirstChar(Char::uppercase) },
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
