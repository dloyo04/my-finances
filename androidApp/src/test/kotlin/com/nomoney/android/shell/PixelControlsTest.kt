package com.nomoney.android.shell

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.assert
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsNotSelected
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.click
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.ui.button.CompactActionButton
import com.nomoney.ui.chip.PixelActionChip
import com.nomoney.ui.chip.PixelCurrencyChoice
import com.nomoney.ui.chip.PixelChoiceChip
import com.nomoney.ui.chip.PixelSelectionList
import com.nomoney.ui.chip.PixelSelectionRow
import kotlin.test.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class PixelControlsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `currency selection moves once and disabled currencies stay inactive`() {
        var currency by mutableStateOf("USD")
        val events = mutableListOf<String>()
        compose.setContent {
            NoMoneyTheme {
                androidx.compose.foundation.layout.Row {
                    listOf("USD", "VES", "EUR").forEach { code ->
                        PixelCurrencyChoice(code, code == currency, {
                            events.add(code)
                            currency = code
                        }, enabled = code != "EUR")
                    }
                }
            }
        }
        compose.onNodeWithText("USD").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithText("VES").assertIsDisplayed().assertIsNotSelected().performClick()
        compose.onNodeWithText("EUR").assertIsNotEnabled().performTouchInput { click() }
        compose.onNodeWithText("VES").assertIsSelected()
        compose.onNodeWithText("USD").assertIsNotSelected()
        assertEquals(listOf("VES"), events)
    }

    @Test fun `compact actions dispatch once and respect disabled state`() {
        var count = 0
        compose.setContent {
            NoMoneyTheme {
                androidx.compose.foundation.layout.Row {
                    CompactActionButton("Transferir", { count++ })
                    CompactActionButton("Ajustar saldo", { count++ }, enabled = false)
                }
            }
        }
        compose.onNodeWithText("Transferir").assertIsDisplayed().performClick()
        compose.onNodeWithText("Ajustar saldo").assertIsNotEnabled().performTouchInput { click() }
        assertEquals(1, count)
    }

    @Test fun `selecting an account changes the selected row`() {
        var selected by mutableStateOf("Banco")
        compose.setContent {
            NoMoneyTheme {
                PixelSelectionList {
                    listOf("Banco", "Efectivo").forEach { name ->
                        PixelSelectionRow(name, name == selected, { selected = name }, trailingMeta = "USD")
                    }
                }
            }
        }
        compose.onNodeWithText("Banco").assertIsDisplayed().assertIsSelected()
        compose.onNodeWithText("Efectivo").assertIsNotSelected().performClick()
        compose.onNodeWithText("Efectivo").assertIsSelected()
        compose.onNodeWithText("Banco").assertIsNotSelected()
    }

    @Test fun `disabled account cannot activate`() {
        var calls = 0
        compose.setContent { NoMoneyTheme { PixelSelectionRow("Banco", false, { calls++ }, enabled = false) } }
        compose.onNodeWithText("Banco").assertIsDisplayed().assertIsNotEnabled().performTouchInput { click() }
        assertEquals(0, calls)
    }

    @Test fun `multi select chip retains checkbox semantics`() {
        var selected by mutableStateOf(false)
        compose.setContent { NoMoneyTheme { PixelChoiceChip("Etiqueta", selected, { selected = !selected }, multiple = true) } }
        compose.onNodeWithText("Etiqueta").assertIsOff().performClick()
        compose.onNodeWithText("Etiqueta").assertIsOn()
    }

    @Test fun `configured toolbar action remains a button not a selection`() {
        var opened = 0
        compose.setContent { NoMoneyTheme { PixelActionChip("Dividir", true, { opened++ }) } }
        compose.onNodeWithText("Dividir").assertIsDisplayed()
            .assert(SemanticsMatcher.keyNotDefined(SemanticsProperties.Selected)).performClick()
        assertEquals(1, opened)
    }
}
