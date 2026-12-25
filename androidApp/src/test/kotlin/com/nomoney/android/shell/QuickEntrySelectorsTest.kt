package com.nomoney.android.shell

import android.app.Application
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.nomoney.categorization.domain.Category
import com.nomoney.categorization.domain.CategoryKind
import com.nomoney.designsystem.NoMoneyTheme
import com.nomoney.feature.quickentry.QuickEntryScreen
import com.nomoney.feature.quickentry.QuickEntryUiState
import com.nomoney.ledger.domain.Account
import com.nomoney.ledger.domain.AccountType
import com.nomoney.money.CurrencyCode
import com.nomoney.money.Money
import kotlinx.datetime.LocalDate
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertTrue

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], application = Application::class)
class QuickEntrySelectorsTest {
    @get:Rule val compose = createComposeRule()

    @Test fun `account and category controls are side by side below the amount`() {
        compose.setContent {
            NoMoneyTheme {
                QuickEntryScreen(
                    state = QuickEntryUiState(), onModeSelected = {}, onCurrencySelected = {},
                    onToggleRateSource = {}, onAccountSelected = {}, onDestinationAccountSelected = {},
                    onCategorySelected = {}, onCreateInlineCategory = { _, _, _ -> },
                    onApplyTemplate = {}, onToggleNote = {}, onNoteChanged = {},
                    onDateTimeConfirmed = { _, _, _ -> }, onKeyPressed = {}, onSave = {}, onClose = {},
                )
            }
        }
        compose.onNodeWithText("CUENTA").performScrollTo().assertIsDisplayed()
        compose.onNodeWithText("CATEGORÍA").assertIsDisplayed()
        val account = compose.onNodeWithText("CUENTA").fetchSemanticsNode().boundsInRoot
        val category = compose.onNodeWithText("CATEGORÍA").fetchSemanticsNode().boundsInRoot
        val amount = compose.onNodeWithText("$ 0").fetchSemanticsNode().boundsInRoot
        assertTrue(account.left < category.left)
        assertTrue(account.top < category.bottom && category.top < account.bottom)
        assertTrue(amount.bottom < account.top)
    }

    @Test fun `account and category panels search select and replace each other`() {
        val usd = CurrencyCode("USD")
        var state by mutableStateOf(QuickEntryUiState(
            accounts = listOf("Banco", "Efectivo").map { Account(it, it, AccountType.CASH, usd, Money.zero(usd), LocalDate(2020, 1, 1)) },
            categories = listOf(Category("food", "Comida", kind = CategoryKind.EXPENSE), Category("fruit", "Frutas", parentId = "food", kind = CategoryKind.EXPENSE)),
        ))
        compose.setContent {
            NoMoneyTheme {
                QuickEntryScreen(state = state, onModeSelected = { state = state.copy(mode = it) },
                    onCurrencySelected = {}, onToggleRateSource = {}, onAccountSelected = { state = state.copy(selectedAccountId = it) },
                    onDestinationAccountSelected = {}, onCategorySelected = { state = state.copy(selectedCategoryId = it) },
                    onCreateInlineCategory = { _, _, _ -> }, onApplyTemplate = {}, onToggleNote = {}, onNoteChanged = {},
                    onDateTimeConfirmed = { _, _, _ -> }, onKeyPressed = {}, onSave = {}, onClose = {})
            }
        }
        compose.onNodeWithText("CUENTA").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Buscar cuenta").assertIsDisplayed()
        compose.onNodeWithText("CUENTA").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Buscar cuenta").assertDoesNotExist()
        compose.onNodeWithText("CUENTA").performScrollTo().assertIsDisplayed().performClick()
        compose.onNodeWithContentDescription("Buscar cuenta").assertIsDisplayed().performTextInput("efec")
        compose.onNodeWithText("Banco").assertDoesNotExist()
        compose.onNodeWithText("Efectivo").performScrollTo().performClick()
        assertEquals("Efectivo", state.selectedAccountId)
        compose.onNodeWithContentDescription("Buscar cuenta").assertDoesNotExist()
        compose.onNodeWithText("CUENTA").performScrollTo().performClick()
        compose.onNodeWithText("CATEGORÍA").performScrollTo().performClick()
        compose.onNodeWithContentDescription("Buscar cuenta").assertDoesNotExist()
        compose.onNodeWithContentDescription("Buscar categoría").assertIsDisplayed().performTextInput("frut")
        compose.onNodeWithText("Comida").assertDoesNotExist()
        compose.onNodeWithText("Frutas").performScrollTo().performClick()
        assertEquals("fruit", state.selectedCategoryId)
        compose.onNodeWithContentDescription("Buscar categoría").assertDoesNotExist()
    }
}
