package com.myfinances.ui.form

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.Car
import com.adamglin.phosphoricons.regular.House
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.entitySwatches
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/** Spanish colour names, standing in for what a real screen would pass. */
private val swatchNames = mapOf(
    "green" to "Verde",
    "red" to "Rojo",
    "amber" to "Ámbar",
    "blue" to "Azul",
    "purple" to "Morado",
    "teal" to "Turquesa",
    "pink" to "Rosa",
    "orange" to "Naranja",
)

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EntityPickersBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val icons = listOf(
        PhosphorIcons.Regular.House,
        PhosphorIcons.Regular.Car,
        PhosphorIcons.Regular.Bank,
    )
    private val iconNames = listOf("Casa", "Carro", "Banco")

    @Test
    fun `tapping an icon cell reports that cell's index and not the first`() {
        // Three distinct cells, tap the third: a grid that always reported 0
        // would pass a test that only checked "something was reported".
        var reported: Int? = null
        composeTestRule.setContent {
            BiyuyoTheme {
                IconPickerGrid(
                    icons = icons,
                    selectedIndex = 0,
                    onSelect = { reported = it },
                    selectedTint = entitySwatches.first(),
                    nameFor = { iconNames[it] },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Banco").performClick()

        assertEquals(2, reported)
    }

    @Test
    fun `tapping a swatch reports that swatch and not merely its position`() {
        var reported: EntitySwatch? = null
        composeTestRule.setContent {
            BiyuyoTheme {
                SwatchPickerRow(
                    swatches = entitySwatches,
                    selectedKey = "green",
                    onSelect = { reported = it },
                    nameFor = { swatchNames.getValue(it.key) },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Turquesa").performClick()

        assertEquals("teal", reported?.key)
    }

    @Test
    fun `every swatch is reachable by its name rather than only by its colour`() {
        // Colour is the ONLY thing telling these circles apart on screen, so
        // without a name each one is unreachable to anything that cannot see
        // it. Asserting one specific name also fails if the component ever
        // falls back to announcing the internal key.
        composeTestRule.setContent {
            BiyuyoTheme {
                SwatchPickerRow(
                    swatches = entitySwatches,
                    selectedKey = "green",
                    onSelect = {},
                    nameFor = { swatchNames.getValue(it.key) },
                )
            }
        }

        for (name in swatchNames.values) {
            composeTestRule.onNodeWithContentDescription(name).assertIsDisplayed()
        }
        composeTestRule.onNodeWithContentDescription("teal", useUnmergedTree = true).assertDoesNotExist()
    }

    @Test
    fun `the preview row falls back to its placeholder while the name is empty`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                EntityPreviewRow(
                    icon = PhosphorIcons.Regular.House,
                    swatch = entitySwatches.first(),
                    name = "   ",
                    caption = "Así se va a ver en tus listas",
                    placeholder = "Nombre de la categoría",
                )
            }
        }

        // Blank-but-not-empty on purpose: a check for `isEmpty()` would let a
        // row of spaces through and render an invisible name.
        composeTestRule.onNodeWithText("Nombre de la categoría").assertIsDisplayed()
    }

    @Test
    fun `the preview row shows the typed name once there is one`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                EntityPreviewRow(
                    icon = PhosphorIcons.Regular.House,
                    swatch = entitySwatches.first(),
                    name = "Mascotas",
                    caption = "Así se va a ver en tus listas",
                    placeholder = "Nombre de la categoría",
                )
            }
        }

        composeTestRule.onNodeWithText("Mascotas").assertIsDisplayed()
        composeTestRule.onNodeWithText("Nombre de la categoría", useUnmergedTree = true).assertDoesNotExist()
    }
}
