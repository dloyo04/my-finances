package com.nomoney.ui

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.designsystem.icon.NoMoneySemanticIcons
import com.nomoney.ui.button.FilledButton
import com.nomoney.ui.button.TextButton
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test
import kotlin.test.assertEquals

/**
 * Content and interaction only. A tint that reaches the pixels is proven by the
 * tinted-controls golden, which draws each control next to its default arm, and
 * the colour mapping by the paint tests next to each component.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class TintedControlsBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun `a filled button with a leading icon still shows its label and fires its click`() {
        var clicks = 0
        composeTestRule.setContent {
            NoMoneyTheme {
                FilledButton(
                    label = "Guardar",
                    onClick = { clicks++ },
                    leadingIcon = NoMoneySemanticIcons.income,
                )
            }
        }

        composeTestRule.onNodeWithText("Guardar").assertIsDisplayed()
        composeTestRule.onNodeWithText("Guardar").performClick()

        assertEquals(1, clicks)
    }

    @Test
    fun `a text button with a leading icon still shows its label and fires its click`() {
        var clicks = 0
        composeTestRule.setContent {
            NoMoneyTheme {
                TextButton(
                    label = "Guardar y anotar otra",
                    onClick = { clicks++ },
                    tint = NoMoneyTheme.semanticColors.expense.fg,
                    leadingIcon = NoMoneySemanticIcons.expense,
                )
            }
        }

        composeTestRule.onNodeWithText("Guardar y anotar otra").assertIsDisplayed()
        composeTestRule.onNodeWithText("Guardar y anotar otra").performClick()

        assertEquals(1, clicks)
    }
}
