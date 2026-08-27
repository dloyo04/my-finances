package com.myfinances.ui.form

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsSelected
import com.adamglin.PhosphorIcons
import com.adamglin.phosphoricons.Regular
import com.adamglin.phosphoricons.regular.Bank
import com.adamglin.phosphoricons.regular.Car
import com.adamglin.phosphoricons.regular.House
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.designsystem.color.EntitySwatch
import com.myfinances.designsystem.color.entitySwatches
import com.myfinances.designsystem.icon.EntityIcon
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

    private val homeIcon = EntityIcon("home", PhosphorIcons.Regular.House)
    private val carIcon = EntityIcon("car", PhosphorIcons.Regular.Car)
    private val bankIcon = EntityIcon("bank", PhosphorIcons.Regular.Bank)
    private val petIcon = EntityIcon("pet", PhosphorIcons.Regular.Bank)
    private val icons = listOf(homeIcon, carIcon, bankIcon)
    private val iconNames = mapOf(
        "home" to "Casa",
        "car" to "Carro",
        "bank" to "Banco",
        "pet" to "Mascota",
    )

    @Test
    fun `selecting a non first icon reports its key`() {
        // Three distinct cells, tap the LAST one: tapping the first would pass
        // against a grid that reports the tapped cell's INDEX just as well as
        // against one that reports its key, since both answers agree at zero.
        var reported: EntityIcon? = null
        composeTestRule.setContent {
            BiyuyoTheme {
                IconPickerGrid(
                    icons = icons,
                    selectedKey = "pet",
                    onSelect = { reported = it },
                    selectedTint = entitySwatches.first(),
                    nameFor = { iconNames.getValue(it.key) },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Banco").performClick()

        assertEquals("bank", reported?.key)
    }

    @Test
    fun `reordering the source list does not change which key an existing selection resolves to`() {
        // The direct falsifier of an index-based selectedIndex implementation:
        // shuffling the list would leave a stale index pointing at the wrong
        // glyph, while a key-based selection still lands on "home" either way.
        // A single composition is reordered via recomposition rather than two
        // separate `setContent` calls, which the test rule does not support.
        var order by mutableStateOf(listOf(carIcon, bankIcon, petIcon, homeIcon))
        composeTestRule.setContent {
            BiyuyoTheme {
                IconPickerGrid(
                    icons = order,
                    selectedKey = "home",
                    onSelect = {},
                    selectedTint = entitySwatches.first(),
                    nameFor = { iconNames.getValue(it.key) },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Casa").assertIsSelected()
        composeTestRule.onNodeWithContentDescription("Carro").assertIsNotSelected()

        order = listOf(homeIcon, carIcon, bankIcon, petIcon)

        composeTestRule.onNodeWithContentDescription("Casa").assertIsSelected()
        composeTestRule.onNodeWithContentDescription("Carro").assertIsNotSelected()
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
    fun `the chosen swatch announces that it is the chosen one`() {
        // A radio-button role says an option EXISTS, not that it is taken.
        // Colour is the only thing separating these circles on screen, so
        // without the selected state published, anything that cannot see them
        // knows there are eight choices and not which one is already made.
        composeTestRule.setContent {
            BiyuyoTheme {
                SwatchPickerRow(
                    swatches = entitySwatches,
                    selectedKey = "teal",
                    onSelect = {},
                    nameFor = { swatchNames.getValue(it.key) },
                )
            }
        }

        composeTestRule.onNodeWithContentDescription("Turquesa").assertIsSelected()
        composeTestRule.onNodeWithContentDescription("Verde").assertIsNotSelected()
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
