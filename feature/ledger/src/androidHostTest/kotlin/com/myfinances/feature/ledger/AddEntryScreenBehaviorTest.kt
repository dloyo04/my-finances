package com.myfinances.feature.ledger

import android.app.DatePickerDialog
import android.content.DialogInterface
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasSetTextAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import com.ionspin.kotlin.bignum.decimal.BigDecimal
import com.myfinances.categorization.domain.CategoryKind
import com.myfinances.designsystem.BiyuyoTheme
import com.myfinances.ledger.domain.EntryType
import com.myfinances.ledger.domain.LedgerEntry
import com.myfinances.money.CurrencyCode
import com.myfinances.money.Money
import com.myfinances.reporting.domain.EntryAccountOption
import com.myfinances.reporting.domain.EntryCategoryOption
import com.myfinances.reporting.domain.EntryForm
import com.myfinances.reporting.domain.EntrySourceOption
import com.myfinances.ui.modal.ModalScrimTestTag
import kotlinx.datetime.TimeZone
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowDialog
import kotlin.test.assertEquals
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.time.Clock
import kotlin.time.Instant

/**
 * The add-entry form end to end: the container, the screen and a real [AddEntryViewModel] over
 * hand fakes, so a tap goes through the same path a user's does. The view model's own rules have
 * their tests in `commonTest`; what is proven here is that the screen shows what it holds and
 * sends what the user does.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w360dp-h720dp")
class AddEntryScreenBehaviorTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    // The platform date picker works in the JVM default zone, so the test pins it: a picked day
    // and the form's own wording of it have to agree on which midnight they mean.
    private val originalZone = java.util.TimeZone.getDefault()

    @Before
    fun pinTimeZone() = java.util.TimeZone.setDefault(java.util.TimeZone.getTimeZone("UTC"))

    @After
    fun restoreTimeZone() = java.util.TimeZone.setDefault(originalZone)

    private val usd = CurrencyCode("USD")
    private val ves = CurrencyCode("VES")
    private val now = Instant.parse("2025-07-02T15:00:00Z")

    private fun account(id: String, currency: CurrencyCode, balance: String, isArchived: Boolean = false) = EntryAccountOption(
        id = id,
        name = id,
        currency = currency,
        balance = Money(BigDecimal.parseString(balance), currency),
        isArchived = isArchived,
    )

    private fun category(id: String, kind: CategoryKind, parentName: String? = null) = EntryCategoryOption(
        id = id,
        name = id,
        parentName = parentName,
        kind = kind,
        icon = null,
        color = null,
        isArchived = false,
    )

    private val form = EntryForm(
        entry = null,
        accounts = listOf(
            account("Mercantil", ves, "1250.50"),
            account("Zinli", usd, "320"),
            account("Vieja", usd, "0", isArchived = true),
        ),
        categories = listOf(
            category("Alimentación", CategoryKind.EXPENSE),
            category("Supermercado", CategoryKind.EXPENSE, parentName = "Alimentación"),
            category("Salario", CategoryKind.INCOME),
        ),
        sources = listOf(
            EntrySourceOption(id = "Negocio de ropa", name = "Negocio de ropa", isSeparateContext = true, isArchived = false),
            EntrySourceOption(id = "Sueldo", name = "Sueldo", isSeparateContext = false, isArchived = false),
        ),
    )

    private val saved = mutableListOf<LedgerEntry>()
    private var closed = 0
    private var savedSignals = 0
    private var idCounter = 0

    private fun show(loadForm: LoadEntryForm = { form }, save: SaveNewTransaction = { saved += it }) {
        val viewModel = AddEntryViewModel(
            mode = AddEntryMode.Create,
            loadEntryForm = loadForm,
            saveNewTransaction = save,
            clock = object : Clock {
                override fun now(): Instant = now
            },
            timeZone = TimeZone.UTC,
            newId = { "id-${++idCounter}" },
        )
        composeTestRule.setContent {
            BiyuyoTheme {
                AddEntryRoute(
                    onClose = { closed++ },
                    onSaved = { savedSignals++ },
                    timeZone = TimeZone.UTC,
                    viewModel = viewModel,
                )
            }
        }
        composeTestRule.waitForIdle()
    }

    private fun key(text: String) {
        composeTestRule.onNode(hasText(text) and hasClickAction()).performClick()
    }

    private fun type(amount: String) = amount.forEach { key(it.toString()) }

    private fun tapRow(label: String) {
        composeTestRule.onNodeWithText(label).performScrollTo().performClick()
        composeTestRule.waitForIdle()
    }

    private fun tapText(text: String) {
        composeTestRule.onNodeWithText(text).performClick()
        composeTestRule.waitForIdle()
    }

    @Test
    fun `the form opens as an expense with its title and prompt displayed`() {
        show()

        composeTestRule.onNodeWithText("Salió biyuyo").assertIsDisplayed()
        composeTestRule.onNodeWithText("¿Cuánto salió?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Entró biyuyo").assertDoesNotExist()
    }

    @Test
    fun `switching to income changes the title and the prompt`() {
        show()

        tapText("Ingreso")

        composeTestRule.onNodeWithText("Entró biyuyo").assertIsDisplayed()
        composeTestRule.onNodeWithText("¿Cuánto entró?").assertIsDisplayed()
        composeTestRule.onNodeWithText("Salió biyuyo").assertDoesNotExist()
        composeTestRule.onNodeWithText("¿Cuánto salió?").assertDoesNotExist()
    }

    @Test
    fun `switching back to expense restores the expense copy`() {
        show()

        tapText("Ingreso")
        tapText("Gasto")

        composeTestRule.onNodeWithText("Salió biyuyo").assertIsDisplayed()
        composeTestRule.onNodeWithText("Entró biyuyo").assertDoesNotExist()
    }

    @Test
    fun `the amount survives a type switch`() {
        show()
        type("25")

        tapText("Ingreso")

        composeTestRule.onNodeWithText("25").assertIsDisplayed()
    }

    @Test
    fun `keypad taps build a grouped amount`() {
        show()

        type("1234.5")

        composeTestRule.onNodeWithText("1,234.5").assertIsDisplayed()
    }

    @Test
    fun `backspace removes the last typed character`() {
        show()
        type("12")

        composeTestRule.onNodeWithContentDescription(AddEntryLabels.BACKSPACE_CONTENT_DESCRIPTION).performClick()

        // The key labelled 1 is also on screen, so the typed figure is the one that is not tappable.
        composeTestRule.onNode(hasText("1") and hasClickAction().not()).assertIsDisplayed()
        composeTestRule.onNodeWithText("12").assertDoesNotExist()
    }

    @Test
    fun `the empty amount shows the placeholder of the selected account currency`() {
        show()

        composeTestRule.onNodeWithText("0.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bs.").assertIsDisplayed()
    }

    @Test
    fun `Guardar is disabled while there is no amount`() {
        show()

        composeTestRule.onNodeWithText(AddEntryLabels.SAVE_BUTTON).assertIsNotEnabled()
        composeTestRule.onNodeWithText(AddEntryLabels.SAVE_AND_ADD_ANOTHER).assertIsNotEnabled()
    }

    @Test
    fun `Guardar is enabled once the amount is valid`() {
        show()

        type("5")

        composeTestRule.onNodeWithText(AddEntryLabels.SAVE_BUTTON).assertIsEnabled()
        composeTestRule.onNodeWithText(AddEntryLabels.SAVE_AND_ADD_ANOTHER).assertIsEnabled()
    }

    @Test
    fun `a zero amount explains why it cannot be saved`() {
        show()

        type("0")

        composeTestRule.onNodeWithText("El monto debe ser mayor a cero.").assertIsDisplayed()
        composeTestRule.onNodeWithText(AddEntryLabels.SAVE_BUTTON).assertIsNotEnabled()
    }

    @Test
    fun `the zero amount explanation goes away once the amount is positive`() {
        show()
        type("0")

        key("5")
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("El monto debe ser mayor a cero.").assertDoesNotExist()
    }

    @Test
    fun `the account row reads the default account name and symbol`() {
        show()

        composeTestRule.onNodeWithText("Mercantil · Bs.").assertIsDisplayed()
    }

    @Test
    fun `picking another account updates the row and the currency label and closes the sheet`() {
        show()

        tapRow(AddEntryLabels.ACCOUNT_LABEL)
        tapText("Zinli")

        composeTestRule.onNodeWithText("Zinli · $").assertIsDisplayed()
        composeTestRule.onNodeWithText("$").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bs.").assertDoesNotExist()
        composeTestRule.onNodeWithText("Mercantil").assertDoesNotExist()
    }

    @Test
    fun `the account sheet offers active accounts with their balances and no archived one`() {
        show()

        tapRow(AddEntryLabels.ACCOUNT_LABEL)

        composeTestRule.onNodeWithText("Zinli").assertIsDisplayed()
        composeTestRule.onNodeWithText("$ 320.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Bs. 1,250.50").assertIsDisplayed()
        composeTestRule.onNodeWithText("Vieja").assertDoesNotExist()
    }

    @Test
    fun `picking a subcategory reads as its full path`() {
        show()

        tapRow(AddEntryLabels.CATEGORY_LABEL)
        tapText("Alimentación › Supermercado")

        composeTestRule.onNodeWithText("Alimentación › Supermercado").assertIsDisplayed()
    }

    @Test
    fun `no category reads as Sin categoría`() {
        show()

        composeTestRule.onNodeWithText("Sin categoría").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `choosing no category clears a picked one`() {
        show()
        tapRow(AddEntryLabels.CATEGORY_LABEL)
        tapText("Alimentación")

        tapRow(AddEntryLabels.CATEGORY_LABEL)
        tapText("Sin categoría")

        composeTestRule.onNodeWithText("Sin categoría").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the category sheet offers only categories that fit the type`() {
        show()

        tapRow(AddEntryLabels.CATEGORY_LABEL)

        composeTestRule.onNodeWithText("Alimentación").assertIsDisplayed()
        composeTestRule.onNodeWithText("Salario").assertDoesNotExist()
    }

    @Test
    fun `the category sheet offers income categories for an income`() {
        show()
        tapText("Ingreso")

        tapRow(AddEntryLabels.CATEGORY_LABEL)

        composeTestRule.onNodeWithText("Salario").assertIsDisplayed()
        composeTestRule.onNodeWithText("Alimentación").assertDoesNotExist()
    }

    @Test
    fun `a separate context source shows its hint`() {
        show()

        tapRow(AddEntryLabels.SOURCE_LABEL)
        tapText("Negocio de ropa")

        composeTestRule.onNodeWithText("Negocio de ropa").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(AddEntryLabels.SEPARATE_CONTEXT_HINT).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a source in the main context shows no hint`() {
        show()

        tapRow(AddEntryLabels.SOURCE_LABEL)
        tapText("Sueldo")

        composeTestRule.onNodeWithText("Sueldo").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText(AddEntryLabels.SEPARATE_CONTEXT_HINT).assertDoesNotExist()
    }

    @Test
    fun `the date row reads Hoy for today`() {
        show()

        composeTestRule.onNodeWithText("Hoy · 2 jul 2025").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the date row opens a picker that stops at today`() {
        show()

        tapRow(AddEntryLabels.DATE_LABEL)

        val dialog = ShadowDialog.getLatestDialog() as DatePickerDialog
        val bound = Instant.fromEpochMilliseconds(dialog.datePicker.maxDate)
        assertTrue(bound >= Instant.parse("2025-07-02T00:00:00Z") && bound < Instant.parse("2025-07-03T00:00:00Z"), "bound was $bound")
    }

    @Test
    fun `a picked past date reads without Hoy`() {
        show()
        tapRow(AddEntryLabels.DATE_LABEL)

        val dialog = ShadowDialog.getLatestDialog() as DatePickerDialog
        composeTestRule.runOnIdle {
            dialog.datePicker.updateDate(2025, 5, 30)
            dialog.getButton(DialogInterface.BUTTON_POSITIVE).performClick()
        }
        composeTestRule.waitForIdle()

        composeTestRule.onNodeWithText("30 jun 2025").performScrollTo().assertIsDisplayed()
        composeTestRule.onNodeWithText("Hoy · 2 jul 2025").assertDoesNotExist()
    }

    @Test
    fun `a payee typed in the sheet is applied on Listo and saved trimmed`() {
        show()
        type("5")

        tapRow(AddEntryLabels.PAYEE_LABEL)
        composeTestRule.onNode(hasSetTextAction()).performTextInput("  Kiosko ")
        tapText(AddEntryLabels.TEXT_SHEET_CONFIRM)
        composeTestRule.onNodeWithText("Kiosko").performScrollTo().assertIsDisplayed()
        tapText(AddEntryLabels.SAVE_BUTTON)

        assertEquals("Kiosko", saved.single().payee)
    }

    @Test
    fun `a payee typed but dismissed is not applied`() {
        show()
        type("5")

        tapRow(AddEntryLabels.PAYEE_LABEL)
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Kiosko")
        composeTestRule.onNodeWithTag(ModalScrimTestTag).performClick()
        composeTestRule.waitForIdle()
        tapText(AddEntryLabels.SAVE_BUTTON)

        assertNull(saved.single().payee)
    }

    @Test
    fun `a note typed in the sheet is saved`() {
        show()
        type("5")

        tapRow(AddEntryLabels.NOTE_LABEL)
        composeTestRule.onNode(hasSetTextAction()).performTextInput("Compra semanal")
        tapText(AddEntryLabels.TEXT_SHEET_CONFIRM)
        tapText(AddEntryLabels.SAVE_BUTTON)

        assertEquals("Compra semanal", saved.single().note)
    }

    @Test
    fun `Guardar saves the expense once and reports it saved`() {
        show()
        type("12.5")

        tapText(AddEntryLabels.SAVE_BUTTON)

        val entry = saved.single()
        assertEquals(EntryType.EXPENSE, entry.entryType)
        assertEquals(0, entry.postings.single().amount.compareTo(BigDecimal.parseString("-12.5")))
        assertEquals("Mercantil", entry.postings.single().accountId)
        assertEquals(1, savedSignals)
    }

    @Test
    fun `an income without a category is saved uncategorised`() {
        show()
        tapText("Ingreso")
        type("100")

        tapText(AddEntryLabels.SAVE_BUTTON)

        val entry = saved.single()
        assertEquals(EntryType.INCOME, entry.entryType)
        assertNull(entry.categoryId)
    }

    @Test
    fun `the top bar check saves as well`() {
        show()
        type("7")

        composeTestRule.onNodeWithContentDescription(AddEntryLabels.SAVE_CONTENT_DESCRIPTION).performClick()
        composeTestRule.waitForIdle()

        assertEquals(1, saved.size)
        assertEquals(1, savedSignals)
    }

    @Test
    fun `Guardar y anotar otra keeps the form open and clears the amount`() {
        show()
        tapRow(AddEntryLabels.ACCOUNT_LABEL)
        tapText("Zinli")
        type("12")

        tapText(AddEntryLabels.SAVE_AND_ADD_ANOTHER)

        assertEquals(1, saved.size)
        assertEquals(0, savedSignals)
        composeTestRule.onNodeWithText("0.00").assertIsDisplayed()
        composeTestRule.onNodeWithText("Zinli · $").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `a failed save keeps the form open with every value and shows the reason`() {
        show(save = { throw IllegalStateException("the database is unavailable") })
        type("12.5")

        tapText(AddEntryLabels.SAVE_BUTTON)

        composeTestRule.onNodeWithText(AddEntryLabels.SAVE_FAILED).assertIsDisplayed()
        composeTestRule.onNodeWithText("12.5").assertIsDisplayed()
        assertEquals(0, savedSignals)
    }

    @Test
    fun `the close icon reports a close`() {
        show()

        composeTestRule.onNodeWithContentDescription(AddEntryLabels.CLOSE_CONTENT_DESCRIPTION).performClick()

        assertEquals(1, closed)
    }

    @Test
    fun `a form that cannot load offers a retry that recovers`() {
        var attempts = 0
        show(
            loadForm = {
                attempts++
                if (attempts == 1) null else form
            },
        )
        composeTestRule.onNodeWithText(AddEntryLabels.LOAD_FAILED_TITLE).assertIsDisplayed()

        tapText(AddEntryLabels.RETRY)

        composeTestRule.onNodeWithText("Mercantil · Bs.").assertIsDisplayed()
        composeTestRule.onNodeWithText(AddEntryLabels.LOAD_FAILED_TITLE).assertDoesNotExist()
    }
}
