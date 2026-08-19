package com.myfinances.feature.settings

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performScrollTo
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.money.CurrencyDefinition
import org.junit.Rule
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.Test

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private fun setScreen(code: String = "USD") {
        composeTestRule.setContent {
            BiyuyoTheme {
                SettingsScreen(
                    state = SettingsUiState(
                        baseCurrency = CurrencyDefinition.forCode(code),
                        appVersion = "1.0",
                    ),
                )
            }
        }
    }

    @Test
    fun `the base currency is stated with both its code and its name`() {
        // The code alone is jargon and the name alone is ambiguous across
        // countries that both call their money a peso. The screen owes the user
        // both.
        setScreen(code = "USD")

        val usd = CurrencyDefinition.forCode("USD")
        composeTestRule.onNodeWithText("${usd.code} · ${usd.displayName}").assertIsDisplayed()
    }

    @Test
    fun `the base currency renders whichever currency was actually chosen`() {
        // A screen hardcoding USD would pass the test above and be wrong for
        // every user who picked something else.
        setScreen(code = "VES")

        val ves = CurrencyDefinition.forCode("VES")
        composeTestRule.onNodeWithText("${ves.code} · ${ves.displayName}").assertIsDisplayed()
    }

    @Test
    fun `the base currency is marked as fixed rather than offered as editable`() {
        // Every stored amount and every frozen rate is expressed against it, so
        // changing it later would reinterpret history rather than convert it.
        setScreen()

        // Uppercased by StatusBadge, the same way FormSectionLabel shouts its
        // own text: the copy stays in natural case in the constants, where a
        // translator and a screen reader can still recover the real word.
        composeTestRule.onNodeWithText(SettingsLabels.BASE_CURRENCY_FIXED.uppercase()).assertIsDisplayed()
    }

    @Test
    fun `security is shown as not yet available rather than hidden`() {
        // `:shared:security` is an empty placeholder, so the app has no PIN or
        // biometric lock at all. Hiding the row would let a user assume the
        // feature exists and is simply off; saying "próximamente" is the only
        // honest option.
        setScreen()

        composeTestRule.onNodeWithText(SettingsLabels.SECURITY_TITLE).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(SettingsLabels.SECURITY_COMING_SOON.uppercase())
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the installed version is shown rather than a hardcoded one`() {
        composeTestRule.setContent {
            BiyuyoTheme {
                SettingsScreen(
                    state = SettingsUiState(
                        baseCurrency = CurrencyDefinition.forCode("USD"),
                        appVersion = "9.9-test",
                    ),
                )
            }
        }

        composeTestRule.onNodeWithText("${SettingsLabels.APP_NAME} 9.9-test")
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the mascot is announced rather than left silent`() {
        setScreen()

        composeTestRule.onNodeWithContentDescription(SettingsLabels.MASCOT_DESCRIPTION)
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `the screen does not repeat the management destinations the menu already lists`() {
        // The reference file is titled "Más" and repeats all nine. Two menus
        // with the same contents is a redundancy, so this screen keeps only
        // what exists nowhere else — and this is what fails if someone later
        // "completes" it from the reference.
        setScreen()

        for (duplicated in listOf("Categorías", "Presupuestos", "Metas", "Recurrentes", "Backup")) {
            composeTestRule.onNodeWithText(duplicated, useUnmergedTree = true).assertDoesNotExist()
        }
    }
}
