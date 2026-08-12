package com.myfinances.feature.ledger

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.github.takahirom.roborazzi.captureRoboImage
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.CurrencyCode
import com.myfinances.reporting.domain.AccountOption
import com.myfinances.reporting.domain.CategoryOption
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** A calibration, not a token — same reasoning as [TransactionDetailScreenshotTest]'s own `phoneViewport`. */
private val phoneViewport = DpSize(width = 360.dp, height = 720.dp)

/**
 * A duplicate of [TransactionDetailScreenshotTest]'s own frame rather than a reuse of it: test
 * source sets are not published, so a consumer module cannot import another module's test code.
 * `BiyuyoTheme` paints no background of its own, so the explicit fill is what keeps a dark-theme
 * capture from rendering light-on-light against the unpainted host window (Test Integrity rule 5).
 */
@Composable
private fun EditTransactionFrame(darkTheme: Boolean = false, content: @Composable () -> Unit) {
    BiyuyoTheme(darkTheme = darkTheme) {
        Box(
            modifier = Modifier
                .size(phoneViewport)
                .background(BiyuyoTheme.colors.background),
        ) {
            content()
        }
    }
}

@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34])
class EditTransactionScreenshotTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")

    private fun populatedState(): EditTransactionUiState.Editing {
        val form = TransactionEditFormState(
            amountText = "40.00",
            accountId = "acc-1",
            categoryId = "cat-1",
            payee = "Café Central",
            note = "Reunión de trabajo",
            dateText = "5 de marzo de 2026",
        )
        return EditTransactionUiState.Editing(
            original = form,
            form = form,
            entryType = EntryType.EXPENSE,
            accounts = listOf(
                AccountOption(id = "acc-1", name = "Efectivo", currency = usd, isArchived = false),
                AccountOption(id = "acc-2", name = "Banco", currency = usd, isArchived = false),
            ),
            categories = listOf(
                CategoryOption(id = "cat-1", name = "Comida", icon = null, isArchived = false),
            ),
            validation = TransactionEditValidation(null, null, null),
        )
    }

    @Test
    fun `the populated form renders in light theme`() {
        composeTestRule.setContent {
            EditTransactionFrame {
                EditTransactionScreen(
                    state = populatedState(),
                    onAmountChange = {},
                    onAccountSelect = {},
                    onCategorySelect = {},
                    onAllocationsChange = {},
                    onPayeeChange = {},
                    onNoteChange = {},
                    onDateSelect = {},
                    onSave = {},
                    onCloseAttempt = {},
                    onConfirmDiscard = {},
                    onDismissDiscard = {},
                    onRetry = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }

    @Test
    fun `the populated form renders in dark theme`() {
        composeTestRule.setContent {
            EditTransactionFrame(darkTheme = true) {
                EditTransactionScreen(
                    state = populatedState(),
                    onAmountChange = {},
                    onAccountSelect = {},
                    onCategorySelect = {},
                    onAllocationsChange = {},
                    onPayeeChange = {},
                    onNoteChange = {},
                    onDateSelect = {},
                    onSave = {},
                    onCloseAttempt = {},
                    onConfirmDiscard = {},
                    onDismissDiscard = {},
                    onRetry = {},
                )
            }
        }

        composeTestRule.waitForIdle()
        composeTestRule.onRoot().captureRoboImage()
    }
}
