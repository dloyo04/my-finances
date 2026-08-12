package com.myfinances.feature.ledger

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertHasNoClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextReplacement
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ledger.domain.EntryType
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.AccountOption
import com.myfinances.reporting.domain.CategoryOption
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Instant

/**
 * [EditTransactionScreen] proper — no Koin, no ViewModel; [EditTransactionViewModel]'s own
 * `commonTest` covers the state machine and validation, this only proves a given
 * [EditTransactionUiState] renders and reacts correctly, mirroring
 * [TransactionDetailScreenBehaviorTest]. Includes the split-allocation editor (design WU6b): row
 * count, add/remove, per-row edits, the live remaining line and every [AllocationProblem] message.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EditTransactionScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    private val usd = CurrencyCode("USD")

    private val accounts = listOf(
        AccountOption(id = "acc-1", name = "Efectivo", currency = usd, isArchived = false),
        AccountOption(id = "acc-2", name = "Banco", currency = usd, isArchived = false),
    )
    private val categories = listOf(
        CategoryOption(id = "cat-1", name = "Comida", icon = null, isArchived = false),
        CategoryOption(id = "cat-2", name = "Transporte", icon = null, isArchived = false),
    )

    private fun formState(
        amountText: String = "40.00",
        accountId: String = "acc-1",
        categoryId: String? = "cat-1",
        allocations: List<AllocationDraft> = emptyList(),
        payee: String = "Café Central",
        note: String = "Reunión de trabajo",
        dateText: String = "5 de marzo de 2026",
    ) = TransactionEditFormState(
        amountText = amountText,
        accountId = accountId,
        categoryId = categoryId,
        allocations = allocations,
        payee = payee,
        note = note,
        dateText = dateText,
    )

    private fun editingState(
        form: TransactionEditFormState = formState(),
        entryType: EntryType = EntryType.EXPENSE,
        validation: TransactionEditValidation = TransactionEditValidation(null, null, null),
        saveError: SaveError? = null,
        showDiscardConfirm: Boolean = false,
    ) = EditTransactionUiState.Editing(
        original = form,
        form = form,
        entryType = entryType,
        accounts = accounts,
        categories = categories,
        validation = validation,
        saveError = saveError,
        showDiscardConfirm = showDiscardConfirm,
    )

    private fun setContent(
        state: EditTransactionUiState,
        onAmountChange: (String) -> Unit = {},
        onAccountSelect: (String) -> Unit = {},
        onCategorySelect: (String?) -> Unit = {},
        onAllocationsChange: (List<AllocationDraft>) -> Unit = {},
        onPayeeChange: (String) -> Unit = {},
        onNoteChange: (String) -> Unit = {},
        onDateSelect: (Instant) -> Unit = {},
        onSave: () -> Unit = {},
        onCloseAttempt: () -> Unit = {},
        onConfirmDiscard: () -> Unit = {},
        onDismissDiscard: () -> Unit = {},
        onRetry: () -> Unit = {},
    ) {
        composeTestRule.setContent {
            BiyuyoTheme {
                EditTransactionScreen(
                    state = state,
                    onAmountChange = onAmountChange,
                    onAccountSelect = onAccountSelect,
                    onCategorySelect = onCategorySelect,
                    onAllocationsChange = onAllocationsChange,
                    onPayeeChange = onPayeeChange,
                    onNoteChange = onNoteChange,
                    onDateSelect = onDateSelect,
                    onSave = onSave,
                    onCloseAttempt = onCloseAttempt,
                    onConfirmDiscard = onConfirmDiscard,
                    onDismissDiscard = onDismissDiscard,
                    onRetry = onRetry,
                )
            }
        }
    }

    @Test
    fun `the editing state renders the amount payee note and date field values`() {
        setContent(editingState())

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.amountLabel(usd)).assertIsDisplayed()
        composeTestRule.onNodeWithText("Café Central").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Reunión de trabajo").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("5 de marzo de 2026").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `editing the amount field invokes the callback with the typed value`() {
        var received: String? = null
        setContent(editingState(), onAmountChange = { received = it })

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.amountLabel(usd)).performTextReplacement("55.00")

        assertEquals("55.00", received)
    }

    @Test
    fun `the top bar save affordance is absent while the form is invalid`() {
        setContent(editingState(validation = TransactionEditValidation(AmountProblem.NotPositive, null, null)))

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.SAVE_CONTENT_DESCRIPTION).assertDoesNotExist()
    }

    @Test
    fun `the top bar save affordance appears and invokes onSave once the form is valid`() {
        var saved = false
        setContent(editingState(), onSave = { saved = true })

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.SAVE_CONTENT_DESCRIPTION).performClick()

        assertTrue(saved)
    }

    @Test
    fun `the bottom save button is disabled while the form is invalid`() {
        var saved = false
        setContent(
            editingState(validation = TransactionEditValidation(AmountProblem.NotPositive, null, null)),
            onSave = { saved = true },
        )

        composeTestRule.onNodeWithText(EditTransactionLabels.SAVE_BUTTON_LABEL).performScrollTo().performClick()

        assertFalse(saved)
    }

    @Test
    fun `the bottom save button invokes onSave once the form is valid`() {
        var saved = false
        setContent(editingState(), onSave = { saved = true })

        composeTestRule.onNodeWithText(EditTransactionLabels.SAVE_BUTTON_LABEL).performScrollTo().performClick()

        assertTrue(saved)
    }

    @Test
    fun `a save error message is displayed`() {
        setContent(editingState(saveError = SaveError.CannotEditArchivedEntry))

        composeTestRule.onNodeWithText(EditTransactionLabels.saveErrorMessage(SaveError.CannotEditArchivedEntry))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a transfer entry renders its account row as non-clickable`() {
        setContent(editingState(entryType = EntryType.TRANSFER))

        composeTestRule.onNodeWithText("Efectivo").assertHasNoClickAction()
    }

    @Test
    fun `selecting a different account for a non-transfer entry invokes the callback`() {
        var received: String? = null
        setContent(editingState(), onAccountSelect = { received = it })

        composeTestRule.onNodeWithText("Efectivo").performClick()
        composeTestRule.onNodeWithText("Banco").performClick()

        assertEquals("acc-2", received)
    }

    @Test
    fun `selecting the uncategorized option invokes the callback with null`() {
        var received: String? = "unset"
        setContent(editingState(), onCategorySelect = { received = it })

        composeTestRule.onNodeWithText("Comida").performClick()
        composeTestRule.onNodeWithText(EditTransactionLabels.UNCATEGORIZED_OPTION_LABEL).performClick()

        assertNull(received)
    }

    @Test
    fun `a split state with two allocations renders two allocation amount fields`() {
        val split = formState(
            categoryId = null,
            allocations = listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
        )
        setContent(editingState(form = split))

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.allocationAmountLabel(0)).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.allocationAmountLabel(1)).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a split state with one allocation renders exactly one allocation amount field`() {
        val split = formState(
            categoryId = null,
            allocations = listOf(AllocationDraft(categoryId = "cat-1", amountText = "40.00")),
        )
        setContent(editingState(form = split))

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.allocationAmountLabel(0)).performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.allocationAmountLabel(1)).assertDoesNotExist()
    }

    @Test
    fun `starting a split from a single category seeds a two row split preserving the current category and amount`() {
        var received: List<AllocationDraft>? = null
        setContent(editingState(), onAllocationsChange = { received = it })

        composeTestRule.onNodeWithText(EditTransactionLabels.ADD_ALLOCATION_LABEL).performScrollTo().performClick()

        assertEquals(
            listOf(AllocationDraft(categoryId = "cat-1", amountText = "40.00"), AllocationDraft(categoryId = null, amountText = "")),
            received,
        )
    }

    @Test
    fun `adding an allocation within a split appends an empty draft`() {
        var received: List<AllocationDraft>? = null
        val split = formState(
            categoryId = null,
            allocations = listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
        )
        setContent(editingState(form = split), onAllocationsChange = { received = it })

        composeTestRule.onNodeWithText(EditTransactionLabels.ADD_ALLOCATION_LABEL).performScrollTo().performClick()

        assertEquals(
            listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
                AllocationDraft(categoryId = null, amountText = ""),
            ),
            received,
        )
    }

    @Test
    fun `removing an allocation row invokes the callback without that row`() {
        var received: List<AllocationDraft>? = null
        val split = formState(
            categoryId = null,
            allocations = listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
        )
        setContent(editingState(form = split), onAllocationsChange = { received = it })

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.removeAllocationContentDescription(0))
            .performScrollTo()
            .performClick()

        assertEquals(listOf(AllocationDraft(categoryId = "cat-2", amountText = "20.00")), received)
    }

    @Test
    fun `removing the last remaining allocation invokes the callback with an empty list`() {
        var received: List<AllocationDraft>? = null
        val split = formState(categoryId = null, allocations = listOf(AllocationDraft(categoryId = "cat-1", amountText = "40.00")))
        setContent(editingState(form = split), onAllocationsChange = { received = it })

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.removeAllocationContentDescription(0))
            .performScrollTo()
            .performClick()

        assertEquals(emptyList(), received)
    }

    @Test
    fun `editing an allocation amount invokes the callback with only that row updated`() {
        var received: List<AllocationDraft>? = null
        val split = formState(
            categoryId = null,
            allocations = listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
        )
        setContent(editingState(form = split), onAllocationsChange = { received = it })

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.allocationAmountLabel(0))
            .performScrollTo()
            .performTextReplacement("15.00")

        assertEquals(
            listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "15.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
            received,
        )
    }

    @Test
    fun `selecting a category for an allocation row invokes the callback with only that row updated`() {
        var received: List<AllocationDraft>? = null
        val split = formState(
            categoryId = null,
            allocations = listOf(
                AllocationDraft(categoryId = null, amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
        )
        setContent(editingState(form = split), onAllocationsChange = { received = it })

        composeTestRule.onNodeWithText(EditTransactionLabels.ALLOCATION_CATEGORY_PLACEHOLDER).performScrollTo().performClick()
        composeTestRule.onNodeWithText("Comida").performClick()

        assertEquals(
            listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
            received,
        )
    }

    @Test
    fun `the remaining line reflects the outstanding difference between the amount and the allocations`() {
        val split = formState(
            amountText = "40.00",
            categoryId = null,
            allocations = listOf(AllocationDraft(categoryId = "cat-1", amountText = "30.00")),
        )
        setContent(editingState(form = split))

        composeTestRule.onNodeWithText(EditTransactionLabels.remainingLine(Money(BigDecimal.parseString("10.00"), usd)))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a sum mismatch allocation problem message is displayed and disables the save button`() {
        var saved = false
        val split = formState(
            categoryId = null,
            allocations = listOf(AllocationDraft(categoryId = "cat-1", amountText = "30.00")),
        )
        val validation = TransactionEditValidation(null, AllocationProblem.SumMismatch(Money(BigDecimal.parseString("10.00"), usd)), null)
        setContent(editingState(form = split, validation = validation), onSave = { saved = true })

        composeTestRule.onNodeWithText(EditTransactionLabels.allocationProblemMessage(validation.allocationProblem!!))
            .performScrollTo()
            .assertIsDisplayed()
        composeTestRule.onNodeWithText(EditTransactionLabels.SAVE_BUTTON_LABEL).performScrollTo().performClick()

        assertFalse(saved)
    }

    @Test
    fun `an empty slice allocation problem message is displayed`() {
        val split = formState(categoryId = null, allocations = listOf(AllocationDraft(categoryId = "cat-1", amountText = "")))
        val validation = TransactionEditValidation(null, AllocationProblem.EmptySlice, null)
        setContent(editingState(form = split, validation = validation))

        composeTestRule.onNodeWithText(EditTransactionLabels.allocationProblemMessage(AllocationProblem.EmptySlice))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a no category allocation problem message is displayed`() {
        val split = formState(categoryId = null, allocations = listOf(AllocationDraft(categoryId = null, amountText = "40.00")))
        val validation = TransactionEditValidation(null, AllocationProblem.NoCategory, null)
        setContent(editingState(form = split, validation = validation))

        composeTestRule.onNodeWithText(EditTransactionLabels.allocationProblemMessage(AllocationProblem.NoCategory))
            .performScrollTo()
            .assertIsDisplayed()
    }

    @Test
    fun `a transfer entry never renders the allocation editor even with allocations present in state`() {
        val split = formState(
            categoryId = null,
            allocations = listOf(
                AllocationDraft(categoryId = "cat-1", amountText = "20.00"),
                AllocationDraft(categoryId = "cat-2", amountText = "20.00"),
            ),
        )
        setContent(editingState(form = split, entryType = EntryType.TRANSFER))

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.allocationAmountLabel(0)).assertDoesNotExist()
        composeTestRule.onNodeWithText(EditTransactionLabels.ADD_ALLOCATION_LABEL).assertDoesNotExist()
    }

    @Test
    fun `the date row displays the formatted value and opens a picker instead of accepting typed text`() {
        setContent(editingState())

        composeTestRule.onNodeWithText("5 de marzo de 2026").assertHasClickAction()
        composeTestRule.onNodeWithContentDescription(TransactionDetailLabels.DATE_LABEL).assertDoesNotExist()
    }

    @Test
    fun `tapping the close icon invokes onCloseAttempt`() {
        var closed = false
        setContent(editingState(), onCloseAttempt = { closed = true })

        composeTestRule.onNodeWithContentDescription(EditTransactionLabels.CLOSE_CONTENT_DESCRIPTION).performClick()

        assertTrue(closed)
    }

    @Test
    fun `the discard dialog appears when showDiscardConfirm is true and confirming invokes onConfirmDiscard`() {
        var confirmed = false
        setContent(editingState(showDiscardConfirm = true), onConfirmDiscard = { confirmed = true })

        composeTestRule.onNodeWithText(EditTransactionLabels.DISCARD_TITLE).assertIsDisplayed()
        composeTestRule.onNodeWithText(EditTransactionLabels.DISCARD_CONFIRM).performClick()

        assertTrue(confirmed)
    }

    @Test
    fun `the failed state's retry action invokes the callback`() {
        var retried = false
        setContent(EditTransactionUiState.Failed, onRetry = { retried = true })

        composeTestRule.onNodeWithText(DashboardLabels.RETRY).performClick()

        assertTrue(retried)
    }
}
